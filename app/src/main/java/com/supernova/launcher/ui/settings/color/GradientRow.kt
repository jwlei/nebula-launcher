package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.GradientPick
import com.supernova.launcher.ui.theme.WallpaperGradient

// Nebula: the palette's Wallpaper gradients row (PaletteSwatches): a swatch
// for each of the wallpaper's gradients, drawn at the brightness set, and
// with one of them picked, a Brightness bar for it, which onLight hears
// (live while it moves).
internal class GradientRow(private val context: Context) {

    var light = WallpaperGradient.LIGHT_DEFAULT
    var onLight: (spec: ColorSpec, live: Boolean) -> Unit = { _, _ -> }

    private val count: Int get() = WallpaperGradient.count(context)

    fun swatches(
        isSelected: (ColorSpec) -> Boolean,
        onPick: (ColorSpec, Int) -> Unit
    ): List<PaletteSwatches.Swatch> = (0 until count).map { index ->
        val spec = spec(index)
        val ends = WallpaperGradient.ends(context, GradientPick(index, light))
        val name = context.getString(R.string.color_wallpaper_gradient, index + 1)
        PaletteSwatches.Swatch(ends[0], name, { isSelected(spec) }, { onPick(spec, ends[0]) }, ends)
    }

    // The bar, or null with none of them picked.
    fun brightness(isSelected: (ColorSpec) -> Boolean): View? {
        val picked = (0 until count).firstOrNull { isSelected(spec(it)) } ?: return null
        val min = WallpaperGradient.LIGHT_MIN
        val range = PickerRows.Range(R.string.color_gradient_brightness, WallpaperGradient.LIGHT_MAX - min, light - min)
        val label = { value: Int -> context.getString(R.string.opacity_percent, value + min) }
        return PickerRows.seek(context, range, label) { value, live ->
            light = value + min
            onLight(spec(picked), live)
        }.view
    }

    private fun spec(index: Int) = ColorSpec(gradient = true, gradientIndex = index, gradientLight = light)
}
