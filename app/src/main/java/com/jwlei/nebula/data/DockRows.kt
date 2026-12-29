package com.jwlei.nebula.data

import com.jwlei.nebula.modes.LauncherModes

// Nebula: a dock of up to five rows. A slot is stored as
// rank page * perPage + row * dockCount + column, so with one row a rank
// means what it always has. Row 0 is the bottom row, the one a single-row
// dock has; the rows added go above it (ui/DockGridLayout).
// The dock can fold, with Expandable dock on (pref dockExpandable): pref
// dockRows is the rows always showing, the bottom ones, and dockExpandedRows
// the rows of the whole dock, the rest shown above them while it is expanded
// (ui/DockFold). Off, the dock is its dockRows rows, up to five all the same,
// and dockExpandedRows waits as stored. Items are stored on the whole
// dock's grid, so the fold is only which rows are drawn; a widget stays on
// one side of it (DockSpans.Grid.fold).
object DockRows {

    const val MAX = 5

    // The grid's rows, the whole dock's: what every rank is counted with.
    fun rows(prefs: LauncherPrefs): Int =
        if (prefs.dock.dockExpandable) {
            maxOf(shown(prefs), prefs.dock.dockExpandedRows.coerceIn(0, MAX))
        } else {
            shown(prefs)
        }

    // The rows of the folded dock, which always show.
    fun shown(prefs: LauncherPrefs): Int = prefs.dock.dockRows.coerceIn(1, MAX)

    // Whether there are rows to expand to: the switch on, and an expanded
    // size above the rows always showing.
    fun expandable(prefs: LauncherPrefs): Boolean = rows(prefs) > shown(prefs)

    fun perPage(prefs: LauncherPrefs): Int = perPage(prefs.dock.dockCount, rows(prefs))

    fun perPage(count: Int, rows: Int): Int = count.coerceAtLeast(1) * rows.coerceIn(1, MAX)

    fun slots(prefs: LauncherPrefs): Int = perPage(prefs) * prefs.dock.dockPages.coerceAtLeast(1)

    // The dock's items past its last slot: stored, not drawn, until the dock
    // has room for them again. Not the ones parked with Expandable dock off,
    // which its switch counts (DockParked).
    fun leftOut(model: LauncherModel, prefs: LauncherPrefs): Int {
        val slots = slots(prefs)
        return model.items.count {
            it.container == ContainerType.DOCK && it.rank >= slots && !DockParked.isParked(it.rank)
        }
    }

    // The dock's columns as near to asked as leave every icon it draws now in
    // its page, row and column, for a change of columns made elsewhere than at
    // the dock (Quick start). The ones it has always do.
    fun columnsKeeping(model: LauncherModel, prefs: LauncherPrefs, asked: Int): Int {
        val now = prefs.dock.dockCount
        val rows = rows(prefs)
        fun place(rank: Int, count: Int) =
            Triple(rank / perPage(count, rows), rank % perPage(count, rows) / count, rank % count)
        val drawn = model.items.filter { it.container == ContainerType.DOCK && it.rank < slots(prefs) }
        val nearest = if (asked < now) asked..now else asked downTo now
        return nearest.first { count -> drawn.all { place(it.rank, count) == place(it.rank, now) } }
    }

    // Every home screen's dock regridded, other styles' and waiting screens'
    // too, as the rows are prefs for all of them. Each keeps its own columns
    // (countOf a screen's key, ScreenLayouts.onScreen). The grid's rows
    // alone: a widget's stored height stays as it is where the new rows or a
    // new fold leave it less room, and it is drawn as tall as fits
    // (DockSpans.shown), so it has its height again with the room.
    fun regridEvery(model: LauncherModel, countOf: (String) -> Int, from: Int, to: Int, pages: Int): LauncherModel =
        LauncherModes.onEvery(model) { regrid(it, countOf(it.screen), from, to, pages) }

    // Each icon keeps its page, row and column. One on a row that is gone
    // takes the first free slot on any page, else waits past the last one, as
    // an icon does when the dock loses columns or pages. One that was waiting
    // there already (its page is past the last) is placed the same way: read
    // as a page and a slot, its rank only moved further out, and a row taken
    // away and put back left its icons hidden. A parked one (DockParked) is
    // back on its own cell once its row is there, else stays parked.
    fun regrid(model: LauncherModel, count: Int, from: Int, to: Int, pages: Int): LauncherModel {
        val columns = count.coerceAtLeast(1)
        val before = perPage(columns, from)
        val after = perPage(columns, to)
        if (before == after) return model
        val dock = model.items.filter { it.container == ContainerType.DOCK }.sortedBy { it.rank }
        val placed = mutableMapOf<String, Int>()
        val homeless = mutableListOf<LauncherItem>()
        val pageCount = pages.coerceAtLeast(1)
        val (parked, there) = dock.partition { DockParked.isParked(it.rank) }
        there.forEach { item ->
            val page = item.rank / before
            val slot = item.rank % before
            val stays = page < pageCount && slot / columns < to.coerceIn(1, MAX)
            if (stays) placed[item.id] = page * after + slot else homeless += item
        }
        val capacity = after * pageCount
        val taken = placed.values.toMutableSet()
        val grid = DockSpans.Grid(columns, to.coerceIn(1, MAX), pageCount)
        parked.filter { DockParked.hasRow(it, grid) }.forEach { item ->
            val rank = DockParked.cellOf(item, grid)
            if (rank != null && taken.add(rank)) {
                placed[item.id] = rank
                // Nothing that waited for a slot is put under a widget's other cells.
                if (item.itemType == ItemType.WIDGET) taken += grid.cells(rank, item.spanX, item.spanY)
            } else {
                homeless += item
            }
        }
        var past = maxOf(capacity, (taken.maxOrNull() ?: -1) + 1)
        homeless.forEach { item ->
            val free = (0 until capacity).firstOrNull { it !in taken } ?: past++
            taken += free
            placed[item.id] = free
        }
        return model.copy(items = model.items.map { item -> placed[item.id]?.let { item.copy(rank = it) } ?: item })
    }
}
