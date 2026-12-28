package com.supernova.launcher.widget

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula: what a widget draws round a tap that counts as nothing (#25).
class EmptySpotTest {

    private val clear = IntArray(16)
    private val plate = IntArray(16) { 0xFF203040.toInt() }

    private fun IntArray.with(color: Long) = copyOf().also { it[5] = color.toInt() }

    @Test
    fun clearIsEmptyWhosesoeverTapItIs() {
        assertTrue(EmptySpot.isEmpty(clear, whole = false))
        assertTrue(EmptySpot.isEmpty(clear.with(0x08FFFFFF), whole = false))
    }

    @Test
    fun oneThingDrawnIsEnough() {
        assertFalse(EmptySpot.isEmpty(clear.with(0xFFFFFFFF), whole = false))
        assertFalse(EmptySpot.isEmpty(clear.with(0xFFFFFFFF), whole = true))
        assertFalse(EmptySpot.isEmpty(plate.with(0xFFFFFFFF), whole = true))
    }

    @Test
    fun aPlainBackgroundIsEmptyOnlyWhereTheTapIsTheWholeWidgets() {
        assertTrue(EmptySpot.isEmpty(plate, whole = true))
        assertTrue(EmptySpot.isEmpty(plate.with(0xFF253545), whole = true))
        assertFalse(EmptySpot.isEmpty(plate, whole = false))
    }
}
