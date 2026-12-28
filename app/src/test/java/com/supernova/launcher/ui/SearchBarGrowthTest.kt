package com.supernova.launcher.ui

import com.supernova.launcher.ui.SearchBarGrowth.Box
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchBarGrowthTest {

    private val bar = Box(40f, 200f, 1040f, 350f)

    // A window at the top, its field under its upper edge.
    private val window = Box(35f, 120f, 1045f, 1500f)
    private val field = Box(40f, 20f, 970f, 170f)

    @Test
    fun itGrowsWhereTheBarAndTheWindowsFieldAreAtTheSameEnd() {
        assertTrue(SearchBarGrowth.fits(bar, 1080, 2400, up = false))
        assertFalse(SearchBarGrowth.fits(bar, 1080, 2400, up = true))
        val low = Box(40f, 2000f, 1040f, 2150f)
        assertTrue(SearchBarGrowth.fits(low, 1080, 2400, up = true))
        assertFalse(SearchBarGrowth.fits(low, 1080, 2400, up = false))
    }

    @Test
    fun aBarOnAnotherPageIsNotGrownFrom() {
        val aside = Box(bar.left - 1080f, bar.top, bar.right - 1080f, bar.bottom)
        assertFalse(SearchBarGrowth.fits(aside, 1080, 2400, up = false))
    }

    @Test
    fun itStartsAsTheBar() {
        val frame = SearchBarGrowth.at(0f, bar, window, field)
        assertEquals(bar, onScreen(frame.visible, frame.lift))
        // The field's middle on the bar's, and as wide.
        assertEquals(bar.middleY, window.top + frame.lift + field.middleY, NEAR)
        assertEquals(bar.left, window.left + frame.fieldLeft, NEAR)
        assertEquals(bar.right, window.left + frame.fieldRight, NEAR)
        assertEquals(0f, frame.results, 0f)
        assertEquals(0f, frame.bar, 0f)
    }

    @Test
    fun itEndsAsTheWindowInItsPlace() {
        val frame = SearchBarGrowth.at(1f, bar, window, field)
        assertEquals(0f, frame.lift, NEAR)
        assertEquals(window, onScreen(frame.visible, frame.lift))
        assertEquals(field.left, frame.fieldLeft, NEAR)
        assertEquals(field.right, frame.fieldRight, NEAR)
        assertEquals(1f, frame.results, 0f)
        assertEquals(1f, frame.bar, 0f)
    }

    @Test
    fun halfWayItIsBetweenTheTwoAndItsResultsAreComing() {
        val frame = SearchBarGrowth.at(0.5f, bar, window, field)
        val seen = onScreen(frame.visible, frame.lift)
        assertEquals((bar.top + window.top) / 2f, seen.top, NEAR)
        assertEquals((bar.bottom + window.bottom) / 2f, seen.bottom, NEAR)
        assertEquals(0.25f, frame.results, NEAR)
        assertEquals(0f, frame.bar, 0f)
    }

    // The keyboard carries the window up meanwhile: it is read where it is.
    @Test
    fun aWindowThatMovesMeanwhileIsMetWhereItIs() {
        val low = Box(40f, 2000f, 1040f, 2150f)
        val lowField = Box(40f, 1180f, 970f, 1330f)
        for (up in listOf(0f, 300f, 700f)) {
            val moved = Box(35f, 1000f - up, 1045f, 2380f - up)
            val start = SearchBarGrowth.at(0f, low, moved, lowField)
            assertEquals(low, onScreen(start.visible, start.lift, moved))
            val end = SearchBarGrowth.at(1f, low, moved, lowField)
            assertEquals(moved, onScreen(end.visible, end.lift, moved))
        }
    }

    // A bar wider than the window is cut to it, not drawn past its sides.
    @Test
    fun whatShowsStaysInTheWindow() {
        val wide = Box(0f, 200f, 1080f, 350f)
        val frame = SearchBarGrowth.at(0f, wide, window, field)
        assertEquals(0f, frame.visible.left, 0f)
        assertEquals(window.right - window.left, frame.visible.right, 0f)
    }

    private fun onScreen(part: Box, lift: Float, of: Box = window) =
        Box(part.left + of.left, part.top + of.top + lift, part.right + of.left, part.bottom + of.top + lift)

    private companion object {
        const val NEAR = 0.01f
    }
}
