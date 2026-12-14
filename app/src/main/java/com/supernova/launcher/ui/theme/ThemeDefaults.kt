package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.backdrop.BackdropStrength

// Nebula: what Default means for a surface's or a kind's look: as the preset
// picked last has it (ActingPreset), or with none set, Nebula's own. Changes
// made since, on the Theme page or a surface's, don't move it. The colour
// sheet's Default and a row's reset all read it here.
object ThemeDefaults {

    private val plain = LauncherPrefs()

    private val presets: Map<ColorPreset, LauncherPrefs> by lazy {
        ColorPreset.entries.associateWith { LauncherPreferences.applied(plain, ColorPresets.writes(plain, it)) }
    }

    // A surface's colours, opacity and border; none for one no theme colours
    // (the home screen's tint, Settings).
    fun style(config: StyleConfig, id: SurfaceId): SurfaceStyle =
        if (isThemed(id)) MaterialOverrides.worn(styles(config), id) else SurfaceStyle()

    // A kind's general style, blank for none.
    fun general(config: StyleConfig, group: SurfaceGroup): SurfaceStyle = styles(config).generalFor(group)

    // In tenths of a dp; kept apart from the style for most (BackdropStrength).
    fun blur(config: StyleConfig, id: SurfaceId): Int =
        BackdropStrength.of((ActingPreset.of(config)?.let(presets::get) ?: plain), id)

    // Whether the preset gives the surface a style apart from its kind's: a
    // drawer more solid than its dock.
    fun isOwn(config: StyleConfig, id: SurfaceId): Boolean = isThemed(id) && styles(config).isOwn(id)

    // fresh with the surfaces as Default has them, for the rows that read a
    // style (RowReset.default).
    fun onto(now: LauncherPrefs, fresh: LauncherPrefs): LauncherPrefs =
        fresh.copy(styleConfig = styles(StyleConfig.decode(now.styleConfig)).encode())

    private fun styles(config: StyleConfig): StyleConfig {
        val preset = ActingPreset.of(config)?.let(presets::get) ?: plain
        val styles = StyleConfig.decode(preset.styleConfig)
        // Another accent picked over the preset isn't undone by Default.
        val colored = if (config.general.values.any(::hasAccent)) styles else ColorPresets.recolored(styles)
        return colored.copy(material = config.material)
    }

    private fun hasAccent(style: SurfaceStyle): Boolean =
        !style.accent.isDefault || style.night?.accent?.isDefault == false

    // Whether a theme colours it: not the home screen's tint, nor Settings.
    fun isThemed(id: SurfaceId): Boolean = SurfaceGroup.of(id.follows ?: id) != null
}
