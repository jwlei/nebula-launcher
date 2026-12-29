package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DockSpans
import com.jwlei.nebula.ui.DockResize.Edges
import org.junit.Assert.assertEquals
import org.junit.Test

// The dock resize frame's edges: a dragged edge stays inside the dock and
// short of the edge opposite, and the cells it gives are the widget's.
class DockResizeEdgesTest {

    // Four columns, two rows, two pages.
    private val grid = DockSpans.Grid(columns = 4, rows = 2, pages = 2)

    @Test
    fun cellsAndEdgesAreTheSameBlock() {
        val cells = DockSpans.Cells(anchor = 9, spanX = 2, spanY = 1)
        val edges = Edges.of(cells, grid)
        assertEquals(Edges(left = 1, right = 3, bottom = 0, top = 1), edges)
        assertEquals(cells, edges.cells(page = 1, grid = grid))
    }

    @Test
    fun theRightAndTopEdgesGrowToTheDocksEdge() {
        val start = Edges(1, 2, 0, 1)
        assertEquals(Edges(1, 4, 0, 1), start.dragged(edgeX = 1, edgeY = 0, across = 9, up = 0, grid = grid))
        assertEquals(Edges(1, 2, 0, 2), start.dragged(edgeX = 0, edgeY = -1, across = 0, up = 5, grid = grid))
    }

    @Test
    fun theLeftAndBottomEdgesMoveTheFirstCell() {
        val start = Edges(2, 3, 1, 2)
        val grown = start.dragged(edgeX = -1, edgeY = 1, across = -2, up = -1, grid = grid)
        assertEquals(Edges(0, 3, 0, 2), grown)
        assertEquals(DockSpans.Cells(anchor = 0, spanX = 3, spanY = 2), grown.cells(0, grid))
    }

    // Five rows folded to the bottom two.
    @Test
    fun anEdgeStopsAtTheFold() {
        val folded = DockSpans.Grid(columns = 4, rows = 5, pages = 1, fold = 2)
        val low = Edges(0, 1, 0, 1)
        assertEquals(Edges(0, 1, 0, 2), low.dragged(edgeX = 0, edgeY = -1, across = 0, up = 4, grid = folded))
        val high = Edges(0, 1, 3, 4)
        assertEquals(Edges(0, 1, 2, 4), high.dragged(edgeX = 0, edgeY = 1, across = 0, up = -3, grid = folded))
        assertEquals(Edges(0, 1, 3, 5), high.dragged(edgeX = 0, edgeY = -1, across = 0, up = 4, grid = folded))
    }

    @Test
    fun anEdgeNeverPassesTheOneOpposite() {
        val start = Edges(0, 3, 0, 2)
        assertEquals(Edges(2, 3, 0, 2), start.dragged(edgeX = -1, edgeY = 0, across = 7, up = 0, grid = grid))
        assertEquals(Edges(0, 1, 0, 2), start.dragged(edgeX = 1, edgeY = 0, across = -7, up = 0, grid = grid))
        assertEquals(Edges(0, 3, 0, 1), start.dragged(edgeX = 0, edgeY = -1, across = 0, up = -7, grid = grid))
    }

    @Test
    fun withNoRoomItStepsBackACellAtATime() {
        assertEquals(Edges(0, 3, 0, 1), Edges(0, 4, 0, 2).towards(Edges(0, 1, 0, 1)))
        assertEquals(Edges(0, 1, 0, 1), Edges(0, 1, 0, 1).towards(Edges(0, 1, 0, 1)))
    }
}
