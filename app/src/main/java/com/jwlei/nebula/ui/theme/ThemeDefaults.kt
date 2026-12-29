package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.ui.backdrop.BackdropStrength

// Nebula: what Default means for a surface's or a kind's look: as the preset
// picked last has it (ActingPreset), or with none set, Nebula's own. Changes
// made since, on the Theme page or a surface's, don't move it. The colour
// sheet's Default and a row's reset all read it here.
object ThemeDefaults {

    private val plain = LauncherPrefs()

    // A surface's colours, opacity and border; none where it isn't themed.
    fun style(config: StyleConfig, id: SurfaceId): SurfaceStyle =
        if (isThemed(id)) MaterialOverrides.worn(styles(config), id) else SurfaceStyle()

    // A kind's general style, blank for none.
    fun general(config: StyleConfig, group: SurfaceGroup): SurfaceStyle =
        MaterialOverrides.editedGeneral(styles(config), group)

    // In tenths of a dp; kept apart from the style for most (BackdropStrength).
    fun blur(config: StyleConfig, id: SurfaceId): Int =
        BackdropStrength.of(ActingPreset.of(config)?.let(ColorPresets::onPlain) ?: plain, id)

    // Whether the preset gives the surface a style apart from its kind's: a
    // drawer more solid than its dock.
    fun isOwn(config: StyleConfig, id: SurfaceId): Boolean = isThemed(id) && styles(config).isOwn(id)

    // fresh with the surfaces as Default has them, for the rows that read a
    // style (RowReset.default).
    fun onto(now: LauncherPrefs, fresh: LauncherPrefs): LauncherPrefs =
        fresh.withColors { copy(styleConfig = styles(StyleConfig.decode(now.colors.styleConfig)).encode()) }

    private fun styles(config: StyleConfig): StyleConfig {
        val preset = ActingPreset.of(config)?.let(ColorPresets::onPlain) ?: plain
        val styles = StyleConfig.decode(preset.colors.styleConfig)
        // Another accent picked over the preset isn't undone by Default.
        val colored = if (config.general.values.any(::hasAccent)) styles else recolored(styles, config)
        return colored.copy(material = config.material)
    }

    // A preset can bring an accent for Settings alone, which its kinds don't tell:
    // still worn, no other was picked over that one.
    private fun recolored(styles: StyleConfig, now: StyleConfig): StyleConfig {
        val recolored = ColorPresets.recolored(styles)
        val kept = hasAccent(now.styleFor(SurfaceId.SETTINGS))
        return if (kept) recolored.with(SurfaceId.SETTINGS, styles.styleFor(SurfaceId.SETTINGS)) else recolored
    }

    private fun hasAccent(style: SurfaceStyle): Boolean =
        !style.accent.isDefault || style.night?.accent?.isDefault == false

    // Whether a theme colours it: not the home screen's tint, nor Settings.
    fun isThemed(id: SurfaceId): Boolean = SurfaceGroup.of(id.follows ?: id) != null
}
