package com.jwlei.nebula.ui

import com.jwlei.nebula.gesture.GestureAction
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockHideTest {

    @After
    fun shown() = DockHide.setByHand()

    @Test
    fun `the action hides the dock and shows it again`() {
        DockHide.toggle()
        assertTrue(DockHide.hidden)
        DockHide.toggle()
        assertFalse(DockHide.hidden)
    }

    @Test
    fun `Show dock in Settings brings a hidden dock back`() {
        DockHide.toggle()
        DockHide.setByHand()
        assertFalse(DockHide.hidden)
    }

    // Side by side in the action picker, and once taken for one another.
    @Test
    fun `hiding and expanding the dock have an icon each`() =
        assertNotEquals(ActionIcons.of(GestureAction.TOGGLE_DOCK), ActionIcons.of(GestureAction.EXPAND_DOCK))
}
