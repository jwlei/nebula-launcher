package com.supernova.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// What the search's top hit and inline completion take as a name that
// begins with the query: accents and case aside, letter for letter.
class AccentFoldTest {

    @Test
    fun aQueryWithoutAccentsBeginsAnAccentedName() {
        assertTrue(AccentFold.startsWith("Música", "musi"))
        assertTrue(AccentFold.startsWith("Música", "MUSICA"))
        assertTrue(AccentFold.startsWith("Cafe", "café"))
    }

    @Test
    fun theRestOfTheNameKeepsItsOwnLetters() {
        val label = "Música Plus"
        val query = "musica"
        assertTrue(AccentFold.startsWith(label, query))
        assertEquals(" Plus", label.substring(query.length))
        assertEquals("Música", label.substring(0, query.length))
    }

    @Test
    fun aDifferentNameDoesNotMatch() {
        assertFalse(AccentFold.startsWith("Maps", "musi"))
        assertFalse(AccentFold.startsWith("Mu", "musica"))
    }
}
