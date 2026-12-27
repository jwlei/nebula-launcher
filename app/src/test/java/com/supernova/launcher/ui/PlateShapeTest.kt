package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The drag grid's plates (PlateShape), at 1 pixel a dp.
class PlateShapeTest {

    // A phone's page of 2 to 24 columns, 400dp wide and 800 tall.
    private val grids = 2..24

    @Test
    fun onAnOrdinaryCellTheMeasuresFollowIt() {
        assertEquals(3f, PlateShape.inset(80f, 110f, 1f), 0f)
        assertEquals(14f, PlateShape.radius(80f, 110f, 1f), 0f)
        assertEquals(1.2f, PlateShape.inset(20f, 40f, 1f), 0.001f)
        assertEquals(4.8f, PlateShape.radius(20f, 40f, 1f), 0.001f)
    }

    // On every grid a plate keeps most of its cell, and two straight sides.
    @Test
    fun aPlateStaysAPlateOnEveryGrid() {
        for (cols in grids) for (rows in grids) {
            val (width, height) = 400f / cols to 800f / rows
            val inset = PlateShape.inset(width, height, 1f)
            val side = minOf(width, height) - 2 * inset
            assertTrue("$cols x $rows", side >= minOf(width, height) * 0.87f)
            assertTrue("$cols x $rows", 2 * PlateShape.radius(width, height, 1f) < side)
        }
    }

    @Test
    fun eachStepHasALine() {
        assertEquals(8, PlateShape.lines(8, 80f, 1f))
        assertEquals(1, PlateShape.lines(1, 80f, 1f))
    }

    // Too close together, every second step or third has: never a line
    // where nothing can land.
    @Test
    fun onNarrowCellsFewerStepsHave() {
        assertEquals(4, PlateShape.lines(8, 17f, 1f))
        assertEquals(2, PlateShape.lines(6, 11f, 1f))
        assertEquals(1, PlateShape.lines(8, 7f, 1f))
    }

    // Fine positioning's 600ths have none.
    @Test
    fun finePositioningHasNoLines() {
        assertEquals(1, PlateShape.lines(600, 80f, 1f))
    }
}
