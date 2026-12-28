package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.ui.theme.BorderSides
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: a border's line round a surface (BorderLine): half its width inside
// the edge, turning about the edge's own corners' centres, so its outer side
// is the edge all the way round. In pixels of a 3x screen: 24 dp corners are
// 72, a 3 dp line 9.
class BorderLineTest {

    private val line = BorderLine()

    private fun corners(top: Float, bottom: Float = top) = FloatArray(RoundCorners.COUNT) {
        if (it < RoundCorners.BR_X) top else bottom
    }

    // The outer side of the line at each corner: the line's own radius and
    // half its width.
    private fun outer() = FloatArray(RoundCorners.COUNT) { line.corners[it] + line.inset }

    @Test
    fun allAroundEqualCornersItsOuterSideIsTheEdge() {
        line.lay(null, 72f, 9f, 1000f, 300f)
        assertEquals(4.5f, line.inset, 0f)
        assertArrayEquals(corners(67.5f), line.corners, 0f)
        assertArrayEquals(corners(72f), outer(), 0f)
        // Drawn once, whole: no parts to overlap at the corners.
        assertTrue(line.cuts(BorderSides.ALL).isEmpty())
    }

    @Test
    fun allAroundARoundTopItsBottomStaysSquare() {
        line.lay(corners(72f, 0f), 0f, 9f, 1000f, 300f)
        assertArrayEquals(corners(67.5f, 0f), line.corners, 0f)
        assertTrue(line.cuts(BorderSides.ALL).isEmpty())
    }

    // 999 dp corners on a dock 150 high are drawn as 75: the line's are half
    // its width inside those, and fill the height it has.
    @Test
    fun allAroundAPillItIsAPillInside() {
        line.lay(null, 2997f, 9f, 1000f, 150f)
        assertArrayEquals(corners(70.5f), line.corners, 0.01f)
        assertEquals(150f - 2 * line.inset, line.corners[RoundCorners.TR_Y] + line.corners[RoundCorners.BR_Y], 0.01f)
    }

    // Wider than a corner is round: its outer side is still the edge while
    // the corner is half its width at least, and its middle turns square
    // below that, never at less than nothing.
    @Test
    fun aLineWiderThanACornerIsRound() {
        line.lay(null, 6f, 9f, 1000f, 300f)
        assertArrayEquals(corners(1.5f), line.corners, 0f)
        assertArrayEquals(corners(6f), outer(), 0f)
        line.lay(null, 3f, 9f, 1000f, 300f)
        assertArrayEquals(corners(0f), line.corners, 0f)
    }

    @Test
    fun someSidesAreCutAsFarInAsTheirCornersCurve() {
        line.lay(corners(72f, 0f), 0f, 9f, 1000f, 300f)
        val top = BorderLine.Cut(0f, 0f, 1000f, 72f)
        // Square corners: as far in as the line is wide.
        val bottom = BorderLine.Cut(0f, 291f, 1000f, 300f)
        assertEquals(listOf(top), line.cuts(BorderSides.TOP))
        assertEquals(listOf(bottom), line.cuts(BorderSides.BOTTOM))
        assertEquals(listOf(top, bottom), line.cuts(BorderSides.TOP_BOTTOM))
        assertEquals(
            listOf(BorderLine.Cut(0f, 0f, 72f, 300f), BorderLine.Cut(928f, 0f, 1000f, 300f)),
            line.cuts(BorderSides.LEFT_RIGHT)
        )
    }

    private fun arrow(edge: PointedDrawable.Edge) = PointedDrawable.Arrow(edge, along = 150f, heightPx = 24f)

    // An open folder's arrow stands outside its card (PointedDrawable).
    @Test
    fun aSideReachesOutToItsArrowsTip() {
        line.lay(null, 72f, 9f, 1000f, 300f)
        val top = BorderLine.Cut(0f, -24f, 1000f, 72f)
        assertEquals(listOf(top), line.cuts(BorderSides.TOP, arrow(PointedDrawable.Edge.TOP)))
        val bottom = BorderLine.Cut(0f, 228f, 1000f, 324f)
        assertEquals(listOf(bottom), line.cuts(BorderSides.BOTTOM, arrow(PointedDrawable.Edge.BOTTOM)))
        val left = BorderLine.Cut(0f, 0f, 72f, 300f)
        val right = BorderLine.Cut(928f, 0f, 1000f, 300f)
        assertEquals(
            listOf(left.copy(left = -24f), right),
            line.cuts(BorderSides.LEFT_RIGHT, arrow(PointedDrawable.Edge.LEFT))
        )
        assertEquals(
            listOf(left, right.copy(right = 1024f)),
            line.cuts(BorderSides.LEFT_RIGHT, arrow(PointedDrawable.Edge.RIGHT))
        )
    }
}
