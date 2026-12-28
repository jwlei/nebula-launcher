package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Widget precision: a widget can sit on, and span, parts of a cell, each
// axis in its own steps (WidgetUnits); halves were the first of them.
class WidgetHalfCellsTest {

    private fun widget(x: Int = 0, y: Int = 0, w: Int = 2, h: Int = 2, half: Boolean = false) =
        LauncherItem(id = "w", itemType = ItemType.WIDGET, cellX = x, cellY = y, spanX = w, spanY = h)
            .let { if (half) WidgetUnits.withSteps(it, WidgetUnits.Steps(2, 2)) else it }

    // An eighth of a column on a phone eight columns wide is under 6 dp, and
    // its lines went missing while those down the page stayed.
    @Test
    fun everyPrecisionHasItsLinesAndFinePositioningNone() {
        for (across in WidgetUnits.LEVELS) {
            for (down in WidgetUnits.LEVELS) {
                val steps = WidgetUnits.Steps(across, down)
                assertEquals(steps, steps.lines)
            }
        }
        val fine = WidgetUnits.Steps(WidgetUnits.FINE, WidgetUnits.FINE)
        assertEquals(WidgetUnits.Steps(1, 1), fine.lines)
    }

    @Test
    fun halfCellsCountHalves() {
        val rect = WorkspaceGeometry.itemRect(widget(x = 1, y = 2, w = 5, h = 4, half = true), 5, 6)
        assertEquals(WorkspaceGeometry.CellRect(0.5f, 1f, 3f, 3f), rect)
    }

    @Test
    fun wholeRectStaysWholeCells() {
        val placed = WorkspaceGeometry.widgetOn(widget(half = true), WorkspaceGeometry.CellRect(1f, 2f, 3f, 4f))
        assertFalse(placed.halfCells)
        assertEquals(listOf(1, 2, 2, 2), listOf(placed.cellX, placed.cellY, placed.spanX, placed.spanY))
    }

    @Test
    fun halfRectGoesToHalfCells() {
        val placed = WorkspaceGeometry.widgetOn(widget(), WorkspaceGeometry.CellRect(1.5f, 2f, 3.5f, 4f))
        assertTrue(placed.halfCells)
        assertEquals(listOf(3, 4, 4, 4), listOf(placed.cellX, placed.cellY, placed.spanX, placed.spanY))
    }

    @Test
    fun resizeRoomCountsHalfSteps() {
        // A 2x2 widget at (0,0) on a 4x4 grid, an icon in the cell at (3,0).
        val icon = LauncherItem(id = "i", itemType = ItemType.APP, cellX = 3, cellY = 0)
        val model = LauncherModel(items = listOf(widget(), icon), pageCount = 1)
        val room = WorkspaceGeometry.resizeRoom(
            model, 0, "w", WorkspaceGeometry.CellRect(0f, 0f, 2f, 2f), WidgetUnits.Steps(2, 2), 4, 4
        )
        assertEquals(WorkspaceGeometry.ResizeRoom(left = 0, top = 0, right = 2, bottom = 4), room)
    }

    // The icon is one column off: the right edge stops at it, the bottom one at the grid's.
    @Test
    fun aResizeStopsShortAtAnItemAndNotAtTheEdge() {
        val room = WorkspaceGeometry.ResizeRoom(left = 0, top = 0, right = 1, bottom = 2)
        val toEdge = room.copy(right = 2)
        val none = WorkspaceGeometry.ResizeRoom(0, 0, 0, 0)
        assertTrue(room.stopsShort(none.copy(right = 2), toEdge))
        assertFalse(room.stopsShort(none.copy(right = 1), toEdge))
        assertFalse(room.stopsShort(none.copy(left = 1, bottom = 5), toEdge))
    }

    // Over anything: only the grid's edge stops it, as the resize is saved.
    @Test
    fun resizeRoomGoesOverItemsWhereThatIsAllowed() {
        val icon = LauncherItem(id = "i", itemType = ItemType.APP, cellX = 2, cellY = 0)
        val model = LauncherModel(items = listOf(widget(), icon), pageCount = 1)
        WorkspaceGeometry.allowPlacementOverlap = true
        try {
            val rect = WorkspaceGeometry.CellRect(0f, 0f, 2f, 2f)
            val room = WorkspaceGeometry.resizeRoom(model, 0, "w", rect, WidgetUnits.Steps(1, 1), 4, 4)
            assertEquals(WorkspaceGeometry.ResizeRoom(left = 0, top = 0, right = 2, bottom = 2), room)
        } finally {
            WorkspaceGeometry.allowPlacementOverlap = false
        }
    }

    // Quarter steps across, thirds down: the room counts each axis in its own.
    @Test
    fun resizeRoomCountsEachAxisInItsSteps() {
        val icon = LauncherItem(id = "i", itemType = ItemType.APP, cellX = 3, cellY = 0)
        val model = LauncherModel(items = listOf(widget(), icon), pageCount = 1)
        val room = WorkspaceGeometry.resizeRoom(
            model, 0, "w", WorkspaceGeometry.CellRect(0f, 0f, 2f, 2f), WidgetUnits.Steps(4, 3), 4, 4
        )
        assertEquals(WorkspaceGeometry.ResizeRoom(left = 0, top = 0, right = 4, bottom = 6), room)
    }

    // A quarter across and a sixth down: each axis keeps its own steps.
    @Test
    fun finerStepsCountPerAxis() {
        val placed = WorkspaceGeometry.widgetOn(widget(), WorkspaceGeometry.CellRect(0.25f, 1f / 6, 2.75f, 2.5f))
        assertEquals(WidgetUnits.Steps(4, 6), WidgetUnits.of(placed))
        assertFalse(placed.halfCells)
        assertEquals(listOf(1, 1, 10, 14), listOf(placed.cellX, placed.cellY, placed.spanX, placed.spanY))
        assertEquals(
            WorkspaceGeometry.CellRect(0.25f, 1f / 6, 2.75f, 2.5f),
            WorkspaceGeometry.itemRect(placed, 5, 6)
        )
    }

    // The step down is about as long as the step across, on the cells' shape:
    // a quarter across a 5 x 6 grid's cells is a sixth down (the brief's
    // "¼ across · ⅙ down").
    @Test
    fun theStepDownMatchesTheStepAcross() {
        assertEquals(WidgetUnits.Steps(4, 6), WidgetUnits.steps(4, false, 202f, 243f))
        assertEquals(WidgetUnits.Steps(4, 4), WidgetUnits.steps(4, false, 100f, 100f))
        assertEquals(WidgetUnits.Steps(8, 4), WidgetUnits.steps(8, false, 200f, 100f))
        assertEquals(WidgetUnits.Steps(2, 2), WidgetUnits.steps(WidgetUnits.SAME_AS_ICONS, true, 100f, 300f))
        assertEquals(WidgetUnits.Steps(1, 1), WidgetUnits.steps(WidgetUnits.SAME_AS_ICONS, false, 100f, 300f))
    }

    @Test
    fun aRelocatedHalfCellWidgetLandsOnWholeCells() {
        val rect = WorkspaceGeometry.CellRect(0.5f, 0f, 3f, 2f)
        val moved = WorkspaceGeometry.displaced(rect, WorkspaceGeometry.ReorderMove("w", 1, 1, snapToCell = true))
        assertEquals(WorkspaceGeometry.cellRect(1, 1, 3, 2), moved)
    }
}
