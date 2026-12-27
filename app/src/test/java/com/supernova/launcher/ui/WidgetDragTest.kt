package com.supernova.launcher.ui

import com.supernova.launcher.data.WidgetUnits
import org.junit.Assert.assertEquals
import org.junit.Test

// Where a dragged widget lands along one axis (WidgetDrag), in cells.
class WidgetDragTest {

    // A tap of Fine positioning.
    private val fine = 0.01f

    // What the drag grid has lines for while an icon of one cell is moved.
    @Test
    fun anIconsStepsGoByIconsBetweenCells() {
        assertEquals(WidgetUnits.Steps(1, 1), WidgetDrag.iconSteps(between = false))
        assertEquals(WidgetUnits.Steps(2, 2), WidgetDrag.iconSteps(between = true))
    }

    // On its steps, a drag lands where it always did: on the nearest step.
    @Test
    fun aWidgetOnItsStepsLandsOnTheNearest() {
        assertEquals(2f, WidgetDrag.Axis(0f, 2f, 5, 1).start(1.6f), 0f)
        assertEquals(1.5f, WidgetDrag.Axis(0f, 2f, 5, 2).start(1.6f), 0f)
    }

    // A finely placed one moves by whole steps from where it is, so a drag
    // that comes back puts it where it was, and its offset travels.
    @Test
    fun aFinelyPlacedWidgetKeepsItsOffset() {
        assertEquals(1f + fine, WidgetDrag.Axis(1f + fine, 2f, 5, 2).start(1.1f), 0.0001f)
        assertEquals(1.5f + fine, WidgetDrag.Axis(1f + fine, 2f, 5, 2).start(1.4f), 0.0001f)
    }

    // A drag keeps to the grid, past its edge only as far as the widget
    // already hung: picked up and let go there, it stays.
    @Test
    fun aDragTakesItNoFurtherOut() {
        assertEquals(0f, WidgetDrag.Axis(1f, 2f, 5, 2).start(-3f), 0f)
        assertEquals(3f, WidgetDrag.Axis(1f, 2f, 5, 2).start(9f), 0f)
        assertEquals(-fine, WidgetDrag.Axis(-fine, 2f, 5, 2).start(-fine), 0.0001f)
        assertEquals(-fine, WidgetDrag.Axis(-fine, 2f, 5, 2).start(-3f), 0.0001f)
        assertEquals(-1f, WidgetDrag.Axis(-1f, 2f, 5, 1).start(-1.2f), 0f)
    }

    // Let go right by the page's middle on a fine grid, it lands there.
    @Test
    fun aDragNearTheMiddleSnapsOntoIt() {
        // Five cells, three wide on halves: the middle is a cell in.
        assertEquals(1f, WidgetDrag.Axis(0f, 3f, 5, 2).start(1.04f, 0.05f), 0f)
        // Too far off, it lands on its steps.
        assertEquals(1f, WidgetDrag.Axis(0f, 3f, 5, 2).start(1.2f, 0.05f), 0f)
        assertEquals(1.5f, WidgetDrag.Axis(0f, 3f, 5, 2).start(1.4f, 0.05f), 0f)
        // Two and a half wide on quarters: the middle (1.25) is a quarter,
        // off the halves a drag of one on halves keeps to.
        assertEquals(1.25f, WidgetDrag.Axis(0f, 2.5f, 5, 2).start(1.3f, 0.1f), 0f)
    }

    // Not on whole cells, nor where the middle can't hold a widget's edges.
    @Test
    fun noSnapOnWholeCellsOrOffTheSteps() {
        assertEquals(1f, WidgetDrag.Axis(0f, 2f, 5, 1).start(1.45f, 0.5f), 0f)
        // 25/24 wide on five cells: its middle is on 48ths, off the 600ths.
        val wide = 25f / 24
        assertEquals(2f, WidgetDrag.Axis(0f, wide, 5, 2).start(1.98f, 0.1f), 0.0001f)
        // 1.02 wide: its middle, 1.99, is on them.
        assertEquals(1.99f, WidgetDrag.Axis(0f, 1.02f, 5, 2).start(2.02f, 0.1f), 0.0001f)
    }
}
