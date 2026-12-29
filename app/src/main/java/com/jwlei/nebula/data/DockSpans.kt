package com.jwlei.nebula.data

import com.jwlei.nebula.modes.homePiece

// Nebula: a widget in the home screen's dock. It is a dock item like any
// other, stored at the rank of its bottom-left cell (DockRows), and takes
// spanX cells to the right of it and spanY rows up from it, in whole cells.
// What may lie over what is Overlapping apps and widgets' choice, as on a page
// (Overlap); which of two is on top is the list's order (DockLayers).
// Everything here is the dock's cells alone, pure for tests: what is drawn on
// which, where a dropped widget goes and what moves aside for it, and where
// an icon dropped on a widget goes instead.
object DockSpans {

    // Which items keep others off their cells, as on a page
    // (WorkspaceGeometry.takesCells): with WIDGETS a widget doesn't, with
    // ANYTHING none does, and a Blur panel never does.
    enum class Overlap {
        NONE, WIDGETS, ANYTHING;

        fun keepsOff(item: LauncherItem): Boolean = when {
            item.isBlurPanel -> false
            this == WIDGETS -> item.itemType != ItemType.WIDGET
            else -> this == NONE
        }

        companion object {
            // Both stored switches on reads as over anything (DropOverlap).
            fun of(prefs: LauncherPrefs): Overlap = when {
                prefs.home.overlapWhenPlacing -> ANYTHING
                prefs.widgets.widgetOverlap -> WIDGETS
                else -> NONE
            }
        }
    }

    // The dock's cells: `columns` across and `rows` up, row 0 the bottom one,
    // on each of `pages`; and what may be put over what on them. `fold` is
    // the rows of the folded dock (DockRows.shown), the rows from it up drawn
    // only while the dock is expanded: the two are bands, and a widget stands
    // in one, never across the line. Equal to `rows` in a dock that doesn't
    // fold, which is one band.
    data class Grid(
        val columns: Int,
        val rows: Int,
        val pages: Int,
        val overlap: Overlap = Overlap.NONE,
        val fold: Int = rows
    ) {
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

        // Whether the block is on its page and in one band.
        fun holds(rank: Int, spanX: Int, spanY: Int): Boolean =
            rank in 0 until slots && column(rank) + spanX <= columns && row(rank) + spanY <= bandTop(row(rank))

        private val line: Int get() = fold.coerceIn(1, rows)

        // The band `row` is in: from its bottom row to before bandTop.
        fun bandBottom(row: Int): Int = if (row >= line) line else 0
        fun bandTop(row: Int): Int = if (row < line) line else rows
        fun bandRows(row: Int): Int = bandTop(row) - bandBottom(row)

        companion object {
            fun of(prefs: LauncherPrefs): Grid = Grid(
                prefs.dock.dockCount.coerceAtLeast(1), DockRows.rows(prefs), prefs.dock.dockPages.coerceAtLeast(1),
                Overlap.of(prefs), DockRows.shown(prefs)
            )
        }
    }

    // A dock item and the cells it is drawn on: one for an icon.
    data class Block(val item: LauncherItem, val spanX: Int, val spanY: Int) {
        val rank: Int get() = item.rank
        val isWidget: Boolean get() = item.itemType == ItemType.WIDGET
        fun cells(grid: Grid): List<Int> = grid.cells(rank, spanX, spanY)

