package com.supernova.launcher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SamplePickTest {

    @Test
    fun nothingIsPickedUntilASampleIsTapped() {
        val pick = SamplePick()

        assertFalse(pick.made)
        assertNull(pick.taken(centred = 0))
        assertFalse(pick.settled(centred = 2))
    }

    @Test
    fun theSampleTappedIsTakenOnceItIsInTheMiddle() {
        val pick = SamplePick().apply { tap(3) }

        assertTrue(pick.made)
        // Still on its way to the middle.
        assertNull(pick.taken(centred = 2))
        assertFalse(pick.settled(centred = 3))
        assertEquals(3, pick.taken(centred = 3))
    }

    @Test
    fun aSwipeToTheSampleInUseLetsGoOfThePick() {
        val pick = SamplePick().apply { tap(3) }

        assertTrue(pick.settled(centred = 4))

        assertFalse(pick.made)
        // Resting on the one in use does not pick it: only a tap does.
        assertFalse(pick.settled(centred = 3))
        assertNull(pick.taken(centred = 3))
    }

    // Nebula: the card in the middle is the one the button takes.
    @Test
    fun aSwipeToAnotherSamplePicksIt() {
        val pick = SamplePick()

        assertTrue(pick.settled(centred = 2, takes = true))
        assertEquals(2, pick.taken(centred = 2))
        // Still there: nothing changed.
        assertFalse(pick.settled(centred = 2, takes = true))
        // On to the next, which becomes the pick in its place.
        assertTrue(pick.settled(centred = 3, takes = true))
        assertEquals(3, pick.taken(centred = 3))
        // And back to the one in use, which leaves none.
        assertTrue(pick.settled(centred = 0, takes = false))
        assertFalse(pick.made)
    }

    @Test
    fun theSampleInUseStaysPickedOnceTapped() {
        val pick = SamplePick().apply { tap(0) }

        assertFalse(pick.settled(centred = 0, takes = false))
        assertEquals(0, pick.taken(centred = 0))
    }
}
