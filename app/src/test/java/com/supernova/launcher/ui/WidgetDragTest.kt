package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// Where a dragged widget lands along one axis (WidgetDrag), in cells.
class WidgetDragTest {

    private val fine = 1f / 24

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
}
