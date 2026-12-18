package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: one picked entry of a private app covers every launcher entry of
// its package for that user (PrivateKeys).
class PrivateKeysTest {

    private val locked = setOf("0/com.google.android.googlequicksearchbox/SearchActivity")

    @Test
    fun thePickedEntryIsCovered() {
        assertTrue(PrivateKeys.covers(locked, "0/com.google.android.googlequicksearchbox/SearchActivity"))
    }

    @Test
    fun anotherEntryOfTheSamePackageAndUserIsCovered() {
        assertTrue(PrivateKeys.covers(locked, "0/com.google.android.googlequicksearchbox/VoiceSearchActivity"))
    }

    @Test
    fun theSamePackageInAnotherProfileIsNot() {
        assertFalse(PrivateKeys.covers(locked, "10/com.google.android.googlequicksearchbox/SearchActivity"))
    }

    @Test
    fun aPackageWhoseNameOnlyStartsTheSameIsNot() {
        assertFalse(PrivateKeys.covers(locked, "0/com.google.android.googlequicksearchboxlite/Main"))
    }

    @Test
    fun nothingIsCoveredByAnEmptySet() {
        assertFalse(PrivateKeys.covers(emptySet(), "0/org.mail/Main"))
    }

    @Test
    fun takingOneEntryOutTakesOutEveryStoredEntryOfThatAppAndUser() {
        val stored = setOf("0/org.mail/Main", "0/org.mail/Compose", "10/org.mail/Main", "0/org.maps/Main")
        assertEquals(setOf("0/org.mail/Main", "0/org.mail/Compose"), PrivateKeys.sameApp(stored, "0/org.mail/Compose"))
    }

    @Test
    fun theFirstPrivateAppTurnsOnPrivateAppsInSearch() {
        assertTrue(PrivateKeys.turnsOnSearch(emptySet(), setOf("0/org.mail/Main"), inSearch = false))
    }

    @Test
    fun aSecondPrivateAppLeavesTheSwitchAsItIs() {
        val after = setOf("0/org.mail/Main", "0/org.maps/Main")
        assertFalse(PrivateKeys.turnsOnSearch(setOf("0/org.mail/Main"), after, inSearch = false))
    }

    @Test
    fun aSwitchAlreadyOnIsNotTurnedOnAgain() {
        assertFalse(PrivateKeys.turnsOnSearch(emptySet(), setOf("0/org.mail/Main"), inSearch = true))
    }

    @Test
    fun takingTheLastPrivateAppOutTurnsNothingOn() {
        assertFalse(PrivateKeys.turnsOnSearch(setOf("0/org.mail/Main"), emptySet(), inSearch = false))
    }
}
