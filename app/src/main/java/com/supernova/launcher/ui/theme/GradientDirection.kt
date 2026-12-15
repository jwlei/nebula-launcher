package com.supernova.launcher.ui.theme

import android.graphics.drawable.GradientDrawable

// Nebula: the ways a wallpaper gradient can run, dark end to light, in
// degrees counter-clockwise from rightward, an eighth of a turn apart: 45 is
// the lower left to the upper right, where they all ran before the direction
// could be picked (GradientPick.angle).
object GradientDirection {
    private const val STEP = 45
    private const val TURN = 360
    const val DEFAULT = STEP

    val ALL: List<Int> = (0 until TURN step STEP).toList()

    // As a GradientDrawable lays it, in the order of ALL.
    private val ORIENTATIONS = listOf(
        GradientDrawable.Orientation.LEFT_RIGHT, GradientDrawable.Orientation.BL_TR,
        GradientDrawable.Orientation.BOTTOM_TOP, GradientDrawable.Orientation.BR_TL,
        GradientDrawable.Orientation.RIGHT_LEFT, GradientDrawable.Orientation.TR_BL,
        GradientDrawable.Orientation.TOP_BOTTOM, GradientDrawable.Orientation.TL_BR
    )

    // Which way along x and up the screen each runs, in the order of ALL.
    private val ACROSS = listOf(1, 1, 0, -1, -1, -1, 0, 1)
    private val UP = listOf(0, 1, 1, 1, 0, -1, -1, -1)

    private fun place(direction: Int): Int = direction.mod(TURN) / STEP

    fun orientation(direction: Int): GradientDrawable.Orientation = ORIENTATIONS[place(direction)]

    // Where a gradient starts and ends, as a shader takes them (y downward).
    data class Line(val x0: Float, val y0: Float, val x1: Float, val y1: Float)

    // In a w by h box, as orientation lays it.
    fun line(direction: Int, w: Float, h: Float): Line {
        fun ends(sign: Int, size: Float) = when (sign) {
            1 -> 0f to size
            -1 -> size to 0f
            else -> size / 2 to size / 2
        }
        val (x0, x1) = ends(ACROSS[place(direction)], w)
        val (y0, y1) = ends(-UP[place(direction)], h)
        return Line(x0, y0, x1, y1)
    }
}
