package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

// Who keeps clear of the navigation bar on the settings screen.
class NavRoomTest {

    @Test
    fun aPageEndsAboveNavigationButtons() {
        assertEquals(NavRoom(screen = 48, lists = 0), NavRoom.of(bar = 48, buttons = 48))
    }

    @Test
    fun aPagesRowsRunUnderAGestureHandleAndEndClearOfIt() {
        assertEquals(NavRoom(screen = 0, lists = 24), NavRoom.of(bar = 24, buttons = 0))
    }

    // Tappable elements can report more than the bar is tall.
    @Test
    fun theListsNeverLoseRoom() {
        assertEquals(NavRoom(screen = 24, lists = 0), NavRoom.of(bar = 24, buttons = 48))
    }

    // A keyboard of 800 from the window's foot, over whatever stands there.
    @Test
    fun theListEndsAboveTheKeyboard() {
        assertEquals(752, NavRoom.of(bar = 48, buttons = 48).listEnd(keyboard = 800))
        assertEquals(800, NavRoom.of(bar = 24, buttons = 0).listEnd(keyboard = 800))
    }

    @Test
    fun withNoKeyboardTheListEndsAsItDid() {
        assertEquals(0, NavRoom.of(bar = 48, buttons = 48).listEnd(keyboard = 0))
        assertEquals(24, NavRoom.of(bar = 24, buttons = 0).listEnd(keyboard = 0))
    }
}
