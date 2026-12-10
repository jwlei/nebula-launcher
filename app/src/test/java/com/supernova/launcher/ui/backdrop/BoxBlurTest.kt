package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoxBlurTest {

    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()

    private fun channel(pixel: Int, shift: Int) = pixel ushr shift and 0xFF

    @Test
    fun `radius 0 leaves the picture as it was`() {
        val pixels = intArrayOf(black, white, black, white)
        assertArrayEquals(pixels, BoxBlur.blur(pixels, 2, 0))
    }

    @Test
    fun `one colour stays that colour, edges too`() {
        val teal = 0xFF208080.toInt()
        val blurred = BoxBlur.blur(IntArray(30) { teal }, 6, 2)
        assertTrue(blurred.all { it == teal })
    }

    @Test
    fun `a bright dot spreads to its neighbours and fades at its centre`() {
        val width = 9
        val pixels = IntArray(width * width) { black }
        val centre = width * (width / 2) + width / 2
        pixels[centre] = white
        val blurred = BoxBlur.blur(pixels, width, 1)
        val middle = channel(blurred[centre], 16)
        val beside = channel(blurred[centre + 1], 16)
        val below = channel(blurred[centre + width], 16)
        assertTrue("centre dims: $middle", middle in 1 until 0xFF)
        assertTrue("spreads across: $beside", beside in 1 until middle)
        assertEquals("spreads down as across", beside, below)
        assertEquals("alpha stays opaque", 0xFF, channel(blurred[0], 24))
    }

    @Test
    fun `the source array is not changed`() {
        val pixels = intArrayOf(black, white, black, white, black, white)
        val copy = pixels.copyOf()
        BoxBlur.blur(pixels, 3, 1)
        assertArrayEquals(copy, pixels)
    }
}
