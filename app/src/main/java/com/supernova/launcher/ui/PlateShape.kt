package com.supernova.launcher.ui

import com.supernova.launcher.data.WidgetUnits
import kotlin.math.min

// Nebula: the measures of the drag grid's plates and of the frame, which fits
// them: a rounded rect a little inside the cells it marks. Both follow the
// cell's shorter side, so a grid of 24 has plates and not dots. In pixels but
// for `density`. Pure, for tests.
object PlateShape {

    private const val INSET_DP = 3f
    private const val INSET_PART = 0.06f
    private const val RADIUS_DP = 14f
    private const val RADIUS_PART = 0.24f

    // Step lines closer than this only grey a plate.
    private const val LEAST_STEP_DP = 4f

    fun inset(cellWidth: Float, cellHeight: Float, density: Float): Float =
        min(INSET_DP * density, INSET_PART * min(cellWidth, cellHeight))

    fun radius(cellWidth: Float, cellHeight: Float, density: Float): Float =
        min(RADIUS_DP * density, RADIUS_PART * min(cellWidth, cellHeight))

    // How many parts the lines cut a cell of `cell` pixels into: every step,
    // or where those are too close, every second or third, so a line is
    // always a place the item can land on. 1 for none, as for Fine
    // positioning's steps (WidgetUnits.Steps.lines).
    fun lines(steps: Int, cell: Float, density: Float): Int {
        if (steps !in WidgetUnits.LEVELS) return 1
        return (steps downTo 1).first { it == 1 || steps % it == 0 && cell / it >= LEAST_STEP_DP * density }
    }
}

// Where the page's cells are in the drag grid's views, in their pixels.
data class GridLayout(
    val left: Float,
    val top: Float,
    val cellWidth: Float,
    val cellHeight: Float,
    val cols: Int,
    val rows: Int,
    val density: Float
) {
    val inset: Float = PlateShape.inset(cellWidth, cellHeight, density)
    val radius: Float = PlateShape.radius(cellWidth, cellHeight, density)
    val right: Float get() = left + cols * cellWidth
    val bottom: Float get() = top + rows * cellHeight

    fun x(cells: Float): Float = left + cells * cellWidth
    fun y(cells: Float): Float = top + cells * cellHeight
}
