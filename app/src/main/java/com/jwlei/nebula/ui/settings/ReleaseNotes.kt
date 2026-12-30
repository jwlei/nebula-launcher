package com.jwlei.nebula.ui.settings

// Nebula: What's new for the release installed (0.x.x.y): its own note
// file, named by its versionCode and written
// in up to three parts: what there is to do after updating, the few features
// people would update for, each a title over a sentence or two, and a
// paragraph on what was fixed. Every change, and earlier releases, are in the
// full changelog, which the page links to under it (WhatsNewSheet).
// A test build carries what that build changed instead, over the features
// since the last public release (since-0.x.x.y.txt, -PnebulaNotes in
// app/build.gradle.kts); the whole list is on the test build's page. A canary
// is a test build that lists only its own lines, and has no public page.
// Pure, for tests: AboutLinks.releaseNotes reads the files.
object ReleaseNotes {

    // Codes under this are Supernova's own notes (33.txt and before).
    private const val NEBULA_CODES = 100L

    // A note file's parts, each a line of its own over what it says, in the
    // order they are shown. The first is a test build's only.
    val SECTIONS = listOf("New in this build:", "To do after updating:", "New and improved:", "Fixed:")

    // What a phone keeps as read is a versionCode times this: test builds once
    // shared a code, and their number was added.
    private const val ORDER_STEP = 10_000L

    private const val CANARY = "-canary."
    private val SINCE = Regex("""since-(.+)\.txt""")

    // code: the release the notes are of, by its versionCode. since: the
    // public release a test build's notes start after. canary: a canary's own
    // version, which its notes are of instead.
    data class Release(val code: Long, val text: String, val since: String? = null, val canary: String? = null) {
        // Later for each one that has something new to read: every build,
        // test or public, has a higher versionCode than the one before it.
        val order: Long get() = code * ORDER_STEP
    }

    // The public release a test build's note file starts after, by the
    // file's name; null for any other file.
    fun sinceOf(fileName: String): String? = SINCE.matchEntire(fileName)?.groupValues?.get(1)

    fun testBuild(since: String, text: String, code: Long, versionName: String): Release {
        val canary = versionName.takeIf { CANARY in it }
        return Release(code, text.trim(), since.takeIf { canary == null }, canary)
    }

    // title: what a feature is, over the text that says what it is for; empty
    // for a line without one. listed: one of several, with a bullet.
    data class Line(val text: String, val title: String = "", val listed: Boolean = true)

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

    // Where the full list is, under the repo's address; null for a canary,
    // which is published where few can look.
    fun fullListPath(release: Release?): String? = when {
        release?.canary != null -> null
        release?.since != null -> "/releases/tag/nebula-dev"
        else -> "/blob/main/CHANGELOG.md"
    }

    // The version as people know it, without a dev build's number.
    fun versionOf(versionName: String): String = versionName.substringBefore("-")

    fun page(text: String): Page {
        val all = text.trim().lines()
        val closing = all.last().takeIf { all.size > 1 && all[all.size - 2].isBlank() && !it.isListed() }
        val parts = mutableListOf<Pair<String, MutableList<String>>>()
        (if (closing == null) all else all.dropLast(1)).filter(String::isNotBlank).forEach { line ->
            if (line.trim() in SECTIONS) {
                parts += line.trim().removeSuffix(":") to mutableListOf()
            } else {
                if (parts.isEmpty()) parts += "" to mutableListOf()
                parts.last().second += line
            }
        }
        return Page(parts.map { (name, lines) -> Part(name, linesOf(lines)) }, closing)
    }

    // A "- " line with an indented one under it is that one's title.
    private fun linesOf(raw: List<String>): List<Line> = raw.mapIndexedNotNull { at, line ->
        val text = line.trim().removePrefix("- ")
        val under = raw.getOrNull(at + 1)?.takeIf { it.isUnder() }
        when {
            line.isUnder() && raw.getOrNull(at - 1)?.isListed() == true -> null
            line.isListed() && under != null -> Line(under.trim(), title = text)
            else -> Line(text, listed = line.isListed())
        }
    }

    private fun String.isListed() = trimStart().startsWith("- ")

    private fun String.isUnder() = startsWith(" ") && !isListed()
}
