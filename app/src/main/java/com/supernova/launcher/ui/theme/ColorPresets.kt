package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.SearchBarConfig

// Nebula: a preset (ColorPreset) as settings. It is written as the general
// styles the Theme page edits (StyleConfig.general), so each part of it can
// be changed there afterwards. It is written over a reset (ColorReset.toPlain):
// every colour, opacity and blur set by hand goes, and surfaces with a style
// of their own follow it again; only the drawer is given one, where it is
// more solid than the dock. Light or dark mode, the grid, shapes and sizes
// stay the user's.
object ColorPresets {

    private val plain = LauncherPrefs()

    fun writes(prefs: LauncherPrefs, preset: ColorPreset): List<PrefWrite<*>> {
        val own = own(prefs, preset)
        val set = own.map { it.spec }.toSet()
        return ColorReset.toPlain(prefs).filterNot { it.spec in set } + own
    }

    // What the preset itself sets, over the reset.
    private fun own(prefs: LauncherPrefs, preset: ColorPreset): List<PrefWrite<*>> {
        val look = preset.look
        val config = StyleConfig.decode(prefs.styleConfig).withoutColors()
        val bars = ColorReset.withoutTheme(SearchBarConfig.decode(prefs.searchBarConfig))
        val unglazed = bars.copy(
            desktop = bars.desktop.withGlass(off(bars.desktop.glassStored)),
            drawer = bars.drawer.withGlass(off(bars.drawer.glassStored))
        )
        return listOf(
            PrefWrite(Pref.styleConfig, PresetStyles.styled(config, preset).encode()),
            PrefWrite(Pref.searchBarConfig, unglazed.encode()),
            // The folder window's glass would stand in for the windows' colour.
            PrefWrite(Pref.folderGlass, IconGlass.OFF),
            PrefWrite(Pref.drawerBgBlur, look?.blur ?: plain.drawerBgBlur),
            PrefWrite(Pref.dockBgStyle, dockBackground(prefs, preset)),
            // A preset that softens the wallpaper blurs the home screen;
            // any other leaves it with none, as the reset under it does.
            PrefWrite(Pref.homeBgBlur, preset.homeBlur.takeIf { it > 0 } ?: plain.homeBgBlur)
        ) + GlassPrefs.iconWrites(
            look?.icons?.let { PaneGlass.Stored(IconGlass.CLEAR, it.frost, it.tint) }
                ?: off(GlassPrefs.iconStored(prefs))
        ) + if (look == null) {
            listOf(PrefWrite(Pref.drawerBgOpacity, plain.drawerBgOpacity))
        } else {
            listOfNotNull(PrefWrite(Pref.paletteSource, PaletteSourceMode.SYSTEM).takeIf { look.fromPalette })
        }
    }

    // The preset the surfaces wear; null once any of them was changed. The
    // accent can be another: picking one is not leaving the preset.
    fun of(prefs: LauncherPrefs): ColorPreset? = of(StyleConfig.decode(prefs.styleConfig))

    fun of(config: StyleConfig): ColorPreset? {
        val worn = config.withoutAccents().copy(preset = null)
        return ColorPreset.entries.firstOrNull { preset ->
            if (preset.look == null) {
                PresetStyles.isPlain(config)
            } else {
                val styled = PresetStyles.styled(config, preset)
                styled.withoutAccents().copy(preset = null) == worn
            }
        }
    }

    // A preset to the letter, its accent too: nothing to lose by another.
    fun isUntouched(prefs: LauncherPrefs): Boolean {
        val config = StyleConfig.decode(prefs.styleConfig)
        val worn = of(config) ?: return false
        return worn.look == null || PresetStyles.styled(config, worn) == config.copy(preset = worn.name)
    }

    // The config once the launcher's accent or palette is picked over a
    // preset: the preset stays, and gives up the accent it brought.
    fun recolored(config: StyleConfig): StyleConfig = config.withoutAccents()

    private fun SurfaceStyle.withoutAccent() =
        copy(accent = ColorSpec(), accentAlpha = null, night = night?.copy(accent = ColorSpec(), accentAlpha = null))
            // Two modes that only differed by it are one again.
            .let { style -> if (style.inMode(true) == style.inMode(false)) style.copy(night = null) else style }

    // Its general styles and the drawer a preset sets, without the accents.
    private fun StyleConfig.withoutAccents(): StyleConfig = copy(
        general = general.mapValues { (_, style) -> style.withoutAccent() },
        surfaces = surfaces.mapValues { (id, style) ->
            if (id == SurfaceId.DRAWER && isOwn(id)) style.withoutAccent() else style
        }
    )

    // A preset shows on the dock too, so it gets a background; the default
    // takes off again the one a preset gave it.
    private fun dockBackground(prefs: LauncherPrefs, preset: ColorPreset): DockBgStyle {
        val current = of(prefs)
        return when {
            preset.look != null -> prefs.dockBgStyle.takeIf { it != DockBgStyle.NONE } ?: DockBgStyle.ROUNDED
            current?.look != null && prefs.dockBgStyle == DockBgStyle.ROUNDED -> plain.dockBgStyle
            else -> prefs.dockBgStyle
        }
    }

    private fun off(stored: PaneGlass.Stored) = stored.copy(style = IconGlass.OFF)
}
