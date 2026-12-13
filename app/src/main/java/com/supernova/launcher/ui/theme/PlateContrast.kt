package com.supernova.launcher.ui.theme

import kotlin.math.abs

// Nebula: a plate on a panel of nearly its own colour (the theme gives menus
// and an opaque drawer the same white) takes a little of its text's, so it
// can be told from the panel. Pure, on ARGB ints, for a plain unit test.
object PlateContrast {

    fun standOut(plate: Int, text: Int, panel: Int): Int {
        if (CHANNELS.any { abs(channel(plate, it) - channel(panel, it)) >= APART }) return plate
        return CHANNELS.fold(plate and OPAQUE) { mixed, shift ->
            val from = channel(plate, shift)
            mixed or ((from + (channel(text, shift) - from) * TEXT_PERCENT / PERCENT) shl shift)
        }
    }

    private fun channel(color: Int, shift: Int): Int = color ushr shift and CHANNEL

    private const val GREEN = 8
    private const val RED = 16
    private val CHANNELS = intArrayOf(0, GREEN, RED)
    private const val CHANNEL = 0xFF
    private const val OPAQUE = 0xFF shl 24

    // As much of a channel apart is seen without looking for it.
    private const val APART = 24
    private const val TEXT_PERCENT = 12
    private const val PERCENT = 100
}
