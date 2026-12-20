package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Left and Right are the screen's own sides, whichever way the text runs.
class DrawerScrollSideTest {

    @Test
    fun leftToRight() {
        assertTrue(DrawerScrollSide.LEFT.atStart(rtl = false))
        assertFalse(DrawerScrollSide.RIGHT.atStart(rtl = false))
    }

    @Test
    fun rightToLeftSwapsStartAndEnd() {
        assertFalse(DrawerScrollSide.LEFT.atStart(rtl = true))
        assertTrue(DrawerScrollSide.RIGHT.atStart(rtl = true))
    }
}
