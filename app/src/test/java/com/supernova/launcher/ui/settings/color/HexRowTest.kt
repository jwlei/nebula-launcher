package com.supernova.launcher.ui.settings.color

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HexRowTest {

    @Test
    fun eightDigitsApplyAsTheyAreTyped() {
        assertTrue(HexRow.applies("#80FF0000"))
    }

    // Without the keyboard's Done: a colour typed is not dropped.
    @Test
    fun sixDigitsApplyAsTheyAreTyped() {
        assertTrue(HexRow.applies("#80FF00"))
        assertTrue(HexRow.applies("80FF00"))
    }

    @Test
    fun aPartColourNeverApplies() {
        assertFalse(HexRow.applies("#80FF000"))
        assertFalse(HexRow.applies("#80FF0"))
        assertFalse(HexRow.applies(""))
    }
}
