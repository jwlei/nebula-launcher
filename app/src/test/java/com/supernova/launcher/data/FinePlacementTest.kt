package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Fine positioning: a widget nudged in hundredths of a cell, which may hang
// over the grid's edge by up to half of it, and keeps that place through fitting.
class FinePlacementTest {

    private val cols = 5
    private val rows = 6

    private fun widget(x: Int = 0, y: Int = 0, w: Int = 2, h: Int = 2) =
        LauncherItem(id = "w", itemType = ItemType.WIDGET, cellX = x, cellY = y, spanX = w, spanY = h)

    private val grid get() = FinePlacement.Bounds(cols, rows)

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
    fun aTapIsAHundredthAndAHoldAQuarter() {
        assertEquals(FinePlacement.STEPS, FinePlacement.TAP * 100)
        assertEquals(FinePlacement.STEPS, FinePlacement.HOLD * 4)
        val tap = FinePlacement.TAP
        val hold = FinePlacement.HOLD
        assertRect(rect(-0.01f, 0f, 2f, 2f), FinePlacement.nudged(rect(0f, 0f, 2f, 2f), -tap, 0, grid))
        assertRect(rect(1f, 1.25f, 2f, 2f), FinePlacement.nudged(rect(1f, 1f, 2f, 2f), 0, hold, grid))
    }

    // A hundred taps are a cell to the float: each nudge starts again from
    // whole steps, so nothing drifts.
    @Test
    fun tapsAddUpExactly() {
        var at = rect(0f, 0f, 2f, 2f)
        repeat(100) { at = FinePlacement.nudged(at, FinePlacement.TAP, 0, grid) }
        assertEquals(1f, at.left, 0f)
        assertEquals(3f, at.right, 0f)
    }

    // The readout changes by exactly 0.01 a tap, also from between two
    // hundredths (an eighth) and past the edge.
    @Test
    fun theReadoutMovesAHundredthATap() {
        assertEquals(88, FineReadout.hundredths(0.88f))
        assertEquals(13, FineReadout.hundredths(0.125f))
        assertEquals(14, FineReadout.hundredths(0.135f))
        assertEquals(-62, FineReadout.hundredths(-0.625f))
        assertEquals(-61, FineReadout.hundredths(-0.615f))
        var at = rect(1f / 3, 0f, 1f, 1f)
        repeat(50) {
            val before = FineReadout.hundredths(at.left)
            at = FinePlacement.nudged(at, FinePlacement.TAP, 0, grid)
            assertEquals(before + 1, FineReadout.hundredths(at.left))
        }
    }

    // At most half of it past each edge: a 2x2 widget starts no further out
    // than a cell, and no further in than a cell short of the far edge.
    @Test
    fun aNudgeStopsWithHalfTheWidgetOnTheGrid() {
        val far = FinePlacement.STEPS * 10
        assertRect(rect(-1f, 0f, 2f, 2f), FinePlacement.nudged(rect(0f, 0f, 2f, 2f), -far, 0, grid))
        assertRect(rect(4f, 5f, 2f, 2f), FinePlacement.nudged(rect(3f, 4f, 2f, 2f), far, far, grid))
        assertTrue(FinePlacement.within(rect(-1f, -1f, 2f, 2f), cols, rows))
        assertFalse(FinePlacement.within(rect(-1.05f, 0f, 2f, 2f), cols, rows))
        assertFalse(FinePlacement.inGrid(rect(-1f / 24, 0f, 2f, 2f), cols, rows))
        assertTrue(FinePlacement.inGrid(rect(3f, 4f, 2f, 2f), cols, rows))
    }

    // Upwards it goes on to the top of the screen, however little of it
    // that leaves on the grid: a one-row widget rises past half its height
    // where the screen reaches that far, and no further than the screen.
    @Test
    fun aNudgeUpStopsAtTheTopOfTheScreen() {
        val far = FinePlacement.STEPS * 10
        val low = rect(0f, 0f, 4f, 0.88f)
        assertRect(rect(0f, -0.44f, 4f, 0.88f), FinePlacement.nudged(low, 0, -far, grid))
        assertRect(rect(0f, -0.65f, 4f, 0.88f), FinePlacement.nudged(low, 0, -far, grid.copy(above = 0.65f)))
        // What was put there stays valid wherever the model is read.
        assertTrue(FinePlacement.within(rect(0f, -0.65f, 4f, 0.88f), cols, rows))
        assertFalse(FinePlacement.within(rect(0f, -1.05f, 4f, 0.88f), cols, rows))
        // Never past half of it sideways or down.
        assertFalse(FinePlacement.within(rect(-2.05f, 0f, 4f, 0.88f), cols, rows))
        assertFalse(FinePlacement.within(rect(0f, rows - 0.4f, 4f, 0.88f), cols, rows))
    }

