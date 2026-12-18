package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.ui.PressScale
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.textSizeOf
import com.supernova.launcher.ui.theme.GradientDirection
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.GradientPick
import com.supernova.launcher.ui.theme.WallpaperFamilies
import com.supernova.launcher.ui.theme.WallpaperGradient

// Nebula: the wallpaper gradients in the palette's Wallpaper drawer
// (PaletteSwatches): a swatch for each, drawn at the brightness and in the
// direction set, and with one of them picked, its settings: a Brightness bar
// and a Direction row (the picked gradient once per direction), which
// onChange hears (live while the bar moves).
internal class GradientRow(private val context: Context) {

    var light = WallpaperGradient.LIGHT_DEFAULT
    var direction = GradientDirection.DEFAULT
    var onChange: (spec: ColorSpec, live: Boolean) -> Unit = { _, _ -> }

    private val count: Int get() = WallpaperGradient.count(context)

    // Those at the places given, each named by its colours for a screen
    // reader. Those that look alike are one swatch (the first), picked
    // while any of them is.
    fun swatches(
        places: List<Int>,
        isSelected: (ColorSpec) -> Boolean,
        onPick: (ColorSpec, Int) -> Unit
    ): List<PaletteSwatches.Swatch> {
        val shown = places.filter { it < count }
        val drawn = shown.map { WallpaperGradient.ends(context, GradientPick(it, light)) }
        return WallpaperFamilies.alikeGroups(drawn).map { group ->
            val ends = drawn[group.first()]
            val specs = group.map { spec(shown[it]) }
            val name = ColorNames.gradient(context, ends[0], ends[1])
            PaletteSwatches.Swatch(
                ends[0], name, { specs.any(isSelected) }, { onPick(specs.first(), ends[0]) }, ends, direction
            )
        }
    }

    // The picked one's settings in a drawer, its header folding them to a
    // line and opening them again, a chevron saying which; null with none
    // of them picked. Picking a gradient opens it (open).
    fun drawer(
        isSelected: (ColorSpec) -> Boolean,
        rowOf: (List<PaletteSwatches.Swatch>) -> View,
        label: (Int) -> View
    ): View? {
        val settings = settings(isSelected, rowOf) ?: return null
        val chevron = ImageView(context).apply {
            setImageResource(R.drawable.ic_chevron_down)
            imageTintList = ColorStateList.valueOf(context.getColor(R.color.textSecondary))
        }
        fun show() {
            settings.visibility = if (open) View.VISIBLE else View.GONE
            chevron.rotation = if (open) HALF_TURN else 0f
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(label(R.string.color_gradient_settings), LinearLayout.LayoutParams(0, WRAP, 1f))
            addView(chevron, LinearLayout.LayoutParams(context.dp(CHEVRON_DP), context.dp(CHEVRON_DP)))
            isClickable = true
            background = PressScale.ripple(context.getColor(R.color.textSecondary), 0f)
            setOnClickListener {
                open = !open
                show()
            }
        }
        show()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(header)
            addView(settings)
        }
    }

    private fun settings(isSelected: (ColorSpec) -> Boolean, rowOf: (List<PaletteSwatches.Swatch>) -> View): View? {
        val picked = (0 until count).firstOrNull { isSelected(spec(it)) } ?: return null
        val min = WallpaperGradient.LIGHT_MIN
        val range = PickerRows.Range(R.string.color_gradient_brightness, WallpaperGradient.LIGHT_MAX - min, light - min)
        val label = { value: Int -> context.getString(R.string.opacity_percent, value + min) }
        val bar = PickerRows.seek(context, range, label) { value, live ->
            light = value + min
            onChange(spec(picked), live)
        }.view
        val ends = WallpaperGradient.ends(context, GradientPick(picked, light))
        val directions = GradientDirection.ALL.map { way ->
            PaletteSwatches.Swatch(
                ends[0], context.getString(R.string.color_gradient_direction_a11y, way),
                { way == direction },
                {
                    direction = way
                    onChange(spec(picked), false)
                },
                ends, way
            )
        }
        // On a card set off from the swatches.
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = context.dp(CARD_PAD_DP)
            setPadding(pad, pad, pad, pad)
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = context.dp(CARD_RADIUS_DP).toFloat()
                setStroke(context.dp(1), context.getColor(R.color.settingsDivider))
            }
            addView(bar)
            addView(TextView(context).apply {
                setText(R.string.color_gradient_direction)
                setTextColor(context.getColor(R.color.textPrimary))
                textSizeOf(R.dimen.text_body)
                setPadding(0, context.dp(GAP_DP), 0, 0)
            })
            addView(rowOf(directions))
        }
    }

    private fun spec(index: Int) =
        ColorSpec(gradient = true, gradientIndex = index, gradientLight = light, gradientAngle = direction)

    companion object {
        // The drawer open or folded, for every picker while the app runs.
        var open = true
        private const val HALF_TURN = 180f
        private const val CHEVRON_DP = 24
        private const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        private const val GAP_DP = 12
        private const val CARD_PAD_DP = 12
        private const val CARD_RADIUS_DP = 9
    }
}
