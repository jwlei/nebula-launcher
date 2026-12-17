package com.supernova.launcher.ui.theme

import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: the ready-made looks, offered on the Theme page and in the first
// run. Each but Default is a theme file bundled in the app (PresetFiles:
// resources/presets/<file>.json), so a look is curated by saving it on a
// phone through My themes and replacing its file. How a preset is worn,
// taken off and told from the user's own choices is ColorPresets'. An
// entry's name is kept in the settings (StyleConfig.preset), so it stays
// as it is; its label and its file may change.
enum class ColorPreset(@StringRes val label: Int, internal val file: String?) {
    // Nebula as installed: no file, every colour as a fresh install has it.
    DEFAULT(R.string.option_default, null),
    PURE_BLACK(R.string.preset_pure_black, "pure_black"),
    BLACK_GRAPHITE(R.string.preset_black_graphite, "black_graphite"),
    MATERIAL_SOLID(R.string.preset_material_solid, "material_solid"),
    MATERIAL_TONAL(R.string.preset_material_tonal, "material_tonal"),
    DEEP_SPACE(R.string.preset_deep_space, "deep_space"),
    MATERIAL_HAZE(R.string.preset_material_haze, "material_haze"),
    CLEAR_GLASS(R.string.preset_clear_glass, "clear_glass"),
    SMOKED_GLASS(R.string.preset_smoked_glass, "smoked_glass"),
    WHITE_FROST(R.string.preset_white_frost, "white_frost"),
    SOFT_BLUR(R.string.preset_soft_blur, "soft_blur"),
    HIGH_CONTRAST(R.string.preset_high_contrast, "high_contrast");

    // The look it puts on, read once; null for Nebula's own.
    internal val theme: ThemeFile? by lazy { file?.let(PresetFiles::read) }
}
