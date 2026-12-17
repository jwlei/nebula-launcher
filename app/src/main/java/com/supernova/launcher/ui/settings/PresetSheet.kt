package com.supernova.launcher.ui.settings

import android.app.Activity
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.PresetSampleView

// Nebula: the presets, each drawn large as it would look on the wallpaper
// (PresetSampleView), swiped through one at a time and opened on the one
// worn now, ringed (SampleSheet.showCarousel, as My themes). A tap wears it,
// back on the Theme page where every part of it can be changed.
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
        SampleSheet(PickerLook.of(activity, prefs))
            .showCarousel(activity.getString(R.string.presets), activity.getString(R.string.presets_about), samples)
    }
}
