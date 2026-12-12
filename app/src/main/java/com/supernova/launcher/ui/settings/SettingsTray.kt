package com.supernova.launcher.ui.settings

import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.ColorUtils

// Nebula: the tinted tray that says "these rows belong to the row above",
// in one place for every way a row opens others: a switch's nested rows
// (SettingItem.nested), an Advanced accordion's rows, and the Icon labels
// card's own options. SettingsGroupDecoration draws it under list rows;
// a row that holds its options inside itself (the Label group) takes it
// as a background. Each level in is inset by SIDE_DP from the one around
// it and tinted further toward the accent.
object SettingsTray {

    const val SIDE_DP = 8
    const val GAP_DP = 8
    const val CORNER_DP = 14
    private const val TINT = 0.17f

    // The tray at level (1 the outermost) on a card of cardColor, tinted
    // toward accent.
    fun color(cardColor: Int, accent: Int, level: Int): Int = ColorUtils.blendARGB(cardColor, accent, TINT * level)

    // How many trays a row sits in: its own nesting, and one more while it
    // is one of an open accordion's rows.
    fun depth(nestLevel: Int, underAccordion: Boolean): Int = nestLevel + if (underAccordion) 1 else 0

    // A tray as a view's own background, rounded all round.
    fun background(color: Int, cornerPx: Float): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = cornerPx
    }
}
