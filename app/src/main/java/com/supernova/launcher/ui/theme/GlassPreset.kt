package com.supernova.launcher.ui.theme

import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: ready-made glass for a surface's background in the Theme sheet
// (StylePickerSheet): a colour, its opacity and the blur under it, set in
// one tap. Frosted, Clear and Smoked are the glass styles from upstream
// v0.3.5 (IconGlass, PaneGlass) as a surface draws them; Light glass is the
// bright, thin pane Android's own quick settings use. Blur is in the
// surfaces' unit, tenths of a dp (Pref.BG_BLUR_MAX is 100dp).
enum class GlassPreset(
    @StringRes val label: Int,
    val color: Int,
    val opacity: Int,
    val blur: Int
) {
    FROSTED(R.string.icon_glass_frosted, color = 0xEEF1F6, opacity = 45, blur = 400),
    CLEAR(R.string.icon_glass_clear, color = 0xFFFFFF, opacity = 8, blur = 160),
    LIGHT(R.string.glass_light, color = 0xFFFFFF, opacity = 20, blur = 600),
    SMOKED(R.string.icon_glass_smoked, color = 0x0C0E16, opacity = 50, blur = 300);

    // The colour as a style stores it (ColorSpec.fixed), opaque: the
    // opacity is kept apart from it.
    val fixed: String get() = String.format(java.util.Locale.ROOT, "#%06X", color)
}
