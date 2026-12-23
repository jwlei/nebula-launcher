package com.supernova.launcher.ui

import kotlin.test.assertEquals
import org.junit.Test

class PillBarTest {

    // Sizes in px at 1x, so they read as dp: the system launcher's 72 and 504.
    private fun minWidth(parent: Int) = PillBar.minWidthPx(parent, sideRoomPx = 72, maxPx = 504)

    @Test
    fun aShortLineLeavesTheSideRoomAtEachSideOfAPhone() {
        assertEquals(411 - 144, minWidth(411))
    }

    @Test
    fun onAWideScreenItIsNoWiderThanAPill() {
        assertEquals(504, minWidth(1280))
    }

    @Test
    fun aWindowNarrowerThanTheSideRoomsAsksForNoWidth() {
        assertEquals(0, minWidth(120))
    }
}
