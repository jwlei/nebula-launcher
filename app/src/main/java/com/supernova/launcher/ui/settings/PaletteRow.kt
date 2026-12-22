package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.ColorPreset
import com.supernova.launcher.ui.theme.ColorPresets
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.PaletteSourceMode
import com.supernova.launcher.ui.theme.StyleConfig

// Nebula: the Theme page's Launcher palette, the one choice of what colours
// the launcher: From the preset, no palette at all (null, Default in the
// code), or the tones of the phone's palette (System), the wallpaper's or a
// picked colour on every surface (MaterialSurfaces). Default is the same however it is reached: the
// palette goes back to a fresh install's too, which themed icons and the
// colour picker's tones are drawn from, rather than the one picked last,
// and so does the accent, which a palette kept hidden under it (the first
// run's, or one picked long ago) and would otherwise show again.
object PaletteRow {

    val OPTIONS: List<PaletteSourceMode?> = listOf(null) + PaletteSourceMode.entries

    // The ones the menu lists: the phone's palette only where Android has
    // one, as below Android 12 it is the wallpaper's under another name, or
    // while it is picked already.
    fun offered(
        prefs: LauncherPrefs,
        phoneHasPalette: Boolean = AccentColor.SYSTEM in AccentColor.offered()
    ): List<PaletteSourceMode?> =
        OPTIONS.filter { it != PaletteSourceMode.SYSTEM || phoneHasPalette || it == current(prefs) }

    fun row(context: Context, viewModel: LauncherViewModel, onClick: () -> Unit): SettingItem = SettingItem.Row(
        R.string.launcher_palette,
        subtitle = { context.getString(label(current(it))) },
        onClick = onClick,
        look = SettingItem.RowLook(R.drawable.ic_tab_style)
    ).resettable(
        RowReset({ a, b -> current(a) != current(b) }) { target ->
            viewModel.setAll(writes(viewModel.state.value.prefs, current(target)))
        }
    ).searchableBy(R.string.material_surfaces)

    fun current(prefs: LauncherPrefs): PaletteSourceMode? = prefs.paletteSource.takeIf { MaterialSurfaces.on(prefs) }

    @StringRes
    fun label(choice: PaletteSourceMode?): Int = when (choice) {
        null -> R.string.palette_from_preset
        PaletteSourceMode.SYSTEM -> R.string.palette_phone
        PaletteSourceMode.WALLPAPER -> R.string.palette_from_wallpaper
        PaletteSourceMode.CUSTOM -> R.string.palette_one_color
    }

    // The option in the menu: Default says under its name, in the muted
    // colour, that going back to it takes the accent along (writes).
    fun menuLabel(context: Context, choice: PaletteSourceMode?, muted: Int): CharSequence {
        val name = context.getString(label(choice))
        if (choice != null) return name
        return NotedOption.of(name, context.getString(R.string.palette_default_note), muted)
    }

    // What a tap in the menu writes: nothing for the option already on, as
    // Default there would reset an accent picked since.
    fun picked(prefs: LauncherPrefs, choice: PaletteSourceMode?): List<PrefWrite<*>> =
        if (choice == current(prefs)) emptyList() else writes(prefs, choice)

    fun writes(prefs: LauncherPrefs, choice: PaletteSourceMode?): List<PrefWrite<*>> {
        val styles = StyleConfig.decode(prefs.styleConfig).copy(material = choice != null)
        // Default is Nebula's own, as its preset gives it (its file's accent).
        val nebula = ColorPresets.onPlain(ColorPreset.DEFAULT)
        val own = listOf(
            PrefWrite(Pref.styleConfig, styles.encode()),
            PrefWrite(Pref.paletteSource, choice ?: nebula.paletteSource)
        )
        if (choice != null) return own
        return own + listOf(
            PrefWrite(Pref.paletteSeed, nebula.paletteSeed),
            PrefWrite(Pref.accentColor, nebula.accentColor),
            PrefWrite(Pref.accentCustom, nebula.accentCustom)
        )
    }
}
