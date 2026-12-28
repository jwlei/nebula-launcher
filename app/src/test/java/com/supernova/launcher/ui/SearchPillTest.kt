package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: the search bar's buttons give room to its text on a narrow screen.
class SearchPillTest {

    private fun width(room: Int, count: Int) =
        SearchPill.buttonWidth(room, count, text = 48, least = 24, full = 36)

    @Test
    fun withRoomTheButtonsAreFullSize() {
        assertEquals(36, width(room = 276, count = 2))
        assertEquals(36, width(room = 48 + 36 * 6, count = 6))
    }

    // Every button on, 360dp wide.
    @Test
    fun withoutItTheyStandCloserForTheText() {
        assertEquals(28, width(room = 216, count = 6))
    }

    @Test
    fun theyNeverGetTooSmallForTheirIcons() {
        assertEquals(24, width(room = 100, count = 6))
        assertEquals(24, width(room = 0, count = 6))
    }
}
