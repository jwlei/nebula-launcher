package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The even-room hint's question (EvenRoom): as much room before a widget
// as after it, within a tolerance in pixels.
class EvenRoomTest {

    @Test
    fun aCentredWidgetIsEven() {
        assertTrue(EvenRoom.even(0f, 1000f, 300f, 700f, 1f))
        assertTrue(EvenRoom.even(40f, 1040f, 340f, 740f, 1f))
    }

    @Test
    fun theToleranceIsInPixels() {
        assertTrue(EvenRoom.even(0f, 1000f, 301f, 701f, 2f))
        assertFalse(EvenRoom.even(0f, 1000f, 301f, 701f, 1.5f))
        assertFalse(EvenRoom.even(0f, 1000f, 200f, 700f, 1f))
    }

    // Wider than the page, hanging over both edges alike (Fine positioning).
    @Test
    fun gapsBelowZeroCountToo() {
        assertTrue(EvenRoom.even(0f, 1000f, -50f, 1050f, 1f))
        assertFalse(EvenRoom.even(0f, 1000f, -50f, 950f, 1f))
    }
}
