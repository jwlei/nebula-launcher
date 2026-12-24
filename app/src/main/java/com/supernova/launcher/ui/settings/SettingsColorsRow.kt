package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.SettingsColors

// Nebula: the Settings look page's Color palette, the Theme page's
// (PaletteRow) for Settings itself: the launcher's look, Nebula's own (on
// black in dark mode or not), or the phone's, with the colours picked under
// it over the first three.
object SettingsColorsRow {

    // System where the phone has a palette to give (Android 12).
    private val options: List<SettingsColors>
        get() = SettingsColors.entries.filter {
            it != SettingsColors.SYSTEM || AccentColor.SYSTEM in AccentColor.offered()
        }

    internal fun row(viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem =
        rows.choice(R.string.settings_palette, options, { it.settingsColors }, ::label) {
            viewModel.set(Pref.settingsColors, it)
        }.searchableBy(R.string.material_surfaces)

    @StringRes
    fun label(colors: SettingsColors): Int = when (colors) {
        SettingsColors.THEME -> R.string.settings_colors_theme
        SettingsColors.NEBULA -> R.string.option_default
        SettingsColors.BLACK -> R.string.settings_colors_black
        SettingsColors.SYSTEM -> R.string.palette_phone
    }
}
