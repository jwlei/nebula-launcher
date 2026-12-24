package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// A screenshot is of the wallpaper alone only with the hidden home screen's
// marks on it.
class ScreenMarkTest {

    private val order = 0b0110
    private val size = ScreenMark.SIZE
    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()
    private val grey = 0xFF808080.toInt()

    private fun block(pixel: (x: Int, y: Int) -> Int) = IntArray(size * size) { pixel(it % size, it / size) }

    private fun mark(order: Int) = block { x, y ->
        if (ScreenMark.isWhite(order, y / (size / 2) * 2 + x / (size / 2))) white else black
    }

    // A copy of the screen over it, so much of it left.
    private fun IntArray.under(copy: Int, strength: Double) = map { pixel ->
        listOf(0, 8, 16).fold(0xFF shl 24) { all, shift ->
            val mixed = (pixel ushr shift and 0xFF) * (1 - strength) + (copy ushr shift and 0xFF) * strength
            all or (Math.round(mixed).toInt() shl shift)
        }
    }.toIntArray()

    @Test
    fun theMarkIsFound() {
        assertTrue(ScreenMark.isMark(mark(order), order))
        // A shade off, by the way the phone keeps its colours.
        val off = mark(order).map { if (it == white) 0xFFFEFDFE.toInt() else 0xFF010200.toInt() }
        assertTrue(ScreenMark.isMark(off.toIntArray(), order))
    }

    // The home screen as it was, frozen over the turn, or the wallpaper with
    // the window not there yet.
    @Test
    fun anythingElseInItsPlaceIsNot() {
        for (color in listOf(0xFFC80000.toInt(), white, black, grey)) {
            assertFalse(ScreenMark.isMark(block { _, _ -> color }, order))
        }
    }

    @Test
    fun theMarkOfAnotherPictureIsNot() {
        for (other in 1..14) assertTrue(ScreenMark.isMark(mark(other), order) == (other == order))
    }

    // Whatever the copy shows there, black and white alike: a thirtieth of it
    // over the mark is seen in one of the two.
    @Test
    fun theMarkUnderAFadingCopyIsNot() {
        for (copy in listOf(0xFFC80000.toInt(), white, black, grey, 0xFF7F7F7F.toInt())) {
            assertFalse(ScreenMark.isMark(mark(order).under(copy, strength = 1 / 30.0), order))
        }
    }

    // Moved on by the last of a turn, or half under another window.
    @Test
    fun aMarkOutOfPlaceOrCutOffIsNot() {
        val whole = mark(order)
        assertFalse(ScreenMark.isMark(block { x, y -> if (x + 2 < size) whole[y * size + x + 2] else grey }, order))
        assertFalse(ScreenMark.isMark(block { x, y -> if (y < size / 2) whole[y * size + x] else grey }, order))
    }
}
