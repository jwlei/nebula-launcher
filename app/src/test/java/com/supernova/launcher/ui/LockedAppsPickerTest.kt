package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// Nebula: each tick in the Private apps checklist applies at once
// (LockedAppsPicker.ticked), one row an app (oneEach).
class LockedAppsPickerTest {

    @Test
    fun aTickAddsTheAppToThoseAlreadyPrivate() {
        val locked = setOf("0/org.briar/Main")
        val ticked = LockedAppsPicker.ticked(locked, "0/org.notes/Main", true)
        assertEquals(setOf("0/org.briar/Main", "0/org.notes/Main"), ticked)
    }

    @Test
    fun anUntickTakesOutEveryStoredEntryOfThatApp() {
        val locked = setOf("0/org.mail/Main", "0/org.mail/Compose", "0/org.briar/Main")
        assertEquals(setOf("0/org.briar/Main"), LockedAppsPicker.ticked(locked, "0/org.mail/Compose", false))
    }

    @Test
    fun aPrivateAppTheListDidNotShowStaysPrivate() {
        val locked = setOf("0/org.gone/Main")
        val ticked = LockedAppsPicker.ticked(locked, "0/org.notes/Main", true)
        assertEquals(setOf("0/org.gone/Main", "0/org.notes/Main"), ticked)
    }

    @Test
    fun anAppWithTwoEntriesIsOneRowTheStoredOne() {
        val keys = listOf("0/org.google/Search", "0/org.google/Voice", "10/org.google/Search", "0/org.notes/Main")
        val rows = LockedAppsPicker.oneEach(keys, setOf("0/org.google/Voice")) { it }
        assertEquals(listOf("0/org.google/Voice", "10/org.google/Search", "0/org.notes/Main"), rows)
    }
}
