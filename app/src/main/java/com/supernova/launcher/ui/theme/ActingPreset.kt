package com.supernova.launcher.ui.theme

// Nebula: the preset the theme still is, whatever single surfaces were given
// over it (Override theme): its general styles stand. ColorPresets.of says
// whether all of it does. None for Nebula's own look, and once the Theme
// page changed a general style.
object ActingPreset {

    fun of(config: StyleConfig): ColorPreset? = ColorPreset.entries.firstOrNull { worn(config, it) != null }

    // That preset as it was put on: no surface given anything over it.
    fun styles(config: StyleConfig): StyleConfig? = ColorPreset.entries.firstNotNullOfOrNull { worn(config, it) }

    // With the accent it brought, or without, where another was picked.
    private fun worn(config: StyleConfig, preset: ColorPreset): StyleConfig? {
        if (preset.look == null) return null
        val styled = PresetStyles.styled(config, preset)
        return listOf(styled, ColorPresets.recolored(styled))
            .firstOrNull { it.general == config.general && it.material == config.material }
    }
}