        // The sizes a drawn widget can be asked to take from the one it has:
        // as tall as its band at most.
        fun resizes(grid: Grid): Map<Resize, Pair<Int, Int>> = buildMap {
            if (spanX < grid.columns) put(Resize.WIDER, spanX + 1 to spanY)
            if (spanX > 1) put(Resize.NARROWER, spanX - 1 to spanY)
            if (spanY < grid.bandRows(grid.row(rank))) put(Resize.TALLER, spanX to spanY + 1)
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

    // The other items as a widget's resize drag began: the ranks they had,
    // and those it already lay over or under, which its new cells need not
    // keep clear of, as on a page.
    data class DragStart(val home: Map<String, Int> = emptyMap(), val under: Set<String> = emptySet()) {
        companion object {
            fun of(model: LauncherModel, itemId: String, grid: Grid): DragStart = DragStart(
                model.items.filter { it.container == ContainerType.DOCK && it.id != itemId }
                    .associate { it.id to it.rank },
                DockLayers.sharing(model, itemId, grid)
            )
        }
    }

    // What the dock draws, in the list's order: a later one is drawn over an
    // earlier one (DockLayers). Nothing is stored for a dock that
    // changed its columns, rows or pages (an icon past the last slot waits
    // there, DockRows.leftOut), so a widget is fitted as it is drawn: held
    // inside its page's edges and its band (Grid.fold), and with nothing
    // allowed over another item narrower, then shorter, where it would lie
    // over one's slot (but for a Blur panel). Its stored size comes back with
    // the room.
    fun shown(items: List<LauncherItem>, grid: Grid): List<Block> {
        val drawn = items.filter { it.container == ContainerType.DOCK && it.rank in 0 until grid.slots }
        val keepsClear = { item: LauncherItem -> grid.overlap == Overlap.NONE && !item.isBlurPanel }
        val anchors = drawn.filter(keepsClear).mapTo(HashSet()) { it.rank }
        val claimed = HashSet<Int>()
        val blocks = drawn.sortedBy { it.rank }.associate { item ->
            if (item.itemType != ItemType.WIDGET) return@associate item.id to Block(item, 1, 1)
            var wide = item.spanX.coerceIn(1, grid.columns - grid.column(item.rank))
            var tall = item.spanY.coerceIn(1, grid.bandTop(grid.row(item.rank)) - grid.row(item.rank))
            fun blocked() = keepsClear(item) &&
                grid.cells(item.rank, wide, tall).any { it != item.rank && (it in anchors || it in claimed) }
            while (wide > 1 && blocked()) wide--
            while (tall > 1 && blocked()) tall--
            if (keepsClear(item)) claimed += grid.cells(item.rank, wide, tall)
            item.id to Block(item, wide, tall)
        }
        return drawn.map { blocks.getValue(it.id) }
    }

    // A placed widget dropped on the dock cell `hit`: from a page (of `page`
    // columns and rows) it comes as wide and tall as its whole cells there, as
    // far as the dock has columns and the band of `hit` has rows, and
    // narrower, then shorter, where the dock has less room left; moved along
    // the dock it keeps its size, but for a band with fewer rows than it has.
    // It lands on top of what it lies over. The same model when the dock
    // doesn't take it or has no room.
    fun docked(model: LauncherModel, itemId: String, hit: Int, grid: Grid, page: Pair<Int, Int>): LauncherModel {
        val widget = model.items.firstOrNull { it.id == itemId }?.takeIf(::canDock) ?: return model
        val sizes = if (widget.container == ContainerType.DOCK) {
            listOf(DockFit.Size(widget.spanX, widget.spanY).within(grid, hit))
        } else {
            val (wide, tall) = WorkspaceGeometry.wholeSpans(WorkspaceGeometry.itemRect(widget, page.first, page.second))
            DockFit.Size(wide, tall).within(grid, hit).andSmaller()
        }
        return DockFit.dropped(model, widget, hit, sizes, grid)
            ?.let { DockLayers.raised(model, it, itemId, grid) } ?: model
    }

    // A new widget (from the picker) dropped on `hit`, its spans the size
    // asked for; it shrinks to the room left as one from a page does.
    fun added(model: LauncherModel, widget: LauncherItem, hit: Int, grid: Grid): LauncherModel {
        val sizes = DockFit.Size(widget.spanX, widget.spanY).within(grid, hit).andSmaller()
        return DockFit.dropped(model, widget, hit, sizes, grid) ?: model
    }

    // A docked widget at another size, growing to the right and up, and the
    // other way at the dock's edge or the top of its band. The same model
    // when there is no room.
    fun resized(model: LauncherModel, itemId: String, spanX: Int, spanY: Int, grid: Grid): LauncherModel {
        val widget = model.items.firstOrNull {
            it.id == itemId && it.container == ContainerType.DOCK && it.itemType == ItemType.WIDGET
        }?.takeIf { it.rank in 0 until grid.slots } ?: return model
        val wide = spanX.coerceIn(1, grid.columns)
        val row = grid.row(widget.rank)
        val tall = spanY.coerceIn(1, grid.bandRows(row))
        val anchor = grid.rank(
            grid.page(widget.rank),
            minOf(row, grid.bandTop(row) - tall),
            minOf(grid.column(widget.rank), grid.columns - wide)
        )
        val under = DockLayers.sharing(model, itemId, grid)
        return DockFit.fitted(model, widget, Cells(anchor, wide, tall), grid, under) ?: model
    }

    // A docked widget on the cells its resize frame is dragged to, at each
    // step of the drag. The dock's other items go back to where they were as
    // it began first, so an icon that stepped aside as the
    // widget grew has its slot again when it is made smaller in the same
    // drag; then what is in the way steps aside as for a drop, or is lain
    // over. The same model when there is no room.
    fun placed(model: LauncherModel, itemId: String, cells: Cells, grid: Grid, start: DragStart): LauncherModel {
        val widget = model.items.firstOrNull {
            it.id == itemId && it.container == ContainerType.DOCK && it.itemType == ItemType.WIDGET
        } ?: return model
        val back = DockFit.atHome(model, itemId, grid, start.home)
        val asked = Cells(cells.anchor, cells.spanX.coerceAtLeast(1), cells.spanY.coerceAtLeast(1))
        return DockFit.fitted(back, widget, asked, grid, start.under) ?: model
    }

    // Where an icon, folder or shortcut dropped on `rank` goes: there, over a
    // widget too where that is allowed; else, when it is one of a widget's
    // cells, the first free slot of the same
    // page; null when that page has none. A widget never trades places with
    // an icon: the icon's old place may be a folder, or a cell too small.
    fun landing(model: LauncherModel, rank: Int, movingId: String?, grid: Grid): Int? {
        val blocks = shown(model.items.filter { it.id != movingId }, grid).filter { grid.overlap.keepsOff(it.item) }
        val underWidget = blocks.filter { it.isWidget }.flatMapTo(HashSet()) { it.cells(grid) }
        if (rank !in underWidget) return rank
        val taken = blocks.flatMapTo(HashSet()) { it.cells(grid) }
        return grid.pageRanks(grid.page(rank)).firstOrNull { it !in taken }
    }

    // Every widget the dock draws no taller than what its band has from its
    // bottom row up, stored so: for a dock whose rows or fold changed
    // (DockRows.reshapeEvery). It keeps its place and its width. The same
    // model when all fit.
    fun inBands(model: LauncherModel, grid: Grid): LauncherModel {
        fun fitted(item: LauncherItem): LauncherItem {
            val docked = item.container == ContainerType.DOCK && item.itemType == ItemType.WIDGET
            if (!docked || item.rank !in 0 until grid.slots) return item
            val room = grid.bandTop(grid.row(item.rank)) - grid.row(item.rank)
            return if (item.spanY > room) item.copy(spanY = room) else item
        }
        val items = model.items.map(::fitted)
        return if (items == model.items) model else model.copy(items = items)
    }

    // The cells the item is drawn on in this model, empty when it isn't.
    fun cellsOf(model: LauncherModel, itemId: String, grid: Grid): List<Int> =
        shown(model.items, grid).firstOrNull { it.item.id == itemId }?.cells(grid).orEmpty()
}

// Nebula: finding a docked widget its cells (DockSpans' drops and resizes).
private object DockFit {

