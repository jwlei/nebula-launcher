package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.SearchBarConfig

// Nebula: Default, the one preset with no file (ColorPreset.DEFAULT): what
// it writes over the reset (ColorPresets.writes), and its styles.
internal object PlainLook {

    private val plain = LauncherPrefs()

    // Default: no style for any kind of surface, no glass, and the dock's
    // background taken off again if a preset gave it one.
    fun writes(prefs: LauncherPrefs): List<PrefWrite<*>> {
        val bars = ColorReset.withoutTheme(SearchBarConfig.decode(prefs.searchBarConfig))
        val unglazed = bars.copy(
            desktop = bars.desktop.withGlass(off(bars.desktop.glassStored)),
            drawer = bars.drawer.withGlass(off(bars.drawer.glassStored))
        )
        // The preset worn last, changed since or not: its dock goes with it.
        val fromPreset = ActingPreset.of(StyleConfig.decode(prefs.styleConfig))?.theme != null
        val dock = prefs.dockBgStyle.takeUnless { fromPreset && it == DockBgStyle.ROUNDED }
        return listOf(
            PrefWrite(Pref.styleConfig, styles(StyleConfig.decode(prefs.styleConfig).withoutColors()).encode()),
            PrefWrite(Pref.searchBarConfig, unglazed.encode()),
            PrefWrite(Pref.folderGlass, IconGlass.OFF),
            PrefWrite(Pref.drawerBgBlur, plain.drawerBgBlur),
            PrefWrite(Pref.dockBgStyle, dock ?: plain.dockBgStyle),
            PrefWrite(Pref.homeBgBlur, plain.homeBgBlur),
            PrefWrite(Pref.drawerBgOpacity, plain.drawerBgOpacity)
        ) + GlassPrefs.iconWrites(off(GlassPrefs.iconStored(prefs)))
    }

    // No general style, and no surface with one of its own, but for the
    // folder's corners and the first run's tinted bars, which are no theme.
    fun styles(config: StyleConfig): StyleConfig {
        val kept = config.surfaces.mapNotNull { (id, style) ->
            when {
                !ThemeDefaults.isThemed(id) || style in ThemedColors.TINTED_BARS -> id to style
                style.cornerRadii != null -> id to SurfaceStyle(cornerRadii = style.cornerRadii)
                else -> null
            }
        }
        return config.copy(
            surfaces = kept.toMap(), general = emptyMap(), own = null,
            material = false, over = emptyMap(), folderIconOver = null, generalOver = emptyMap(),
            sameAs = emptyMap(), preset = null
        )
    }

    // Whether the surfaces wear it.
    fun isWorn(config: StyleConfig): Boolean = !config.material &&
        SurfaceId.entries.filter(ThemeDefaults::isThemed).all { id ->
            val worn = config.effective(id).copy(cornerRadii = null)
            worn.isEmpty() || worn in ThemedColors.TINTED_BARS
        }

    private fun off(stored: PaneGlass.Stored) = stored.copy(style = IconGlass.OFF)
}
