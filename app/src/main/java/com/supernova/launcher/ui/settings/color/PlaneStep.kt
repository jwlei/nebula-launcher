package com.supernova.launcher.ui.settings.color

import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: the square's moves for a screen reader, which can't drag its knob:
// a tenth of the way at a time along saturation or brightness, offered as
// actions on the square (ColorPlaneView).
enum class PlaneStep(
    @StringRes val label: Int,
    private val saturationBy: Float,
    private val brightnessBy: Float
) {
    MORE_SATURATED(R.string.color_plane_more_saturated, STEP, 0f),
    LESS_SATURATED(R.string.color_plane_less_saturated, -STEP, 0f),
    BRIGHTER(R.string.color_plane_brighter, 0f, STEP),
    DARKER(R.string.color_plane_darker, 0f, -STEP);

    fun saturation(from: Float): Float = (from + saturationBy).coerceIn(0f, 1f)

    fun brightness(from: Float): Float = (from + brightnessBy).coerceIn(0f, 1f)
}

private const val STEP = 0.1f
