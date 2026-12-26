package com.supernova.launcher.ui.settings.color

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HexRowTest {

    // Without the keyboard's Done: a colour typed is not dropped, and part of
    // one is no colour yet.
    @Test
    fun aWholeColourAppliesAsItIsTyped() {
        for (typed in listOf("#80FF0000", "#80FF00", "80FF00")) assertTrue(HexRow.applies(typed), typed)
        for (typed in listOf("#80FF000", "#80FF0", "")) assertFalse(HexRow.applies(typed), "\"$typed\"")
    }
}
