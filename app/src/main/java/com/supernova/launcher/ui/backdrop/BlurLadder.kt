package com.supernova.launcher.ui.backdrop

import com.supernova.launcher.data.Pref

// Nebula: the few blurs a picture is kept at, its rungs, and how a strength
// is drawn from them: the two nearest, one over the other. Every strength
// then looks a little different from the next, and moving between them
// blurs nothing anew. Blurring at each strength itself could only move by
// whole pixels of the small picture: 1% to 6% came out the same. Pure, for
// tests.
object BlurLadder {

    // A rung: how far the picture is shrunk first (a wide blur needs no
    // detail, and costs less small), and the radius in the shrunk one's
    // pixels.
    data class BlurSize(val shrink: Int, val radius: Int) {
        // The radius in the picture's own pixels.
        val reach: Int get() = shrink * radius
    }

    // under, with over drawn on it at share (0 to 1). under null is the
    // picture as taken; over null, under alone.
    data class Mix(val under: BlurSize?, val over: BlurSize?, val share: Float)

    // The last is past the widest blur on the densest screens.
    @Suppress("MagicNumber")
    private val REACHES = intArrayOf(1, 2, 3, 4, 6, 8, 12, 16, 24, 32, 48)
    private const val MAX_SHRINK = 4
    // The radius a shrink aims for: smaller, and a stretched pixel shows as
    // a block.
    private const val PIXELS_PER_SHRINK = 3

    private val rungs = REACHES.map { reach ->
        val shrink = (reach / PIXELS_PER_SHRINK).coerceIn(1, MAX_SHRINK)
        BlurSize(shrink, reach / shrink)
    }

    // How far a strength (0 to Pref.BG_BLUR_MAX) blurs, in the picture's
    // pixels: it is 1/CAPTURE_SCALE of the screen.
    private fun reach(strength: Int, density: Float): Float =
        density * Pref.BG_BLUR_MAX_DP * strength.coerceIn(0, Pref.BG_BLUR_MAX) / Pref.BG_BLUR_MAX /
            Backdrop.CAPTURE_SCALE

    fun mix(strength: Int, density: Float): Mix {
        val reach = reach(strength, density)
        val over = rungs.firstOrNull { it.reach >= reach } ?: return Mix(rungs.last(), null, 0f)
        val under = rungs.lastOrNull { it.reach < reach }
        val from = under?.reach ?: 0
        val share = (reach - from) / (over.reach - from)
        return when {
            share <= 0f -> Mix(null, null, 0f)
            share >= 1f -> Mix(over, null, 0f)
            else -> Mix(under, over, share)
        }
    }

    // The rungs a strength is drawn from.
    fun of(strength: Int, density: Float): List<BlurSize> =
        mix(strength, density).let { listOfNotNull(it.under, it.over) }

    // Every rung some strength is drawn from, the lightest first.
    fun all(density: Float): List<BlurSize> {
        val widest = reach(Pref.BG_BLUR_MAX, density)
        return rungs.take(rungs.count { it.reach < widest } + 1)
    }
}
