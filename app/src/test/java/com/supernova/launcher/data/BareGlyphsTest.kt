package com.supernova.launcher.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BareGlyphsTest {

    private val size = 30
    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()
    private val orange = 0xFFFB7701.toInt()
    private val darkGlyph = 0xFF202020.toInt()
    private val clear = 0

    private fun alpha(paint: (x: Int, y: Int) -> Int) = IntArray(size * size) { paint(it % size, it / size) }

    private fun box(x: IntRange, y: IntRange) = alpha { px, py -> if (px in x && py in y) 255 else 0 }

    // Where pixel edges `from` and `to` of the canvas land on the icon, as
    // shares of its side.
    private fun shown(start: Float, extent: Float, from: Int, to: Int) =
        (start + extent * from / size) to (start + extent * to / size)

    @Test
    fun aGlyphIsCentredWithItsLongerSideAtTheFittedSize() {
        val fit = requireNotNull(BareGlyphs.fit(box(10..19, 5..24), size, size))

        val (left, right) = shown(fit.left, fit.width, 10, 20)
        val (top, bottom) = shown(fit.top, fit.height, 5, 25)
        assertEquals(BareGlyphs.FITTED_SIZE, bottom - top, 0.001f)
        assertEquals(0.5f, (top + bottom) / 2, 0.001f)
        assertEquals(0.5f, (left + right) / 2, 0.001f)
        assertEquals(BareGlyphs.FITTED_SIZE / 2, right - left, 0.001f)
    }

    @Test
    fun aGlyphBesideAPackIsAsWideAsThePacksArt() {
        val fit = requireNotNull(BareGlyphs.fit(box(10..19, 5..24), size, size, 0.6f))

        val (top, bottom) = shown(fit.top, fit.height, 5, 25)
        assertEquals(0.6f, bottom - top, 0.001f)
        assertEquals(0.5f, (top + bottom) / 2, 0.001f)
    }

    @Test
    fun glyphsWithDifferentPaddingComeOutTheSameSize() {
        val small = requireNotNull(BareGlyphs.fit(box(2..5, 2..5), size, size))
        val large = requireNotNull(BareGlyphs.fit(box(9..20, 15..26), size, size))

        val smallShown = shown(small.left, small.width, 2, 6)
        val largeShown = shown(large.left, large.width, 9, 21)
        assertEquals(smallShown.first, largeShown.first, 0.001f)
        assertEquals(smallShown.second, largeShown.second, 0.001f)
        val (top, bottom) = shown(large.top, large.height, 15, 27)
        assertEquals(smallShown.first, top, 0.001f)
        assertEquals(smallShown.second, bottom, 0.001f)
    }

    @Test
    fun aFaintRimDoesNotWidenTheBox() {
        val rimmed = alpha { x, y -> if (x in 10..19 && y in 10..19) 255 else 8 }

        assertEquals(BareGlyphs.fit(box(10..19, 10..19), size, size), BareGlyphs.fit(rimmed, size, size))
    }

    @Test
    fun aClearCanvasHasNothingToFit() {
        assertNull(BareGlyphs.fit(IntArray(size * size), size, size))
    }

    @Test
    fun forALightGlyphColourTheLighterPixelsAreTheMoreOpaque() {
        val grey = 0xFF808080.toInt()

        val tinted = BareGlyphs.tinted(intArrayOf(black, grey, white, clear, 0x80FFFFFF.toInt()), white)

        assertEquals(white, tinted[2])
        assertEquals(white and 0xFFFFFF, tinted[0] and 0xFFFFFF)
        val darkest = tinted[0] ushr 24
        val middle = tinted[1] ushr 24
        assertTrue("the darkest part stays visible", darkest in 60..120)
        assertTrue("grey lands between the two", middle in darkest + 1 until 255)
        assertEquals(0, tinted[3])
        assertEquals(0x80, tinted[4] ushr 24)
    }

    @Test
    fun forADarkGlyphColourTheDarkerPixelsAreTheMoreOpaque() {
        val tinted = BareGlyphs.tinted(intArrayOf(black, white, clear), darkGlyph)

        assertEquals(darkGlyph, tinted[0])
        assertEquals(darkGlyph and 0xFFFFFF, tinted[1] and 0xFFFFFF)
        assertTrue("the lightest part stays visible", (tinted[1] ushr 24) in 60..120)
        assertEquals(0, tinted[2])
    }

    @Test
    fun aFlatPictureIsDrawnSolidInTheGlyphColour() {
        val flat = intArrayOf(orange, orange, clear)

        assertArrayEquals(intArrayOf(white, white, 0), BareGlyphs.tinted(flat, white))
        assertArrayEquals(intArrayOf(darkGlyph, darkGlyph, 0), BareGlyphs.tinted(flat, darkGlyph))
    }
}
