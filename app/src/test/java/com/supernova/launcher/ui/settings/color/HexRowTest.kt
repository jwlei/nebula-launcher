package com.supernova.launcher.ui.settings.color

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HexRowTest {

    @Test
    fun eightDigitsApplyAsTheyAreTyped() {
        assertTrue(HexRow.applies("#80FF0000", done = false))
    }

    @Test
    fun sixDigitsWaitForDoneAsTheyMayBeTheStartOfEight() {
        assertFalse(HexRow.applies("#80FF00", done = false))
        assertTrue(HexRow.applies("#80FF00", done = true))
    }

    @Test
    fun aPartColourNeverApplies() {
        assertFalse(HexRow.applies("#80FF000", done = false))
        assertFalse(HexRow.applies("#80FF000", done = true))
        assertFalse(HexRow.applies("", done = true))
    }
}
