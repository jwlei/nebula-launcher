package com.supernova.launcher.ui.theme

import kotlin.math.sqrt

// Nebula: a ramp of the phone's palette with a step it forgot to recolour
// put right. OxygenOS leaves system_neutral2_900 at its stock navy while the
// rest of that ramp follows the wallpaper, and Material You draws the drawer
// and the dock at night with just that step. Pure, for tests.
object RampMend {

    private const val RED = 16
    private const val GREEN = 8
    private const val CHANNEL = 0xFF
    private const val OPAQUE = 0xFF shl 24

    // How far from grey a step must be to have a hue worth judging.
    private const val COLOURED = 8f
    // The least two hues may agree (a cosine): 60 degrees apart.
    private const val AGREES = 0.5f

    // ramp, in order of lightness either way, with each step whose hue is
    // none of its neighbours' as the blend of those two.
    fun mended(ramp: IntArray): IntArray = IntArray(ramp.size) { i ->
        val between = if (i in 1 until ramp.lastIndex) blend(ramp[i - 1], ramp[i + 1]) else ramp[i]
        if (strays(ramp[i], between)) between else ramp[i]
    }

    private fun strays(color: Int, between: Int): Boolean {
        val own = cast(color)
        val near = cast(between)
        val ownSize = size(own)
        if (ownSize < COLOURED) return false
        val dot = own.indices.sumOf { (own[it] * near[it]).toDouble() }.toFloat()
        return dot < AGREES * ownSize * size(near) || size(near) == 0f
    }

    private fun channels(color: Int) =
        intArrayOf(color shr RED and CHANNEL, color shr GREEN and CHANNEL, color and CHANNEL)

    // What a colour has over the grey as light as it.
    private fun cast(color: Int): FloatArray {
        val parts = channels(color)
        val grey = parts.average().toFloat()
        return FloatArray(parts.size) { parts[it] - grey }
    }

    private fun size(cast: FloatArray): Float = sqrt(cast.map { it * it }.sum())

    private fun blend(a: Int, b: Int): Int {
        val from = channels(a)
        val (r, g, blue) = channels(b).mapIndexed { i, part -> (part + from[i]) / 2 }
        return OPAQUE or (r shl RED) or (g shl GREEN) or blue
    }
}
