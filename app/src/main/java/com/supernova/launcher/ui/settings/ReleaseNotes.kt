package com.supernova.launcher.ui.settings

// Nebula: What's new for the release installed (0.x.x.y): its own note
// file, named by its versionCode (upstream's x 100 + revision) and written
// in up to four parts: the Highlights, for someone who reads no further, then
// what it Added, Fixed and Adjusted. Earlier releases are in the full
// changelog, which About links to above it.
// Pure, for tests: AboutLinks.releaseNotes reads the files.
object ReleaseNotes {

    // Codes under this are Supernova's own notes (33.txt and before).
    private const val NEBULA_CODES = 100L

    // A note file's parts, each a line of its own over its "- " lines, in
    // the order they are shown.
    val SECTIONS = listOf("Highlights:", "Added:", "Fixed:", "Adjusted:")

    // Where the parts' names stand in a text of notes, to set them off.
    fun headings(text: String): List<IntRange> {
        var start = 0
        return text.split("\n").mapNotNull { line ->
            val at = start until start + line.length
            start += line.length + 1
            at.takeIf { line.trim() in SECTIONS }
        }
    }

    // A note file's last line when the release changed more than it lists.
    const val MINOR = "Smaller improvements and fixes."

    // notes: versionCode to the file's text. code: the installed version's
    // (one with no notes of its own, a debug build ahead of them, takes the
    // newest). versionName: the installed one's, its "-dev.n" left off.
    fun latest(notes: Map<Long, String>, code: Long, versionName: String): String? {
        val nebula = notes.filterKeys { it >= NEBULA_CODES }
        if (nebula.isEmpty()) return notes[code] ?: notes.maxByOrNull { it.key }?.value
        val text = nebula[code] ?: nebula.getValue(nebula.keys.max())
        return "Nebula ${versionName.substringBefore("-")}\n\n${text.trim()}"
    }
}
