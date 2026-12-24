package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ViewSettingNestPillBinding
import com.supernova.launcher.ui.PressScale
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.NestPill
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

    // What the swatches and the drawer are drawn from: which gradient is
    // picked, if any, and its brightness and direction. They are made again
    // once it is another.
    fun look(isSelected: (ColorSpec) -> Boolean): List<Any?> = listOf(picked(isSelected), light, direction)

    private fun picked(isSelected: (ColorSpec) -> Boolean): Int? =
        (0 until count).firstOrNull { isSelected(spec(it)) }

    // The picked one's settings in a drawer, its header folding them to a
    // line and opening them again, the pill every fold in Settings has
    // saying which and how many (NestPill); null with none of them picked.
    // Picking a gradient opens it (open).
    fun drawer(
        isSelected: (ColorSpec) -> Boolean,
        rowOf: (List<PaletteSwatches.Swatch>) -> View,
        label: (Int) -> View
    ): View? {
        val settings = settings(isSelected, rowOf) ?: return null
        val pill = ViewSettingNestPillBinding.inflate(LayoutInflater.from(context))
        fun show() {
            settings.visibility = if (open) View.VISIBLE else View.GONE
            NestPill.bind(pill, View.VISIBLE, SETTINGS, open, context.getColor(R.color.textPrimary))
            pill.nestChevron.rotation = if (open) HALF_TURN else 0f
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(label(R.string.color_gradient_settings), LinearLayout.LayoutParams(0, WRAP, 1f))
            addView(pill.root, LinearLayout.LayoutParams(WRAP, context.dp(PILL_DP)))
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
        val picked = picked(isSelected) ?: return null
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
        private const val PILL_DP = 28

        // What the drawer holds: Brightness and Direction.
        private const val SETTINGS = 2
        private const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        private const val GAP_DP = 12
        private const val CARD_PAD_DP = 12
        private const val CARD_RADIUS_DP = 9
    }
}
