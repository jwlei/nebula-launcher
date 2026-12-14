package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.backdrop.BackdropStrength

// Nebula: what Default means for a surface with Override theme on: how the
// theme would draw it, the preset worn and what was changed of it on the
// Theme page, not Nebula's own bare look. The colour sheet's Default, a
// row's reset and the switch's own start all read it here. A surface that
// no theme colours (the home screen's tint, Settings) has Nebula's.
object ThemeDefaults {

    private val plain = LauncherPrefs()

    // Colours, opacity and border.
    fun style(config: StyleConfig, id: SurfaceId): SurfaceStyle =
        if (isThemed(id)) MaterialOverrides.worn(followed(config, id), id) else SurfaceStyle()

    // In tenths of a dp; kept apart from the style for most (BackdropStrength).
    fun blur(prefs: LauncherPrefs, id: SurfaceId): Int {
        val config = StyleConfig.decode(prefs.styleConfig)
        val preset = ActingPreset.of(config)
        return when {
            id == SurfaceId.HOME -> preset?.homeBlur ?: plain.homeBgBlur
            // The one surface a preset sets the blur of by its pref.
            id == SurfaceId.DRAWER && preset?.look != null -> preset.look.blur
            else -> {
                val unset = BackdropStrength.with(prefs, id, BackdropStrength.own(plain, id))
                BackdropStrength.of(unset.copy(styleConfig = followed(config, id).encode()), id)
            }
        }
    }

    // Whether the theme itself gives the surface a style apart from its
    // kind's: a preset's drawer, more solid than its dock.
    fun isOwn(config: StyleConfig, id: SurfaceId): Boolean = isThemed(id) && followed(config, id).isOwn(id)

    // defaults with the surface styled as the theme has it, for the rows
    // that read its style (RowReset.default).
    fun onto(defaults: LauncherPrefs, now: LauncherPrefs, id: SurfaceId): LauncherPrefs {
        val theme = style(StyleConfig.decode(now.styleConfig), id)
        return defaults.copy(styleConfig = StyleConfig(own = setOf(id)).with(id, theme).encode())
    }

    // The config with the surface back on the theme.
    private fun followed(config: StyleConfig, id: SurfaceId): StyleConfig {
        val preset = if (id == SurfaceId.DRAWER) ActingPreset.styles(config) else null
        return preset ?: config.withOwn(id, false)
    }

    private fun isThemed(id: SurfaceId): Boolean = SurfaceGroup.of(id.follows ?: id) != null
}
