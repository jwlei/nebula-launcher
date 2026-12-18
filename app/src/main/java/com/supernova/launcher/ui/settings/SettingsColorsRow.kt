package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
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

    fun row(context: Context, viewModel: LauncherViewModel, pick: (Choice) -> Unit): SettingItem = SettingItem.Row(
        R.string.settings_palette,
        subtitle = { context.getString(label(it.settingsColors)) },
        onClick = {
            val offered = options
            pick(
                Choice(
                    R.string.settings_palette, offered.map { context.getString(label(it)) },
                    offered.indexOf(viewModel.state.value.prefs.settingsColors),
                    { viewModel.set(Pref.settingsColors, offered[it]) }
                )
            )
        }
    ).resettable(
        RowReset({ a: LauncherPrefs, b: LauncherPrefs -> a.settingsColors != b.settingsColors }) {
            viewModel.set(Pref.settingsColors, it.settingsColors)
        }
    ).searchableBy(R.string.material_surfaces)

    @StringRes
    fun label(colors: SettingsColors): Int = when (colors) {
        SettingsColors.THEME -> R.string.settings_colors_theme
        SettingsColors.NEBULA -> R.string.option_default
        SettingsColors.BLACK -> R.string.settings_colors_black
        SettingsColors.SYSTEM -> R.string.palette_system
    }
}
