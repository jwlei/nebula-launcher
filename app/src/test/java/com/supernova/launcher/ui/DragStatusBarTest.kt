package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DragStatusBarTest {

    private val bar = DragStatusBar()

    @Test
    fun itsRoomIsKeptUntilItIsBack() {
        bar.hide(visible = true)
        assertTrue(bar.hidden)
        // Insets from before the bar went, and after.
        assertTrue(bar.keepsRoom(visible = true))
        assertTrue(bar.keepsRoom(visible = false))
        bar.show()
        assertFalse(bar.hidden)
        assertTrue(bar.keepsRoom(visible = false))
        assertFalse(bar.keepsRoom(visible = true))
        assertFalse(bar.keepsRoom(visible = false))
    }

    @Test
    fun aBarHiddenAlreadyIsLeftAlone() {
        bar.hide(visible = false)
        assertFalse(bar.hidden)
        assertFalse(bar.keepsRoom(visible = false))
    }

    @Test
    fun aBarTheLauncherHidesKeepsNoRoom() {
        bar.hide(visible = true)
        bar.show()
        bar.letGo()
        assertFalse(bar.keepsRoom(visible = false))
    }
}
