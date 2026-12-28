package com.supernova.launcher.ui

import com.supernova.launcher.data.WidgetUnits
import com.supernova.launcher.data.WorkspaceGeometry
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

// Nebula: the measures of the drag grid: its dots, its step lines and the
// frame, a rounded rect a little inside the cells it marks, which follows the
// cell's shorter side on a grid of small ones. In pixels but for `density`
// and what is named otherwise. Pure, for tests.
object GridShape {

    // How far from the finger a dot is down to the faintest, in cell
    // diagonals, and how faint that is: every dot is seen.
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
    // always a place the item can land on. 1 for the cell's edges alone, as
    // for Fine positioning's steps.
    fun lines(steps: Int, cell: Float, density: Float): Int {
        if (steps !in WidgetUnits.LEVELS) return 1
        return (steps downTo 1).first { it == 1 || steps % it == 0 && cell / it >= LEAST_STEP_DP * density }
    }
}

// Where the page's cells are in the drag grid's views, in their pixels.
// screen: the whole screen in the same pixels, which the dots and lines go on
// to at the cells' own pitch, past the grid's edge: behind the status bar, the
// dock and the page's margins.
data class GridLayout(
    val left: Float,
    val top: Float,
    val cellWidth: Float,
    val cellHeight: Float,
    val cols: Int,
    val rows: Int,
    val density: Float,
    val screen: AlignmentGuides.Box =
        AlignmentGuides.Box(left, top, left + cols * cellWidth, top + rows * cellHeight)
) {
    val inset: Float = GridShape.inset(cellWidth, cellHeight, density)
    val radius: Float = GridShape.radius(cellWidth, cellHeight, density)
    val right: Float get() = left + cols * cellWidth
    val bottom: Float get() = top + rows * cellHeight

    // The cell edges on the screen, counted from the grid's own first: those
    // before it are below 0.
    val dotCols: IntRange = across(1)
    val dotRows: IntRange = down(1)

    fun x(cells: Float): Float = left + cells * cellWidth
    fun y(cells: Float): Float = top + cells * cellHeight

    private fun across(parts: Int) = marks((screen.left - left) / cellWidth, (screen.right - left) / cellWidth, parts)

    private fun down(parts: Int) = marks((screen.top - top) / cellHeight, (screen.bottom - top) / cellHeight, parts)

    // The marks from one place to another, both in cells, `parts` to a cell.
    private fun marks(from: Float, to: Float, parts: Int): IntRange =
        ceil(from * parts - ON_EDGE).toInt()..floor(to * parts + ON_EDGE).toInt()

    // One line for every part of a cell, and the cells' own edges with them,
    // each from one side of the screen to the other: the two ends of each, as
    // Canvas.drawLines takes them.
    fun stepLines(partsX: Int, partsY: Int): FloatArray {
        val upright = across(partsX).map { x(it / partsX.toFloat()) }
        val level = down(partsY).map { y(it / partsY.toFloat()) }
        return (
            upright.flatMap { listOf(it, screen.top, it, screen.bottom) } +
                level.flatMap { listOf(screen.left, it, screen.right, it) }
            ).toFloatArray()
    }

    private companion object {
        // A mark this near the screen's edge is on it.
        const val ON_EDGE = 0.01f
    }
}
