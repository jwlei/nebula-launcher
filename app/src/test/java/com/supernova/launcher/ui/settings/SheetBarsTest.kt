package com.supernova.launcher.ui.settings

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SheetBarsTest {

    @Test
    fun aPaleColourSheetHasDarkStatusIcons() {
        // Clear glass in light mode: the sheet's page is a pale grey.
        assertTrue(StyleStage.darkIconsOn(0xFFE9EAEC.toInt()))
    }

    @Test
    fun aDarkColourSheetHasLightStatusIcons() {
        // Graphite glass: a near-black page.
        assertFalse(StyleStage.darkIconsOn(0xFF1F1F23.toInt()))
    }

    @Test
    fun aSeeThroughPageColourIsJudgedSolid() {
        assertTrue(StyleStage.darkIconsOn(0x10FFFFFF))
    }
}
