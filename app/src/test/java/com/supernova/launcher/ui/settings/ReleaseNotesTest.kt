package com.supernova.launcher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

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
        assertEquals("0.3.3", ReleaseNotes.version("v0.3.3-nebula.9"))
        assertEquals("0.3.3", ReleaseNotes.version("v0.3.3-nebula"))
    }
}
