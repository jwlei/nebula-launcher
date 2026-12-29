package com.jwlei.nebula.ui.settings

import android.app.Activity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.PickerLook
import com.jwlei.nebula.ui.theme.ColorPreset
import com.jwlei.nebula.ui.theme.ColorPresets
import com.jwlei.nebula.ui.theme.PresetSampleView

// Nebula: the presets, each drawn large on the wallpaper (PresetSampleView),
// swiped through one at a time and opened on the one worn now, ringed
// (SampleSheet.showCarousel, as My themes). A preset replaces every colour
// picked, so a tap only picks one: Apply preset, under them and grey until
// then, asks first and wears it.
class PresetSheet(
    private val activity: Activity,
    private val prefs: LauncherPrefs,
    private val onPick: (ColorPreset) -> Unit
) {

    fun show() {
        val current = ColorPresets.of(prefs)
        val presets = ColorPreset.entries
        val samples = presets.map { preset ->
            val view = PresetSampleView(activity, prefs, preset)
            SampleSheet.Sample(activity.getString(preset.label), view, chosen = preset == current) { onPick(preset) }
        }
        val apply = SampleSheet.Apply(activity.getString(R.string.preset_apply)) { index, close ->
            confirm(presets[index]) {
                close()
                onPick(presets[index])
            }
        }
        SampleSheet(PickerLook.of(activity, prefs)).showCarousel(
            activity.getString(R.string.presets), activity.getString(R.string.presets_about), samples, apply
        )
    }

    private fun confirm(preset: ColorPreset, onYes: () -> Unit) {
        MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.preset_apply_q, activity.getString(preset.label)))
            .setMessage(R.string.preset_apply_message)
            .setPositiveButton(R.string.preset_apply) { _, _ -> onYes() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
