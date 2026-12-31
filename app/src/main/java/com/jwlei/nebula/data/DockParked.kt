package com.jwlei.nebula.data

import com.jwlei.nebula.modes.LauncherModes

// Nebula: the places of what is in the dock's upper rows, kept while
// Expandable dock is off (DockExpandable). The dock has no such rows then, so
// an item can't be stored at a rank there: it is parked, at a rank that says
// its page, row and column by itself, whatever columns the dock has. That is
// far past the last slot, so it is stored and not drawn like any item the
// dock has no room for. It is back on its cell as soon as the dock has that
// row again (DockRows.regrid): the switch on, or more rows always showing.
object DockParked {

    // Above any rank a dock can have, and wider than any page or row of one.
    private const val BASE = 1_000_000
    private const val PAGE = 10_000
    private const val ROW = 1_000

    data class Place(val page: Int, val row: Int, val column: Int)

    fun isParked(rank: Int): Boolean = rank >= BASE

    // Where a parked rank stands on the dock, null for any other rank.
    fun placeOf(rank: Int): Place? = (rank - BASE).takeIf { isParked(rank) }
        ?.let { Place(it / PAGE, it % PAGE / ROW, it % ROW) }

    // Whether the row a parked item stands in is there on `grid`, and its
    // cell there: null where the dock has lost its page or column since.
    fun hasRow(item: LauncherItem, grid: DockSpans.Grid): Boolean =
        placeOf(item.rank)?.let { it.row < grid.rows } == true

    fun cellOf(item: LauncherItem, grid: DockSpans.Grid): Int? = placeOf(item.rank)
        ?.takeIf { it.page < grid.pages && it.row < grid.rows && it.column < grid.columns }
        ?.let { grid.rank(it.page, it.row, it.column) }

    private fun rankOf(place: Place): Int = BASE + place.page * PAGE + place.row * ROW + place.column

    fun count(model: LauncherModel): Int =
        model.items.count { it.container == ContainerType.DOCK && isParked(it.rank) }

    // Every home screen's (DockRows.regridEvery), each with its own columns.
    fun parkEvery(model: LauncherModel, countOf: (String) -> Int, grid: DockSpans.Grid): LauncherModel =
        LauncherModes.onEvery(model) { park(it, grid.copy(columns = countOf(it.screen).coerceAtLeast(1))) }

    // What stands above the grid's fold parked, before those rows go. An
    // item past the last page was waiting already and has no place to keep.
    fun park(model: LauncherModel, grid: DockSpans.Grid): LauncherModel = model.copy(
        items = model.items.map { item ->
            val upper = item.container == ContainerType.DOCK && item.rank in 0 until grid.slots &&
                grid.row(item.rank) >= grid.fold
            if (!upper) return@map item
            item.copy(rank = rankOf(Place(grid.page(item.rank), grid.row(item.rank), grid.column(item.rank))))
        }
    )
}
