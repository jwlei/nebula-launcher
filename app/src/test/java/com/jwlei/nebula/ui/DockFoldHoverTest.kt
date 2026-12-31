package com.jwlei.nebula.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// A drag over the foldable dock: it expands after a moment, folds as the
// drag leaves and stays as it is after a drop.
class DockFoldHoverTest {

    private val fold = DockFold().apply { set(expandable = true, closeOnLaunch = true) }
    private val waiting = mutableListOf<() -> Unit>()
    private val hover = DockFoldHover(fold) { block ->
        waiting += block
        val callOff: () -> Unit = { waiting -= block }
        callOff
    }

    private fun moment() = waiting.toList().also { waiting.clear() }.forEach { it() }

    @Test
    fun `held over the dock for a moment, the drag expands it`() {
        hover.onDrag(overDock = true)
        hover.onDrag(overDock = true)
        assertFalse(fold.expanded)
        assertEquals(1, waiting.size)
        moment()
        assertTrue(fold.expanded)
        assertFalse("held open", fold.on(DockFold.Event.BACK))
    }

    @Test
    fun `a drag that only crosses the dock leaves it folded`() {
        hover.onDrag(overDock = true)
        hover.onDrag(overDock = false)
        assertEquals(0, waiting.size)
        assertFalse(fold.expanded)
    }

    @Test
    fun `leaving the dock folds it, and coming back expands it again`() {
        hover.onDrag(overDock = true)
        moment()
        hover.onDrag(overDock = false)
        assertFalse(fold.expanded)
        hover.onDrag(overDock = true)
        moment()
        assertTrue(fold.expanded)
    }

    // Picked up from an upper row: the dock was expanded before the drag.
    @Test
    fun `a drag out of the expanded dock folds it`() {
        fold.on(DockFold.Event.SWIPE_UP)
        hover.onDrag(overDock = true)
        hover.onDrag(overDock = false)
        assertFalse(fold.expanded)
    }

    @Test
    fun `after a drop on the dock it stays expanded until something folds it`() {
        hover.onDrag(overDock = true)
        moment()
        hover.onDragEnded()
        assertTrue(fold.expanded)
        assertTrue(fold.on(DockFold.Event.BACK))
    }

    @Test
    fun `a drag let go before the moment is up expands nothing`() {
        hover.onDrag(overDock = true)
        hover.onDragEnded()
        assertEquals(0, waiting.size)
        assertFalse(fold.expanded)
    }
}
