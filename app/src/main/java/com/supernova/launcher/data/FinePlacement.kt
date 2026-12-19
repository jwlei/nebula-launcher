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

    // A nudge's steps per cell (WidgetUnits.FINE): a tap moves a hundredth
    // of a cell, a held arrow a quarter.
    const val STEPS = WidgetUnits.FINE
    private const val HUNDREDTHS = 100
    private const val QUARTERS = 4
    const val TAP = STEPS / HUNDREDTHS
    const val HOLD = STEPS / QUARTERS

    // The least of a widget's width, and of its height, that stays on the grid.
    private const val KEEP = 0.5f

    // Float slack in cells, far below a step (a 600th of a cell).
    private const val SLACK = 0.0001f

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
    // and inside the bounds. Worked out in whole steps, as a widget's place
    // and size are stored, so no number of taps drifts off them.
    fun nudged(rect: WorkspaceGeometry.CellRect, dx: Int, dy: Int, cols: Int, rows: Int): WorkspaceGeometry.CellRect {
        fun stepped(from: Float, to: Float, by: Int, count: Int): Pair<Float, Float> {
            val range = range(to - from, count)
            val least = ceil((range.start - SLACK) * STEPS).toInt()
            val most = floor((range.endInclusive + SLACK) * STEPS).toInt()
            val start = ((from * STEPS).roundToInt() + by).coerceIn(least, max(least, most))
            val size = ((to - from) * STEPS).roundToInt()
            return start / STEPS.toFloat() to (start + size) / STEPS.toFloat()
        }
        val (left, right) = stepped(rect.left, rect.right, dx, cols)
        val (top, bottom) = stepped(rect.top, rect.bottom, dy, rows)
        return WorkspaceGeometry.CellRect(left, top, right, bottom)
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
