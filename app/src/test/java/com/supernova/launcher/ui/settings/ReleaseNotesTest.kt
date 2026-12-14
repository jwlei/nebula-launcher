package com.supernova.launcher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// What's new lists every Nebula release on the installed Supernova version,
// newest first, and nothing from another version or Supernova's own notes.
class ReleaseNotesTest {

    private val notes = mapOf(
        33L to "Supernova's own notes.",
        3301L to "Icon.\n\n- A new icon",
        3302L to "Index.\n\n- Search by index\n- Shortcuts",
        3401L to "Next version.\n\n- Something later"
    )

    @Test
    fun aVersionsReleasesAreListedTogetherNewestFirst() {
        assertEquals(
            "Nebula 0.3.3\n\n- Search by index\n- Shortcuts\n- A new icon",
            ReleaseNotes.grouped(notes, 3302L, "0.3.3")
        )
    }

    @Test
    fun whatIsNoFeatureIsSaidOnceAtTheEnd() {
        val both = mapOf(
            3301L to "- A new icon\n\n${ReleaseNotes.MINOR}",
            3302L to ReleaseNotes.MINOR,
            3303L to "- Search by index\n\n${ReleaseNotes.MINOR}"
        )

        assertEquals(
            "Nebula 0.3.3\n\n- Search by index\n- A new icon\n\n${ReleaseNotes.MINOR}",
            ReleaseNotes.grouped(both, 3303L, "0.3.3")
        )
        assertEquals("Nebula 0.3.3\n\n${ReleaseNotes.MINOR}", ReleaseNotes.grouped(both - 3301L, 3302L, "0.3.3"))
    }

    // Features in a few words each; the details are for the commits.
    @Test
    fun everyNoteIsShortFeaturesAndAtMostOneSentence() {
        val files = File("../fastlane/metadata/android/en-US/changelogs").listFiles().orEmpty()
            .filter { (it.nameWithoutExtension.toIntOrNull() ?: 0) > SUPERNOVAS }

        assertTrue(files.isNotEmpty())
        files.forEach { file ->
            val lines = file.readLines().filter(String::isNotBlank)
            val features = lines.filter { it != ReleaseNotes.MINOR }
            assertTrue("${file.name}: $features", features.all { it.startsWith("- ") && it.length <= LONGEST })
            assertTrue("${file.name} has ${features.size} features", features.size <= MOST)
        }
    }

    @Test
    fun laterReleasesAreLeftOut() {
        assertEquals("Nebula 0.3.3\n\n- A new icon", ReleaseNotes.grouped(notes, 3301L, "0.3.3"))
    }

    @Test
    fun aBuildAheadOfItsNotesShowsTheNewestGroup() {
        assertEquals("Nebula 0.3.4\n\n- Something later", ReleaseNotes.grouped(notes, 3402L, "0.3.4"))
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
        const val MOST = 5
    }
}
