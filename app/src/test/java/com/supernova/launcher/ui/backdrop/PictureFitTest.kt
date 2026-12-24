package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class PictureFitTest {

    private fun fill(width: Int, height: Int, screenWidth: Int, screenHeight: Int): FloatArray =
        FloatArray(PictureFit.EDGES).also { PictureFit.fill(width, height, screenWidth, screenHeight, it) }

    @Test
    fun `a picture of this screen lies on it as it was taken`() {
        assertArrayEquals(floatArrayOf(0f, 0f, 1080f, 2400f), fill(1080, 2400, 1080, 2400), 0f)
    }

    @Test
    fun `one taken upright covers a screen on its side, from its middle`() {
        // 1080 wide is stretched to 2400, and its 5333 of height lie half above, half below.
        assertArrayEquals(floatArrayOf(0f, -2126.67f, 2400f, 3206.67f), fill(1080, 2400, 2400, 1080), 0.01f)
    }

    @Test
    fun `one taken sideways covers an upright screen, from its middle`() {
        assertArrayEquals(floatArrayOf(-2126.67f, 0f, 3206.67f, 2400f), fill(2400, 1080, 1080, 2400), 0.01f)
    }

    @Test
    fun `one kept with no size is no picture to divide by`() {
        assertArrayEquals(floatArrayOf(0f, -660f, 2400f, 1740f), fill(0, 0, 2400, 1080), 0f)
    }
}
