package com.supernova.launcher.data.imports

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

// Nebula: the widgets another launcher kept in its dock. The dock here holds
// icons and folders only, so each goes onto a home page, as wide a share of
// it as it was of the dock: on the page Home lands on, in the lowest row with
// the room and as near its place in the dock as that row has; on the nearest
// page with room where that one has none; and on a page of its own after the
// last where no page has any.
internal object DockWidgets {

    private data class Cell(val x: Int, val y: Int)

    private class Size(val cols: Int, val rows: Int)

    // The dock's widgets as items of the home screen, on a grid of [cols]
    // by [rows].
    fun onPages(layout: ForeignLayout, cols: Int, rows: Int): List<ForeignItem> {
        val docked = layout.items.filter { it.place == ForeignPlace.DOCK }
        val widgets = docked.filter { it.kind == ForeignKind.WIDGET }
        if (widgets.isEmpty()) return emptyList()
        val grid = Size(cols, rows)
        val slots = max(layout.grid.dockSlots ?: 1, ceil(docked.maxOf { it.x + it.spanX } - EDGE).toInt())
        val taken = layout.items.filter { it.place == ForeignPlace.DESKTOP }
            .groupBy { it.page }.mapValuesTo(HashMap()) { (_, items) -> items.flatMapTo(HashSet(), ::cells) }
        val home = layout.homePage
        // Home, then the pages after it, then those before, nearest first.
        val pages = (taken.keys + home).distinct()
            .sortedWith(compareBy({ it != home }, { it < home }, { abs(it - home) })).toMutableList()
        return widgets.sortedWith(compareBy({ it.page }, { it.x })).map { widget ->
            val wide = (widget.spanX * cols / slots).roundToInt().coerceIn(1, cols)
            val tall = ceil(widget.spanY - EDGE).toInt().coerceIn(1, rows)
            val wanted = (widget.x * cols / slots).roundToInt().coerceIn(0, cols - wide)
            val spot = pages.firstNotNullOfOrNull { page ->
                free(taken[page].orEmpty(), grid, Size(wide, tall), wanted)?.let { page to it }
            } ?: ((pages.max() + 1).also { pages += it } to Cell(wanted, rows - tall))
            val moved = widget.copy(
                place = ForeignPlace.DESKTOP, page = spot.first,
                x = spot.second.x.toFloat(), y = spot.second.y.toFloat(),
                spanX = wide.toFloat(), spanY = tall.toFloat()
            )
            taken.getOrPut(spot.first, ::HashSet) += cells(moved)
            moved
        }
    }

    // The lowest row with a free block of the size, at the column nearest
    // the wanted one.
    private fun free(taken: Set<Cell>, grid: Size, size: Size, wanted: Int): Cell? =
        (grid.rows - size.rows downTo 0).firstNotNullOfOrNull { y ->
            (0..grid.cols - size.cols).sortedBy { abs(it - wanted) }
                .firstOrNull { x -> block(x, y, size).none(taken::contains) }
                ?.let { Cell(it, y) }
        }

    private fun block(x: Int, y: Int, size: Size): List<Cell> =
        (0 until size.cols).flatMap { dx -> (0 until size.rows).map { dy -> Cell(x + dx, y + dy) } }

    // Every cell an item touches, one on half cells both it sits across.
    private fun cells(item: ForeignItem): List<Cell> {
        val xs = floor(item.x + EDGE).toInt().coerceAtLeast(0) until ceil(item.x + item.spanX - EDGE).toInt()
        val ys = floor(item.y + EDGE).toInt().coerceAtLeast(0) until ceil(item.y + item.spanY - EDGE).toInt()
        return xs.flatMap { x -> ys.map { y -> Cell(x, y) } }
    }

    private const val EDGE = 0.05f
}
