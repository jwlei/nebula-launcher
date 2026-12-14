package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsColorsTest {

    // Page color is gone: a colour stored or backed up from it must not leave
    // Settings in a look no row can change.
    @Test
    fun aPageColourFromBeforeReadsAsNebulasOwn() {
        assertEquals(SettingsColors.DEFAULT, SettingsColors.Names.parse("CUSTOM"))
        assertEquals(SettingsColors.SYSTEM, SettingsColors.Names.parse("SYSTEM"))
    }
}
