package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.settings.SettingsGroupDecoration.Companion.hairlineBetween
import com.supernova.launcher.ui.settings.SettingsGroupDecoration.Companion.trayReach
import com.supernova.launcher.ui.settings.SettingsGroupDecoration.Companion.traysClosing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The trays under a switch's rows: where they end, how far each one reaches,
// and where hairlines go.
class SettingsTraysTest {

    @Test
    fun aRowOfTheCardItselfLeavesNoGap() {
        assertEquals(0, traysClosing(depth = 0, depthBelow = 0))
    }

    @Test
    fun aTrayEndingOverACardRowLeavesOneGap() {
        assertEquals(1, traysClosing(depth = 1, depthBelow = 0))
    }

    @Test
    fun aTrayOpeningUnderARowLeavesNoGap() {
        assertEquals(0, traysClosing(depth = 0, depthBelow = 1))
    }

    @Test
    fun bothTraysEndingOnOneRowLeaveTwoGaps() {
        assertEquals(2, traysClosing(depth = 2, depthBelow = 0))
    }

    @Test
    fun theOuterTrayReachesOverTheInnerOnesGapButNotItsOwn() {
        // A second-level row over a card row: the inner tray's gap lies
        // inside the outer tray, the outer one's gap on the card.
        assertEquals(1, trayReach(depth = 2, depthBelow = 0, level = 1))
        assertEquals(0, trayReach(depth = 2, depthBelow = 0, level = 2))
    }

    @Test
    fun aTrayGoingOnBelowReachesOverNothing() {
        assertEquals(0, trayReach(depth = 1, depthBelow = 1, level = 1))
    }

    @Test
    fun hairlinesRunOnlyBetweenRowsOnOneLevel() {
        assertTrue(hairlineBetween(depth = 1, depthBelow = 1))
        assertFalse(hairlineBetween(depth = 0, depthBelow = 1), "a tray joins the row it opens under")
        assertFalse(hairlineBetween(depth = 1, depthBelow = 0), "a closing tray leaves its gap instead")
    }
}
