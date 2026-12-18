package com.supernova.launcher.ui.theme

import kotlin.math.pow
import kotlin.math.roundToInt

// Nebula: WCAG's contrast ratio (1 to 21) and what it is worked out from,
// on plain ARGB ints, so the rules that use it run in a unit test.
// (Contrast works in tones instead, for text.)
object ContrastRatio {

    // The ratio between two opaque colours, their alpha ignored.
    fun of(a: Int, b: Int): Double = between(luminance(a), luminance(b))

    // The ratio between two relative luminances.
    fun between(a: Double, b: Double): Double = (maxOf(a, b) + FLARE) / (minOf(a, b) + FLARE)

    // Relative luminance, 0 black to 1 white, its alpha ignored.
    fun luminance(argb: Int): Double =
        RED_WEIGHT * linear(argb shr RED_SHIFT and CHANNEL) +
            GREEN_WEIGHT * linear(argb shr GREEN_SHIFT and CHANNEL) +
            BLUE_WEIGHT * linear(argb and CHANNEL)

    // top at its alpha over an opaque under, opaque.
    fun over(top: Int, under: Int): Int {
        val share = (top ushr ALPHA_SHIFT) / CHANNEL.toFloat()
        fun channel(shift: Int): Int {
            val from = under shr shift and CHANNEL
            val to = top shr shift and CHANNEL
            return (from + (to - from) * share).roundToInt() shl shift
        }
        return OPAQUE or channel(RED_SHIFT) or channel(GREEN_SHIFT) or channel(0)
    }

    private fun linear(channel: Int): Double {
        val v = channel / CHANNEL.toDouble()
        return if (v <= SRGB_KNEE) v / SRGB_SLOPE else ((v + SRGB_OFFSET) / (1 + SRGB_OFFSET)).pow(SRGB_GAMMA)
    }

    private const val ALPHA_SHIFT = 24
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val CHANNEL = 0xFF
    private const val OPAQUE = 0xFF shl ALPHA_SHIFT
    private const val RED_WEIGHT = 0.2126
    private const val GREEN_WEIGHT = 0.7152
    private const val BLUE_WEIGHT = 0.0722
    private const val SRGB_KNEE = 0.04045
    private const val SRGB_SLOPE = 12.92
    private const val SRGB_OFFSET = 0.055
    private const val SRGB_GAMMA = 2.4
    private const val FLARE = 0.05
}
