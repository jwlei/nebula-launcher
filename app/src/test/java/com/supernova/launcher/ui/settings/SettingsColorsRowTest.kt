package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SettingsColors
import kotlin.test.Test
import kotlin.test.assertEquals

// Material You in Settings, switched on and off again, gives back what was
// there before.
class SettingsColorsRowTest {

    private fun onAndOff(before: LauncherPrefs): Pair<SettingsColors, String> {
        val (colors, seed) = SettingsColorsRow.afterMaterial(before, on = true)
        assertEquals(SettingsColors.SYSTEM, colors)
        return SettingsColorsRow.afterMaterial(
            before.copy(settingsColors = colors, settingsColorsSeed = seed), on = false
        )
    }

    @Test
    fun aPickedPageColourIsBack() {
        val picked = LauncherPrefs(settingsColors = SettingsColors.CUSTOM, settingsColorsSeed = "#336699")

        assertEquals(SettingsColors.CUSTOM to "#336699", onAndOff(picked))
    }

    @Test
    fun defaultIsBackEvenWithAnOldColourStored() {
        val default = LauncherPrefs(settingsColors = SettingsColors.DEFAULT, settingsColorsSeed = "#336699")

        assertEquals(SettingsColors.DEFAULT to "", onAndOff(default))
    }
}
