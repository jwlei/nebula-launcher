package com.supernova.launcher.data

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

// A home screen icon made large (its long-press menu's Large icon): it takes
// LARGE_ICON_SPAN x LARGE_ICON_SPAN cells, its spanX/spanY, and its icon is
// drawn that many times the desktop size. Only on the desktop: the dock and
// folders have one size, and an icon moved there is made small again
// (LargeIcons.withSmallIconsOffDesktop).
const val LARGE_ICON_SPAN = 2

val LauncherItem.isLargeIcon: Boolean
    get() = itemType != ItemType.WIDGET && container == ContainerType.WORKSPACE && spanX > 1

// The layout changes that make an icon large or small: pure, for tests, and
// run by LauncherRepository.
object LargeIcons {

    // The grid in use, and whether an icon may stand on its half cells
    // (Subgrid positioning).
    data class Grid(val cols: Int, val rows: Int, val halfCells: Boolean = false)

    // The cells a large icon takes when it is let go with its middle at
    // (`centreX`, `centreY`), in cells: the square of its span nearest that
    // point, inside the grid, on whole cells or with half cells on those too.
    fun dropRect(item: LauncherItem, centreX: Float, centreY: Float, grid: Grid): WorkspaceGeometry.CellRect {
        val steps = if (grid.halfCells) 2 else 1
        fun start(centre: Float, span: Int, count: Int): Float =
            ((centre - span / 2f) * steps).roundToInt().coerceIn(0, (count - span).coerceAtLeast(0) * steps) /
                steps.toFloat()
        val left = start(centreX, item.spanX, grid.cols)
        val top = start(centreY, item.spanY, grid.rows)
        return WorkspaceGeometry.CellRect(left, top, left + item.spanX, top + item.spanY)
    }

    // The cell stored for a large icon on `rect`: the first whole one it
    // holds. On half cells the one before is only half its own, and what is
    // put on its cell (a normal icon again, a dock icon trading places)
    // would lie over the neighbour in the other half.
    fun cellOf(rect: WorkspaceGeometry.CellRect): Pair<Int, Int> =
        ceil(rect.left - TOLERANCE).toInt() to ceil(rect.top - TOLERANCE).toInt()

    // Every write ends here: an icon in the dock or a folder is one
    // size, so a large one moved there (by any path) is made small, and
    // comes back small if it goes back to the desktop.
    internal fun withSmallIconsOffDesktop(model: LauncherModel): LauncherModel {
        fun shrinks(item: LauncherItem) = item.itemType != ItemType.WIDGET &&
            item.container != ContainerType.WORKSPACE && (item.spanX != 1 || item.spanY != 1)
        if (model.items.none(::shrinks)) return model
        return model.copy(items = model.items.map { if (shrinks(it)) it.copy(spanX = 1, spanY = 1) else it })
    }

    // setIconSize's model change, pure for tests, on the layout as
    // shown: null when it can't be made. Large takes the 2x2 from the
    // icon's cell (or the nearest 2x2 holding that cell) when it is free,
    // else pushes the neighbours aside as a drop there would, else moves
    // to the nearest free 2x2 on the page. With half cells on, an icon
    // between two cells grows over both, so its middle stays put. Normal
    // keeps the first whole cell the large one holds (cellOf): its top-left
    // one, or on half cells the one in its middle.
    internal fun withIconSize(
        current: LauncherModel,
        itemId: String,
        large: Boolean,
        grid: Grid
    ): LauncherModel? {
        val item = current.items.firstOrNull {
            it.id == itemId && it.container == ContainerType.WORKSPACE && it.itemType != ItemType.WIDGET
        }
        return when {
            item == null -> null
            item.isLargeIcon == large -> current
            large -> largePlacement(current, item, grid)?.let { resized(it, itemId, LARGE_ICON_SPAN, grid) }
            else -> {
                val (x, y) = cellOf(WorkspaceGeometry.itemRect(item, grid.cols, grid.rows))
                resized(Triple(current, x, y), itemId, 1, grid)
            }
        }
    }

    // The layout with the icon `span` cells a side from the cell it was given.
    private fun resized(
        placement: Triple<LauncherModel, Int, Int>,
        itemId: String,
        span: Int,
        grid: Grid
    ): LauncherModel {
        val (model, cellX, cellY) = placement
        val (wx, wy) = WorkspaceGeometry.cellCenteredPosition(cellX, cellY, grid.cols, grid.rows, span to span)
        return model.copy(
            items = model.items.map {
                if (it.id != itemId) {
                    it
                } else {
                    it.copy(
                        cellX = cellX, cellY = cellY, spanX = span, spanY = span, workspaceX = wx, workspaceY = wy
                    )
                }
            }
        )
    }

    // Where a large `item` goes, and the layout with its neighbours moved
    // aside for it if they had to be.
    private fun largePlacement(
        current: LauncherModel,
        item: LauncherItem,
        grid: Grid
    ): Triple<LauncherModel, Int, Int>? {
        val (cols, rows) = grid
        val span = LARGE_ICON_SPAN
        if (cols < span || rows < span) return null
        val exclude = setOf(item.id)
        val shown = WorkspaceGeometry.itemRect(item, cols, rows)
        val lefts = starts(item.cellX, shown.left, cols, grid.halfCells)
        val tops = starts(item.cellY, shown.top, rows, grid.halfCells)
        // The 2x2 squares holding the icon's cell, the one it heads first.
        val origins = tops.flatMap { top -> lefts.map { left -> left to top } }
        fun square(origin: Pair<Int, Int>) = WorkspaceGeometry.cellRect(origin.first, origin.second, span, span)
        val free = origins.firstOrNull {
            WorkspaceGeometry.isAreaFree(current, item.page, square(it), cols, rows, exclude)
        }
        val pushed = if (free != null) {
            null
        } else {
            WorkspaceGeometry.solveReorder(current, item.page, square(origins.first()), cols, rows, exclude)
                ?.let { moves -> LauncherRepository.applyDisplacement(current, moves, item.id, cols, rows) }
        }
        val nearest = if (free != null || pushed != null) {
            null
        } else {
            WorkspaceGeometry.nearestFreeCell(
                current, item.page, (shown.left + shown.right) / 2f, (shown.top + shown.bottom) / 2f,
                span, span, cols, rows, exclude
            )
        }
        return when {
            free != null -> Triple(current, free.first, free.second)
            pushed != null -> Triple(pushed, origins.first().first, origins.first().second)
            nearest != null -> Triple(current, nearest.first, nearest.second)
            else -> null
        }
    }

    // Where along one side the two cells of a large icon can start for an
    // icon of `cell` shown from `start`: at its cell or the one before. An
    // icon between two cells has only those two, where half cells are on.
    private fun starts(cell: Int, start: Float, count: Int, halfCells: Boolean): List<Int> {
        val last = count - LARGE_ICON_SPAN
        val between = halfCells && (start * 2).roundToInt() % 2 != 0
        if (between) return listOf(floor(start).toInt().coerceIn(0, last))
        val own = cell.coerceIn(0, count - 1)
        return listOf(own, own - 1).map { it.coerceIn(0, last) }.distinct()
    }

    // In cells: a spot stored as a part of the page comes back a hair off.
    private const val TOLERANCE = 0.1f
}
