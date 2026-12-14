package com.supernova.launcher.ui.settings

// Nebula: What's new for the Supernova version installed (0.x.x), not just
// its latest Nebula release (0.x.x.y). Every release on that version is a
// note file named by its versionCode (upstream's x 100 + revision); their
// features are listed together, newest first, under the version's name, and
// whatever else they changed is one sentence (MINOR), said once at the end.
// Pure, for tests: AboutLinks.releaseNotes reads the files.
object ReleaseNotes {

    // Codes under this are Supernova's own notes (33.txt and before).
    private const val NEBULA_CODES = 100L
    private const val PER_VERSION = 100L
    private const val BULLET = "- "
    private const val VERSION_PARTS = 3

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
        val lines = group.toSortedMap(compareByDescending { it }).values.flatMap { it.lines().map(String::trim) }
        val features = lines.filter { it.startsWith(BULLET) }.distinct().joinToString("\n")
        val parts = listOf(features, MINOR.takeIf { it in lines }.orEmpty()).filter(String::isNotEmpty)
        return parts.takeIf { it.isNotEmpty() }?.joinToString("\n\n", prefix = "Nebula $version\n\n")
    }

    // Supernova's part of it: "0.3.3.9-dev.2" -> "0.3.3".
    fun version(versionName: String): String =
        versionName.substringBefore("-").split(".").take(VERSION_PARTS).joinToString(".")
}
