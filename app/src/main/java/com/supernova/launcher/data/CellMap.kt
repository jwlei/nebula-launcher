package com.supernova.launcher.data

import kotlin.math.ceil
import kotlin.math.floor

// Nebula: which cells of a page are taken, for the drag grid's step
// lines (ui/DragDotsView): what a free-cell search counts as taken
// (WorkspaceGeometry.takesCells), in one pass over the page's items. A cell
// an item covers only a part of is taken. Filled again in place, so a drag
// makes one array and not one for every change.
class CellMap {

    var cols = 0
        private set
    var rows = 0
        private set

    // Row by row; longer than the grid after a larger one.
    private var taken = BooleanArray(0)

    fun isTaken(col: Int, row: Int): Boolean = taken[row * cols + col]

    // leaveOut: the items dragged or resized, whose own cells are free to
    // them. moves: what the page shows pushed aside.
    fun fill(
        model: LauncherModel,
        page: Int,
        grid: Pair<Int, Int>,
        leaveOut: Set<String>,
        moves: List<WorkspaceGeometry.ReorderMove> = emptyList()
    ) {
        cols = grid.first
        rows = grid.second
        if (taken.size < cols * rows) taken = BooleanArray(cols * rows) else taken.fill(false)
        for (item in WorkspaceGeometry.fitted(model, cols, rows).items) {
            if (item.id in leaveOut || !WorkspaceGeometry.takesCells(item, page)) continue
            val rect = WorkspaceGeometry.itemRect(item, cols, rows)
            val move = moves.firstOrNull { it.itemId == item.id }
            take(if (move == null) rect else WorkspaceGeometry.displaced(rect, move))
        }
    }

    // On the grid only: a widget may hang over its edge (FinePlacement).
    private fun take(rect: WorkspaceGeometry.CellRect) {
        val across = covered(rect.left, rect.right, cols)
        for (row in covered(rect.top, rect.bottom, rows)) {
            for (col in across) taken[row * cols + col] = true
        }
    }

    // The slack is the one items may touch by (WorkspaceGeometry): under an
    // eighth of a cell, the finest step.
    private fun covered(from: Float, to: Float, count: Int): IntRange {
        val first = floor(from + WorkspaceGeometry.EPSILON).toInt().coerceAtLeast(0)
        val last = ceil(to - WorkspaceGeometry.EPSILON).toInt().coerceAtMost(count) - 1
        return first..last
    }
}
