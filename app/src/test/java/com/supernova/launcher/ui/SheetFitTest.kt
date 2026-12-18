package com.supernova.launcher.ui

import kotlin.test.assertEquals
import org.junit.Test

class SheetFitTest {

    @Test
    fun aListKeepsItsHeightWhereItFits() {
        // A tall phone: 800dp of window at density 1.
        assertEquals(560, SheetFit.listHeightPx(preferredPx = 560, windowHeightPx = 800, density = 1f))
    }

    @Test
    fun aListGivesUpWhatTheWindowLacks() {
        // A phone on its side: 400dp tall leaves 200dp under the chrome.
        assertEquals(200, SheetFit.listHeightPx(preferredPx = 560, windowHeightPx = 400, density = 1f))
    }

    @Test
    fun aListNeverShrinksPastItsFloor() {
        assertEquals(160, SheetFit.listHeightPx(preferredPx = 560, windowHeightPx = 250, density = 1f))
    }

    @Test
    fun theHeightIsInPixelsAtTheScreensDensity() {
        // 700dp of window less 200dp of chrome is 1000px at density 2.
        assertEquals(1000, SheetFit.listHeightPx(preferredPx = 1120, windowHeightPx = 1400, density = 2f))
    }

    @Test
    fun aPhoneKeepsFiveIconColumns() {
        assertEquals(5, SheetFit.iconColumns(windowWidthDp = 320, paddingDp = 24))
        assertEquals(5, SheetFit.iconColumns(windowWidthDp = 411, paddingDp = 24))
    }

    @Test
    fun aWideSheetTakesMoreColumnsUpToMaterialsCap() {
        assertEquals(8, SheetFit.iconColumns(windowWidthDp = 640, paddingDp = 24))
        assertEquals(8, SheetFit.iconColumns(windowWidthDp = 1280, paddingDp = 24))
    }
}
