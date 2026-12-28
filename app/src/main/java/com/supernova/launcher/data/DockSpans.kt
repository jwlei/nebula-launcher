package com.supernova.launcher.data

import com.supernova.launcher.modes.homePiece

// Nebula: a widget in the home screen's dock. It is a dock item like any
// other, stored at the rank of its bottom-left cell (DockRows), and takes
// spanX cells to the right of it and spanY rows up from it, in whole cells.
// Everything here is the dock's cells alone, pure for tests: what is drawn on
// which, where a dropped widget goes and what moves aside for it, and where
// an icon dropped on a widget goes instead.
object DockSpans {

    // The dock's cells: `columns` across and `rows` up, row 0 the bottom one,
    // on each of `pages`.
    data class Grid(val columns: Int, val rows: Int, val pages: Int) {
        val perPage: Int get() = columns * rows
        val slots: Int get() = perPage * pages

        fun page(rank: Int): Int = rank / perPage
        fun row(rank: Int): Int = rank % perPage / columns
        fun column(rank: Int): Int = rank % columns
        fun rank(page: Int, row: Int, column: Int): Int = page * perPage + row * columns + column
        fun pageRanks(page: Int): IntRange = page * perPage until (page + 1) * perPage

        // The cells of a block of that size whose bottom-left one is `rank`,
        // and whether they are all on its page.
        fun cells(rank: Int, spanX: Int, spanY: Int): List<Int> =
            (0 until spanY).flatMap { up -> (0 until spanX).map { along -> rank + up * columns + along } }

        fun holds(rank: Int, spanX: Int, spanY: Int): Boolean =
            rank in 0 until slots && column(rank) + spanX <= columns && row(rank) + spanY <= rows

        companion object {
            fun of(prefs: LauncherPrefs): Grid =
                Grid(prefs.dockCount.coerceAtLeast(1), DockRows.rows(prefs), prefs.dockPages.coerceAtLeast(1))
        }
    }

    // A dock item and the cells it is drawn on: one for an icon.
    data class Block(val item: LauncherItem, val spanX: Int, val spanY: Int) {
        val rank: Int get() = item.rank
        val isWidget: Boolean get() = item.itemType == ItemType.WIDGET
        fun cells(grid: Grid): List<Int> = grid.cells(rank, spanX, spanY)

        // The sizes a drawn widget can be asked to take from the one it has.
        fun resizes(grid: Grid): Map<Resize, Pair<Int, Int>> = buildMap {
            if (spanX < grid.columns) put(Resize.WIDER, spanX + 1 to spanY)
            if (spanX > 1) put(Resize.NARROWER, spanX - 1 to spanY)
            if (spanY < grid.rows) put(Resize.TALLER, spanX to spanY + 1)
            if (spanY > 1) put(Resize.SHORTER, spanX to spanY - 1)
        }
    }

    enum class Resize { WIDER, NARROWER, TALLER, SHORTER }

    // The cells a docked widget is asked onto: `anchor` its bottom-left one.
    data class Cells(val anchor: Int, val spanX: Int, val spanY: Int)

    // The widgets the dock takes: any widget, a stack of them and a Blur
    // panel too. Not a piece of the home screen (the List launcher, a style's
    // own pieces, the search bar set free), each of which there is one of and
    // which its page's layout keeps (modes/HomePiece).
    fun canDock(item: LauncherItem): Boolean = item.itemType == ItemType.WIDGET && item.homePiece == null

    // What the dock draws, in rank order. Nothing is stored for a dock that
    // changed its columns, rows or pages (an icon past the last slot waits
    // there, DockRows.leftOut), so a widget is fitted as it is drawn: held
    // inside its page's edges, and narrower, then shorter, where it would
    // lie over another item's slot. Its stored size comes back with the room.
    fun shown(items: List<LauncherItem>, grid: Grid): List<Block> {
        val drawn = items.filter { it.container == ContainerType.DOCK && it.rank in 0 until grid.slots }
            .sortedBy { it.rank }
        val anchors = drawn.mapTo(HashSet()) { it.rank }
        val claimed = HashSet<Int>()
        return drawn.map { item ->
            if (item.itemType != ItemType.WIDGET) return@map Block(item, 1, 1)
            var wide = item.spanX.coerceIn(1, grid.columns - grid.column(item.rank))
            var tall = item.spanY.coerceIn(1, grid.rows - grid.row(item.rank))
            fun blocked() =
                grid.cells(item.rank, wide, tall).any { it != item.rank && (it in anchors || it in claimed) }
            while (wide > 1 && blocked()) wide--
            while (tall > 1 && blocked()) tall--
            claimed += grid.cells(item.rank, wide, tall)
            Block(item, wide, tall)
        }
    }

