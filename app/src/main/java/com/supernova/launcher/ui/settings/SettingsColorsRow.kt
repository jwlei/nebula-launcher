package com.supernova.launcher.ui.settings

import android.content.Context
import android.os.Build
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.color.Preset
import com.supernova.launcher.ui.settings.color.Presets
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.SettingsColors

// Nebula: the Settings look page's rows for its colours: Material You, over
// everything else picked there, and Page color, Default as a swatch and any
// colour behind the palette button, whose tones the pages take
// (SettingsColors).
object SettingsColorsRow {

    fun row(context: Context, viewModel: LauncherViewModel, pickSolidColor: (SolidColorPick) -> Unit) =
        SettingItem.Row(
            R.string.settings_colors,
            subtitle = { prefs -> subtitle(context, prefs) },
            onClick = { pickSolidColor(pick(context, viewModel)) },
            look = SettingItem.RowLook(R.drawable.ic_tab_style, swatch = { swatch(context, it) }),
            // The colours are rewritten through a resources override, which
            // Android has from 11 on.
            visibleIf = { Build.VERSION.SDK_INT >= Build.VERSION_CODES.R }
        )

    // Material You in Settings, where the phone has it (Android 12).
    fun material(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.material_surfaces,
        get = MaterialSurfaces::inSettings,
        set = { on ->
            val (colors, seed) = afterMaterial(viewModel.state.value.prefs, on)
            viewModel.setAll(listOf(PrefWrite(Pref.settingsColors, colors), PrefWrite(Pref.settingsColorsSeed, seed)))
        },
        visibleIf = { AccentColor.SYSTEM in AccentColor.offered() },
        subtitle = R.string.settings_material_summary
    )

    // The colours and their seed once Material You goes on or off: off, the
    // page colour picked before is back. The seed is what remembers it, so
    // Default leaves none behind.
    internal fun afterMaterial(prefs: LauncherPrefs, on: Boolean): Pair<SettingsColors, String> {
        val seed = prefs.settingsColorsSeed.takeIf { prefs.settingsColors != SettingsColors.DEFAULT }.orEmpty()
        return when {
            on -> SettingsColors.SYSTEM to seed
            seed.isEmpty() -> SettingsColors.DEFAULT to seed
            else -> SettingsColors.CUSTOM to seed
        }
    }

    private fun subtitle(context: Context, prefs: LauncherPrefs): String = when (prefs.settingsColors) {
        SettingsColors.DEFAULT -> context.getString(R.string.color_default)
        SettingsColors.SYSTEM -> context.getString(R.string.settings_colors_material)
        SettingsColors.CUSTOM -> HexColor.parse(prefs.settingsColorsSeed)
            ?.let { HexColor.format(it, withAlpha = false) } ?: context.getString(R.string.color_default)
    }

    // What was picked: the colour, Material You's accent, or Default's page.
    private fun swatch(context: Context, prefs: LauncherPrefs): Int = when (prefs.settingsColors) {
        SettingsColors.DEFAULT -> SettingsColors.base(context).page
        SettingsColors.SYSTEM -> context.getColor(AccentColor.SYSTEM.colorRes)
        SettingsColors.CUSTOM -> HexColor.parse(prefs.settingsColorsSeed) ?: SettingsColors.base(context).page
    }

    private fun pick(context: Context, viewModel: LauncherViewModel): SolidColorPick {
        val prefs = viewModel.state.value.prefs
        fun write(colors: SettingsColors, seed: String = prefs.settingsColorsSeed) = viewModel.setAll(
            listOf(PrefWrite(Pref.settingsColors, colors), PrefWrite(Pref.settingsColorsSeed, seed))
        )
        val presets = Presets(
            R.string.settings_colors,
            listOf(Preset(DEFAULT_KEY, context.getString(R.string.color_default), SettingsColors.base(context).page)),
            isSelected = { viewModel.state.value.prefs.settingsColors == SettingsColors.DEFAULT }
        )
        return SolidColorPick(
            R.string.settings_colors, swatch(context, prefs), presets,
            onPreset = { write(SettingsColors.DEFAULT) },
            onColor = { write(SettingsColors.CUSTOM, HexColor.format(it, withAlpha = false)) }
        ).apply {
            revert = { write(prefs.settingsColors, prefs.settingsColorsSeed) }
            windowPrefs = { shown -> prefsFor(viewModel.state.value.prefs, shown) }
        }
    }

    // The prefs what the sheet shows would give, for its Settings window.
    private fun prefsFor(now: LauncherPrefs, shown: SolidColorPick.Shown?): LauncherPrefs = when {
        shown == null -> now
        shown.preset != null -> now.copy(settingsColors = SettingsColors.DEFAULT)
        else -> now.copy(
            settingsColors = SettingsColors.CUSTOM,
            settingsColorsSeed = HexColor.format(shown.color, withAlpha = false)
        )
    }

    private const val DEFAULT_KEY = "DEFAULT"
}
