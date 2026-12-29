package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Swipe between tabs in the Horizontal pages style (Supernova #712).
class DrawerPageTabsTest {

    private fun beside(tab: Int, delta: Int, tabs: Int = 3, loop: Boolean = false) =
        DrawerPageTabs.beside(tab, tabs, delta, loop)

    @Test
    fun `the tab beside one is the bar's next or previous`() {
        assertEquals(2, beside(tab = 1, delta = 1))
        assertEquals(0, beside(tab = 1, delta = -1))
    }

    @Test
    fun `the bar's two ends stop the swipe unless tabs loop`() {
        assertNull(beside(tab = 2, delta = 1))
        assertNull(beside(tab = 0, delta = -1))
        assertEquals(0, beside(tab = 2, delta = 1, loop = true))
        assertEquals(2, beside(tab = 0, delta = -1, loop = true))
    }

    @Test
    fun `two looping tabs are on both sides of each other`() {
        assertEquals(1, beside(tab = 0, delta = 1, tabs = 2, loop = true))
        assertEquals(1, beside(tab = 0, delta = -1, tabs = 2, loop = true))
    }

    @Test
    fun `with one tab or none there is nowhere to go`() {
        for (loop in listOf(true, false)) for (delta in listOf(1, -1)) {
            assertNull(beside(tab = 0, delta = delta, tabs = 1, loop = loop))
            assertNull(beside(tab = -1, delta = delta, tabs = 0, loop = loop))
            assertNull("none selected", beside(tab = -1, delta = delta, loop = loop))
        }
    }

    @Test
    fun `a tab comes in on the page next to the one left`() {
        assertEquals("forward", 0, DrawerPageTabs.landing(pages = 3, delta = 1))
        assertEquals("back", 2, DrawerPageTabs.landing(pages = 3, delta = -1))
        assertEquals("picked on the bar", 0, DrawerPageTabs.landing(pages = 3, delta = 0))
        for (pages in 0..1) assertEquals(0, DrawerPageTabs.landing(pages, delta = -1))
    }

    @Test
    fun `pages loop unless the swipe has tabs to go to`() {
        val loops = LauncherPrefs(drawer = DrawerPrefs(drawerInfiniteScroll = true))
        val both = DrawerExtras.with(loops) { copy(drawerPagesSwipeTabs = true) }
        assertTrue(DrawerPageTabs.pagesLoop(loops, hasTabs = true))
        assertFalse(DrawerPageTabs.pagesLoop(both, hasTabs = true))
        assertTrue(DrawerPageTabs.pagesLoop(both, hasTabs = false))
        assertFalse(DrawerPageTabs.pagesLoop(both.withDrawer { copy(drawerInfiniteScroll = false) }, hasTabs = false))
    }

    @Test
    fun `it is off until turned on`() {
        assertFalse(DrawerPageTabs.on(LauncherPrefs()))
    }
}
