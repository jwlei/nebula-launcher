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
    fun aTestBuildShowsItsOwnChangesThenTheBiggestAndLinksToTheRest() {
        val page = ReleaseNotes.page(
            "New in this build:\nDock:\n- Added a dock\n\nSearch:\n- Fixed: It works\n\n" +
                "Biggest changes so far:\nDock:\n- Added a dock\n\nThe rest is on its page."
        )
        assertEquals(listOf("New in this build", "Biggest changes so far"), page.parts.map { it.name })
        assertEquals(
            listOf(
                ReleaseNotes.Line("Dock", listed = false, heading = true), ReleaseNotes.Line("Added a dock"),
                ReleaseNotes.Line("Search", listed = false, heading = true), ReleaseNotes.Line("Fixed: It works")
            ),
            page.parts[0].lines
        )
        assertEquals("The rest is on its page.", page.closing)
        val build = ReleaseNotes.testBuild("0.3.6.1", "", 4911L, "0.5.0-dev.1")
        assertEquals("/releases/tag/nebula-dev", ReleaseNotes.fullListPath(build))
        assertEquals("/blob/main/CHANGELOG.md", ReleaseNotes.fullListPath(ReleaseNotes.Release(4912L, "")))
    }

    @Test
    fun aReleaseHasAPartForEachPlaceAndMayCloseWithTwoLines() {
        val page = ReleaseNotes.page(
            "Dock:\n- Added a dock\n\nSearch:\n- Fixed: It works\n\nPlus many smaller fixes.\nSee the full changelog."
        )
        assertEquals(listOf("Dock", "Search"), page.parts.map { it.name })
        assertEquals(listOf(ReleaseNotes.Line("Fixed: It works")), page.parts[1].lines)
        assertEquals("Plus many smaller fixes.\nSee the full changelog.", page.closing)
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

    // The form of the releases up to 0.5.0.1, whose files are still there.
    @Test
    fun anOlderReleaseIsItsFeaturesAndAParagraphOfFixes() {
        val page = ReleaseNotes.page(
            "New and improved:\n- Arrangement: put your screen in order\n  Drag the dock.\n" +
                "- Fixed: a word in a line\n\n" +
                "Fixed:\nThe clock no longer stops.\n\nHappy holidays!\n"
        )
        assertEquals(listOf("New and improved", "Fixed"), page.parts.map { it.name })
        assertEquals(
            listOf(
                ReleaseNotes.Line("Drag the dock.", title = "Arrangement: put your screen in order"),
                ReleaseNotes.Line("Fixed: a word in a line")
            ),
            page.parts[0].lines
        )
        assertEquals(listOf(ReleaseNotes.Line("The clock no longer stops.", listed = false)), page.parts[1].lines)
        assertEquals("Happy holidays!", page.closing)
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

    // release.py has the finer rules (poor_news).
    @Test
    fun everyReleasesNotesAreAFewLinesUnderNamedParts() {
        val files = File("../fastlane/metadata/android/en-US/changelogs").listFiles().orEmpty()
            .filter { (it.nameWithoutExtension.toIntOrNull() ?: 0) > SUPERNOVAS }
        assertTrue(files.isNotEmpty())
        files.forEach { file ->
            val parts = ReleaseNotes.page(file.readText()).parts
            assertTrue(file.name, parts.isNotEmpty() && parts.all { it.name.isNotEmpty() && it.lines.isNotEmpty() })
            val changes = parts.filter { it.name != "To do after updating" && it.name != "Fixed" }.flatMap { it.lines }
            assertTrue("${file.name} has ${changes.size} changes", changes.size in CHANGES)
            assertTrue(file.name, changes.all { it.listed })
        }
    }

    private companion object {
        const val SUPERNOVAS = 100
        val CHANGES = 1..15
    }
}
