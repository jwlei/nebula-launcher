package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs

// Nebula: what the Presets row calls the look. The preset while it is worn
// as it came; the preset it was set from with "changed" once anything of it
// differs, which is also what an update that redrew the preset leaves on a
// phone wearing the old one (the two cannot be told apart: only the name is
// kept, StyleConfig.preset); and no name, Custom, on a phone that never
// picked one.
object PresetName {

    data class Shown(val preset: ColorPreset?, val changed: Boolean)

    fun of(prefs: LauncherPrefs): Shown {
        val config = StyleConfig.decode(prefs.styleConfig)
        val worn = ColorPresets.of(config)
        return Shown(worn ?: ActingPreset.of(config), changed = worn == null)
    }
}