    // The cells under widgets that are not their own slot: no item is drawn
    // in those, and a press there is the widget's.
    fun covered(blocks: List<Block>, grid: Grid): Set<Int> =
        blocks.filter { it.isWidget }.flatMapTo(HashSet()) { block -> block.cells(grid).filter { it != block.rank } }

    // A placed widget dropped on the dock cell `hit`: from a page (of `page`
    // columns and rows) it comes as wide and tall as its whole cells there, as
    // far as the dock has columns and rows, and narrower, then shorter, where
    // the dock has less room left; moved along the dock it keeps its size.
    // The same model when the dock doesn't take it or has no room.
    fun docked(model: LauncherModel, itemId: String, hit: Int, grid: Grid, page: Pair<Int, Int>): LauncherModel {
        val widget = model.items.firstOrNull { it.id == itemId }?.takeIf(::canDock) ?: return model
        val sizes = if (widget.container == ContainerType.DOCK) {
            listOf(DockFit.Size(widget.spanX, widget.spanY).within(grid))
        } else {
            val (wide, tall) = WorkspaceGeometry.wholeSpans(WorkspaceGeometry.itemRect(widget, page.first, page.second))
            DockFit.Size(wide, tall).within(grid).andSmaller()
        }
        return DockFit.dropped(model, widget, hit, sizes, grid) ?: model
    }

    // A new widget (from the picker) dropped on `hit`, its spans the size
    // asked for; it shrinks to the room left as one from a page does.
    fun added(model: LauncherModel, widget: LauncherItem, hit: Int, grid: Grid): LauncherModel {
        val sizes = DockFit.Size(widget.spanX, widget.spanY).within(grid).andSmaller()
        return DockFit.dropped(model, widget, hit, sizes, grid) ?: model
    }

    // A docked widget at another size, growing to the right and up, and the
    // other way at the dock's edge. The same model when there is no room.
    fun resized(model: LauncherModel, itemId: String, spanX: Int, spanY: Int, grid: Grid): LauncherModel {
        val widget = model.items.firstOrNull {
            it.id == itemId && it.container == ContainerType.DOCK && it.itemType == ItemType.WIDGET
        }?.takeIf { it.rank in 0 until grid.slots } ?: return model
        val wide = spanX.coerceIn(1, grid.columns)
        val tall = spanY.coerceIn(1, grid.rows)
        val anchor = grid.rank(
            grid.page(widget.rank),
            minOf(grid.row(widget.rank), grid.rows - tall),
            minOf(grid.column(widget.rank), grid.columns - wide)
        )
        return DockFit.fitted(model, widget, anchor, DockFit.Size(wide, tall), grid) ?: model
    }

    // A docked widget on the cells its resize frame is dragged to, at each
    // step of the drag. `home`: the dock's other items' ranks as the drag
    // began. They go back there first, so an icon that stepped aside as the
    // widget grew has its slot again when it is made smaller in the same
    // drag; then what is in the way steps aside as for a drop. The same
    // model when there is no room.
    fun placed(model: LauncherModel, itemId: String, cells: Cells, grid: Grid, home: Map<String, Int>): LauncherModel {
        val widget = model.items.firstOrNull {
            it.id == itemId && it.container == ContainerType.DOCK && it.itemType == ItemType.WIDGET
        } ?: return model
        val back = DockFit.atHome(model, itemId, grid, home)
        val size = DockFit.Size(cells.spanX.coerceAtLeast(1), cells.spanY.coerceAtLeast(1))
        return DockFit.fitted(back, widget, cells.anchor, size, grid) ?: model
    }

    // Where an icon, folder or shortcut dropped on `rank` goes: there, or,
    // when that is one of a widget's cells, the first free slot of the same
    // page; null when that page has none. A widget never trades places with
    // an icon: the icon's old place may be a folder, or a cell too small.
    fun landing(model: LauncherModel, rank: Int, movingId: String?, grid: Grid): Int? {
        val blocks = shown(model.items.filter { it.id != movingId }, grid)
        val underWidget = blocks.filter { it.isWidget }.flatMapTo(HashSet()) { it.cells(grid) }
        if (rank !in underWidget) return rank
        val taken = blocks.flatMapTo(HashSet()) { it.cells(grid) }
        return grid.pageRanks(grid.page(rank)).firstOrNull { it !in taken }
    }

