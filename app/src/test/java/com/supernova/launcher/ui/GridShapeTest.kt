package com.supernova.launcher.ui

import com.supernova.launcher.data.WorkspaceGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The drag grid's measures (GridShape), at 1 pixel a dp.
class GridShapeTest {

    // A phone's page of 2 to 24 columns, 400dp wide and 800 tall.
    private val grids = 2..24

    @Test
    fun onAnOrdinaryCellTheMeasuresFollowIt() {
        assertEquals(3f, GridShape.inset(80f, 110f, 1f), 0f)
        assertEquals(14f, GridShape.radius(80f, 110f, 1f), 0f)
        assertEquals(1.2f, GridShape.inset(20f, 40f, 1f), 0.001f)
        assertEquals(4.8f, GridShape.radius(20f, 40f, 1f), 0.001f)
    }

    // On every grid the frame of a cell keeps most of its cell, and two straight sides.
    @Test
    fun aFrameStaysAFrameOnEveryGrid() {
        for (cols in grids) for (rows in grids) {
            val (width, height) = 400f / cols to 800f / rows
            val inset = GridShape.inset(width, height, 1f)
            val side = minOf(width, height) - 2 * inset
            assertTrue("$cols x $rows", side >= minOf(width, height) * 0.87f)
            assertTrue("$cols x $rows", 2 * GridShape.radius(width, height, 1f) < side)
        }
    }

    @Test
    fun aDotFadesWithTheDistanceAndNeverGoes() {
        assertEquals(1f, GridShape.strength(0f, 300f, lit = false), 0f)
        assertEquals(0.5f, GridShape.strength(150f, 300f, lit = false), 0.001f)
        assertEquals(GridShape.FLOOR, GridShape.strength(290f, 300f, lit = false), 0f)
        assertEquals(GridShape.FLOOR, GridShape.strength(5000f, 300f, lit = false), 0f)
    }

    @Test
    fun aDotOnTheLandingsCornerIsLitHoweverFar() {
        assertEquals(1f, GridShape.strength(5000f, 300f, lit = true), 0f)
    }

    @Test
    fun aDotIsSmallestAtTheFloor() {
        assertEquals(6f, GridShape.dotSizeDp(1f), 0f)
        assertEquals(5f, GridShape.dotSizeDp(GridShape.FLOOR), 0f)
    }

    @Test
    fun onlyTheFourCornersOfALandingAreItsCorners() {
        val rect = WorkspaceGeometry.CellRect(1f, 2f, 3f, 4f)
        val corners = (0..5).flatMap { row -> (0..5).map { it to row } }
            .filter { (col, row) -> GridShape.isCorner(rect, col, row) }
        assertEquals(listOf(1 to 2, 3 to 2, 1 to 4, 3 to 4), corners)
    }

    // Between cells no dot is on its corner: a landing off the cells lights none.
    @Test
    fun aLandingBetweenCellsHasNoDots() {
        val rect = WorkspaceGeometry.CellRect(0.5f, 2f, 2.5f, 3f)
        assertFalse((0..5).any { row -> (0..5).any { GridShape.isCorner(rect, it, row) } })
    }

    @Test
    fun aResizesHandleIsOnTheEdgeItMoves() {
        val rect = WorkspaceGeometry.CellRect(1f, 2f, 3f, 5f)
        assertEquals(1f to 3.5f, GridShape.handle(rect, setOf(AlignmentGuides.Edge.LEFT)))
        assertEquals(2f to 5f, GridShape.handle(rect, setOf(AlignmentGuides.Edge.BOTTOM)))
        assertEquals(3f to 2f, GridShape.handle(rect, setOf(AlignmentGuides.Edge.TOP, AlignmentGuides.Edge.RIGHT)))
    }

    @Test
    fun eachStepHasALine() {
        assertEquals(8, GridShape.lines(8, 80f, 1f))
        assertEquals(1, GridShape.lines(1, 80f, 1f))
    }

    // Too close together, every second step or third has: never a line
    // where nothing can land.
    @Test
    fun onNarrowCellsFewerStepsHave() {
        assertEquals(4, GridShape.lines(8, 17f, 1f))
        assertEquals(2, GridShape.lines(6, 11f, 1f))
        assertEquals(1, GridShape.lines(8, 7f, 1f))
    }

    // Two cells by one, in halves down and across: every line runs from one
    // side of the grid to the other, the cells' own edges among them.
    @Test
    fun theLinesRunAcrossTheWholeGrid() {
        val lines = GridLayout(10f, 20f, 40f, 60f, 2, 1, 1f).stepLines(2, 2).toList().chunked(4)
        val across = listOf(10f, 30f, 50f, 70f, 90f).map { listOf(it, 20f, it, 80f) }
        val down = listOf(20f, 50f, 80f).map { listOf(10f, it, 90f, it) }
        assertEquals(across + down, lines)
    }

    // A side too short for parts still has its cells' edges.
    @Test
    fun oneAxisInPartsHasBothItsLinesAndTheCellsOfTheOther() {
        assertEquals(3 + 3, GridLayout(0f, 0f, 40f, 60f, 2, 1, 1f).stepLines(1, 2).size / 4)
    }

    // Two cells by one at 10, 20, on a screen of 100 by 200: past the grid the
    // lines go on at its pitch and phase, and run from edge to edge.
    private val onScreen = GridLayout(10f, 20f, 40f, 60f, 2, 1, 1f, AlignmentGuides.Box(0f, 0f, 100f, 200f))

    @Test
    fun theLinesGoOnToTheScreensEdges() {
        val lines = onScreen.stepLines(2, 1).toList().chunked(4)
        val across = listOf(10f, 30f, 50f, 70f, 90f).map { listOf(it, 0f, it, 200f) }
        val down = listOf(20f, 80f, 140f, 200f).map { listOf(0f, it, 100f, it) }
        assertEquals(across + down, lines)
    }

    @Test
    fun soDoTheDots() {
        assertEquals(0..2, onScreen.dotCols)
        assertEquals(0..3, onScreen.dotRows)
        // A cell and a half of room before the grid: one more dot there.
        val lower = onScreen.copy(top = 90f)
        assertEquals(-1..1, lower.dotRows)
        assertEquals(30f, lower.y(lower.dotRows.first.toFloat()), 0f)
    }

    // Rounding keeps none off that is right on the screen's edge.
    @Test
    fun theScreensOwnEdgesHaveThem() {
        val wide = GridLayout(0f, 0f, 1080f / 7, 100f, 7, 1, 1f, AlignmentGuides.Box(0f, 0f, 1080f, 100f))
        assertEquals(0..7, wide.dotCols)
        assertEquals(7 * 6 + 1 + 2, wide.stepLines(6, 1).size / 4)
    }

    // Fine positioning's 600ths have none but the cells' edges.
    @Test
    fun finePositioningsStepsAreTheCells() {
        assertEquals(1, GridShape.lines(600, 80f, 1f))
    }
}
