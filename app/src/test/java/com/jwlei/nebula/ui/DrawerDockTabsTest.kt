package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import org.junit.Assert.assertEquals
import org.junit.Test

class DrawerDockTabsTest {
    private val prefs = LauncherPrefs()

    @Test
    fun `All leads, then the group tabs, Work and the private space`() {
        assertEquals(
            listOf(null, "g", "work", "private"),
            DrawerDockTabs.keys(prefs, listOf("g"), work = true, private = true)
        )
        assertEquals(listOf<String?>(null), DrawerDockTabs.keys(prefs, emptyList(), work = false, private = false))
    }

    @Test
    fun `All comes last while it is hidden`() {
        val hidden = prefs.withDrawer { copy(drawerHideAllTab = true) }

        assertEquals(listOf("g", "work", null), DrawerDockTabs.keys(hidden, listOf("g"), work = true, private = false))
        // With no group tab, or the bar off, All shows whatever hides it.
        assertEquals(listOf(null, "work"), DrawerDockTabs.keys(hidden, emptyList(), work = true, private = false))
        val off = hidden.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE) }
        assertEquals(listOf(null, "g"), DrawerDockTabs.keys(off, listOf("g"), work = false, private = false))
    }
}
