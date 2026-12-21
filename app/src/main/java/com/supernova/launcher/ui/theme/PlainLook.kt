package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefSpec
import com.supernova.launcher.data.PrefWrite

// Nebula: Nebula's own look (ColorPreset.DEFAULT). It is the launcher as
// installed, with no style on any surface, and over that what its file sets
// (resources/presets/nebula.json, a theme saved on a phone as the other
// presets' are): the kinds' general styles, opacities, glass and corners.
// It stays the one preset without a theme of its own (ColorPreset.theme),
// which is how the rest of the code tells it from a preset that brings its
// own colours: here is what it writes over the reset (ColorPresets.writes),
// and its styles.
internal object PlainLook {

    const val FILE = "nebula"

    // What it sets over a fresh install, read once.
    val theme: ThemeFile by lazy { PresetFiles.read(FILE) }

    // The settings it writes that Reset all colors doesn't: a theme carries
    // them too (ThemeFiles.specs).
    val specs: List<PrefSpec<*>> = listOf(Pref.folderGlass, Pref.dockBgStyle)

    // under: the settings once reset (ColorReset.toPlain). Its file's look,
    // but the surfaces' styles: those are the plain ones (styles), so a
    // folder's corners stay, with the file's general styles over them.
    // corners: whether the file's corners come too (ColorPresets.writes).
    fun writes(under: LauncherPrefs, corners: Boolean): List<PrefWrite<*>> {
        val own = styles(StyleConfig.decode(under.styleConfig).withoutColors())
        val worn = theme.copy(style = own.copy(general = theme.style.general))
        return ThemeFiles.writes(under, if (corners) worn else worn.copy(corners = null))
    }

    // Whether it was picked, rather than being what a phone starts with.
    // Picked, its search bars are its own and stay plain under Themed icons
    // (ThemedColors.barStyle); never picked, they match the icons as upstream
    // has them.
    fun isPicked(config: StyleConfig): Boolean = config.preset == ColorPreset.DEFAULT.name

    // No surface with a style of its own, but for the folder's corners and
    // the first run's tinted bars, which are no theme, and no general style:
    // writes puts its file's over these.
    // Its name is kept as a preset's is (StyleConfig.preset): isPicked.
    fun styles(config: StyleConfig): StyleConfig {
        val kept = config.surfaces.mapNotNull { (id, style) ->
            when {
                !ThemeDefaults.isThemed(id) || style in ThemedColors.TINTED_BARS -> id to style
                style.cornerRadii != null -> id to SurfaceStyle(cornerRadii = style.cornerRadii)
                else -> null
            }
        }
        // Only the tinted bars draw with a style of their own: null here
        // would make one of each surface stored, the folder whose corners
        // were set too, and Windows would stop reaching it.
        val own = kept.filter { (_, style) -> style in ThemedColors.TINTED_BARS }.map { it.first }.toSet()
        return config.copy(
            surfaces = kept.toMap(), general = emptyMap(), own = own,
            material = false, over = emptyMap(), folderIconOver = null, generalOver = emptyMap(),
            sameAs = emptyMap(), kept = emptySet(), preset = ColorPreset.DEFAULT.name
        )
    }

    // Whether the surfaces wear it: with its file's general styles, as a
    // pick and the first run write them. The launcher with no style at all
    // (a phone from before the presets) is not it: the tile would say "In
    // use" over a look it doesn't show, and picking it changes that look.
    fun isWorn(config: StyleConfig): Boolean {
        val bare = config.copy(general = emptyMap())
        val files = config.general == theme.style.general
        return files && !bare.material && SurfaceId.entries.filter(ThemeDefaults::isThemed).all { id ->
            val worn = bare.effective(id).copy(cornerRadii = null)
            worn.isEmpty() || worn in ThemedColors.TINTED_BARS
        }
    }
}
