package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula (#38): SheetButtonRow's lines and SegmentGroup's widths.
class ButtonFitTest {

    private fun lines(room: Int) = ButtonLines.of(listOf(100, 80, 120), room, gap = 10)

    @Test
    fun `buttons that fit stay in one line`() = assertEquals(listOf(listOf(0, 1, 2)), lines(320))

    @Test
    fun `the first button is the first to leave the line`() =
        assertEquals(listOf(listOf(0), listOf(1, 2)), lines(319))

    @Test
    fun `with no room for two each has a line`() =
        assertEquals(listOf(listOf(0), listOf(1), listOf(2)), lines(120))

    @Test
    fun `a button wider than the row still has its line`() =
        assertEquals(listOf(listOf(0), listOf(1), listOf(2)), lines(50))

    private fun fit(room: Int) = SegmentFit.of(listOf(100f, 50f, 60f), listOf(10, 10, 10), room)

    @Test
    fun `segments are equal while the longest label fits one`() =
        assertEquals(SegmentFit(listOf(1f, 1f, 1f), 1f), fit(330))

    @Test
    fun `a longer label takes from the others' spare room`() {
        val (shares, scale) = fit(270)
        assertEquals(1f, scale)
        assertEquals(listOf(120f, 70f, 80f), shares)
    }

    @Test
    fun `labels too long together shrink as one and fill the row`() {
        val (shares, scale) = fit(180)
        assertTrue(scale < 1f)
        assertTrue(shares.sum() <= 180f)
        assertTrue(shares.first() >= 100f * scale + 10)
    }
}
