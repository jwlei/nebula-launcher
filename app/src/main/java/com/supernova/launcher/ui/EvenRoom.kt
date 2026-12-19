package com.supernova.launcher.ui

import kotlin.math.abs

// Nebula: whether a widget has as much free room on one side of the page as
// on the other: left and right (centred across) or above and below (centred
// down). Asked of the target a fine move outlines (DragGridView, EvenMarks).
// In pixels; a gap may be below zero, where a widget hangs over the grid's
// edge (Fine positioning). Pure, for tests.
object EvenRoom {

    // How far apart the two gaps may be and still be the same, on screen.
    const val TOLERANCE_DP = 1f

    // `start..end` along `from..to`: the room before it is the room after.
    fun even(from: Float, to: Float, start: Float, end: Float, tolerancePx: Float): Boolean =
        abs((start - from) - (to - end)) <= tolerancePx
}
