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
        assertEquals(32f, EdgeFade.reach(32f, 300f), 0f)
        assertEquals(20f, EdgeFade.reach(32f, 60f), 0f)
    }
}
