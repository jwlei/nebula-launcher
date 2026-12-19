package com.supernova.launcher.data

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Nebula: Fine positioning (ui/FinePositioning). A widget nudged in small
// steps may hang over the grid's edge, as far as the screen's, so a clock
// can sit above the first row; at least half its width and half its height
// stay on the grid, so it is never pushed off the page. One placed so is
// marked (LauncherItem.overhangs): fitting keeps it where it is, and the
// checks that place it ask about its part on the grid. All in cells.
object FinePlacement {

    // A nudge's steps per cell (WidgetUnits.FINE): a tap moves one, a held
    // arrow a quarter of a cell.
    const val STEPS = WidgetUnits.FINE
    const val TAP = 1
    const val HOLD = STEPS / 4

    // The least of a widget's width, and of its height, that stays on the grid.
    private const val KEEP = 0.5f

    // Float slack, far below a step.
    private const val SLACK = 0.001f

    // Wholly on the grid.
    fun inGrid(rect: WorkspaceGeometry.CellRect, cols: Int, rows: Int): Boolean =
        holds(rect.left, 0f..(cols - (rect.right - rect.left))) &&
            holds(rect.top, 0f..(rows - (rect.bottom - rect.top)))

    // Where a widget `size` cells across (or down) may start on `count`
    // cells, hanging over by up to half of it either side.
    fun range(size: Float, count: Int): ClosedFloatingPointRange<Float> {
        val over = size * KEEP
        return -over..max(-over, count - over)
    }

    // Inside the bounds Fine positioning keeps to.
    fun within(rect: WorkspaceGeometry.CellRect, cols: Int, rows: Int): Boolean =
        holds(rect.left, range(rect.right - rect.left, cols)) && holds(rect.top, range(rect.bottom - rect.top, rows))

    private fun holds(start: Float, range: ClosedFloatingPointRange<Float>): Boolean =
        start - range.start > -SLACK && range.endInclusive - start > -SLACK

    // The part of `rect` on the grid.
    fun onGrid(rect: WorkspaceGeometry.CellRect, cols: Int, rows: Int) = WorkspaceGeometry.CellRect(
        max(rect.left, 0f), max(rect.top, 0f), min(rect.right, cols.toFloat()), min(rect.bottom, rows.toFloat())
    )

    // WorkspaceGeometry.isAreaFree for `item` on `rect` of a `grid` of
    // (cols, rows). A widget that hangs over the edge keeps to the bounds
    // above, and the items in the way are looked for on its part on the
    // grid, where any can be.
    fun isFree(
        model: LauncherModel,
        item: LauncherItem,
        rect: WorkspaceGeometry.CellRect,
        grid: Pair<Int, Int>,
        excludeIds: Set<String>
    ): Boolean = free(model, item, rect, grid, excludeIds to false)

    // isFree for a placement the user asked for: over other items too
    // while Overlap when placing is on (WorkspaceGeometry.allowPlacementOverlap).
    fun hasRoom(
        model: LauncherModel,
        item: LauncherItem,
        rect: WorkspaceGeometry.CellRect,
        grid: Pair<Int, Int>,
        excludeIds: Set<String>
    ): Boolean = free(model, item, rect, grid, excludeIds to WorkspaceGeometry.allowPlacementOverlap)

    // exclude: the ids to leave out, and whether to leave out every item.
    private fun free(
        model: LauncherModel,
        item: LauncherItem,
        rect: WorkspaceGeometry.CellRect,
        grid: Pair<Int, Int>,
        exclude: Pair<Set<String>, Boolean>
    ): Boolean {
        val (cols, rows) = grid
        val area = if (item.overhangs) onGrid(rect, cols, rows) else rect
        return (!item.overhangs || within(rect, cols, rows)) &&
            WorkspaceGeometry.isAreaFree(model, item.page, area, cols, rows, exclude.first, exclude.second)
    }

    // `rect` moved `dx` and `dy` steps, its size kept, its start on a step
    // and inside the bounds.
    fun nudged(rect: WorkspaceGeometry.CellRect, dx: Int, dy: Int, cols: Int, rows: Int): WorkspaceGeometry.CellRect {
        fun stepped(start: Float, by: Int, range: ClosedFloatingPointRange<Float>): Float {
            val least = ceil(range.start * STEPS - SLACK).toInt()
            val most = floor(range.endInclusive * STEPS + SLACK).toInt()
            return ((start * STEPS).roundToInt() + by).coerceIn(least, max(least, most)) / STEPS.toFloat()
        }
        val width = rect.right - rect.left
        val height = rect.bottom - rect.top
        val left = stepped(rect.left, dx, range(width, cols))
        val top = stepped(rect.top, dy, range(height, rows))
        return WorkspaceGeometry.CellRect(left, top, left + width, top + height)
    }

    // As far as `dx` and `dy` steps take the widget, one way at a time:
    // the farthest place up to them that keeps to the bounds and clear of
    // other items, those already under it aside (as a resize). `rect` when
    // there is none.
    fun nudge(
        model: LauncherModel,
        item: LauncherItem,
        rect: WorkspaceGeometry.CellRect,
        by: Pair<Int, Int>,
        grid: Pair<Int, Int>
    ): WorkspaceGeometry.CellRect {
        val (cols, rows) = grid
        val (dx, dy) = by
        val under = WorkspaceGeometry.idsOverlapping(
            model, item.page, WorkspaceGeometry.itemRect(item, cols, rows), cols, rows
        ) + item.id
        val placed = item.copy(overhangs = true)
        val most = max(kotlin.math.abs(dx), kotlin.math.abs(dy))
        return (most downTo 1).asSequence()
            .map { n -> nudged(rect, dx.coerceIn(-n, n), dy.coerceIn(-n, n), cols, rows) }
            .firstOrNull { it != rect && hasRoom(model, placed, it, grid, under) }
            ?: rect
    }
}
