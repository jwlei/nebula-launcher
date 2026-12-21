package com.supernova.launcher.data

import kotlin.math.roundToInt

// Nebula: how Fine positioning's panel reads a widget's place out
// (FinePositionPanel), in hundredths of a cell. Pure, for tests.
object FineReadout {

    // Where `at` (in cells) reads: its steps (FinePlacement.STEPS) rounded
    // half up to a tap's, in whole steps, so each tap changes it by exactly
    // one, also where a widget sits between hundredths (on an eighth, say).
    fun hundredths(at: Float): Int =
        Math.floorDiv((at * FinePlacement.STEPS).roundToInt() + FinePlacement.TAP / 2, FinePlacement.TAP)
}
