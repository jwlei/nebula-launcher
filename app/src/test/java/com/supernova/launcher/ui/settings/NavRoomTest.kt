package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

// Who keeps clear of the navigation bar on the settings screen.
class NavRoomTest {

    @Test
    fun theTabBarTakesTheNavigationBarWhereItShows() {
        val taken = NavRoom(screen = 0, tabs = 48, lists = 0)

        assertEquals(taken, NavRoom.of(bar = 48, buttons = 48, tabsShown = true))
        assertEquals(taken, NavRoom.of(bar = 48, buttons = 0, tabsShown = true))
    }

    @Test
    fun aSectionPageEndsAboveNavigationButtons() {
        assertEquals(NavRoom(screen = 48, tabs = 0, lists = 0), NavRoom.of(bar = 48, buttons = 48, tabsShown = false))
    }

    @Test
    fun aSectionPagesRowsRunUnderAGestureHandleAndEndClearOfIt() {
        assertEquals(NavRoom(screen = 0, tabs = 0, lists = 24), NavRoom.of(bar = 24, buttons = 0, tabsShown = false))
    }

    // Tappable elements can report more than the bar is tall.
    @Test
    fun theListsNeverLoseRoom() {
        assertEquals(NavRoom(screen = 24, tabs = 0, lists = 0), NavRoom.of(bar = 24, buttons = 48, tabsShown = false))
    }

    // A keyboard of 800 from the window's foot, over whatever stands there.
    @Test
    fun theListEndsAboveTheKeyboard() {
        val tabs = NavRoom.of(bar = 48, buttons = 48, tabsShown = true)
        val buttons = NavRoom.of(bar = 48, buttons = 48, tabsShown = false)
        val handle = NavRoom.of(bar = 24, buttons = 0, tabsShown = false)

        assertEquals(640, tabs.listEnd(keyboard = 800, tabBar = 160))
        assertEquals(752, buttons.listEnd(keyboard = 800, tabBar = 0))
        assertEquals(800, handle.listEnd(keyboard = 800, tabBar = 0))
    }

    // Also with one lower than the tab bar (a floating keyboard's strip).
    @Test
    fun withNoKeyboardTheListEndsAsItDid() {
        assertEquals(0, NavRoom.of(bar = 48, buttons = 48, tabsShown = true).listEnd(keyboard = 0, tabBar = 160))
        assertEquals(0, NavRoom.of(bar = 48, buttons = 48, tabsShown = true).listEnd(keyboard = 48, tabBar = 160))
        assertEquals(24, NavRoom.of(bar = 24, buttons = 0, tabsShown = false).listEnd(keyboard = 0, tabBar = 0))
    }
}
