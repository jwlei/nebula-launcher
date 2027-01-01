package com.jwlei.nebula.ui

import android.view.MotionEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Nebula: the padlock that comes up under the finger (LastPress, LockCard).
class PadlockPlaceTest {

    private val screen = 0..400

    @Test
    fun thePadlockIsUnderThePressWhereTheCardFits() {
        // A card of 200 with its padlock at 100, pressed at 220.
        assertEquals(120, startUnder(press = 220, part = 100, size = 200, room = screen))
    }

    @Test
    fun nearAnEdgeTheCardStaysOnTheScreen() {
        assertEquals(0, startUnder(press = 20, part = 100, size = 200, room = screen))
        assertEquals(200, startUnder(press = 390, part = 100, size = 200, room = screen))
        // Larger than the room: from its start.
        assertEquals(0, startUnder(press = 200, part = 100, size = 500, room = screen))
    }

    @Test
    fun thePadlockIsOnTheSideOfThePress() {
        assertEquals(PadlockSide.MIDDLE, PadlockSide.of(press = 200, card = 200, room = screen))
        assertEquals(PadlockSide.LEFT, PadlockSide.of(press = 60, card = 200, room = screen))
        assertEquals(PadlockSide.RIGHT, PadlockSide.of(press = 340, card = 200, room = screen))
    }

    @Test
    fun aPressCountsWhileHeldAndAMomentAfter() {
        val press = LastPress()
        assertNull(press.at(now = 10))
        press.note(MotionEvent.ACTION_DOWN, 30, 40, at = 100)
        press.note(MotionEvent.ACTION_MOVE, 90, 90, at = 200)
        assertEquals(30 to 40, press.at(now = 60_000))
        press.note(MotionEvent.ACTION_UP, 90, 90, at = 60_000)
        assertEquals(30 to 40, press.at(now = 60_400))
        assertNull(press.at(now = 62_000))
    }
}
