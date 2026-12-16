package com.supernova.launcher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// What's new lists every Nebula release on the installed Supernova version,
// newest first, as what was Added, Fixed and Adjusted, and nothing from
// another version or Supernova's own notes.
class ReleaseNotesTest {

    private val notes = mapOf(
        33L to "Supernova's own notes.",
        3301L to "Added:\n- A new icon",
        3302L to "Added:\n- Search by index\n- Shortcuts",
        3401L to "Added:\n- Something later"
    )

    @Test
    fun aVersionsReleasesAreListedTogetherNewestFirst() {
        assertEquals(
            "Nebula 0.3.3\n\nAdded:\n- Search by index\n- Shortcuts\n- A new icon",
            ReleaseNotes.grouped(notes, 3302L, "0.3.3")
        )
    }

    @Test
    fun eachPartGathersItsLinesFromEveryRelease() {
        val both = mapOf(
            3301L to "Added:\n- A new icon\n\nFixed:\n- The clock\n\nAdjusted:\n- Settings layout",
            3302L to "Added:\n- Search by index\n\nFixed:\n- A crash"
        )

        assertEquals(
            "Nebula 0.3.3\n\nAdded:\n- Search by index\n- A new icon\n\n" +
                "Fixed:\n- A crash\n- The clock\n\nAdjusted:\n- Settings layout",
            ReleaseNotes.grouped(both, 3302L, "0.3.3")
        )
    }

    @Test
    fun aPartNoReleaseHasIsLeftOut() {
        val fixes = mapOf(3301L to "Fixed:\n- The clock")
        assertEquals("Nebula 0.3.3\n\nFixed:\n- The clock", ReleaseNotes.grouped(fixes, 3301L, "0.3.3"))
    }

    @Test
    fun aLineOverTheFirstHeadingIsSomethingAdded() {
        val plain = mapOf(3301L to "- A new icon\n\nFixed:\n- The clock")
        assertEquals(
            "Nebula 0.3.3\n\nAdded:\n- A new icon\n\nFixed:\n- The clock",
            ReleaseNotes.grouped(plain, 3301L, "0.3.3")
        )
    }

    @Test
    fun whatIsNotListedIsSaidOnceAtTheEnd() {
        val both = mapOf(
            3301L to "Added:\n- A new icon\n\n${ReleaseNotes.MINOR}",
            3302L to ReleaseNotes.MINOR,
            3303L to "Added:\n- Search by index\n\n${ReleaseNotes.MINOR}"
        )

        assertEquals(
            "Nebula 0.3.3\n\nAdded:\n- Search by index\n- A new icon\n\n${ReleaseNotes.MINOR}",
            ReleaseNotes.grouped(both, 3303L, "0.3.3")
        )
        assertEquals("Nebula 0.3.3\n\n${ReleaseNotes.MINOR}", ReleaseNotes.grouped(both - 3301L, 3302L, "0.3.3"))
    }

    // Each part a few short lines; the details are for the commits.
    @Test
    fun everyNoteIsShortLinesUnderAddedFixedAndAdjusted() {
        val files = File("../fastlane/metadata/android/en-US/changelogs").listFiles().orEmpty()
            .filter { (it.nameWithoutExtension.toIntOrNull() ?: 0) > SUPERNOVAS }

        assertTrue(files.isNotEmpty())
        files.forEach { file ->
            val lines = file.readLines().filter(String::isNotBlank)
            assertTrue("${file.name} starts with a part", lines.first() in ReleaseNotes.SECTIONS)
            val headings = lines.filter { it in ReleaseNotes.SECTIONS }
            val inOrder = ReleaseNotes.SECTIONS.filter { it in headings }
            assertEquals("${file.name} names each part once, in order", inOrder, headings)
            val listed = lines.filter { it !in ReleaseNotes.SECTIONS && it != ReleaseNotes.MINOR }
            assertTrue("${file.name}: $listed", listed.all { it.startsWith("- ") && it.length <= LONGEST })
            var count = 0
            lines.forEach { line ->
                count = if (line in ReleaseNotes.SECTIONS) 0 else count + 1
                assertTrue("${file.name} has more than $MOST lines under one part", count <= MOST)
            }
        }
    }

    @Test
    fun laterReleasesAreLeftOut() {
        assertEquals("Nebula 0.3.3\n\nAdded:\n- A new icon", ReleaseNotes.grouped(notes, 3301L, "0.3.3"))
    }

    @Test
    fun aBuildAheadOfItsNotesShowsTheNewestGroup() {
        assertEquals("Nebula 0.3.4\n\nAdded:\n- Something later", ReleaseNotes.grouped(notes, 3402L, "0.3.4"))
    }

    @Test
    fun onlySupernovasNotesAreShownAsTheyAre() {
        val own = mapOf(33L to "Supernova's own notes.")
        assertEquals("Supernova's own notes.", ReleaseNotes.grouped(own, 33L, "0.3.3"))
    }

    @Test
    fun theVersionComesFromTheVersionName() {
        assertEquals("0.3.3", ReleaseNotes.version("0.3.3.9"))
        assertEquals("0.3.3", ReleaseNotes.version("0.3.3.9-dev.2"))
        assertEquals("0.3.3", ReleaseNotes.version("0.3.3"))
    }

    private companion object {
        const val SUPERNOVAS = 100
        const val LONGEST = 80
        const val MOST = 15
    }
}
