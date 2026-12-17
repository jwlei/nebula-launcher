package com.supernova.launcher.modes

import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.WidgetUnits
import com.supernova.launcher.data.WorkspaceGeometry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ListFrameTest {

    private fun piece(piece: HomePiece, x: Int, y: Int, spanX: Int, spanY: Int) = LauncherItem(
        "piece-${piece.name}", ItemType.WIDGET, cellX = x, cellY = y, spanX = spanX, spanY = spanY,
        widgetProvider = piece.provider
    )

    private val clock = LauncherItem("clock", ItemType.WIDGET, spanX = 2, appWidgetId = 7, widgetProvider = "com.c/W")

    // The three pieces as the List style first laid them out, on 5 x 6.
    private val apart = listOf(
        clock,
        piece(HomePiece.LIST, 0, 2, 4, 4),
        piece(HomePiece.LETTERS, 4, 2, 1, 3),
        piece(HomePiece.SEARCH, 4, 5, 1, 1)
    )

    private fun rect(item: LauncherItem) = WorkspaceGeometry.itemRect(item, COLS, ROWS)

    @Test
    fun theThreePiecesBecomeOneFrameOverAllOfThem() {
        val merged = ListFrameMerge.merged(apart)
        assertEquals(listOf("clock", "piece-LIST"), merged.map { it.id })
        assertEquals(WorkspaceGeometry.CellRect(0f, 2f, 5f, 6f), rect(merged.last()))
        assertEquals(merged, ListFrameMerge.merged(merged))
    }

    // Moved by hand to half cells, and the letters on another page.
    @Test
    fun finerStepsAreKeptAndOtherPagesLeftOut() {
        val halves = WidgetUnits.withSteps(piece(HomePiece.LIST, 1, 4, 7, 8), WidgetUnits.HALVES)
        val merged = ListFrameMerge.merged(
            listOf(halves, piece(HomePiece.SEARCH, 4, 5, 1, 1), piece(HomePiece.LETTERS, 0, 0, 1, 6).copy(page = 1))
        ).single()
        assertEquals(WorkspaceGeometry.CellRect(0.5f, 2f, 5f, 6f), rect(merged))
        assertEquals(WidgetUnits.Steps(2, 1), WidgetUnits.of(merged))
    }

    // Taken off, the list comes back where the letters were.
    @Test
    fun withoutTheListTheLettersStandInForIt() {
        val merged = ListFrameMerge.merged(apart.filterNot { it.homePiece == HomePiece.LIST })
        assertEquals(HomePiece.LIST, merged.last().homePiece)
        assertEquals(WorkspaceGeometry.CellRect(4f, 2f, 5f, 6f), rect(merged.last()))
    }

    @Test
    fun everyHomeScreenIsMergedAndOneWithoutThemLeftAlone() {
        val grid = LauncherModel(items = listOf(clock))
        assertSame(grid, ListFrameMerge.merged(grid))
        val model = grid.copy(layouts = mapOf(LauncherMode.LIST.name to com.supernova.launcher.data.HomeLayout(apart)))
        val merged = ListFrameMerge.merged(model)
        assertEquals(listOf(clock), merged.items)
        assertEquals(2, merged.layouts.getValue(LauncherMode.LIST.name).items.size)
    }

    // The column and the search button take their size, up to a third.
    @Test
    fun theFramesRoomIsShared() {
        assertEquals(ListFrameParts(160, 840, 1640, 160), ListFrameParts.of(1000, 1800, 160, 160, searchShown = true))
        assertEquals(ListFrameParts(160, 840, 1800, 0), ListFrameParts.of(1000, 1800, 160, 160, searchShown = false))
        assertEquals(ListFrameParts(100, 200, 200, 100), ListFrameParts.of(300, 300, 160, 160, searchShown = true))
    }

    private companion object {
        const val COLS = 5
        const val ROWS = 6
    }
}
