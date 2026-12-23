package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Swipe between tabs in the Horizontal pages style (Supernova #712).
class DrawerPageTabsTest {

    private val width = 1000
    private val minFling = 100

    private fun turn(dx: Float, dy: Float = 0f, velocity: Float = 0f, rtl: Boolean = false) =
        PageLift(dx, dy, velocity).turn(width, minFling, rtl)

    private fun toTab(index: Int, lastPage: Boolean) = PageMove.ToTab(index, lastPage)

    @Test
    fun `between a tab's ends a swipe turns the page`() {
        assertEquals(PageMove.Turn, PageSpot(0, 3, tab = 1, tabs = 3).swiped(forward = true, loopTabs = true))
        assertEquals(PageMove.Turn, PageSpot(1, 3, tab = 1, tabs = 3).swiped(forward = true, loopTabs = false))
        assertEquals(PageMove.Turn, PageSpot(1, 3, tab = 1, tabs = 3).swiped(forward = false, loopTabs = false))
        assertEquals(PageMove.Turn, PageSpot(2, 3, tab = 2, tabs = 3).swiped(forward = false, loopTabs = true))
    }

    @Test
    fun `past the last page is the next tab's first, before the first the previous tab's last`() {
        assertEquals(toTab(2, false), PageSpot(2, 3, tab = 1, tabs = 3).swiped(forward = true, loopTabs = false))
        assertEquals(toTab(0, true), PageSpot(0, 3, tab = 1, tabs = 3).swiped(forward = false, loopTabs = false))
    }

    @Test
    fun `the bar's two ends stop the swipe unless tabs loop`() {
        val end = PageSpot(2, 3, tab = 2, tabs = 3)
        val start = PageSpot(0, 3, tab = 0, tabs = 3)
        assertEquals(PageMove.Stay, end.swiped(forward = true, loopTabs = false))
        assertEquals(PageMove.Stay, start.swiped(forward = false, loopTabs = false))
        assertEquals(toTab(0, false), end.swiped(forward = true, loopTabs = true))
        assertEquals(toTab(2, true), start.swiped(forward = false, loopTabs = true))
    }

    @Test
    fun `one page, or an empty tab, is both ends`() {
        for (spot in listOf(PageSpot(0, 1, tab = 1, tabs = 3), PageSpot(0, 0, tab = 1, tabs = 3))) {
            assertEquals(toTab(2, false), spot.swiped(forward = true, loopTabs = false))
            assertEquals(toTab(0, true), spot.swiped(forward = false, loopTabs = false))
        }
    }

    @Test
    fun `with one tab or none there is nowhere to go`() {
        for (spot in listOf(PageSpot(0, 1, tab = 0, tabs = 1), PageSpot(0, 1, tab = -1, tabs = 0))) {
            assertEquals(PageMove.Stay, spot.swiped(forward = true, loopTabs = true))
            assertEquals(PageMove.Stay, spot.swiped(forward = false, loopTabs = true))
        }
        assertEquals(PageMove.Turn, PageSpot(0, 2, tab = 0, tabs = 1).swiped(forward = true, loopTabs = true))
    }

    @Test
    fun `a page turns on a fling its way or past half the width`() {
        assertEquals(true, turn(dx = -80f, velocity = -900f))
        assertEquals(false, turn(dx = 80f, velocity = 900f))
        assertEquals(true, turn(dx = -600f))
        assertNull(turn(dx = -400f))
        assertNull("flung back", turn(dx = -600f, velocity = 900f))
        assertNull("no move", turn(dx = 0f))
    }

    @Test
    fun `a swipe up or down turns nothing`() {
        assertNull(turn(dx = -80f, dy = 300f, velocity = -900f))
        assertNull(turn(dx = 600f, dy = -601f))
    }

    // Right to left the next page is on the left, so the finger goes right to
    // it, and past the last page to the bar's next tab.
    @Test
    fun `right to left mirrors the finger, not the tabs' order`() {
        assertEquals(false, turn(dx = -600f, rtl = true))
        val forward = turn(dx = 80f, velocity = 900f, rtl = true)
        assertEquals(true, forward)
        assertEquals(toTab(1, false), PageSpot(1, 2, tab = 0, tabs = 2).swiped(forward == true, loopTabs = false))
    }

    @Test
    fun `pages loop unless the swipe has tabs to go to`() {
        val loops = LauncherPrefs(drawerInfiniteScroll = true)
        val both = DrawerExtras.with(loops) { copy(drawerPagesSwipeTabs = true) }
        assertTrue(DrawerPageTabs.pagesLoop(loops, hasTabs = true))
        assertFalse(DrawerPageTabs.pagesLoop(both, hasTabs = true))
        assertTrue(DrawerPageTabs.pagesLoop(both, hasTabs = false))
        assertFalse(DrawerPageTabs.pagesLoop(both.copy(drawerInfiniteScroll = false), hasTabs = false))
    }

    @Test
    fun `it is off until turned on, and off in what an older version stored`() {
        assertFalse(DrawerPageTabs.on(LauncherPrefs()))
        assertFalse(DrawerPageTabs.on(LauncherPrefs(drawerExtras = """{"locked":true}""")))
        val stored = DrawerExtras(drawerPagesSwipeTabs = true).encode()
        assertTrue(DrawerPageTabs.on(LauncherPrefs(drawerExtras = stored)))
        assertEquals("", DrawerExtras.decode(stored).copy(drawerPagesSwipeTabs = false).encode())
    }
}
