package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerCornersTest {

    private val screen = ScreenCorners(bottomLeft = 90, bottomRight = 90, topLeft = 104, topRight = 0)

    @Test
    fun `the drawer keeps its own corners until it is told to follow the screen`() {
        assertFalse(DrawerExtras.of(LauncherPrefs()).drawerScreenCorners)
        val own = floatArrayOf(24f, 24f, 24f, 24f, 0f, 0f, 0f, 0f)
        for (open in listOf(false, true)) {
            assertArrayEquals(own, DrawerCorners.radii(null, open, ownPx = 24f, unknownPx = 32f), 0f)
        }
    }

    @Test
    fun `following, they are the screen's while it moves and square once open`() {
        val moving = floatArrayOf(104f, 104f, 32f, 32f, 0f, 0f, 0f, 0f)
        assertArrayEquals(moving, DrawerCorners.radii(screen, open = false, ownPx = 24f, unknownPx = 32f), 0f)
        assertNull(DrawerCorners.radii(screen, open = true, ownPx = 24f, unknownPx = 32f))
    }

    @Test
    fun `the choice is kept as it is stored, and off stores nothing`() {
        val stored = DrawerExtras(drawerScreenCorners = true).encode()
        assertTrue(DrawerExtras.of(LauncherPrefs(drawerExtras = stored)).drawerScreenCorners)
        assertEquals("", DrawerExtras.decode(stored).copy(drawerScreenCorners = false).encode())
    }
}
