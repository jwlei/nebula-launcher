package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Fine positioning: a widget nudged in 24ths of a cell, which may hang over
// the grid's edge by up to half of it, and keeps that place through fitting.
class FinePlacementTest {

    private val cols = 5
    private val rows = 6

    private fun widget(x: Int = 0, y: Int = 0, w: Int = 2, h: Int = 2) =
        LauncherItem(id = "w", itemType = ItemType.WIDGET, cellX = x, cellY = y, spanX = w, spanY = h)

    private fun rect(left: Float, top: Float, width: Float, height: Float) =
        WorkspaceGeometry.CellRect(left, top, left + width, top + height)

    private fun assertRect(expected: WorkspaceGeometry.CellRect, actual: WorkspaceGeometry.CellRect) {
        val delta = 0.0001f
        assertEquals(expected.left, actual.left, delta)
        assertEquals(expected.top, actual.top, delta)
        assertEquals(expected.right, actual.right, delta)
        assertEquals(expected.bottom, actual.bottom, delta)
    }

    @Test
    fun aTapIsATwentyFourthAndAHoldAQuarter() {
        assertEquals(24, FinePlacement.STEPS)
        assertEquals(0.25f, FinePlacement.HOLD / FinePlacement.STEPS.toFloat(), 0f)
        assertRect(rect(-1f / 24, 0f, 2f, 2f), FinePlacement.nudged(rect(0f, 0f, 2f, 2f), -1, 0, cols, rows))
        assertRect(rect(1f, 1.25f, 2f, 2f), FinePlacement.nudged(rect(1f, 1f, 2f, 2f), 0, 6, cols, rows))
    }

    // At most half of it past each edge: a 2x2 widget starts no further out
    // than a cell, and no further in than a cell short of the far edge.
    @Test
    fun aNudgeStopsWithHalfTheWidgetOnTheGrid() {
        assertRect(rect(-1f, 0f, 2f, 2f), FinePlacement.nudged(rect(0f, 0f, 2f, 2f), -100, 0, cols, rows))
        assertRect(rect(4f, 5f, 2f, 2f), FinePlacement.nudged(rect(3f, 4f, 2f, 2f), 100, 100, cols, rows))
        assertTrue(FinePlacement.within(rect(-1f, -1f, 2f, 2f), cols, rows))
        assertFalse(FinePlacement.within(rect(-1.05f, 0f, 2f, 2f), cols, rows))
        assertFalse(FinePlacement.inGrid(rect(-1f / 24, 0f, 2f, 2f), cols, rows))
        assertTrue(FinePlacement.inGrid(rect(3f, 4f, 2f, 2f), cols, rows))
    }

    // A widget on eighths keeps its span exact: every level falls on 24ths.
    @Test
    fun aNudgedWidgetIsStoredOnTwentyFourths() {
        val moved = WorkspaceGeometry.widgetOverhanging(widget(), rect(-1f / 24, 0.125f, 1.375f, 2f), cols, rows)
        assertEquals(WidgetUnits.Steps(24, 8), WidgetUnits.of(moved))
        assertTrue(moved.overhangs)
        assertRect(rect(-1f / 24, 0.125f, 1.375f, 2f), WorkspaceGeometry.itemRect(moved, cols, rows))
        val back = WorkspaceGeometry.widgetOverhanging(moved, rect(0f, 0f, 2f, 2f), cols, rows)
        assertEquals(WidgetUnits.Steps(1, 1), WidgetUnits.of(back))
        assertFalse(back.overhangs)
    }

    // Fitting pulls a widget a smaller grid cut off back in, but leaves one
    // placed past the edge where it is.
    @Test
    fun fittingKeepsAnOverhangingWidget() {
        val placed = WorkspaceGeometry.widgetOverhanging(widget(), rect(-0.5f, -0.25f, 2f, 2f), cols, rows)
        val cutOff = widget(x = 4).copy(id = "c", page = 1)
        val model = LauncherModel(items = listOf(placed, cutOff), pageCount = 2)
        val fitted = WorkspaceGeometry.fitted(model, cols, rows).items
        assertEquals(placed, fitted.first { it.id == "w" })
        assertEquals(3, fitted.first { it.id == "c" }.cellX)
    }

    // A nudge into another item goes as far as it can.
    @Test
    fun aNudgeStopsAtTheNextItem() {
        val icon = LauncherItem(id = "i", itemType = ItemType.APP, cellX = 3, cellY = 0)
        val model = LauncherModel(items = listOf(widget(), icon), pageCount = 1)
        val moved = FinePlacement.nudge(model, widget(), rect(0f, 0f, 2f, 2f), 30 to 0, cols to rows)
        // The geometry lets neighbours share an edge, and a little more
        // (its EPSILON): an eighth of a cell here.
        assertRect(rect(1.125f, 0f, 2f, 2f), moved)
        val still = FinePlacement.nudge(model, widget(), rect(0f, 0f, 2f, 2f), 0 to 0, cols to rows)
        assertRect(rect(0f, 0f, 2f, 2f), still)
    }

    @Test
    fun theRestOfThePageSeesOnlyItsPartOnTheGrid() {
        val placed = WorkspaceGeometry.widgetOverhanging(widget(), rect(-1f, -1f, 2f, 2f), cols, rows)
        val model = LauncherModel(items = listOf(placed), pageCount = 1)
        assertTrue(FinePlacement.isFree(model, placed, rect(-1f, -1f, 2f, 2f), cols to rows, setOf("w")))
        assertTrue(WorkspaceGeometry.isAreaFree(model, 0, WorkspaceGeometry.cellRect(1, 1, 1, 1), cols, rows))
        assertFalse(WorkspaceGeometry.isAreaFree(model, 0, WorkspaceGeometry.cellRect(0, 0, 1, 1), cols, rows))
    }

    // Hanging over the left edge, it still grows down and to the right.
    @Test
    fun anOverhangingWidgetResizesOnTheGrid() {
        val placed = WorkspaceGeometry.widgetOverhanging(widget(), rect(-0.5f, 0f, 2f, 2f), cols, rows)
        val model = LauncherModel(items = listOf(placed), pageCount = 1)
        val room = WorkspaceGeometry.resizeRoom(
            model, 0, "w", rect(-0.5f, 0f, 2f, 2f), WidgetUnits.Steps(2, 1), cols, rows
        )
        assertEquals(WorkspaceGeometry.ResizeRoom(left = 0, top = 0, right = 7, bottom = 4), room)
    }

    // A neighbour dropped on it pushes it by whole cells, its offset kept.
    @Test
    fun aPushKeepsItsOverhang() {
        val placed = WorkspaceGeometry.widgetOverhanging(widget(), rect(-0.5f, 0f, 2f, 2f), cols, rows)
        val model = LauncherModel(items = listOf(placed), pageCount = 1)
        val moves = WorkspaceGeometry.solveReorder(
            model, 0, WorkspaceGeometry.cellRect(0, 0, 1, 1), cols, rows, emptySet()
        )
        val pushed = LauncherRepository.applyDisplacement(model, moves.orEmpty(), null, cols, rows)
            ?.items?.first { it.id == "w" }
        assertTrue(pushed!!.overhangs)
        assertRect(rect(-0.5f, 1f, 2f, 2f), WorkspaceGeometry.itemRect(pushed, cols, rows))
    }
}
