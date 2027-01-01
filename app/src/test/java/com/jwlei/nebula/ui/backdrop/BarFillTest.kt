package com.jwlei.nebula.ui.backdrop

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarFillTest {

    private val white = grey(255)

    private fun grey(level: Int) = (0xFF shl 24) or (level shl 16) or (level shl 8) or level

    // 4 wide, 40 tall, darker line by line: every row is its own.
    private fun wallpaper() = IntArray(4 * 40) { grey(200 - 4 * (it / 4)) }

    private fun level(pixel: Int) = pixel and 0xFF

    @Test
    fun `the wallpaper under a clear navigation bar stays as it is`() {
        val pixels = wallpaper()
        BarFill.fill(pixels, 4, BarFill.Bars(bottom = 12))
        assertArrayEquals(wallpaper(), pixels)
    }

    @Test
    fun `a gesture handle goes and the wallpaper around it stays`() {
        val pixels = wallpaper()
        for (y in 33..34) for (x in 1..2) pixels[y * 4 + x] = white
        BarFill.fill(pixels, 4, BarFill.Bars(bottom = 12))

        val clean = wallpaper()
        for (i in pixels.indices) {
            // Where the handle was: the colour beside it, a few rows off.
            assertTrue("pixel $i", kotlin.math.abs(level(pixels[i]) - level(clean[i])) <= 20)
        }
        assertArrayEquals(clean.copyOf(28 * 4), pixels.copyOf(28 * 4))
    }

    @Test
    fun `a clock darker than the wallpaper goes too`() {
        val pixels = IntArray(4 * 40) { grey(180) }
        for (y in 4..8) pixels[y * 4 + 1] = grey(0)
        BarFill.fill(pixels, 4, BarFill.Bars(top = 12))
        assertArrayEquals(IntArray(4 * 40) { grey(180) }, pixels)
    }

    // A white clock on a dark sky, and two stars over each other beside it,
    // one of them at the screen's edge (#70).
    @Test
    fun `the sky between two stars stays dark`() {
        val pixels = IntArray(20 * 80) { grey(40) }
        for (y in 12..20) for (x in 2..6) pixels[y * 20 + x] = white
        for (y in listOf(0, 1, 14)) pixels[y * 20 + 14] = grey(180)
        BarFill.fill(pixels, 20, BarFill.Bars(top = 35))
        for (y in 3 until 35) assertEquals("row $y", 40, level(pixels[y * 20 + 14]))
        for (y in 0 until 35) assertEquals("row $y", 40, level(pixels[y * 20 + 4]))
    }

    // Each line has a grain of its own; where the clock was they may not each
    // end in a shade of their own.
    @Test
    fun `lines under a clock end in one shade`() {
        val pixels = IntArray(20 * 80) { grey(60 + if (it % 20 % 2 == 0) 8 else 0) }
        for (y in 10..22) for (x in 4..15) pixels[y * 20 + x] = white
        BarFill.fill(pixels, 20, BarFill.Bars(top = 35))
        for (x in 5..14) {
            val step = kotlin.math.abs(level(pixels[16 * 20 + x]) - level(pixels[16 * 20 + x - 1]))
            assertTrue("column $x steps $step", step <= 2)
        }
    }

    // The percentage inside a battery is dark on light, and greyer than a blue
    // sky: the sky may not take its colour, up to the screen's edge (#70).
    @Test
    fun `dark digits inside a light battery go with it`() {
        val sky = (0xFF shl 24) or (40 shl 16) or (16 shl 8) or 92
        val pixels = IntArray(20 * 100) { sky }
        for (y in 16..28) for (x in 3..16) pixels[y * 20 + x] = white
        for (y in 18..25) for (x in 7..11) pixels[y * 20 + x] = grey(60)
        BarFill.fill(pixels, 20, BarFill.Bars(top = 46))
        assertArrayEquals(IntArray(20 * 100) { sky }, pixels)
    }

    // A branch against a light sky, say, under a white clock.
    @Test
    fun `a thin dark line of the wallpaper's own stays`() {
        val pixels = IntArray(20 * 100) { grey(120) }
        for (x in 0 until 20) pixels[30 * 20 + x] = grey(60)
        val clean = pixels.copyOf()
        for (y in 12..20) for (x in 2..6) pixels[y * 20 + x] = white
        BarFill.fill(pixels, 20, BarFill.Bars(top = 46))
        assertArrayEquals(clean, pixels)
    }

    @Test
    fun `buttons on a bar at the side go`() {
        // On its side: 40 wide, 4 tall.
        val pixels = IntArray(40 * 4) { grey(60) }
        for (x in 32..36) pixels[40 + x] = white
        BarFill.fill(pixels, 40, BarFill.Bars(right = 12))
        assertArrayEquals(IntArray(40 * 4) { grey(60) }, pixels)
    }

    @Test
    fun `a solid bar takes the wallpaper beside it, mirrored`() {
        val pixels = wallpaper()
        for (i in 36 * 4 until pixels.size) pixels[i] = grey(0)
        BarFill.fill(pixels, 4, BarFill.Bars(bottom = 4))
        assertEquals(wallpaper()[35 * 4], pixels[36 * 4])
        assertEquals(wallpaper()[32 * 4], pixels[39 * 4])
    }

    @Test
    fun `bars that cover the whole picture leave it as it was`() {
        val pixels = wallpaper()
        BarFill.fill(pixels, 4, BarFill.Bars(top = 30, bottom = 10))
        assertArrayEquals(wallpaper(), pixels)
    }

    @Test
    fun `a shrunk bar covers every pixel it touches`() {
        assertEquals(BarFill.Bars(top = 4, bottom = 3), BarFill.Bars(top = 13, bottom = 12).shrunk(4))
    }
}
