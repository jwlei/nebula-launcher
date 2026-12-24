package com.supernova.launcher.ui

import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class SheetStatusBarTest {

    private fun dark(top: Int, light: Boolean, darkIconsBelow: Boolean = false) =
        SheetStatusBar.darkIcons(sheetTop = top, barHeight = 128, lightPlate = light, darkIconsBelow = darkIconsBelow)

    @Test
    fun aSheetUnderTheBarDecidesByItsPlate() {
        assertTrue(dark(top = 0, light = true))
        assertFalse(dark(top = 0, light = false))
        // Whatever it was opened over: that is out of sight there.
        assertFalse(dark(top = 0, light = false, darkIconsBelow = true))
    }

    @Test
    fun overTheDimmedScreenTheIconsAreWhite() {
        assertFalse(dark(top = 128, light = true))
        assertFalse(dark(top = 900, light = false))
    }

    @Test
    fun aShortSheetKeepsTheIconsOfTheSheetItOpenedOver() {
        assertTrue(dark(top = 1500, light = true, darkIconsBelow = true))
    }
}
