package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The Columns follow page effect: one train of columns over both pages,
// which has each in its own place at either end of the swipe.
class PageColumnsTest {

    private val steps = (1..99).map { it / 100f }
    private val grids = listOf(1, 3, 4, 5, 6, 7, 12)

    private fun old(column: Int, columns: Int, swipe: Float) = PageColumns.shift(column.toFloat(), columns, -swipe)
    private fun new(column: Int, columns: Int, swipe: Float) = PageColumns.shift(column.toFloat(), columns, 1f - swipe)

    @Test
    fun atRestEveryColumnIsInItsOwnPlace() = grids.forEach { columns ->
        for (column in 0 until columns) {
            assertEquals(0f, PageColumns.shift(column.toFloat(), columns, 0f), 0f)
            // Nothing jumps as the page comes to rest, from either side.
            assertEquals(0f, old(column, columns, 0.0001f), 0.001f)
            assertEquals(0f, new(column, columns, 0.9999f), 0.001f)
        }
    }

    @Test
    fun aPageAwayEveryColumnIsOffTheScreen() = grids.forEach { columns ->
        for (column in 0 until columns) {
            assertEquals(-1f, old(column, columns, 0.9999f), 0.001f)
            assertEquals(1f, new(column, columns, 0.0001f), 0.001f)
        }
    }

    @Test
    fun eachColumnIsSixPercentBehindTheOneBefore() {
        val behind = 0.06f
        // Both under way, and the last of this page before the next page's first.
        val swipe = 0.5f
        for (column in 0 until 3) assertEquals(behind, old(column + 1, 4, swipe) - old(column, 4, swipe), 0.001f)
        for (column in 0 until 3) assertEquals(behind, new(column + 1, 4, swipe) - new(column, 4, swipe), 0.001f)
        assertEquals(1f + behind, new(0, 4, swipe) - old(3, 4, swipe), 0.001f)
    }

    @Test
    fun columnsNeverRunIntoEachOther() = grids.forEach { columns ->
        steps.forEach { swipe ->
            val across = (0 until columns).map { it / columns.toFloat() + old(it, columns, swipe) } +
                (0 until columns).map { it / columns.toFloat() + new(it, columns, swipe) }
            across.zipWithNext { a, b -> assertTrue(b - a >= 1f / columns - 0.001f, "$columns at $swipe") }
        }
    }

    @Test
    fun swipedBackTheLastColumnLeadsTheSameWay() = grids.forEach { columns ->
        steps.forEach { swipe ->
            for (column in 0 until columns) {
                assertEquals(-new(columns - 1 - column, columns, 1f - swipe), old(column, columns, swipe), 0.001f)
            }
        }
    }

    @Test
    fun aDenseGridsColumnsFollowCloserAndTheFirstNeverRunsAway() {
        assertEquals(0.06f, PageColumns.lag(6))
        assertTrue(PageColumns.lag(12) < 0.06f)
        grids.forEach { assertTrue(-old(0, it, 0.1f) < 0.18f, "$it columns") }
    }

    @Test
    fun aWidgetGoesWithItsFirstColumnAndNothingFadesOrShrinks() {
        val spot = ItemSpot()
        PageColumns.place(ItemPlace().apply { set(1f, 3f, 5, large = true) }, -0.4f, spot)
        assertEquals(old(1, 5, 0.4f), spot.x)
        assertEquals(1f to 1f, spot.scale to spot.alpha)
    }

    // A widget hung over the edge with Fine positioning, and one between two cells.
    @Test
    fun placesOffTheGridsColumnsAreFine() {
        assertEquals(old(0, 5, 0.3f), PageColumns.shift(-0.8f, 5, -0.3f))
        assertEquals((old(1, 5, 0.3f) + old(2, 5, 0.3f)) / 2, PageColumns.shift(1.5f, 5, -0.3f), 0.001f)
    }
}
