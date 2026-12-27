package com.supernova.launcher.data

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Nebula: what Fine positioning is for: a widget, or a stack, on a home page.
// One in the dock has no cells to be nudged across.
val LauncherItem.takesFinePositioning: Boolean
    get() = itemType == ItemType.WIDGET && container == ContainerType.WORKSPACE

// Nebula: Fine positioning (ui/FinePositioning), all in cells. A widget nudged
// in small steps may hang over the grid's edge, so a clock can sit above the
// first row. At least half its width and height stay on the grid, so it is
// never pushed off the page, except upwards, where it may go on to the top of
// the screen, behind the status bar.
// One placed so is marked (LauncherItem.overhangs): fitting keeps it where it
// is, and the checks that place it ask about its part on the grid.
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

    // The furthest above the first row a screen's top is taken to be, in cells.
    const val TOP_REACH = 1f

    // Float slack in cells, far below a step (a 600th of a cell).
    private const val SLACK = 0.0001f

    fun inGrid(rect: WorkspaceGeometry.CellRect, cols: Int, rows: Int): Boolean =
        holds(rect.left, 0f..(cols - (rect.right - rect.left))) &&
            holds(rect.top, 0f..(rows - (rect.bottom - rect.top)))

    // Where a widget `size` cells across (or down) may start on `count` cells,
    // up to half of it hanging over either side. above: how far over the first
    // row the screen reaches, in cells; TOP_REACH where the screen isn't
    // known, the most any does, so what was placed stays valid on any.
    fun range(size: Float, count: Int, above: Float = 0f): ClosedFloatingPointRange<Float> {
        val over = size * KEEP
        return -max(over, above.coerceIn(0f, TOP_REACH))..max(-over, count - over)
    }

    // The grid a nudge keeps to: its cells, and how far over the first row
    // the screen's top is, in cells.
    data class Bounds(val cols: Int, val rows: Int, val above: Float = 0f)

    // Inside the bounds Fine positioning keeps to.
    fun within(rect: WorkspaceGeometry.CellRect, cols: Int, rows: Int): Boolean =
        holds(rect.left, range(rect.right - rect.left, cols)) &&
            holds(rect.top, range(rect.bottom - rect.top, rows, TOP_REACH))

    private fun holds(start: Float, range: ClosedFloatingPointRange<Float>): Boolean =
        start - range.start > -SLACK && range.endInclusive - start > -SLACK

    // The part of `rect` on the grid; none of its height for one wholly
    // above the first row.
    fun onGrid(rect: WorkspaceGeometry.CellRect, cols: Int, rows: Int) = WorkspaceGeometry.CellRect(
        max(rect.left, 0f), max(rect.top, 0f),
        min(rect.right, cols.toFloat()), max(min(rect.bottom, rows.toFloat()), 0f)
    )

    // WorkspaceGeometry.isAreaFree on a `grid` of (cols, rows). A widget that
    // hangs over the edge keeps to the bounds above, and items in the way are
    // looked for on its part on the grid, where any can be.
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
    fun nudged(rect: WorkspaceGeometry.CellRect, dx: Int, dy: Int, bounds: Bounds): WorkspaceGeometry.CellRect {
        fun stepped(from: Float, to: Float, by: Int, range: ClosedFloatingPointRange<Float>): Pair<Float, Float> {
            val least = ceil((range.start - SLACK) * STEPS).toInt()
            val most = floor((range.endInclusive + SLACK) * STEPS).toInt()
            val start = ((from * STEPS).roundToInt() + by).coerceIn(least, max(least, most))
            val size = ((to - from) * STEPS).roundToInt()
            return start / STEPS.toFloat() to (start + size) / STEPS.toFloat()
        }
        val (left, right) = stepped(rect.left, rect.right, dx, range(rect.right - rect.left, bounds.cols))
        val down = range(rect.bottom - rect.top, bounds.rows, bounds.above)
        val (top, bottom) = stepped(rect.top, rect.bottom, dy, down)
        return WorkspaceGeometry.CellRect(left, top, right, bottom)
    }

    // As far as `dx` and `dy` steps take the widget, one way at a time, inside
    // the bounds and clear of other items, those already under it aside (as a
    // resize). `rect` when there is no such place.
    fun nudge(
        model: LauncherModel,
        item: LauncherItem,
        rect: WorkspaceGeometry.CellRect,
        by: Pair<Int, Int>,
        bounds: Bounds
    ): WorkspaceGeometry.CellRect {
        val (cols, rows) = bounds
        val grid = cols to rows
        val (dx, dy) = by
        val under = WorkspaceGeometry.idsOverlapping(
            model, item.page, WorkspaceGeometry.itemRect(item, cols, rows), cols, rows
        ) + item.id
        val placed = item.copy(overhangs = true)
        val most = max(kotlin.math.abs(dx), kotlin.math.abs(dy))
        return (most downTo 1).asSequence()
            .map { n -> nudged(rect, dx.coerceIn(-n, n), dy.coerceIn(-n, n), bounds) }
            .firstOrNull { it != rect && hasRoom(model, placed, it, grid, under) }
            ?: rect
    }
}
