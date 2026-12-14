package com.supernova.launcher.ui.backdrop

import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The strip of a 1272 px wide phone's picture, at a quarter of its size.
class GestureHandleTest {

    private val width = 318
    private val height = 60
    private val bar = 14
    private val handleRows = 51..54
    private val handleColumns = 104..214

    private fun grey(level: Int) = (0xFF shl 24) or (level shl 16) or (level shl 8) or level

    // Detail in every pixel, as a photo has: what the old filter smeared.
    private fun photo(base: Int): IntArray {
        val random = Random(seed = 4)
        return IntArray(width * height) { grey(base + random.nextInt(-25, 25)) }
    }

    private fun IntArray.withHandle(level: Int) = copyOf().also {
        for (y in handleRows) for (x in handleColumns) it[y * width + x] = grey(level)
    }

    private fun assertOnlyHandleChanged(photo: IntArray, handle: Int) {
        val pixels = photo.withHandle(handle)
        BarFill.fill(pixels, width, BarFill.Bars(bottom = bar, handle = true))

        for (i in pixels.indices) {
            val y = i / width
            val x = i % width
            if (y in handleRows && x in handleColumns) {
                assertTrue("handle left at $x, $y", kotlin.math.abs((pixels[i] and 0xFF) - handle) > 40)
            } else if (y !in 50..55 || x !in 98..220) {
                assertEquals("wallpaper changed at $x, $y", photo[i], pixels[i])
            }
        }
    }

    @Test
    fun `a light handle goes and the photo beside it stays`() = assertOnlyHandleChanged(photo(base = 90), handle = 250)

    @Test
    fun `a dark handle goes and the photo beside it stays`() = assertOnlyHandleChanged(photo(base = 190), handle = 20)

    @Test
    fun `a photo without a handle stays as it is`() {
        val pixels = photo(base = 90)
        BarFill.fill(pixels, width, BarFill.Bars(bottom = bar, handle = true))
        assertArrayEquals(photo(base = 90), pixels)
    }

    @Test
    fun `a wallpaper that only gets darker has no handle in it`() {
        val slope = IntArray(width * height) { grey(240 - 3 * (it / width)) }
        assertNull(GestureHandle.find(slope, width, bar))
    }
}
