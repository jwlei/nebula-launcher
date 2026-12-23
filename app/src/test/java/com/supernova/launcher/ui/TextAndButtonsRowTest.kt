package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: the drawer's private space bar gives its text a line of its own
// rather than what the buttons happen to leave.
class TextAndButtonsRowTest {

    @Test
    fun textAndButtonsThatFitShareOneLine() {
        assertEquals(listOf(listOf(0, 1, 2, 3)), TextAndButtonsRow.split(room = 332, widths = listOf(58, 66, 75, 48)))
    }

    // "Unlocked" in Russian: 108 wide, with 18 left beside its buttons.
    @Test
    fun textWithTooLittleRoomLeftGetsItsOwnLine() {
        assertEquals(
            listOf(listOf(0), listOf(1, 2, 3)),
            TextAndButtonsRow.split(room = 332, widths = listOf(108, 104, 99, 111))
        )
    }

    @Test
    fun buttonsWiderThanTheRowTakeOneMoreLineRatherThanRunOffIt() {
        assertEquals(
            listOf(listOf(0), listOf(1, 2), listOf(3)),
            TextAndButtonsRow.split(room = 332, widths = listOf(140, 130, 120, 160))
        )
    }

    @Test
    fun aLockedSpaceHasItsOneButtonBesideTheText() {
        assertEquals(listOf(listOf(0, 1)), TextAndButtonsRow.split(room = 332, widths = listOf(50, 70)))
    }
}
