package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// The height an open folder's apps may stand in, on a screen of 891 by 411 dp
// at one px a dp, with bars of 40 and 24.
class FolderGridRoomTest {

    private val screen = FolderGridRoom.Screen(
        height = 891, upright = true, window = 891, barTop = 40, barBottom = 24, dockTop = null
    )
    private val onSide = screen.copy(height = 411, upright = false, window = 411)

    private fun height(
        on: FolderGridRoom.Screen, immersive: Boolean = false, fill: Boolean = false, strip: Int = 0
    ) = FolderGridRoom(on, FolderGridRoom.Card(immersive, fill, named = true, around = 64)) { it }.height(strip)

    @Test
    fun `with room to spare it is a share of the screen`() {
        assertEquals(534, height(screen))
        assertEquals(641, height(screen, immersive = true))
        assertEquals(641, height(screen, immersive = true, fill = true))
    }

    @Test
    fun `a dock takes from it, but not from a card that covers it`() {
        val overDock = screen.copy(dockTop = 640)
        // 640 less the status bar, the gap, the margins and the name's 88.
        assertEquals(456, height(overDock))
        assertEquals(456, height(overDock, immersive = true))
        assertEquals(641, height(overDock, immersive = true, fill = true))
    }

    // Two rows of 88 there, where 60% of a taller screen has six.
    @Test
    fun `on its side the room between the bars is what counts`() {
        assertEquals(243, height(onSide))
        assertEquals(235, height(onSide, immersive = true))
        assertEquals(283, height(onSide, immersive = true, fill = true))
        assertEquals(267, height(onSide, immersive = true, fill = true, strip = 16))
    }

    @Test
    fun `never less than a grid that can be scrolled`() {
        assertEquals(96, height(onSide.copy(dockTop = 100)))
    }
}
