package com.supernova.launcher.ui.theme

import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

// Nebula: an opacity a style sets on a colour (the text's, the accent's),
// laid over the colour's own: null leaves the colour as it is.
object SurfaceAlpha {

    private const val ALPHA_MAX = 255
    private const val ALPHA_SHIFT = 24

    fun apply(color: Int, alpha: Float?): Int {
        if (alpha == null) return color
        val own = color ushr ALPHA_SHIFT
        val combined = (own * alpha.coerceIn(0f, 1f)).roundToInt().coerceIn(0, ALPHA_MAX)
        return ColorUtils.setAlphaComponent(color, combined)
    }

    // The opacity to store for `percent`: none at full.
    fun of(percent: Int): Float? = (percent / PERCENT).takeIf { percent < PERCENT.toInt() }

    // The percent a stored opacity shows as.
    fun percent(alpha: Float?): Int = ((alpha ?: 1f) * PERCENT).roundToInt()

    private const val PERCENT = 100f
}
