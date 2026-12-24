package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// A swipe sideways over the Widgets and shortcuts list turns to the tab
// beside the one showing.
class TabSwipeTest {

    private fun turned(tab: Int, dx: Float, dy: Float = 0f, count: Int = 2) =
        TabSwipe.turned(tab, count, dx, dy, far = 100f)

    @Test
    fun aSwipeLeftTurnsToTheNextTabAndRightToTheOneBefore() {
        assertEquals(1, turned(tab = 0, dx = -200f))
        assertEquals(0, turned(tab = 1, dx = 200f))
    }

    @Test
    fun atEitherEndItTurnsNowhere() {
        assertEquals(0, turned(tab = 0, dx = 200f))
        assertEquals(1, turned(tab = 1, dx = -200f))
    }

    @Test
    fun aShortSwipeOrOneMostlyUpOrDownIsTheListsOwn() {
        assertEquals(0, turned(tab = 0, dx = -99f))
        assertEquals(0, turned(tab = 0, dx = -200f, dy = 150f))
        assertEquals(1, turned(tab = 0, dx = -200f, dy = 100f))
    }

    @Test
    fun oneTabAloneHasNowhereToTurn() {
        assertEquals(0, turned(tab = 0, dx = -200f, count = 1))
    }
}
