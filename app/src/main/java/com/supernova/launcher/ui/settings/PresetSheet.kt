package com.supernova.launcher.ui.settings

import android.app.Activity
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.PresetSampleView

// Nebula: the presets, each drawn as it would look (PresetSampleView), the
// one worn now ringed. A tap wears it, back on the Theme page where every
// part of it can be changed.
class PresetSheet(
    private val activity: Activity,
    private val prefs: LauncherPrefs,
    private val onPick: (ColorPreset) -> Unit
) {

    fun show() {
        val current = ColorPresets.of(prefs)
        val samples = ColorPreset.entries.map { preset ->
            val view = PresetSampleView(activity, prefs, preset)
            SampleSheet.Sample(activity.getString(preset.label), view, chosen = preset == current) { onPick(preset) }
        }
        SampleSheet(PickerLook.of(activity, prefs), COLUMNS, SAMPLE_HEIGHT_DP)
            .show(activity.getString(R.string.presets), activity.getString(R.string.presets_about), samples)
    }

    private companion object {
        const val COLUMNS = 3
        const val SAMPLE_HEIGHT_DP = 150
    }
}
