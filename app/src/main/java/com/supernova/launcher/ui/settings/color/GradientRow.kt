package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.widget.SwitchCompat
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.textSizeOf
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.GradientPick
import com.supernova.launcher.ui.theme.WallpaperGradient

// Nebula: the palette's Wallpaper gradients row (PaletteSwatches): a swatch
// for each of the wallpaper's gradients, drawn at the brightness set, and
// with one of them picked, a Brightness bar and a Flip switch for it, which
// onChange hears (live while the bar moves).
internal class GradientRow(private val context: Context) {

    var light = WallpaperGradient.LIGHT_DEFAULT
    var flip = false
    var onChange: (spec: ColorSpec, live: Boolean) -> Unit = { _, _ -> }

    private val count: Int get() = WallpaperGradient.count(context)

    fun swatches(
        isSelected: (ColorSpec) -> Boolean,
        onPick: (ColorSpec, Int) -> Unit
    ): List<PaletteSwatches.Swatch> = (0 until count).map { index ->
        val spec = spec(index)
        val ends = WallpaperGradient.ends(context, GradientPick(index, light, flip))
        val name = context.getString(R.string.color_wallpaper_gradient, index + 1)
        PaletteSwatches.Swatch(ends[0], name, { isSelected(spec) }, { onPick(spec, ends[0]) }, ends)
    }

    // The bar and the switch, or null with none of them picked.
    fun controls(isSelected: (ColorSpec) -> Boolean): View? {
        val picked = (0 until count).firstOrNull { isSelected(spec(it)) } ?: return null
        val min = WallpaperGradient.LIGHT_MIN
        val range = PickerRows.Range(R.string.color_gradient_brightness, WallpaperGradient.LIGHT_MAX - min, light - min)
        val label = { value: Int -> context.getString(R.string.opacity_percent, value + min) }
        val bar = PickerRows.seek(context, range, label) { value, live ->
            light = value + min
            onChange(spec(picked), live)
        }.view
        val switch = SwitchCompat(context).apply {
            setText(R.string.color_gradient_flip)
            setTextColor(context.getColor(R.color.textPrimary))
            textSizeOf(R.dimen.text_body)
            isChecked = flip
            setOnCheckedChangeListener { _, on ->
                flip = on
                onChange(spec(picked), false)
            }
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar)
            addView(switch, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = context.dp(GAP_DP) })
        }
    }

    private fun spec(index: Int) =
        ColorSpec(gradient = true, gradientIndex = index, gradientLight = light, gradientFlip = flip)

    private companion object {
        const val GAP_DP = 8
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
    }
}
