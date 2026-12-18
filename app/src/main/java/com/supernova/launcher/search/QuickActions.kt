package com.supernova.launcher.search

// Nebula: what a search query asks to have done, rather than found: "timer 5
// min", "7:30", "event Dentist", "example.com". Pure Kotlin, no Android types;
// QuickActionProvider says what each opens.
sealed interface QuickAction {
    // Whether Enter does it, or only a tap on its row: "7pm" may as well be
    // something to look up on the web.
    val onEnter: Boolean

    // Whether Enter does it over an app the query also finds: "booking.com"
    // may be the app of that name.
    val overApps: Boolean get() = true

    data class Timer(val seconds: Int, override val onEnter: Boolean) : QuickAction
    data class Alarm(val hour: Int, val minute: Int, override val onEnter: Boolean) : QuickAction
    data class Event(val title: String) : QuickAction {
        override val onEnter get() = true
    }
    data class Site(val url: String) : QuickAction {
        override val onEnter get() = true
        override val overApps get() = false
    }
}

class QuickActions(private val words: Words) {

    // In the app's language: what asks for each, and the units of a duration.
    class Words(
        val timer: List<String>,
        val alarm: List<String>,
        val event: List<String>,
        val hours: List<String>,
        val minutes: List<String>,
        val seconds: List<String>
    )

    private val duration = Regex(
        listOf(words.hours, words.minutes, words.seconds).joinToString("\\s*", "^", "$") { units ->
            val unit = units.sortedByDescending { it.length }.joinToString("|", transform = Regex::escape)
            "(?:(\\d{1,5})\\s*(?:$unit))?"
        },
        RegexOption.IGNORE_CASE
    )

    fun parse(query: String): QuickAction? {
        val text = query.trim()
        return site(text)?.let(QuickAction::Site)
            ?: after(words.timer, text)?.let { timer(it, named = true) }
            ?: after(words.alarm, text)?.let { alarm(it, named = true) }
            ?: after(words.event, text)?.let(QuickAction::Event)
            ?: timer(text, named = false)
            ?: alarm(text, named = false)
    }

    // What follows one of the words, the longest that fits; null without any.
    private fun after(asks: List<String>, text: String): String? =
        asks.sortedByDescending { it.length }
            .firstOrNull { text.startsWith("$it ", ignoreCase = true) }
            ?.let { text.substring(it.length).trim() }
            ?.takeIf { it.isNotEmpty() }

    // Named, a number alone is minutes.
    private fun timer(text: String, named: Boolean): QuickAction? {
        val parts = duration.find(text)?.groupValues?.drop(1)?.map { it.toIntOrNull() ?: 0 }
        val seconds = when {
            parts != null -> parts[0] * HOUR + parts[1] * MINUTE + parts[2]
            named && text.length <= MAX_DIGITS -> (text.toIntOrNull() ?: 0) * MINUTE
            else -> 0
        }
        return QuickAction.Timer(seconds, named).takeIf { seconds in 1..DAY }
    }

    // Named, "7" and "7.30" are times too.
    private fun alarm(text: String, named: Boolean): QuickAction? {
        val (hours, minutes, half) = TIME.find(text)?.destructured ?: return null
        val clear = named || ':' in text || half.isNotEmpty()
        val minute = minutes.toIntOrNull() ?: 0
        val hour = when {
            half.isEmpty() -> hours.toInt()
            hours.toInt() !in 1..NOON -> -1
            else -> hours.toInt() % NOON + if (half.startsWith("p", ignoreCase = true)) NOON else 0
        }
        return QuickAction.Alarm(hour, minute, named).takeIf { clear && hour in 0..LAST_HOUR && minute < MINUTE }
    }

    companion object {
        private const val MINUTE = 60
        private const val HOUR = 3600
        // The longest timer Android's clock takes.
        private const val DAY = 86_400
        private const val NOON = 12
        private const val LAST_HOUR = 23
        private const val MAX_DIGITS = 4

        private val TIME = Regex("^(\\d{1,2})(?:[:.](\\d{2}))?\\s*([ap]\\.?m\\.?)?$", RegexOption.IGNORE_CASE)
        private const val PATH = "(?::\\d{2,5})?(?:[/?#]\\S*)?$"
        private val SCHEME = Regex("^https?://[^\\s/]+\\S*$", RegexOption.IGNORE_CASE)
        private val HOST = Regex("^(?:[\\p{L}\\p{N}](?:[\\p{L}\\p{N}-]*[\\p{L}\\p{N}])?\\.)+\\p{L}{2,24}$PATH")
        private val ADDRESS = Regex("^\\d{1,3}(?:\\.\\d{1,3}){3}$PATH")

        // Endings that name a file far more often than the country or
        // business that has them as a domain: "readme.md" isn't a site.
        private val FILE_ENDINGS = setOf(
            "md", "txt", "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv", "log", "json", "xml",
            "jpg", "jpeg", "png", "gif", "webp", "mp3", "mp4", "mkv", "mov", "avi", "zip", "rar", "apk",
            "exe", "kt", "java", "py", "js", "ts", "sh"
        )

        // The address to open, or null for text that isn't one. One on the
        // local network (192.168.1.1) seldom answers to https.
        fun site(text: String): String? = when {
            SCHEME.matches(text) -> text.substringBefore("://").lowercase() + "://" + text.substringAfter("://")
            ADDRESS.matches(text) -> "http://$text"
            HOST.matches(text) && !isFileName(text) -> "https://$text"
            else -> null
        }

        // Nebula: a file's name, unless written as a site's ("www.readme.md")
        // or with more than the name ("readme.md/about").
        private fun isFileName(text: String): Boolean {
            val host = text.substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
            return host == text && !text.startsWith("www.", ignoreCase = true) &&
                text.substringAfterLast('.').lowercase() in FILE_ENDINGS
        }
    }
}
