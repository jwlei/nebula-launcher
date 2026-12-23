package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.PresetName
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PresetRowTest {

    // A saved theme keeps the name of the preset it grew from: worn, it is
    // the user's theme and not that preset, changed.
    @Test
    fun aThemeWornIsNotCalledAChangedPreset() {
        val worn = PresetName.Shown(ColorPreset.DEFAULT, changed = false)
        val changed = PresetName.Shown(ColorPreset.DEFAULT, changed = true)
        val none = PresetName.Shown(null, changed = true)

        assertFalse(PresetRow.namesPreset(changed, "Evening"))
        assertFalse(PresetRow.namesPreset(none, "Evening"))
        assertTrue(PresetRow.namesPreset(worn, "Evening"))
        listOf(worn, changed, none).forEach { assertTrue(PresetRow.namesPreset(it, null)) }
    }
}
