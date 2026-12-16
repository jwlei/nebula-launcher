package com.supernova.launcher.ui.settings.color

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.WallpaperFamilies

// Nebula (C2): a colour's everyday name, by its place round the colour
// wheel, for what a screen reader says of a wallpaper swatch ("Gradient:
// blue to teal") and for the Wallpaper section's groups.
internal object ColorNames {

    fun name(context: Context, color: Int): String = context.getString(nameRes(color))

    fun nameRes(color: Int): Int {
        if (WallpaperFamilies.isNeutral(color)) return R.string.color_name_grey
        val hue = WallpaperFamilies.hue(color)
        return HUES.firstOrNull { hue < it.first }?.second ?: R.string.color_name_red
    }

    // A gradient's name: its two ends', or one colour dark to light.
    fun gradient(context: Context, start: Int, end: Int): String {
        val from = name(context, start).lowercase()
        val to = name(context, end).lowercase()
        return if (from == to) {
            context.getString(R.string.color_gradient_shade_a11y, from)
        } else {
            context.getString(R.string.color_gradient_a11y, from, to)
        }
    }

    // The upper end of each name's slice of the wheel, in degrees.
    private const val RED_END = 15f
    private const val ORANGE_END = 45f
    private const val YELLOW_END = 70f
    private const val GREEN_END = 160f
    private const val TEAL_END = 200f
    private const val BLUE_END = 260f
    private const val PURPLE_END = 290f
    private const val PINK_END = 345f
    private val HUES = listOf(
        RED_END to R.string.color_name_red,
        ORANGE_END to R.string.color_name_orange,
        YELLOW_END to R.string.color_name_yellow,
        GREEN_END to R.string.color_name_green,
        TEAL_END to R.string.color_name_teal,
        BLUE_END to R.string.color_name_blue,
        PURPLE_END to R.string.color_name_purple,
        PINK_END to R.string.color_name_pink
    )
}
