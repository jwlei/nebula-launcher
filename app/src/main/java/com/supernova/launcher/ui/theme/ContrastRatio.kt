package com.supernova.launcher.ui.theme

import kotlin.math.pow
import kotlin.math.roundToInt

// Nebula: WCAG's contrast ratio (1 to 21), what it is worked out from and the
// rules that stand on it, on plain ARGB ints, so they run in a unit test.
// (Contrast works in tones instead, for text.)
object ContrastRatio {

    // As much as text needs to be made out: the large-text line.
    const val TEXT_MIN = 3.0

    // The ratio between two opaque colours, their alpha ignored.
    fun of(a: Int, b: Int): Double = between(luminance(a), luminance(b))

    // The ratio between two relative luminances.
    fun between(a: Double, b: Double): Double = (maxOf(a, b) + FLARE) / (minOf(a, b) + FLARE)

    // Relative luminance, 0 black to 1 white, its alpha ignored.
    fun luminance(argb: Int): Double =
        RED_WEIGHT * linear(argb shr RED_SHIFT and CHANNEL) +
            GREEN_WEIGHT * linear(argb shr GREEN_SHIFT and CHANNEL) +
            BLUE_WEIGHT * linear(argb and CHANNEL)

    // Whether a colour is a light one, its alpha ignored.
    fun isLight(argb: Int): Boolean = luminance(argb) > HALF

    // The ink where it reads on that colour, else dark or white, whichever
    // reads better there.
    fun readable(ink: Int, on: Int, dark: Int = BLACK): Int =
        if (of(ink, on) >= TEXT_MIN) ink else stronger(on, dark)

    // Dark or white, whichever stands further from that colour.
    fun stronger(on: Int, dark: Int = BLACK): Int = if (of(dark, on) >= of(WHITE, on)) dark else WHITE

    // top at its alpha over an opaque under, opaque.
    fun over(top: Int, under: Int): Int = mix(under, top, (top ushr ALPHA_SHIFT) / CHANNEL.toFloat())

    // from toward to by share, rounded and opaque, their alpha ignored
    // (ColorUtils.blendARGB truncates and mixes the alpha too).
    fun mix(from: Int, to: Int, share: Float): Int {
        fun channel(shift: Int): Int {
            val start = from shr shift and CHANNEL
            val end = to shr shift and CHANNEL
            return (start + (end - start) * share).roundToInt() shl shift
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
    private const val BLACK = OPAQUE
    private const val WHITE = -1
    private const val HALF = 0.5
    private const val RED_WEIGHT = 0.2126
    private const val GREEN_WEIGHT = 0.7152
    private const val BLUE_WEIGHT = 0.0722
    private const val SRGB_KNEE = 0.04045
    private const val SRGB_SLOPE = 12.92
    private const val SRGB_OFFSET = 0.055
    private const val SRGB_GAMMA = 2.4
    private const val FLARE = 0.05
}
