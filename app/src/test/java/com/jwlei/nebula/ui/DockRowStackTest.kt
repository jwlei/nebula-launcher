package com.jwlei.nebula.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// Three rows of a dock with room for five, 40, 50 and 60 tall from the bottom.
class DockRowStackTest {

    private fun stack(gap: Int) = DockRowStack(5).apply {
        this.gap = gap
        listOf(40, 50, 60).forEachIndexed(::fit)
    }

    @Test
    fun theGapIsBetweenRowsAndNowhereElse() {
        assertEquals(150, stack(0).lowest(5))
        assertEquals(170, stack(10).lowest(5))
        // A folded dock with one row is as tall as without a gap.
        assertEquals(40, stack(10).lowest(1))
    }

    // Each row starts under those over it, and the bottom one ends the bar.
    @Test
    fun aRowStandsUnderTheOnesOverItAndTheirGaps() {
        val rows = stack(10)
        assertEquals(listOf(130, 70, 0), (0..2).map(rows::over))
        assertEquals(rows.lowest(5), rows.over(0) + 40)
    }

    // A widget over several rows covers the gaps between them, not the one
    // under it.
    @Test
    fun aWidgetCoversTheGapsBetweenItsRows() {
        assertEquals(listOf(100, 120, 50), listOf(stack(10).span(0, 2), stack(10).span(1, 2), stack(10).span(1, 1)))
        assertEquals(170, stack(10).span(0, 9))
    }
}
