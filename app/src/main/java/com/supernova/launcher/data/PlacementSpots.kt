package com.supernova.launcher.data

import kotlin.math.roundToInt

// Where a screen reader's Move item (#607) can put a home or dock icon, as
// the reference launcher's accessible drag offers it: every free cell of a
// page, the icons it would make a folder with, the folders it would go into
// and the dock's slots. The mode lists them as spots to explore and double
// tap (ui/MoveItemMode); a drop then runs the drag's own code there.
object PlacementSpots {

    sealed interface Spot

    // A free cell for the icon's top left corner.
    data class Cell(val page: Int, val cellX: Int, val cellY: Int) : Spot {
        // As spoken: counted from one.
        val row: Int get() = cellY + 1
        val column: Int get() = cellX + 1

        // The point in cells a drag of `moving` would let go at to land
        // here: a large icon's middle, for anything else its first cell's.
        fun aimOf(moving: LauncherItem): Pair<Float, Float> {
            val (spanX, spanY) = if (moving.isLargeIcon) moving.cellsWide to moving.cellsTall else 1f to 1f
            return cellX + spanX / 2f to cellY + spanY / 2f
        }
    }

    // Another icon: an app or a shortcut makes a folder with the moved one,
    // a folder takes it in. centerX and centerY are the target's middle in
    // cells, where a drag would have to let go for the merge.
    data class Join(
        val page: Int,
        val target: LauncherItem,
        val centerX: Float,
        val centerY: Float
    ) : Spot {
        val intoFolder: Boolean get() = target.itemType == ItemType.FOLDER
    }

    // A dock slot: empty, or holding an icon the moved one would make a
    // folder with or go into (target). Nebula: hit is the slot a drag would
    // let go over to land here: a widget lands around it (dockForWidget).
    data class Dock(val rank: Int, val position: Int, val target: LauncherItem?, val hit: Int = rank) : Spot {
        val intoFolder: Boolean get() = target?.itemType == ItemType.FOLDER
    }

    // A place in an open folder, counted from one.
    data class FolderPlace(val index: Int, val count: Int) : Spot {
        val position: Int get() = index + 1
    }

    // The page's spots, row by row: the cells free for the moved icon (its
    // own included, a large icon's whole 2x2 free) and the icons it could
    // join, each once, at the cell its middle is in. A widget's cells are no
    // spot at all.
    fun page(model: LauncherModel, moving: LauncherItem, page: Int, cols: Int, rows: Int): List<Spot> {
        val shown = WorkspaceGeometry.fitted(model, cols, rows).items.filter {
            it.container == ContainerType.WORKSPACE && it.page == page && it.id != moving.id
        }.associateWith { WorkspaceGeometry.itemRect(it, cols, rows) }
        val grid = PageGrid(model, moving, page, cols, rows)
        return (0 until rows).flatMap { cellY ->
            (0 until cols).mapNotNull { cellX -> grid.spotAt(cellX, cellY, shown) }
        }
    }

    private class PageGrid(
        val model: LauncherModel,
        val moving: LauncherItem,
        val page: Int,
        val cols: Int,
        val rows: Int
    ) {
        // A widget may span parts of a cell. Check the exact footprint that
        // widgetDropRect will place at the chosen top-left cell. Nebula: in
        // the widget's own steps (WidgetUnits), where upstream has halves.
        private val steps = WidgetUnits.of(moving)
        private val multi = moving.itemType == ItemType.WIDGET || moving.isLargeIcon
        private val width = if (multi) moving.spanX / steps.x.toFloat() else 1f
        private val height = if (multi) moving.spanY / steps.y.toFloat() else 1f

        fun spotAt(cellX: Int, cellY: Int, shown: Map<LauncherItem, WorkspaceGeometry.CellRect>): Spot? {
            val cx = cellX + HALF
            val cy = cellY + HALF
            val under = shown.entries.firstOrNull { (_, r) ->
                cx > r.left && cx < r.right && cy > r.top && cy < r.bottom
            }
            if (under == null) {
                val area = WorkspaceGeometry.CellRect(
                    cellX.toFloat(), cellY.toFloat(), cellX + width, cellY + height
                )
                val free = WorkspaceGeometry.isAreaFree(model, page, area, cols, rows, setOf(moving.id))
                return if (free) Cell(page, cellX, cellY) else null
            }
            val (item, r) = under
            val midX = (r.left + r.right) / 2f
            val midY = (r.top + r.bottom) / 2f
            val middleHere = midX.toCell(cols) == cellX && midY.toCell(rows) == cellY
            return if (middleHere && canJoin(model.items, moving, item)) Join(page, item, midX, midY) else null
        }
    }

