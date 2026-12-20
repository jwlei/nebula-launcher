package com.supernova.launcher.onboarding

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.ui.theme.SampleAppColors
import kotlin.math.roundToInt

// Nebula: the pictures on the look step's tiles, out of OnboardingActivity:
// four small icons, two by two, on a plate that stands in for the wallpaper.
internal object LookSamples {

    private const val SIDE = 2
    private const val ICON_DP = 18
    private const val GAP_DP = 4
    private const val PAD_DP = 6
    private const val RADIUS_DP = 12
    private const val PLATE = 0x33FFFFFF
    private val COLORS =
        intArrayOf(SampleAppColors.GREEN, SampleAppColors.BLUE, SampleAppColors.AMBER, SampleAppColors.RED)
    private val MIXED = listOf(IconShape.CIRCLE, IconShape.FLOWER, IconShape.TEARDROP, IconShape.HEXAGON_ROUNDED)

    fun icons(context: Context, look: OnboardingChoices.Look): View =
        icons(context, List(SIDE * SIDE) { look.shape }, look.finish)

    // Shuffle's: a shape of each kind, over its short name.
    fun shuffle(context: Context): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(icons(context, MIXED, OnboardingChoices.Finish.ORIGINAL))
        addView(tileName(context, context.getString(R.string.onboarding_shuffle_short)), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = px(context, OnboardingTiles.GAP_DP) })
    }

    private fun icons(context: Context, shapes: List<IconShape>, finish: OnboardingChoices.Finish): View {
        val pad = px(context, PAD_DP)
        val plate = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = roundedPlate(PLATE, px(context, RADIUS_DP).toFloat())
        }
        repeat(SIDE) { row ->
            val line = LinearLayout(context)
            repeat(SIDE) { col ->
                val index = row * SIDE + col
                val swatch = ShapeSwatchView(context)
                swatch.shape = shapes[index]
                swatch.color = FinishSamples.color(finish, COLORS[index])
                val size = px(context, ICON_DP)
                line.addView(swatch, LinearLayout.LayoutParams(size, size).apply {
                    if (col > 0) marginStart = px(context, GAP_DP)
                })
            }
            plate.addView(line, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { if (row > 0) topMargin = px(context, GAP_DP) })
        }
        return FrameLayout(context).apply {
            addView(plate, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
            ))
        }
    }

    private fun px(context: Context, dp: Int): Int = (dp * context.resources.displayMetrics.density).roundToInt()
}

// How each icon finish looks on the first run's own tiles, which can't
// render a themed icon or the wallpaper under glass.
internal object FinishSamples {

    // The look tiles' sample icons in a finish: the app colours as they
    // are, one tint for themed icons, or clear panes of glass.
    fun color(finish: OnboardingChoices.Finish, color: Int): Int = when (finish) {
        OnboardingChoices.Finish.ORIGINAL -> color
        OnboardingChoices.Finish.TINTED -> TINTED_SAMPLE
        OnboardingChoices.Finish.GLASS -> ColorUtils.setAlphaComponent(Color.WHITE, GLASS_ALPHA)
        OnboardingChoices.Finish.BLURRED -> ColorUtils.setAlphaComponent(Color.WHITE, BLURRED_ALPHA)
    }

    private const val TINTED_SAMPLE = 0xFF3A4458.toInt()
    private const val GLASS_ALPHA = 0x38
    private const val BLURRED_ALPHA = 0x70
}
