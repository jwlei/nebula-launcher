package com.supernova.launcher.ui

import com.supernova.launcher.data.FolderDirection
import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.ui.FolderPlacement.Box
import com.supernova.launcher.ui.FolderPlacement.Room
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderPlacementTest {
    // 1000 x 2000, a 20 margin, 8 between card and icon, the dock from 1800.
    private val room = Room(width = 1000, height = 2000, margin = 20, gap = 8, floor = 1800)

    private fun place(
        open: FolderOpen,
        icon: Box,
        grow: FolderGrow = FolderGrow.BOTTOM,
        h: Int = 300,
        direction: FolderDirection? = null
    ) = FolderPlacement.place(
        open, FolderLook(grow = grow, direction = direction), room, FolderPlacement.Card(400, h), icon
    )

    @Test
    fun `a folder set to open down opens below even low on the screen`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(100, 1000, 100, 100), direction = FolderDirection.DOWN)
        assertEquals(1100 + 8, top)
    }

    @Test
    fun `a folder set to open up opens below when there is no room above`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(100, 100, 100, 100), direction = FolderDirection.UP)
        assertEquals(200 + 8, top)
    }

    @Test
    fun `Centered turns a card that follows the settings into one spot for its row`() {
        val window = com.supernova.launcher.ui.FolderMode.WINDOW
        assertEquals(FolderOpen.SAME_ROW, FolderLook().centred(window, true).open)
        assertEquals(null, FolderLook().centred(com.supernova.launcher.ui.FolderMode.IMMERSIVE, true).open)
        assertEquals(FolderOpen.STATIC, FolderLook(open = FolderOpen.STATIC).centred(window, true).open)
        assertEquals(null, FolderLook().centred(window, false).open)
    }

    @Test
    fun `an icon low on the screen opens its folder on the row above`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(100, 1400, 100, 100))
        assertEquals(1400 - 8 - 300, top)
    }

    @Test
    fun `an icon high on the screen opens its folder on the row below`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(100, 300, 100, 100))
        assertEquals(400 + 8, top)
    }

    @Test
    fun `a card with room on neither side goes as far from the finger as it can`() {
        assertEquals(20, place(FolderOpen.WINDOW, Box(100, 1000, 100, 100), h = 1000).second)
        assertEquals(1800 - 1000, place(FolderOpen.WINDOW, Box(100, 700, 100, 100), h = 1000).second)
    }

    @Test
    fun `a folder in the dock opens above the dock`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(100, 1850, 100, 100))
        assertEquals(1800 - 300, top)
    }

    @Test
    fun `the window card is centred on its icon, inside the margin`() {
        assertEquals(400 + 50 - 200, place(FolderOpen.WINDOW, Box(400, 300, 100, 100)).first)
        assertEquals(20, place(FolderOpen.WINDOW, Box(0, 300, 100, 100)).first)
        assertEquals(1000 - 400 - 20, place(FolderOpen.WINDOW, Box(900, 300, 100, 100)).first)
    }

    @Test
    fun `same row folders open in one spot whatever their column`() {
        val a = place(FolderOpen.SAME_ROW, Box(0, 1400, 100, 100))
        val b = place(FolderOpen.SAME_ROW, Box(800, 1400, 100, 100))
        assertEquals(a, b)
        assertEquals((1000 - 400) / 2, a.first)
    }

    @Test
    fun `a static folder keeps the edge it grows from`() {
        val icon = Box(100, 300, 100, 100)
        assertEquals(1800 - 300, place(FolderOpen.STATIC, icon, FolderGrow.BOTTOM).second)
        assertEquals(20, place(FolderOpen.STATIC, icon, FolderGrow.TOP).second)
        assertEquals((20 + 1800 - 300) / 2, place(FolderOpen.STATIC, icon, FolderGrow.CENTER).second)
    }
}
