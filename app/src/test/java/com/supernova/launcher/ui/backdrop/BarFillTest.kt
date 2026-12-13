package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class BarFillTest {

    // A 3 x 5 picture whose every pixel is its own index.
    private fun picture() = IntArray(15) { it }

    @Test
    fun `the status bar takes the rows of wallpaper under it, mirrored`() {
        val pixels = picture()
        BarFill.fill(pixels, 3, BarFill.Bars(left = 0, top = 2, right = 0, bottom = 0))
        assertArrayEquals(intArrayOf(9, 10, 11, 6, 7, 8, 6, 7, 8, 9, 10, 11, 12, 13, 14), pixels)
    }

    @Test
    fun `the navigation bar takes the last row of wallpaper above it`() {
        val pixels = picture()
        BarFill.fill(pixels, 3, BarFill.Bars(left = 0, top = 0, right = 0, bottom = 1))
        assertArrayEquals(intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 9, 10, 11), pixels)
    }

    @Test
    fun `a side bar takes the column of wallpaper beside it`() {
        val pixels = picture()
        BarFill.fill(pixels, 3, BarFill.Bars(left = 0, top = 0, right = 1, bottom = 0))
        assertArrayEquals(intArrayOf(0, 1, 1, 3, 4, 4, 6, 7, 7, 9, 10, 10, 12, 13, 13), pixels)
    }

    @Test
    fun `a bar thicker than the wallpaper left repeats its far edge`() {
        val pixels = picture()
        BarFill.fill(pixels, 3, BarFill.Bars(top = 3))
        assertArrayEquals(intArrayOf(12, 13, 14, 12, 13, 14, 9, 10, 11, 9, 10, 11, 12, 13, 14), pixels)
    }

    @Test
    fun `bars that cover the whole picture leave it as it was`() {
        val pixels = picture()
        BarFill.fill(pixels, 3, BarFill.Bars(left = 0, top = 3, right = 0, bottom = 2))
        assertArrayEquals(picture(), pixels)
    }
}
