package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.SettingsColors

// Nebula: the Settings look page's switch for Material You, over everything
// else picked there.
object SettingsColorsRow {

    // Where the phone has it (Android 12).
    fun material(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.material_surfaces,
        get = MaterialSurfaces::inSettings,
        set = { on -> viewModel.set(Pref.settingsColors, if (on) SettingsColors.SYSTEM else SettingsColors.DEFAULT) },
        visibleIf = { AccentColor.SYSTEM in AccentColor.offered() },
        subtitle = R.string.settings_material_summary
    )
}
