package com.supernova.launcher.ui.theme

import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: the ready-made looks, offered on the Theme page and in the first
// run. Each but Default is a theme file bundled in the app (PresetFiles:
// resources/presets/<file>.json), so a look is curated by saving it on a
// phone through My themes and replacing its file. How a preset is worn,
// taken off and told from the user's own choices is ColorPresets'. An
// entry's name is kept in the settings (StyleConfig.preset), so it stays
// as it is; its label and its file may change. One taken out reads as
// Custom (ActingPreset).
enum class ColorPreset(@StringRes val label: Int, internal val file: String?) {
    // Nebula as installed: no file, every colour as a fresh install has it.
    DEFAULT(R.string.preset_nebula, null),
    // The everyday one.
    SOFT_BLUR(R.string.preset_clear_blur, "soft_blur"),
    MATERIAL_SOLID(R.string.preset_material_solid, "material_solid"),
    MATERIAL_HAZE(R.string.preset_material_blur, "material_haze"),
    BLACK_GRAPHITE(R.string.preset_black_graphite, "black_graphite"),
    // The same black and graphite, see-through and frosted.
    GRAPHITE_GLASS(R.string.preset_graphite_glass, "graphite_glass"),
    CLEAR_GLASS(R.string.preset_clear_glass, "clear_glass");

    // The look it puts on, read once; null for Nebula's own.
    internal val theme: ThemeFile? by lazy { file?.let(PresetFiles::read) }
}
