package com.supernova.launcher.ui

import com.supernova.launcher.data.WidgetUnits
import com.supernova.launcher.data.WorkspaceGeometry
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// Nebula: the measures of the drag grid: its dots, its step lines and the
// frame, a rounded rect a little inside the cells it marks, which follows the
// cell's shorter side on a grid of small ones. In pixels but for `density`
// and what is named otherwise. Pure, for tests.
object GridShape {

    // How far from the finger a dot is down to the faintest, in cell
    // diagonals, and how faint that is: every dot of the page is seen.
    const val REACH_DIAGONALS = 3f
    const val FLOOR = 0.4f

    private const val DOT_DP = 6f
    private const val FAR_DOT_DP = 5f
    private const val CORNER_TOLERANCE = 0.01f

    private const val INSET_DP = 3f
    private const val INSET_PART = 0.06f
    private const val RADIUS_DP = 14f
    private const val RADIUS_PART = 0.24f

    // Step lines closer than this only grey the page.
    private const val LEAST_STEP_DP = 4f

    // How strong a dot is, 0 to 1, `distance` from the finger. lit: on a
    // corner of where the item lands (isCorner).
    fun strength(distance: Float, reach: Float, lit: Boolean): Float =
        if (lit) 1f else max(FLOOR, 1f - distance / reach)

    // Whether the grid's corner col, row is one of rect's four. One that lies
    // between cells has none there.
    fun isCorner(rect: WorkspaceGeometry.CellRect, col: Int, row: Int): Boolean {
        fun on(edge: Float, line: Int) = abs(edge - line) < CORNER_TOLERANCE
        return (on(rect.left, col) || on(rect.right, col)) && (on(rect.top, row) || on(rect.bottom, row))
    }

    // The handle of a resize that moves these edges of rect, or the corner
    // between two of them, in cells.
    fun handle(rect: WorkspaceGeometry.CellRect, edges: Set<AlignmentGuides.Edge>): Pair<Float, Float> {
        val x = when {
            AlignmentGuides.Edge.LEFT in edges -> rect.left
            AlignmentGuides.Edge.RIGHT in edges -> rect.right
            else -> (rect.left + rect.right) / 2f
        }
        val y = when {
            AlignmentGuides.Edge.TOP in edges -> rect.top
            AlignmentGuides.Edge.BOTTOM in edges -> rect.bottom
            else -> (rect.top + rect.bottom) / 2f
        }
        return x to y
    }

    fun dotSizeDp(strength: Float): Float =
        FAR_DOT_DP + (DOT_DP - FAR_DOT_DP) * ((strength - FLOOR) / (1f - FLOOR)).coerceIn(0f, 1f)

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
    val inset: Float = GridShape.inset(cellWidth, cellHeight, density)
    val radius: Float = GridShape.radius(cellWidth, cellHeight, density)
    val right: Float get() = left + cols * cellWidth
    val bottom: Float get() = top + rows * cellHeight

    fun x(cells: Float): Float = left + cells * cellWidth
    fun y(cells: Float): Float = top + cells * cellHeight

    // One line for every part of a cell, and the cells' own edges with them,
    // each from one side of the grid to the other: the two ends of each, as
    // Canvas.drawLines takes them. None where an item moves in whole cells.
    fun stepLines(partsX: Int, partsY: Int): FloatArray {
        if (partsX <= 1 && partsY <= 1) return FloatArray(0)
        val across = (0..cols * partsX).map { x(it / partsX.toFloat()) }
        val down = (0..rows * partsY).map { y(it / partsY.toFloat()) }
        return (across.flatMap { listOf(it, top, it, bottom) } + down.flatMap { listOf(left, it, right, it) })
            .toFloatArray()
    }
}
