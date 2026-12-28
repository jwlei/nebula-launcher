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
    fun aPickedEntryCoversItsWholeAppForThatUser() {
        listOf(
            Triple("the picked entry", "0/com.google.android.googlequicksearchbox/SearchActivity", true),
            Triple("another entry of the app", "0/com.google.android.googlequicksearchbox/VoiceSearchActivity", true),
            Triple("the app in another profile", "10/com.google.android.googlequicksearchbox/SearchActivity", false),
            Triple("a package that starts the same", "0/com.google.android.googlequicksearchboxlite/Main", false)
        ).forEach { (case, key, covered) -> assertEquals(case, covered, PrivateKeys.covers(locked, key)) }
        assertFalse("nothing is private", PrivateKeys.covers(emptySet(), "0/org.mail/Main"))
    }

    @Test
    fun takingOneEntryOutTakesOutEveryStoredEntryOfThatAppAndUser() {
        val stored = setOf("0/org.mail/Main", "0/org.mail/Compose", "10/org.mail/Main", "0/org.maps/Main")
        assertEquals(setOf("0/org.mail/Main", "0/org.mail/Compose"), PrivateKeys.sameApp(stored, "0/org.mail/Compose"))
    }

    @Test
    fun onlyTheFirstPrivateAppTurnsOnPrivateAppsInSearch() {
        val none = emptySet<String>()
        val one = setOf("0/org.mail/Main")
        val two = setOf("0/org.mail/Main", "0/org.maps/Main")
        assertTrue("the first one", PrivateKeys.turnsOnSearch(none, one, inSearch = false))
        assertFalse("a second one", PrivateKeys.turnsOnSearch(one, two, inSearch = false))
        assertFalse("on already", PrivateKeys.turnsOnSearch(none, one, inSearch = true))
        assertFalse("the last one taken out", PrivateKeys.turnsOnSearch(one, none, inSearch = false))
    }
}
