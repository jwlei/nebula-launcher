package com.jwlei.nebula.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
            ReleaseNotes.Release(3302L, "Added:\n- Search by index\n\nFixed:\n- The clock"),
            ReleaseNotes.latest(notes, 3302L)
        )
        assertEquals("Added:\n- A new icon", ReleaseNotes.latest(notes, 3301L)?.text)
    }

    // A dev build of a release says the release, not its build number.
    @Test
    fun aDevBuildIsNamedWithoutItsBuildNumber() {
        assertEquals("0.3.4", ReleaseNotes.versionOf("0.3.4-dev.7"))
        assertEquals("0.3.4.2", ReleaseNotes.versionOf("0.3.4.2"))
    }

    // Its notes start after the public release their file is named by.
    @Test
    fun aTestBuildHasWhatIsNewSinceTheLastPublicRelease() {
        assertEquals("0.3.6.1", ReleaseNotes.sinceOf("since-0.3.6.1.txt"))
        assertNull(ReleaseNotes.sinceOf("3601.txt"))
        val build = ReleaseNotes.testBuild("0.3.6.1", "Added:\n- A dock\n", 4911L, "0.5.0-dev.1")
        assertEquals(ReleaseNotes.Release(4911L, "Added:\n- A dock", since = "0.3.6.1"), build)
    }

    // As release.py writes them (app_notes).
    @Test
    fun aTestBuildShowsItsOwnChangesThenTheHighlightsAndLinksToTheRest() {
        val page = ReleaseNotes.page(
            "New in this build:\n- A dock\n\nHighlights:\n- A drawer\n\nThe rest is on its page."
        )
        assertEquals(listOf("New in this build", "Highlights"), page.parts.map { it.name })
        assertEquals("The rest is on its page.", page.closing)
        val build = ReleaseNotes.testBuild("0.3.6.1", "", 4911L, "0.5.0-dev.1")
        assertEquals("/releases/tag/nebula-dev", ReleaseNotes.fullListPath(build))
        assertEquals("/blob/main/CHANGELOG.md", ReleaseNotes.fullListPath(ReleaseNotes.Release(4912L, "")))
    }

    // Its lines are its own, not all since the public release, and the page it
    // is published on is not for everyone.
    @Test
    fun aCanaryIsNamedByItsOwnVersionAndLinksNowhere() {
        val canary = ReleaseNotes.testBuild("0.3.6.2", "Added:\n- A dock\n", 4911L, "0.5.0-canary.1")
        assertEquals("0.5.0-canary.1", canary.canary)
        assertNull(canary.since)
        assertNull(ReleaseNotes.fullListPath(canary))
        assertEquals("Added:\n- A dock", canary.text)
    }

    // Each build has news again: test builds, the release they lead to and a
    // fix, and all of them after what a phone has kept as read from a test
    // build of 0.3.6.2, whose number was added to the code it shared.
    @Test
    fun everyBuildIsLaterThanTheOneBeforeIt() {
        val orders = listOf(
            ReleaseNotes.testBuild("0.3.6.2", "", 4901L, "0.5.0-dev.1"),
            ReleaseNotes.testBuild("0.3.6.2", "", 4902L, "0.5.0-dev.1"),
            ReleaseNotes.Release(4903L, ""),
            ReleaseNotes.testBuild("0.5.0", "", 4904L, "0.5.0-dev.1"),
            ReleaseNotes.Release(4905L, "")
        ).map { it.order }
        val seen = 3602L * 10_000 + 3
        assertEquals((orders + seen).sorted().distinct(), listOf(seen) + orders)
    }

    // A build ahead of its notes shows the newest it carries.
    @Test
    fun aBuildAheadOfItsNotesShowsTheNewest() {
        assertEquals(3401L, ReleaseNotes.latest(notes, 3402L)?.code)
    }

    @Test
    fun onlySupernovasNotesAreShownAsTheyAre() {
        val own = mapOf(33L to "Supernova's own notes.")
        assertEquals("Supernova's own notes.", ReleaseNotes.latest(own, 33L)?.text)
        val line = ReleaseNotes.page("Supernova's own notes.").parts.single().lines.single()
        assertEquals(ReleaseNotes.Line("Supernova's own notes.", listed = false), line)
        assertNull(ReleaseNotes.latest(emptyMap(), 33L))
    }

    @Test
    fun thePageIsThePartsWithTheirLinesAndTheClosingOne() {
        val page = ReleaseNotes.page(
            "Highlights:\n- New animations\n\nAdded:\n- App drawer\n  - Undo: after a drop\n" +
                "- Added: a word in a line\n${ReleaseNotes.MINOR}\n\nHappy holidays!\n"
        )
        assertEquals(listOf("Highlights", "Added"), page.parts.map { it.name })
        assertEquals(
            listOf(
                ReleaseNotes.Line("App drawer", topic = 10),
                ReleaseNotes.Line("Undo: after a drop", nested = true, topic = 4),
                ReleaseNotes.Line("Added: a word in a line", topic = 5),
                ReleaseNotes.Line(ReleaseNotes.MINOR, listed = false)
            ),
            page.parts[1].lines
        )
        assertEquals("Happy holidays!", page.closing)
    }

    // A sentence with a colon far into it has no topic.
    @Test
    fun onlyAShortStartIsATopic() {
        val text = "Position of the apps while they don't fill the drawer: Top or Bottom"
        assertEquals(0, ReleaseNotes.page("Added:\n- $text").parts.single().lines.single().topic)
    }

    // The card on top of Settings: after an update until it is read or
    // dismissed, and never on a first install.
    @Test
    fun theCardShowsOncePerRelease() {
        assertTrue(WhatsNewCard.isUnread(3601L, seen = null, updated = true))
        assertFalse(WhatsNewCard.isUnread(3601L, seen = null, updated = false))
        assertFalse(WhatsNewCard.isUnread(3601L, seen = 3601L, updated = true))
        assertTrue(WhatsNewCard.isUnread(3602L, seen = 3601L, updated = true))
    }

    // Someone who reads only the top knows why to update, and the rest is the
    // biggest changes, not every one.
    @Test
    fun notesStartWithTheHighlightsAndStayShort() {
        val few = List(HIGHLIGHTS.first) { "- A reason" }
        val rest = listOf("Added:", "- New animations", "  - Folder opening: Unfold or Fan")
        assertEquals(emptyList<String>(), shortcomings(listOf("Highlights:") + few + rest))
        assertEquals(1, shortcomings(rest).size)
        assertEquals(1, shortcomings(listOf("Highlights:") + few + "Added:" + List(MOST_IN_ALL) { "- One" }).size)

        files().forEach { assertEquals(it.name, emptyList<String>(), shortcomings(it.readLines())) }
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
        const val MOST_IN_ALL = 25
        val HIGHLIGHTS = 3..5
    }
}
