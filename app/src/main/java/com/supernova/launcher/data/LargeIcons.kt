package com.supernova.launcher.data

import kotlin.math.ceil
import kotlin.math.roundToInt

// A home screen icon or folder larger than one cell (Resize in its
// long-press menu, the widgets' frame): it takes spanX x spanY cells, from
// 1 x 1 to the whole grid, and its icon is drawn as large as the shorter side
// allows (TileArrangement). Only on the desktop: the dock and folders have
// one size, and an icon moved there is made small again
// (LargeIcons.withSmallIconsOffDesktop).
val LauncherItem.isLargeIcon: Boolean
    get() = itemType != ItemType.WIDGET && container == ContainerType.WORKSPACE && (spanX > 1 || spanY > 1)

// The layout changes that resize an icon: pure, for tests, and run by
// LauncherRepository.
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

    // The layout with the desktop icon or folder on `rect`, in cells: the
    // items in the way move aside as they do for a drop there (what lay under
    // it already stays). Null when there is no room, or no such icon.
    internal fun withCells(
        current: LauncherModel,
        itemId: String,
        rect: WorkspaceGeometry.CellRect,
        grid: Grid
    ): LauncherModel? {
        val item = current.items.firstOrNull {
            it.id == itemId && it.container == ContainerType.WORKSPACE && it.itemType != ItemType.WIDGET
        }
        val moved = item?.let { cleared(current, it, rect, grid) } ?: return null
        val (cellX, cellY) = cellOf(rect)
        return moved.copy(
            items = moved.items.map {
                if (it.id != itemId) {
                    it
                } else {
                    it.copy(
                        cellX = cellX, cellY = cellY,
                        spanX = (rect.right - rect.left).roundToInt().coerceAtLeast(1),
                        spanY = (rect.bottom - rect.top).roundToInt().coerceAtLeast(1),
                        workspaceX = (rect.left + rect.right) / 2f / grid.cols,
                        workspaceY = (rect.top + rect.bottom) / 2f / grid.rows
                    )
                }
            }
        )
    }

    // How many cells each edge of an icon on `rect` can move out, the items
    // in the way moved aside. A widget's edge stops at its neighbour
    // (WorkspaceGeometry.resizeRoom); on a full row an icon would then have
    // no size but its own.
    fun room(
        model: LauncherModel,
        item: LauncherItem,
        rect: WorkspaceGeometry.CellRect,
        grid: Grid
    ): WorkspaceGeometry.ResizeRoom {
        fun count(next: (Int) -> WorkspaceGeometry.CellRect): Int =
            generateSequence(1) { it + 1 }.takeWhile { moves(model, item, next(it), grid) != null }.count()
        return WorkspaceGeometry.ResizeRoom(
            left = count { rect.copy(left = rect.left - it) },
            top = count { rect.copy(top = rect.top - it) },
            right = count { rect.copy(right = rect.right + it) },
            bottom = count { rect.copy(bottom = rect.bottom + it) }
        )
    }

    // What moves aside for the icon on `rect`, and where; null for no room.
    fun moves(
        model: LauncherModel,
        item: LauncherItem,
        rect: WorkspaceGeometry.CellRect,
        grid: Grid
    ): List<WorkspaceGeometry.ReorderMove>? {
        val (cols, rows) = grid
        val own = WorkspaceGeometry.itemRect(item, cols, rows)
        val underneath = WorkspaceGeometry.idsOverlapping(model, item.page, own, cols, rows)
        return WorkspaceGeometry.solveReorder(model, item.page, rect, cols, rows, underneath + item.id)
    }

    private fun cleared(
        current: LauncherModel,
        item: LauncherItem,
        rect: WorkspaceGeometry.CellRect,
        grid: Grid
    ): LauncherModel? = moves(current, item, rect, grid)?.let {
        LauncherRepository.applyDisplacement(current, it, item.id, grid.cols, grid.rows)
    }

    // The most cells the shorter side of an icon on the desktop takes, and
    // how many large ones there are: how sharp their copies have to be, and
    // among how many the memory for that is shared (Sharpness).
    data class Largest(val side: Int, val count: Int)

    fun largest(model: LauncherModel): Largest {
        val large = model.items.filter { it.isLargeIcon }
        return Largest(large.maxOfOrNull { minOf(it.spanX, it.spanY) } ?: 1, large.size)
    }

    // What the large copies are rendered at, in times an icon's own size: as
    // large as the largest is drawn, where the memory set aside for them
    // (`budgetBytes`) holds that many so large, and never softer than a
    // 2 x 2 used to be.
    object Sharpness {
        const val LEAST = 2.5f
        private const val BYTES_A_PIXEL = 4
        private const val BYTES_A_KB = 1024L
        private const val SHARE = 4

        // What the large copies may take together: a quarter of the icon
        // cache (AppCatalog.iconCacheKb).
        fun budgetBytes(cacheKb: Int): Long = cacheKb * BYTES_A_KB / SHARE

        // drawnPx: the largest's side on the screen; iconPx: an icon's own.
        fun resolution(drawnPx: Float, iconPx: Float, count: Int, budgetBytes: Long): Float {
            val each = budgetBytes.toDouble() / count.coerceAtLeast(1) / BYTES_A_PIXEL
            val most = (kotlin.math.sqrt(each) / iconPx).toFloat().coerceAtLeast(LEAST)
            return (drawnPx / iconPx).coerceIn(1f, most)
        }
    }

    // In cells: a spot stored as a part of the page comes back a hair off.
    private const val TOLERANCE = 0.1f
}
