package com.supernova.launcher.ui.theme

// Nebula: the preset the theme was set from, whatever was changed of it
// since (ColorPresets.of says whether it is still worn as it was). None on a
// phone that never picked one; Nebula's own once that was picked
// (PlainLook.isPicked).
object ActingPreset {

    fun of(config: StyleConfig): ColorPreset? =
        if (config.preset == null) fromBefore(config) else ColorPreset.entries.find { it.name == config.preset }

    // One picked before its name was kept (StyleConfig.preset): told by its
    // general styles, while they stand.
    private fun fromBefore(config: StyleConfig): ColorPreset? = ColorPreset.entries.firstOrNull { preset ->
        val styles = preset.theme?.style ?: return@firstOrNull false
        listOf(styles, ColorPresets.recolored(styles))
            .any { it.general == config.general && it.material == config.material }
    }
}
