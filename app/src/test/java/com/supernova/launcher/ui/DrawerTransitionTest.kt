package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerTransitionTest {

    private val timed = DrawerTransition.entries - DrawerTransition.NONE

    @Test
    fun `None is last, after the ones older builds know`() {
        assertEquals(listOf("SLIDE_UP", "ZOOM", "FADE", "NONE"), DrawerTransition.entries.map { it.name })
    }

    @Test
    fun `each reads back by its name, and an unknown name as the default`() {
        for (transition in DrawerTransition.entries) {
            assertEquals(transition, DrawerTransition.fromName(transition.name))
        }
        assertEquals(DrawerTransition.SLIDE_UP, DrawerTransition.fromName("SPIN"))
        assertEquals(DrawerTransition.SLIDE_UP, DrawerTransition.fromName(""))
    }

    @Test
    fun `None takes no time, the others as long as they are given`() {
        assertEquals(0L, DrawerTransition.NONE.lasts(200L))
        for (transition in timed) assertEquals(200L, transition.lasts(200L))
    }

    @Test
    fun `a drawer let go lands at once with None, and with every animation off`() {
        assertFalse(DrawerTransition.NONE.settles(on = true))
        for (transition in timed) {
            assertTrue(transition.settles(on = true))
            assertFalse(transition.settles(on = false))
        }
    }
}
