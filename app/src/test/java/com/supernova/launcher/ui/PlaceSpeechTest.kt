package com.supernova.launcher.ui

import com.supernova.launcher.ui.PlaceSpeech.Change
import com.supernova.launcher.ui.PlaceSpeech.Place
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceSpeechTest {

    private val rest = Place()

    private fun change(before: Place, now: Place, aloud: Boolean = true) = PlaceSpeech.change(before, now, aloud)

    @Test
    fun aLetterIsSaidAsItComesInAndTheRestOnTheWayBack() {
        assertEquals(Change.LETTER, change(rest, Place(letter = "B")))
        assertEquals(Change.LETTER, change(Place(letter = "B"), Place(letter = "C")))
        assertEquals(Change.BACK, change(Place(letter = "C"), rest))
    }

    // One with no name too; another folder in its place is opened, not closed.
    @Test
    fun aFolderIsSaidOpenedAndClosed() {
        assertEquals(Change.FOLDER, change(rest, Place(folder = "Games")))
        assertEquals(Change.FOLDER, change(rest, Place(folder = "")))
        assertEquals(Change.FOLDER, change(Place(folder = "Games"), Place(folder = "Work")))
        assertEquals(Change.FOLDER_CLOSED, change(Place(folder = ""), rest))
    }

    // A letter picked with a folder open: the letter alone.
    @Test
    fun aLetterInAFoldersPlaceIsTheLetter() {
        assertEquals(Change.LETTER, change(Place(folder = "Games"), Place(letter = "B")))
    }

    @Test
    fun aRedrawSaysNothing() {
        assertEquals(Change.SAME, change(rest, rest))
        assertEquals(Change.SAME, change(Place(letter = "B"), Place(letter = "B")))
        assertEquals(Change.SAME, change(Place(folder = "Games"), Place(folder = "Games")))
    }

    // The launcher left for an app: what was open closes unsaid.
    @Test
    fun aCleanupSaysNothing() {
        assertEquals(Change.QUIET, change(Place(letter = "B"), rest, aloud = false))
        assertEquals(Change.QUIET, change(Place(folder = "Games"), rest, aloud = false))
        assertEquals(Change.QUIET, change(rest, rest, aloud = false))
    }
}
