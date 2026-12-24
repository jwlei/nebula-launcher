package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

// Nebula: a blurred surface's shape, its corners grown by a fade's outset,
// made into one kept array on every frame (RoundCorners), and a line's
// corners inside a surface's edge.
class RoundCornersTest {

    @Test
    fun oneRadiusGoesToEveryCorner() {
        val into = FloatArray(RoundCorners.COUNT)
        RoundCorners.grow(null, 10f, 2f, into)
        assertArrayEquals(FloatArray(RoundCorners.COUNT) { 12f }, into, 0f)
    }

    @Test
    fun eachCornerGrowsAndASquareOneStaysSquare() {
        val into = FloatArray(RoundCorners.COUNT)
        RoundCorners.grow(floatArrayOf(4f, 4f, 0f, 0f, 8f, 8f, 0f, 0f), 99f, 3f, into)
        assertArrayEquals(floatArrayOf(7f, 7f, 0f, 0f, 11f, 11f, 0f, 0f), into, 0f)
    }

    @Test
    fun theKeptArrayIsWrittenOverWhole() {
        val into = FloatArray(RoundCorners.COUNT) { -1f }
        RoundCorners.grow(null, 0f, 5f, into)
        assertArrayEquals(FloatArray(RoundCorners.COUNT), into, 0f)
    }

    // A line inside an edge (SideOutlineDrawable) turns about the edge's own
    // centres: its radius is the edge's less how far in it is, so its outer
    // side stays on the edge round the corner.
    @Test
    fun aLineInsideAnEdgeKeepsTheEdgesCentres() {
        val edge = floatArrayOf(40f, 40f, 40f, 40f, 0f, 0f, 2f, 2f)
        val line = FloatArray(RoundCorners.COUNT)
        RoundCorners.inside(edge, 4.5f, line)
        // Square stays square, and a corner tighter than the inset is one.
        assertArrayEquals(floatArrayOf(35.5f, 35.5f, 35.5f, 35.5f, 0f, 0f, 0f, 0f), line, 0f)
        // The line's middle is 4.5 in, turning at 35.5 about (40, 40): its
        // outer side, 4.5 further out, is the edge's own 40.
        assertEquals(edge[RoundCorners.TL_X], line[RoundCorners.TL_X] + 4.5f, 0f)
    }

    // A round top over a square bottom keeps a radius past half the height,
    // as the background is drawn with it; a line held to half the height
    // left the corner.
    @Test
    fun radiiThatFitStayAsSet() {
        val radii = floatArrayOf(100f, 100f, 100f, 100f, 0f, 0f, 0f, 0f)
        RoundCorners.fit(radii, 1000f, 150f)
        assertArrayEquals(floatArrayOf(100f, 100f, 100f, 100f, 0f, 0f, 0f, 0f), radii, 0f)
    }

    @Test
    fun radiiTooMuchForASideShrinkAlike() {
        // One radius all round, past half the height: the pill.
        val pill = FloatArray(RoundCorners.COUNT) { 999f }
        RoundCorners.fit(pill, 1000f, 150f)
        assertArrayEquals(FloatArray(RoundCorners.COUNT) { 75f }, pill, 0.01f)
        // The right side's two are 180 down a side of 150: all eight shrink
        // by 150 / 180, the ones with room to spare too.
        val uneven = floatArrayOf(180f, 60f, 180f, 120f, 60f, 60f, 120f, 60f)
        RoundCorners.fit(uneven, 1000f, 150f)
        assertArrayEquals(floatArrayOf(150f, 50f, 150f, 100f, 50f, 50f, 100f, 50f), uneven, 0.01f)
    }
}
