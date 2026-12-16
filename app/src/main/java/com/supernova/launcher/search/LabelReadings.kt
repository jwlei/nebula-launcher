package com.supernova.launcher.search

import java.util.concurrent.ConcurrentHashMap

// Nebula: how an app's name reads in Latin letters, so "weixin" or "wx" finds
// 微信 and "rain" finds ライン. Each label is read once and kept; reading
// is slow the first time, so it happens on a background thread and the
// search after it has the readings. transliterate is ICU on the phone
// (system) and a plain function in the JVM tests.
class LabelReadings(
    private val transliterate: ((String) -> String)?,
    private val background: (Runnable) -> Unit = { Thread(it, "label-readings").start() }
) {

    // Label to its forms (see forms); empty for a label with nothing to read.
    private val cache = ConcurrentHashMap<String, List<String>>()

    @Volatile private var reading = false

    fun of(label: String): List<String> = cache[label].orEmpty()

    // Reads the labels not read yet, those that need it off the caller's thread.
    fun prefetch(labels: Collection<String>) {
        val read = transliterate ?: return
        val missing = labels.filter { !cache.containsKey(it) }
        val (cjk, plain) = missing.partition(::needsReading)
        plain.forEach { cache[it] = emptyList() }
        if (cjk.isEmpty() || reading) return
        reading = true
        background(
            Runnable {
                try {
                    cjk.forEach { label -> cache[label] = runCatching { forms(read(label)) }.getOrDefault(emptyList()) }
                } finally {
                    reading = false
                }
            }
        )
    }

    // The label's own match, or failing that a reading's. A reading's letters
    // aren't the label's, so nothing is emboldened, and a typo in one is
    // too loose to count.
    fun match(label: String, query: String): AppMatcher.Match? {
        val own = AppMatcher.match(label, query)
        val readings = of(label).mapNotNull { AppMatcher.match(it, query) }
            .filter { it.tier < AppMatcher.TIER_TYPO }
            .map { AppMatcher.Match(it.tier, emptyList()) }
        return (listOfNotNull(own) + readings).minByOrNull { it.tier }
    }

    companion object {
        // No readings: what the tests and phones before Android 10 get.
        val NONE = LabelReadings(null)

        private val SCRIPTS = setOf(
            Character.UnicodeScript.HAN,
            Character.UnicodeScript.HIRAGANA,
            Character.UnicodeScript.KATAKANA
        )

        fun needsReading(label: String): Boolean {
            var i = 0
            while (i < label.length) {
                val cp = label.codePointAt(i)
                if (Character.UnicodeScript.of(cp) in SCRIPTS) return true
                i += Character.charCount(cp)
            }
            return false
        }

        fun hasKana(label: String): Boolean = label.any {
            val script = Character.UnicodeScript.of(it.code)
            script == Character.UnicodeScript.HIRAGANA || script == Character.UnicodeScript.KATAKANA
        }

        // "Wēi Xìn" read as "wei xin" is kept spaced (its syllables are word
        // starts for AppMatcher), joined ("weixin") and as initials ("wx").
        fun forms(reading: String): List<String> {
            val words = reading.lowercase()
                .map { if (it.isLetterOrDigit()) it else ' ' }
                .joinToString("")
                .split(' ')
                .filter { it.isNotEmpty() }
            if (words.isEmpty()) return emptyList()
            return listOf(
                words.joinToString(" "),
                words.joinToString(""),
                words.joinToString("") { it.take(1) }
            ).distinct()
        }

        // ICU's readings: pinyin for Chinese, romaji for a name with kana.
        fun system(): LabelReadings =
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                LabelReadings(IcuReadings::read)
            } else {
                NONE
            }
    }
}

// Nebula: android.icu.text.Transliterator, Android 10 and up. A
// transliterator isn't safe to share between threads, and the app search
// runs on two (the window and the shortcut provider), so one read at a time.
@androidx.annotation.RequiresApi(android.os.Build.VERSION_CODES.Q)
private object IcuReadings {
    private val han by lazy { android.icu.text.Transliterator.getInstance("Han-Latin; Latin-ASCII") }
    private val kana by lazy {
        android.icu.text.Transliterator.getInstance("Katakana-Hiragana; Hiragana-Latin; Latin-ASCII")
    }

    @Synchronized
    fun read(label: String): String =
        if (LabelReadings.hasKana(label)) kana.transliterate(label) else han.transliterate(label)
}