    // The cells the item is drawn on in this model, empty when it isn't.
    fun cellsOf(model: LauncherModel, itemId: String, grid: Grid): List<Int> =
        shown(model.items, grid).firstOrNull { it.item.id == itemId }?.cells(grid).orEmpty()
}

// Nebula: finding a docked widget its cells (DockSpans' drops and resizes).
private object DockFit {

    data class Size(val wide: Int, val tall: Int) {
        fun within(grid: DockSpans.Grid): Size = Size(wide.coerceIn(1, grid.columns), tall.coerceIn(1, grid.rows))

        // This size, then narrower ones, then shorter ones, down to a cell.
        fun andSmaller(): List<Size> = (wide downTo 1).map { Size(it, tall) } + (tall - 1 downTo 1).map { Size(1, it) }
    }

    // The dock's other items back on the ranks they had (`home`), where no
    // item that came since is on one of them.
    fun atHome(model: LauncherModel, widgetId: String, grid: DockSpans.Grid, home: Map<String, Int>): LauncherModel {
        fun homed(item: LauncherItem) =
            item.container == ContainerType.DOCK && item.id != widgetId && item.id in home
        val newcomers = model.items.filter { it.container == ContainerType.DOCK && it.id != widgetId && !homed(it) }
        val theirs = DockSpans.shown(newcomers, grid).flatMapTo(HashSet()) { it.cells(grid) }
        val wanted = model.items.filter(::homed).map { home.getValue(it.id) }
        val clear = wanted.none { it in theirs } && wanted.size == wanted.toSet().size
        if (!clear) return model
        return model.copy(items = model.items.map { if (homed(it)) it.copy(rank = home.getValue(it.id)) else it })
    }

    // The block's bottom-left cell with `hit` in its middle, inside the page.
    private fun anchor(hit: Int, size: Size, grid: DockSpans.Grid): Int = grid.rank(
        grid.page(hit),
        (grid.row(hit) - (size.tall - 1) / 2).coerceIn(0, grid.rows - size.tall),
        (grid.column(hit) - (size.wide - 1) / 2).coerceIn(0, grid.columns - size.wide)
    )

    // On the first of `sizes` there is room for around `hit`; null for none.
    fun dropped(
        model: LauncherModel,
        widget: LauncherItem,
        hit: Int,
        sizes: List<Size>,
        grid: DockSpans.Grid
    ): LauncherModel? = sizes.takeIf { hit in 0 until grid.slots }
        ?.firstNotNullOfOrNull { fitted(model, widget, anchor(hit, it, grid), it, grid) }

    // The widget on `size` cells from `anchor`. The icons on those cells move
    // to the free slots of that page, then of the other pages; null when
    // there are too few, another widget is in the way, or the cells run off
    // the page.
    fun fitted(
        model: LauncherModel,
        widget: LauncherItem,
        anchor: Int,
        size: Size,
        grid: DockSpans.Grid
    ): LauncherModel? {
        val wanted = grid.cells(anchor, size.wide, size.tall).toSet()
        val others = DockSpans.shown(model.items.filter { it.id != widget.id }, grid)
        val (inWay, clear) = others.partition { block -> block.cells(grid).any { it in wanted } }
        val taken = wanted + clear.flatMap { it.cells(grid) }
        val free = (grid.pageRanks(grid.page(anchor)) + (0 until grid.slots)).distinct().filter { it !in taken }
        val room = grid.holds(anchor, size.wide, size.tall) && inWay.none { it.isWidget } && free.size >= inWay.size
        if (!room) return null
        val moved = inWay.mapIndexed { index, block -> block.item.id to free[index] }.toMap()
        val placed = WidgetUnits.withSteps(
            widget.copy(
                container = ContainerType.DOCK, rank = anchor, spanX = size.wide, spanY = size.tall,
                cellX = 0, cellY = 0, workspaceX = null, workspaceY = null, folderId = null, overhangs = false
            ),
            WidgetUnits.WHOLES
        )
        val items = model.items.map { item ->
            if (item.id == widget.id) placed else moved[item.id]?.let { item.copy(rank = it) } ?: item
        }
        return model.copy(items = if (model.items.any { it.id == widget.id }) items else items + placed)
    }
}