    // A widget on eighths or thirds keeps its span exact: every level's
    // steps and a hundredth fall on 600ths.
    @Test
    fun aNudgedWidgetIsStoredOnSixHundredths() {
        val moved = WorkspaceGeometry.widgetOverhanging(widget(), rect(-0.01f, 0.125f, 1.375f, 2f), cols, rows)
        assertEquals(WidgetUnits.Steps(600, 8), WidgetUnits.of(moved))
        assertEquals(825, moved.spanX)
        assertTrue(moved.overhangs)
        assertRect(rect(-0.01f, 0.125f, 1.375f, 2f), WorkspaceGeometry.itemRect(moved, cols, rows))
        val thirds = WorkspaceGeometry.widgetOn(widget(), rect(1f / 3 + 0.01f, 2f / 3, 4f / 3, 1f / 3))
        assertEquals(WidgetUnits.Steps(600, 3), WidgetUnits.of(thirds))
        assertEquals(800, thirds.spanX)
        val back = WorkspaceGeometry.widgetOverhanging(moved, rect(0f, 0f, 2f, 2f), cols, rows)
        assertEquals(WidgetUnits.Steps(1, 1), WidgetUnits.of(back))
        assertFalse(back.overhangs)
    }

    // A hundredth off a whole cell is a 600th's step, not a whole cell
    // rounded back.
    @Test
    fun aHundredthOffACellIsNotRoundedOff() {
        assertEquals(600, WidgetUnits.levelFor(1.01f, 3.01f))
        assertEquals(1, WidgetUnits.levelFor(1f, 3f))
        assertEquals(8, WidgetUnits.levelFor(1.125f, 3f))
        val placed = WorkspaceGeometry.widgetOn(widget(), rect(1.01f, 0.99f, 2f, 2f))
        assertRect(rect(1.01f, 0.99f, 2f, 2f), WorkspaceGeometry.itemRect(placed, cols, rows))
    }

    // One an earlier build saved on 24ths stays where it was, and a tap
    // moves it a hundredth from there.
    @Test
    fun aWidgetSavedOnTwentyFourthsKeepsItsPlace() {
        val saved = widget(x = -1, y = 3, w = 48, h = 33).copy(unitsX = 24, unitsY = 24, overhangs = true)
        val at = rect(-1f / 24, 0.125f, 2f, 1.375f)
        assertRect(at, WorkspaceGeometry.itemRect(saved, cols, rows))
        val model = LauncherModel(items = listOf(saved), pageCount = 1)
        assertEquals(saved, WorkspaceGeometry.fitted(model, cols, rows).items.single())
        val still = WorkspaceGeometry.widgetOverhanging(saved, at, cols, rows)
        assertRect(at, WorkspaceGeometry.itemRect(still, cols, rows))
        val tapped = FinePlacement.nudged(at, FinePlacement.TAP, 0, grid)
        assertRect(rect(-1f / 24 + 0.01f, 0.125f, 2f, 1.375f), tapped)
        val moved = WorkspaceGeometry.widgetOverhanging(saved, tapped, cols, rows)
        assertEquals(-19, moved.cellX)
        assertEquals(1200, moved.spanX)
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
        val moved = FinePlacement.nudge(
            model, widget(), rect(0f, 0f, 2f, 2f), FinePlacement.HOLD * 5 to 0, grid
        )
        // The geometry lets neighbours share an edge, and a little more
        // (its EPSILON, 0.08 a side): 0.16 of a cell here, to a 600th.
        assertEquals(1.16f, moved.left, 1f / 600)
        val still = FinePlacement.nudge(model, widget(), rect(0f, 0f, 2f, 2f), 0 to 0, grid)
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

    // A stack is one item, and is nudged whole.
    @Test
    fun itIsForAWidgetOnAHomePageAlone() {
        assertTrue(widget().takesFinePositioning)
        assertTrue(widget().copy(stacked = listOf(StackedWidget(8))).takesFinePositioning)
        assertFalse(widget().copy(container = ContainerType.DOCK).takesFinePositioning)
        assertFalse(widget().copy(container = ContainerType.FOLDER).takesFinePositioning)
        assertFalse(widget().copy(itemType = ItemType.APP).takesFinePositioning)
        assertFalse(widget().copy(itemType = ItemType.FOLDER).takesFinePositioning)
    }
}