    data class Size(val wide: Int, val tall: Int) {
        // No wider than the dock, no taller than the band the cell `hit` is in.
        fun within(grid: DockSpans.Grid, hit: Int): Size =
            Size(wide.coerceIn(1, grid.columns), tall.coerceIn(1, grid.bandRows(grid.row(hit))))

        // This size, then narrower ones, then shorter ones, down to a cell.
        fun andSmaller(): List<Size> = (wide downTo 1).map { Size(it, tall) } + (tall - 1 downTo 1).map { Size(1, it) }
    }

    // The dock's other items back on the ranks they had (`home`), where no
    // item that came since keeps them off one. Two may have shared a rank.
    fun atHome(model: LauncherModel, widgetId: String, grid: DockSpans.Grid, home: Map<String, Int>): LauncherModel {
        fun homed(item: LauncherItem) =
            item.container == ContainerType.DOCK && item.id != widgetId && item.id in home
        val newcomers = model.items.filter { it.container == ContainerType.DOCK && it.id != widgetId && !homed(it) }
        val theirs = DockSpans.shown(newcomers, grid).filter { grid.overlap.keepsOff(it.item) }
            .flatMapTo(HashSet()) { it.cells(grid) }
        if (model.items.filter(::homed).any { home.getValue(it.id) in theirs }) return model
        return model.copy(items = model.items.map { if (homed(it)) it.copy(rank = home.getValue(it.id)) else it })
    }

