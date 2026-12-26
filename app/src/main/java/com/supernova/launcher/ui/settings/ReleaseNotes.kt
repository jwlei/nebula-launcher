package com.supernova.launcher.ui.settings

// Nebula: What's new for the release installed (0.x.x.y): its own note
// file, named by its versionCode (upstream's x 100 + revision) and written
// in up to four parts: the Highlights, for someone who reads no further, then
// what it Added, Fixed and Adjusted. Earlier releases are in the full
// changelog, which the page links to under it (WhatsNewSheet).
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

    // code: the release the notes are of, by its versionCode.
    data class Release(val code: Long, val text: String)

    // topic: how many of the text's first letters say what it is about.
    data class Line(val text: String, val nested: Boolean = false, val listed: Boolean = true, val topic: Int = 0)

    // name: empty for lines that stand under no part.
    data class Part(val name: String, val lines: List<Line>)

    // closing: a line of its own under the parts, a greeting say.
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
