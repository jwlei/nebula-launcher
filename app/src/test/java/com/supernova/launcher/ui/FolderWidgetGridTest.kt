package com.supernova.launcher.ui

import com.supernova.launcher.ui.FolderWidgetGrid.Box
import com.supernova.launcher.ui.FolderWidgetGrid.Tile
import com.supernova.launcher.widget.FolderWidgetSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// A Folder widget's icons in the size it has (FolderWidgetGrid): Auto shows
// them all where they fit and scrolls where they don't; columns and rows set
// by hand are kept.
class FolderWidgetGridTest {

    private val tile = Tile(width = 64, height = 80, lowest = 50)
    private val wide = Box(320, 170)

    private fun fit(count: Int, box: Box = wide, columns: Int = 0, rows: Int = 0) =
        FolderWidgetGrid.fit(count, box, tile, FolderWidgetSettings(columns = columns, rows = rows))

    @Test
    fun autoGivesTheIconsTheMostRoom() {
        // One row of four has more room than two of two in a wide, low box.
        assertEquals(4 to 1, fit(4).let { it.columns to it.rows })
        assertEquals(3 to 2, fit(6).let { it.columns to it.rows })
        // The same four in a tall, narrow one stand in one column.
        assertEquals(1 to 4, fit(4, Box(80, 400)).let { it.columns to it.rows })
        assertFalse(fit(6).scrolls)
    }

    @Test
    fun theCellsFillTheWidget() {
        val grid = fit(6)
        assertEquals(320 / 3, grid.cellWidth)
        assertEquals(85, grid.cellHeight)
        assertEquals(170, fit(12, Box(320, 340), rows = 2).cellHeight)
    }

    @Test
    fun aBiggerWidgetShowsMoreBeforeItScrolls() {
        val small = fit(24)
        assertEquals(5 to 2, small.columns to small.rows)
        assertTrue(small.scrolls)
        assertFalse(fit(24, Box(400, 420)).scrolls)
    }

    @Test
    fun setColumnsAreKeptAndTheRestScrolls() {
        val two = fit(6, columns = 2)
        assertEquals(2, two.columns)
        assertEquals(2, two.rows)
        assertTrue(two.scrolls)
        // More than fit at full size: narrower cells, not fewer columns.
        assertEquals(40, fit(8, columns = 8).cellWidth)
    }

    @Test
    fun setRowsShareOutTheHeight() {
        val one = fit(4, rows = 1)
        assertEquals(4 to 1, one.columns to one.rows)
        assertEquals(170, one.cellHeight)
        assertEquals(56, fit(6, rows = 3).cellHeight)
        // Never lower than an icon can be drawn: the rest is a scroll away.
        val many = fit(30, rows = 10)
        assertEquals(5 to 3, many.columns to many.rows)
        assertTrue(many.scrolls)
    }

    @Test
    fun bothSetIsThatGrid() {
        val grid = fit(9, columns = 4, rows = 2)
        assertEquals(4 to 2, grid.columns to grid.rows)
        assertTrue(grid.scrolls)
        assertFalse(fit(8, columns = 4, rows = 2).scrolls)
    }

    @Test
    fun aWidgetSmallerThanOneIconStillShowsOne() {
        val tiny = fit(5, Box(30, 20))
        assertEquals(1 to 1, tiny.columns to tiny.rows)
        assertEquals(1, fit(0).columns)
    }
}
