package com.supernova.launcher.ui

import com.supernova.launcher.widget.FolderWidgetSettings
import kotlin.math.min

// Nebula: how a Folder widget lays its icons out in the size it was given:
// its columns, how many rows show at once, each cell's size, and whether
// there is more to scroll to, up and down. The cells always fill the widget.
//
// Columns or rows set by hand are kept, whatever the size; left on Auto
// (FolderWidgetSettings.AUTO) they are the ones that give each icon the most
// room, and where not every icon fits, as many as do. Pure, in px, for a
// plain unit test.
data class FolderWidgetGrid(
    val columns: Int,
    val rows: Int,
    val cellWidth: Int,
    val cellHeight: Int,
    val scrolls: Boolean
) {
    data class Box(val width: Int, val height: Int) {
        val isEmpty: Boolean get() = width <= 0 || height <= 0
    }

    // One icon with its label: the narrowest and lowest it is drawn at its
    // full size, and the lowest it can be shrunk to by rows set by hand.
    data class Tile(val width: Int, val height: Int, val lowest: Int)

    companion object {
        fun fit(count: Int, box: Box, tile: Tile, set: FolderWidgetSettings): FolderWidgetGrid {
            val icons = count.coerceAtLeast(1)
            val most = Box((box.width / tile.width).coerceAtLeast(1), (box.height / tile.height).coerceAtLeast(1))
            // The rows set, or as many of them as can be drawn; 0 for Auto.
            val setRows = min(set.rows, (box.height / tile.lowest.coerceAtLeast(1)).coerceAtLeast(1))
            val columns = when {
                set.columns > 0 -> set.columns
                setRows > 0 -> rowsFor(icons, setRows).coerceAtMost(most.width)
                else -> roomiest(icons, box, tile, most)
            }
            val needed = rowsFor(icons, columns)
            val rows = if (setRows > 0) setRows else min(needed, most.height)
            return FolderWidgetGrid(
                columns, rows, (box.width / columns).coerceAtLeast(1), (box.height / rows).coerceAtLeast(1),
                scrolls = needed > rows
            )
        }

        // Of the columns that show every icon, those whose tightest side has
        // the most room; between equals the ones with the fewest empty cells,
        // then the most columns. None shows them all: as many as fit.
        private fun roomiest(icons: Int, box: Box, tile: Tile, most: Box): Int =
            (1..min(most.width, icons)).filter { rowsFor(icons, it) <= most.height }
                .maxWithOrNull(
                    compareBy<Int> { room(box, tile, it, rowsFor(icons, it)) }
                        .thenByDescending { it * rowsFor(icons, it) - icons }
                        .thenBy { it }
                ) ?: most.width

        private fun room(box: Box, tile: Tile, columns: Int, rows: Int): Float =
            min(box.width / (columns * tile.width).toFloat(), box.height / (rows * tile.height).toFloat())

        // How many lines of that many it takes to hold them all.
        private fun rowsFor(icons: Int, each: Int): Int = (icons + each - 1) / each
    }
}