    // The block's bottom-left cell with `hit` in its middle, inside the page
    // and the band of `hit`.
    private fun anchor(hit: Int, size: Size, grid: DockSpans.Grid): Int = grid.rank(
        grid.page(hit),
        (grid.row(hit) - (size.tall - 1) / 2)
            .coerceIn(grid.bandBottom(grid.row(hit)), grid.bandTop(grid.row(hit)) - size.tall),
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
        ?.firstNotNullOfOrNull { fitted(model, widget, DockSpans.Cells(anchor(hit, it, grid), it.wide, it.tall), grid) }

    // The widget on `cells`. The icons on those cells move
    // to the free slots of that page, then of the other pages, then onto
    // widgets where that is allowed; null when
    // there are too few, another widget is in the way, or the cells run off
    // the page. Nothing is in a Blur panel's way, nor what may be lain over,
    // nor `under`, the items the widget already shared cells with.
    fun fitted(
        model: LauncherModel,
        widget: LauncherItem,
        cells: DockSpans.Cells,
        grid: DockSpans.Grid,
        under: Set<String> = emptySet()
    ): LauncherModel? {
        val (anchor, wide, tall) = cells
        val wanted = grid.cells(anchor, wide, tall).toSet()
        val others = DockSpans.shown(model.items.filter { it.id != widget.id }, grid)
        val keepOff = others.filter { grid.overlap.keepsOff(it.item) }
        val (touched, clear) = keepOff.partition { block -> block.cells(grid).any { it in wanted } }
        val inWay = touched.filter { it.item.id !in under && !widget.isBlurPanel }
        val taken = wanted + clear.flatMap { it.cells(grid) }
        val covered = DockLayers.covered(others, grid)
        val free = (grid.pageRanks(grid.page(anchor)) + (0 until grid.slots)).distinct().filter { it !in taken }
            .sortedBy { it in covered }
        val room = grid.holds(anchor, wide, tall) && inWay.none { it.isWidget } && free.size >= inWay.size
        if (!room) return null
        val moved = inWay.mapIndexed { index, block -> block.item.id to free[index] }.toMap()
        val placed = WidgetUnits.withSteps(
            widget.copy(
                container = ContainerType.DOCK, rank = anchor, spanX = wide, spanY = tall,
                cellX = 0, cellY = 0, workspaceX = null, workspaceY = null, folderId = null, overhangs = false
            ),
            WidgetUnits.WHOLES
        )
        val items = model.items.map { item ->
            if (item.id == widget.id) placed else moved[item.id]?.let { item.copy(rank = it) } ?: item
        }
        val next = model.copy(items = if (model.items.any { it.id == widget.id }) items else items + placed)
        return moved.keys.fold(next) { now, id -> DockLayers.onTop(now, id, grid) }
    }
}
