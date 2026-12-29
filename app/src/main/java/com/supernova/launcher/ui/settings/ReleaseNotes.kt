package com.supernova.launcher.ui.settings

// Nebula: What's new for the release installed (0.x.x.y): its own note
// file, named by its versionCode (0.5.0 is 5000) and written
// in up to four parts: the Highlights, for someone who reads no further, then
// what it Added, Fixed and Adjusted. Earlier releases are in the full
// changelog, which the page links to under it (WhatsNewSheet).
// A test build carries what is new since the last public release instead
// (since-0.x.x.y.txt, -PnebulaNotes in app/build.gradle.kts).
// Pure, for tests: AboutLinks.releaseNotes reads the files.
object ReleaseNotes {

    // Codes under this are Supernova's own notes (33.txt and before).
    private const val NEBULA_CODES = 100L

    // A note file's parts, each a line of its own over its "- " lines, in
    // the order they are shown.
    val SECTIONS = listOf("Highlights:", "Added:", "Fixed:", "Adjusted:")

    // A note file's last line when the release changed more than it lists.
    const val MINOR = "Smaller improvements and fixes."

    // What a line is about is set off when it is this short ("App drawer: ...").
    private const val TOPIC_MOST = 32

    // Room for the test builds that share a versionCode, between it and the next.
    private const val BUILDS = 10_000L

    private val SINCE = Regex("""since-(.+)\.txt""")
    private val BUILD = Regex("""-dev\.(\d+)""")

    // code: the release the notes are of, by its versionCode. since: the
    // public release a test build's notes start after. build: its number.
    data class Release(val code: Long, val text: String, val since: String? = null, val build: Long = 0) {
        // Later for each one that has something new to read. A test build
        // comes before the release it leads to, also where the two share a
        // versionCode (a fix release's).
        val order: Long get() = code * BUILDS + if (since == null) BUILDS - 1 else build
    }

    // The public release a test build's note file starts after, by the
    // file's name; null for any other file.
    fun sinceOf(fileName: String): String? = SINCE.matchEntire(fileName)?.groupValues?.get(1)

    fun testBuild(since: String, text: String, code: Long, versionName: String): Release =
        Release(code, text.trim(), since, BUILD.find(versionName)?.groupValues?.get(1)?.toLongOrNull() ?: 0)

    // topic: how many of the text's first letters say what it is about.
    data class Line(val text: String, val nested: Boolean = false, val listed: Boolean = true, val topic: Int = 0)

    // name: empty for lines that stand under no part.
    data class Part(val name: String, val lines: List<Line>)

    // closing: a line of its own under the parts: that the full changelog
    // lists more than these notes do, or a greeting.
    data class Page(val parts: List<Part>, val closing: String?)

    // notes: versionCode to the file's text. code: the installed version's
    // (one with no notes of its own, a debug build ahead of them, takes the
    // newest).
    fun latest(notes: Map<Long, String>, code: Long): Release? {
        val nebula = notes.filterKeys { it >= NEBULA_CODES }
        val from = nebula.ifEmpty { notes }
        val shown = code.takeIf { it in from } ?: from.keys.maxOrNull() ?: return null
        return Release(shown, from.getValue(shown).trim())
    }

    // The version as people know it, without a dev build's number.
    fun versionOf(versionName: String): String = versionName.substringBefore("-")

    fun page(text: String): Page {
        val all = text.trim().lines()
        val closing = all.last().takeIf { all.size > 1 && all[all.size - 2].isBlank() && !it.isListed() && it != MINOR }
        val parts = mutableListOf<Pair<String, MutableList<String>>>()
        (if (closing == null) all else all.dropLast(1)).filter(String::isNotBlank).forEach { line ->
            if (line.trim() in SECTIONS) {
                parts += line.trim().removeSuffix(":") to mutableListOf()
            } else {
                if (parts.isEmpty()) parts += "" to mutableListOf()
                parts.last().second += line
            }
        }
        return Page(parts.map { (name, lines) -> Part(name, lines.mapIndexed { at, _ -> line(lines, at) }) }, closing)
    }

    private fun line(lines: List<String>, at: Int): Line {
        val raw = lines[at]
        val text = raw.trim().removePrefix("- ")
        // A line over lines of its own is their topic whole.
        val leads = !raw.isNested() && lines.getOrNull(at + 1)?.isNested() == true
        val topic = if (leads) text.length else text.indexOf(": ")
        return Line(text, raw.isNested(), raw.isListed(), topic.takeIf { it in 1..TOPIC_MOST } ?: 0)
    }

    private fun String.isListed() = trimStart().startsWith("- ")

    private fun String.isNested() = startsWith(" ") && isListed()
}
