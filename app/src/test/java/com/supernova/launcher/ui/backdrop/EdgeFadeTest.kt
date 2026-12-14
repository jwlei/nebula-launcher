package com.supernova.launcher.ui.backdrop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EdgeFadeTest {

    @Test
    fun nothingIsLeftAtTheEdgeAndAllOfItInside() {
        assertEquals(1f, EdgeFade.erased(0f), 0f)
        assertEquals(0.5f, EdgeFade.erased(0.5f), 0.001f)
        assertEquals(0f, EdgeFade.erased(1f), 0f)
    }

    @Test
    fun itOnlyEverEasesInwards() {
        val steps = (0..10).map { EdgeFade.erased(it / 10f) }
        assertTrue(steps.zipWithNext().all { (outer, inner) -> inner < outer })
    }

    @Test
    fun aThinSurfaceKeepsItsMiddle() {
        assertEquals(32f, EdgeFade.reach(32f, 300f, opposite = true), 0f)
        assertEquals(27f, EdgeFade.reach(32f, 60f, opposite = true), 0.001f)
    }

    // Corners narrower than the fade used to be held to its width, so the
    // dock's Background radius changed nothing.
    @Test
    fun whatIsLeftInsideHasTheCornerThatWasSet() {
        val inside = listOf(0f, 8f, 24f).map { EdgeFade.round(it, widthPx = 44f, shortest = 200f) - 44f }
        assertEquals(listOf(0f, 8f, 24f), inside)
    }

    @Test
    fun aPillsCornersStopAtHalfTheSurface() {
        assertEquals(50f, EdgeFade.round(999f, widthPx = 24f, shortest = 100f), 0f)
    }

    @Test
    fun aFadeOnOneSideAloneMayRunFurtherIn() {
        assertEquals(48f, EdgeFade.reach(64f, 60f, opposite = false), 0.001f)
    }
}