    // The dock's slots shown (ranks), in order: an empty one, the icon's own,
    // or one whose icon it can join (mergeable, as a drag's merge asks).
    // Nebula: grid: a widget's own slot too, where it may be lain over.
    fun dock(
        model: LauncherModel,
        moving: LauncherItem,
        ranks: List<Int>,
        grid: DockSpans.Grid? = null,
        mergeable: (Int) -> Boolean
    ): List<Dock> {
        if (moving.itemType == ItemType.WIDGET) return emptyList()
        val docked = model.items.filter { it.container == ContainerType.DOCK }
            // An icon that shares its slot with a widget is what is joined there.
            .sortedBy { it.itemType != ItemType.WIDGET }.associateBy { it.rank }
        return ranks.mapIndexedNotNull { index, rank ->
            val there = docked[rank]
            val over = grid?.takeIf { there?.itemType == ItemType.WIDGET }
            when {
                over != null && DockSpans.landing(model, rank, moving.id, over) == rank -> Dock(rank, index + 1, null)
                there == null || there.id == moving.id -> Dock(rank, index + 1, null)
                mergeable(rank) -> Dock(rank, index + 1, there)
                else -> null
            }
        }
    }

    // Nebula: where a widget can go in the dock's slots shown (ranks), as a
    // drop there puts it (DockSpans.docked): each spot at the first slot it
    // would take, its widest there. page: the home pages' columns and rows.
    fun dockForWidget(
        model: LauncherModel,
        widget: LauncherItem,
        ranks: List<Int>,
        grid: DockSpans.Grid,
        page: Pair<Int, Int>
    ): List<Dock> {
        val landings = ranks.mapNotNull { hit ->
            DockSpans.docked(model, widget.id, hit, grid, page).takeIf { it !== model }
                ?.items?.first { it.id == widget.id }?.let { hit to it }
        }.groupBy { (_, landed) -> landed.rank }
        return ranks.mapIndexedNotNull { index, rank ->
            landings[rank]?.maxBy { (_, landed) -> landed.spanX * landed.spanY }
                ?.let { (hit, _) -> Dock(rank, index + 1, null, hit) }
        }
    }

    // An open folder's places for one of its count members.
    fun folder(count: Int): List<FolderPlace> = (0 until count).map { FolderPlace(it, count) }

    // The folder's order once the member is put at index, the rest keeping
    // theirs around it.
    fun reordered(ids: List<String>, movingId: String, index: Int): List<String> {
        if (movingId !in ids) return ids
        val rest = ids.filter { it != movingId }.toMutableList()
        rest.add(index.coerceIn(0, rest.size), movingId)
        return rest
    }

    // The rule a drag's centre drop follows (WorkspaceDrops.folderHover): an
    // app or a shortcut joins any icon, a folder only a folder that can hold
    // it, and a large icon nothing.
    private fun canJoin(items: List<LauncherItem>, moving: LauncherItem, other: LauncherItem): Boolean = when {
        moving.isLargeIcon -> false
        other.itemType == ItemType.WIDGET -> false
        moving.itemType == ItemType.APP || moving.itemType == ItemType.SHORTCUT -> true
        moving.itemType == ItemType.FOLDER ->
            other.itemType == ItemType.FOLDER && NestedFolders.canHold(items, other.id, moving)
        else -> false
    }

    // The spot the icon stands at now, where the screen reader starts.
    fun isWhere(spot: Spot, item: LauncherItem): Boolean = when (spot) {
        is Cell -> {
            val steps = WidgetUnits.of(item)
            item.container == ContainerType.WORKSPACE && spot.page == item.page &&
                spot.cellX == item.cellX / steps.x && spot.cellY == item.cellY / steps.y
        }
        is Dock -> spot.target == null && spot.rank == item.rank && item.container == ContainerType.DOCK
        else -> false
    }

    private fun Float.toCell(count: Int): Int = (this - HALF).roundToInt().coerceIn(0, count - 1)

    private const val HALF = 0.5f
}
