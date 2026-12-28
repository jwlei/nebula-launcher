package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IconBackingTest {

    private val white = 0xFFFFFFFF.toInt()
    private val dark = 0xFF1C1D22.toInt()
    private val red = 0xFFE53935.toInt()
    private val clear = 0x00000000
    private val shadow = 0x30000000

    private fun icon(vararg parts: Pair<Int, Int>) =
        parts.flatMap { (color, count) -> List(count) { color } }.toIntArray()

    // A white line icon is lost on a light page and fine on a dark one; its
    // soft shadow doesn't save it.
    @Test
    fun anIconOfThePagesOwnColorIsLost() {
        val line = icon(clear to 80, white to 15, shadow to 5)
        assertTrue(IconBacking.isLost(line, white))
        assertFalse(IconBacking.isLost(line, dark))
        assertTrue(IconBacking.isLost(icon(dark to 20), dark))
    }

    // A white plate with a coloured letter reads by its letter.
    @Test
    fun anIconWithSomeColorIsNot() {
        assertFalse(IconBacking.isLost(icon(white to 80, red to 20), white))
        assertFalse(IconBacking.isLost(icon(clear to 100), white))
    }
}
