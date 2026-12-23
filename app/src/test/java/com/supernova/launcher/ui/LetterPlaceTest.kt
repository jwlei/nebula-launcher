package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Where a picked letter's rows land in a list, and where the list is read for
// the letter it is at.
class LetterPlaceTest {

    @Test
    fun aLetterStandsAtTheTopInTheMiddleOrAtTheBottom() {
        assertEquals(listOf(0, 350, 700), LetterPlace.entries.map { it.lead(room = 1000, rows = 300) })
    }

    // The letter itself stays in sight, and its first apps with it.
    @Test
    fun aLetterTallerThanTheListStartsAtItsTop() {
        assertEquals(listOf(0, 0, 0), LetterPlace.entries.map { it.lead(room = 1000, rows = 1400) })
    }

    // Read anywhere else, scrolling a hair after picking M would say K.
    @Test
    fun theListIsReadWhereAPickedLettersRowsAre() {
        for (place in LetterPlace.entries) {
            for (rows in listOf(1, 80, 999, 1000, 1400)) {
                val start = place.lead(1000, rows)
                assertTrue("$place $rows", place.line(1000) in start until start + rows)
            }
        }
    }
}
