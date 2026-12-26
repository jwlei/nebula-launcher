package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Left and Right are the screen's own sides, whichever way the text runs.
class DrawerScrollSideTest {

    @Test
    fun rightToLeftSwapsStartAndEnd() {
        assertTrue("left, left to right", DrawerScrollSide.LEFT.atStart(rtl = false))
        assertFalse("right, left to right", DrawerScrollSide.RIGHT.atStart(rtl = false))
        assertFalse("left, right to left", DrawerScrollSide.LEFT.atStart(rtl = true))
        assertTrue("right, right to left", DrawerScrollSide.RIGHT.atStart(rtl = true))
    }
}
