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
// (PaletteRow) for Settings itself: Default, with the colours picked under
// it, or System over them.
object SettingsColorsRow {

    private val OPTIONS = SettingsColors.entries

    // Where the phone has a palette to give (Android 12).
    fun row(context: Context, viewModel: LauncherViewModel, pick: (Choice) -> Unit): SettingItem = SettingItem.Row(
        R.string.settings_palette,
        subtitle = { context.getString(label(it.settingsColors)) },
        onClick = {
            pick(
                Choice(
                    R.string.settings_palette, OPTIONS.map { context.getString(label(it)) },
                    OPTIONS.indexOf(viewModel.state.value.prefs.settingsColors),
                    { viewModel.set(Pref.settingsColors, OPTIONS[it]) }
                )
            )
        },
        visibleIf = { AccentColor.SYSTEM in AccentColor.offered() }
    ).resettable(
        RowReset({ a: LauncherPrefs, b: LauncherPrefs -> a.settingsColors != b.settingsColors }) {
            viewModel.set(Pref.settingsColors, it.settingsColors)
        }
    ).searchableBy(R.string.material_surfaces)

    @StringRes
    fun label(colors: SettingsColors): Int = when (colors) {
        SettingsColors.DEFAULT -> R.string.option_default
        SettingsColors.SYSTEM -> R.string.palette_system
    }
}
