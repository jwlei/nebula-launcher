package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class WindowBlurRampTest {

    private fun radius(progress: Float) = WindowBlur.rampRadius(progress, maxRadius = 80)

    @Test
    fun `none until halfway in, and the whole blur once open`() {
        assertEquals(0, radius(0f))
        assertEquals(0, radius(0.5f))
        assertEquals(80, radius(1f))
        assertEquals(80, radius(1.2f))
        assertEquals(0, WindowBlur.rampRadius(1f, maxRadius = 0))
    }

    @Test
    fun `it comes in by a few steps, each stronger`() {
        val radii = (0..1000).map { radius(it / 1000f) }.distinct()
        assertEquals(listOf(0, 10, 20, 30, 40, 50, 60, 70, 80), radii)
    }
}
