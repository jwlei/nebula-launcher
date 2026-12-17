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
    fun aSwipeToAnotherSampleLetsGoOfThePick() {
        val pick = SamplePick().apply { tap(3) }

        assertTrue(pick.settled(centred = 4))

        assertFalse(pick.made)
        // Swiping back does not pick it again: only a tap does.
        assertFalse(pick.settled(centred = 3))
        assertNull(pick.taken(centred = 3))
    }
}
