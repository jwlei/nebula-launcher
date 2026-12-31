package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import kotlin.test.Test
import kotlin.test.assertEquals

class PresetNameTest {

    private fun LauncherPrefs.wearing(preset: ColorPreset) =
        LauncherPreferences.applied(this, ColorPresets.writes(this, preset))

    // What an edit by hand does, and what an update that redrew the preset
    // leaves on a phone wearing the old one: the stored look differs from
    // the preset's file.
    private fun LauncherPrefs.withOtherPanels(): LauncherPrefs {
        val styles = StyleConfig.decode(colors.styleConfig)
        val edited = styles.generalFor(SurfaceGroup.PANELS).copy(alpha = 0.2f)
        return withColors { copy(styleConfig = styles.withGeneral(SurfaceGroup.PANELS, edited).encode()) }
    }

    // Each is a look apart, or the Theme page couldn't tell which is worn.
    @Test
    fun aPresetWornAsItCameHasItsName() {
        for (preset in ColorPreset.entries) {
            val shown = PresetName.of(LauncherPrefs().wearing(preset))
            assertEquals(PresetName.Shown(preset, changed = false), shown, "$preset")
        }
    }

    @Test
    fun aChangedPresetKeepsItsNameAndSaysChanged() {
        for (preset in ColorPreset.entries.filter { it.theme != null }) {
            val shown = PresetName.of(LauncherPrefs().wearing(preset).withOtherPanels())
            assertEquals(PresetName.Shown(preset, changed = true), shown, "$preset")
        }
    }

    // Only "Custom" is left to say.
    @Test
    fun aPhoneThatNeverPickedAPresetHasNoName() {
        assertEquals(PresetName.Shown(null, changed = true), PresetName.of(LauncherPrefs()))
    }
}
