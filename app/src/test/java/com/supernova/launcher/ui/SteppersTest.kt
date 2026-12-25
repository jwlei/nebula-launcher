package com.supernova.launcher.ui

import android.view.MotionEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// When a held minus or plus stops.
class SteppersTest {
    private val finger = Finger()

    // The preview opening over a row can move its button from under the finger.
    @Test
    fun aPressLastsUntilTheFingerLiftsThoughTheButtonMoves() {
        finger.touched(MotionEvent.ACTION_DOWN)
        assertEquals(true, finger.holds(pressed = true))
        finger.touched(MotionEvent.ACTION_MOVE)
        assertEquals(true, finger.holds(pressed = false))
        finger.touched(MotionEvent.ACTION_UP)
        assertEquals(false, finger.holds(pressed = false))
    }

    @Test
    fun aPressTakenByAnotherViewEnds() {
        finger.touched(MotionEvent.ACTION_DOWN)
        finger.touched(MotionEvent.ACTION_CANCEL)
        assertEquals(false, finger.holds(pressed = false))
    }

    @Test
    fun aKeysPressLastsWhileTheButtonIsPressed() {
        assertEquals(true, finger.holds(pressed = true))
        assertEquals(false, finger.holds(pressed = false))
    }
}
