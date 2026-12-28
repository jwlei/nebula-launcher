package com.supernova.launcher.ui.settings

import kotlin.math.PI
import kotlin.math.cos

// Nebula: the pulses on a row the settings led to, slow enough to be followed
// to and more than one, so a glance elsewhere doesn't miss it.
internal object LandingPulse {
    const val TIMES = 3
    const val TOTAL_MS = 2100L

    // The page has come to rest by then.
    const val WAIT_MS = 200L

    // How strong the wash is, 0 to 1, with fraction of the time gone: from
    // nothing up and back to nothing, TIMES over.
    fun strength(fraction: Float): Float = ((1 - cos(2 * PI * TIMES * fraction)) / 2).toFloat()
}
