package com.supernova.launcher.ui

import com.supernova.launcher.ui.settings.ChoicePreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerTransitionTest {

    private val timed = DrawerTransition.entries - DrawerTransition.NONE

    @Test
    fun `new openings come after the ones older builds know`() {
        assertEquals(
            listOf("SLIDE_UP", "ZOOM", "FADE", "NONE", "ROWS_RISE", "CIRCLE", "FROM_DOCK", "FROM_SIDE"),
            DrawerTransition.entries.map { it.name }
        )
    }

    @Test
    fun `the picker lists every opening once, None last`() {
        assertEquals(DrawerTransition.entries.toSet(), ChoicePreview.Drawer.values.toSet())
        assertEquals(DrawerTransition.entries.size, ChoicePreview.Drawer.values.size)
        assertEquals(DrawerTransition.NONE, ChoicePreview.Drawer.values.last())
    }

    @Test
    fun `an unknown name reads as Slide up`() {
        assertEquals(DrawerTransition.SLIDE_UP, DrawerTransition.fromName("SPIN"))
        assertEquals(DrawerTransition.SLIDE_UP, DrawerTransition.fromName(""))
    }

    @Test
    fun `None takes no time`() {
        assertEquals(0L, DrawerTransition.NONE.openMs)
        assertEquals(0L, DrawerTransition.NONE.closeMs)
    }

    @Test
    fun `only the ones that slide ride the finger`() {
        assertEquals(
            listOf(DrawerTransition.SLIDE_UP, DrawerTransition.ROWS_RISE),
            DrawerTransition.entries.filter { it.slides }
        )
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
