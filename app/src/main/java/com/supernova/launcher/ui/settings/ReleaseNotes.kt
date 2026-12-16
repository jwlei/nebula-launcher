package com.supernova.launcher.ui.settings

// Nebula: What's new for the Supernova version installed (0.x.x), not just
// its latest Nebula release (0.x.x.y). Every release on that version is a
// note file named by its versionCode (upstream's x 100 + revision), written
// in up to three parts: what it Added, Fixed and Adjusted. The releases'
// lines are listed together under each part, newest first, under the
// version's name; a part no release has is left out.
// Pure, for tests: AboutLinks.releaseNotes reads the files.
object ReleaseNotes {

    // Codes under this are Supernova's own notes (33.txt and before).
    private const val NEBULA_CODES = 100L
    private const val PER_VERSION = 100L
    private const val BULLET = "- "
    private const val VERSION_PARTS = 3

    // A note file's parts, each a line of its own over its "- " lines, in
    // the order they are shown.
    val SECTIONS = listOf("Added:", "Fixed:", "Adjusted:")

    // A note file's last line when the release changed more than it lists.
    const val MINOR = "Smaller improvements and fixes."

    // notes: versionCode to the file's text. code: the installed version's
    // (one with no notes of its own, a debug build ahead of them, takes the
    // newest group). version: the group's name, "0.3.3".
    fun grouped(notes: Map<Long, String>, code: Long, version: String): String? {
        val nebula = notes.filterKeys { it >= NEBULA_CODES }
        if (nebula.isEmpty()) return notes[code] ?: notes.maxByOrNull { it.key }?.value
        val anchor = if (code in nebula) code else nebula.keys.max()
        val group = nebula.filterKeys { it / PER_VERSION == anchor / PER_VERSION && it <= anchor }
        val newestFirst = group.toSortedMap(compareByDescending { it }).values.map { it.lines().map(String::trim) }
        val sorted = newestFirst.map(::sectioned)
        val sections = SECTIONS.mapNotNull { title ->
            sorted.flatMap { it[title].orEmpty() }.distinct().takeIf { it.isNotEmpty() }
                ?.joinToString("\n", prefix = "$title\n")
        }
        val parts = sections + listOfNotNull(MINOR.takeIf { minor -> newestFirst.any { minor in it } })
        return parts.takeIf { it.isNotEmpty() }?.joinToString("\n\n", prefix = "Nebula $version\n\n")
    }

    // One file's "- " lines by the part they stand under. A line over the
    // file's first heading is something added.
    private fun sectioned(lines: List<String>): Map<String, List<String>> {
        var section = SECTIONS.first()
        val found = mutableMapOf<String, MutableList<String>>()
        lines.forEach { line ->
            if (line in SECTIONS) {
                section = line
            } else if (line.startsWith(BULLET)) {
                found.getOrPut(section) { mutableListOf() } += line
            }
        }
        return found
    }

    // Supernova's part of it: "0.3.3.9-dev.2" -> "0.3.3".
    fun version(versionName: String): String =
        versionName.substringBefore("-").split(".").take(VERSION_PARTS).joinToString(".")
}
