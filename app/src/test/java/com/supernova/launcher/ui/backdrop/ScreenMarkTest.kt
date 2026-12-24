package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// A screenshot is of the wallpaper alone only with the hidden home screen's
// mark on it.
class ScreenMarkTest {

    private val color = 0xFF2090E0.toInt()
    private val size = ScreenMark.SIZE

    private fun block(pixel: (x: Int, y: Int) -> Int) = IntArray(size * size) { pixel(it % size, it / size) }

    private fun mark(color: Int) = block { x, _ -> if (x < size / 2) color else ScreenMark.opposite(color) }

    @Test
    fun theMarkIsFound() {
        assertTrue(ScreenMark.isMark(mark(color), color))
        // Rounded on the way through the screen's own colours.
        assertTrue(ScreenMark.isMark(mark(0xFF248CE3.toInt()), color))
    }

    // The home screen as it was, frozen over the turn, or the wallpaper with
    // the window not there yet: of that very colour, even.
    @Test
    fun anythingElseInItsPlaceIsNot() {
        assertFalse(ScreenMark.isMark(block { _, _ -> 0xFFC80000.toInt() }, color))
        assertFalse(ScreenMark.isMark(block { _, _ -> color }, color))
    }

    @Test
    fun theMarkOfAnotherPictureIsNot() = assertFalse(ScreenMark.isMark(mark(0xFFE09020.toInt()), color))

    // A copy of the screen on its way out, a tenth of it still over the mark.
    @Test
    fun theMarkUnderAFadingCopyIsNot() {
        fun faded(under: Int): Int = listOf(0, 8, 16).fold(0xFF shl 24) { all, shift ->
            all or (((under ushr shift and 0xFF) * 9 + 0xFF) / 10 shl shift)
        }
        assertFalse(ScreenMark.isMark(mark(color).map(::faded).toIntArray(), color))
    }

    // Off by a pixel, or cut off at the edge of the screen as it was.
    @Test
    fun aMarkOutOfPlaceOrCutOffIsNot() {
        val whole = mark(color)
        assertFalse(ScreenMark.isMark(block { x, y -> if (x + 2 < size) whole[y * size + x + 2] else 0 }, color))
        assertFalse(ScreenMark.isMark(block { x, y -> if (y < size / 2) whole[y * size + x] else 0 }, color))
    }
}
