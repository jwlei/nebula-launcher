package com.supernova.launcher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// What's new is the installed release's own notes, under its full
// version; earlier releases are in the full changelog it links to.
class ReleaseNotesTest {

    private val notes = mapOf(
        33L to "Supernova's own notes.",
        3301L to "Added:\n- A new icon",
        3302L to "Added:\n- Search by index\n\nFixed:\n- The clock",
        3401L to "Added:\n- Something later"
    )

    // Only this release's lines, not those of the releases before it.
    @Test
    fun onlyTheInstalledReleasesNotesAreShown() {
        assertEquals(
            "Nebula 0.3.3.2\n\nAdded:\n- Search by index\n\nFixed:\n- The clock",
            ReleaseNotes.latest(notes, 3302L, "0.3.3.2")
        )
        assertEquals("Nebula 0.3.3.1\n\nAdded:\n- A new icon", ReleaseNotes.latest(notes, 3301L, "0.3.3.1"))
    }

    // A dev build of a release says the release, not its build number.
    @Test
    fun aDevBuildIsNamedWithoutItsBuildNumber() {
        assertEquals("Nebula 0.3.4\n\nAdded:\n- Something later", ReleaseNotes.latest(notes, 3401L, "0.3.4-dev.7"))
    }

    // A build ahead of its notes shows the newest it carries.
    @Test
    fun aBuildAheadOfItsNotesShowsTheNewest() {
        assertEquals("Nebula 0.3.4.2\n\nAdded:\n- Something later", ReleaseNotes.latest(notes, 3402L, "0.3.4.2"))
    }

    @Test
    fun onlySupernovasNotesAreShownAsTheyAre() {
        val own = mapOf(33L to "Supernova's own notes.")
        assertEquals("Supernova's own notes.", ReleaseNotes.latest(own, 33L, "0.3.3"))
    }

    @Test
    fun thePartsNamesAreFoundWhereTheyStand() {
        val text = "Nebula 0.3.7\n\nHighlights:\n- New animations\n\nAdded:\n- Added: a word in a line"
        assertEquals(listOf("Highlights:", "Added:"), ReleaseNotes.headings(text).map(text::substring))
    }

    // From the release after 0.3.6.1 on, someone who reads only the top knows
    // why to update, and the rest is the biggest changes, not every one.
    @Test
    fun notesStartWithTheHighlightsAndStayShort() {
        val few = List(HIGHLIGHTS.first) { "- A reason" }
        val rest = listOf("Added:", "- New animations", "  - Folder opening: Unfold or Fan")
        assertEquals(emptyList<String>(), shortcomings(listOf("Highlights:") + few + rest))
        assertEquals(1, shortcomings(rest).size)
        assertEquals(1, shortcomings(listOf("Highlights:") + few + "Added:" + List(MOST_IN_ALL) { "- One" }).size)

        files().filter { it.nameWithoutExtension.toInt() > BEFORE_HIGHLIGHTS }
            .forEach { assertEquals(it.name, emptyList<String>(), shortcomings(it.readLines())) }
    }

    private fun shortcomings(lines: List<String>): List<String> {
        val listed = lines.filter { it.trim().startsWith("- ") }
        val top = lines.dropWhile { it != "Highlights:" }.drop(1).takeWhile { it.startsWith("- ") }
        return listOfNotNull(
            "starts with ${top.size} highlights".takeIf { top.size !in HIGHLIGHTS },
            "lists ${listed.size} lines".takeIf { listed.size > MOST_IN_ALL }
        )
    }

    private fun files() = File("../fastlane/metadata/android/en-US/changelogs").listFiles().orEmpty()
        .filter { (it.nameWithoutExtension.toIntOrNull() ?: 0) > SUPERNOVAS }

    // Each part a few short lines; the details are for the commits. A file may
    // close with one line of its own, a greeting say, after a blank one.
    @Test
    fun everyNoteIsShortLinesUnderAddedFixedAndAdjusted() {
        val files = files()
        assertTrue(files.isNotEmpty())
        files.forEach { file ->
            val all = file.readLines().dropLastWhile(String::isBlank)
            val closing = all.last().takeIf { all.size > 1 && all[all.size - 2].isBlank() && !it.startsWith("- ") }
            assertTrue("${file.name} closes with a short line", closing.orEmpty().length <= LONGEST)
            val lines = (if (closing == null) all else all.dropLast(1)).filter(String::isNotBlank)
            assertTrue("${file.name} starts with a part", lines.first() in ReleaseNotes.SECTIONS)
            val headings = lines.filter { it in ReleaseNotes.SECTIONS }
            val inOrder = ReleaseNotes.SECTIONS.filter { it in headings }
            assertEquals("${file.name} names each part once, in order", inOrder, headings)
            val listed = lines.filter { it !in ReleaseNotes.SECTIONS && it != ReleaseNotes.MINOR }
            assertTrue("${file.name}: $listed", listed.all { it.trimStart().startsWith("- ") && it.length <= LONGEST })
            var count = 0
            lines.forEach { line ->
                count = if (line in ReleaseNotes.SECTIONS) 0 else count + 1
                assertTrue("${file.name} has more than $MOST lines under one part", count <= MOST)
            }
        }
    }

    private companion object {
        const val SUPERNOVAS = 100
        const val LONGEST = 90
        const val MOST = 15
        const val BEFORE_HIGHLIGHTS = 3601
        const val MOST_IN_ALL = 25
        val HIGHLIGHTS = 3..5
    }
}
