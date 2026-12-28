package com.supernova.launcher.ui

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Nebula: how an icon or a folder larger than one cell sets its parts in its
// tile (LargeIcons.kt, #19): the icon as large as the tile's shorter side
// allows, the label under it, or beside it in a tile at least twice as wide
// as it is tall. `startPx`: the icon's gap to the tile's side, beside a label.
internal data class TileArrangement(val beside: Boolean, val iconPx: Int, val labelRoomPx: Int, val startPx: Int) {

    // The tile as it is laid out: its size, how many cells that is, in parts
    // of one while it is being resized, and the padding it keeps inside,
    // wider on a plate (TileBackground) than the cell's.
    data class Tile(val width: Int, val height: Int, val spanX: Float, val spanY: Float, val padPx: Int)

    // The page's one-cell icon: its cell, its box fitted into that, and the
    // padding it keeps to it.
    data class Cell(val width: Int, val height: Int, val iconPx: Int, val padPx: Int)

    companion object {
        // Beside its label an icon takes no more of the tile's width, so a
        // name fits next to it.
        const val MAX_SHARE_BESIDE = 0.4f
        private const val WIDE = 2f

        fun of(tile: Tile, cell: Cell, labelled: Boolean): TileArrangement {
            // An icon in one row is the grid's own size. Each row more adds a
            // cell, so its top is on the first row's icon line and its label
            // on the last row's label line. A plate's margins take from an
            // icon only where they have to: for the label under it.
            val beside = labelled && tile.spanX >= WIDE * tile.spanY
            val rows = if (labelled && !beside) tile.height else (tile.spanY * cell.height).toInt()
            val share = if (beside) (tile.spanX * cell.width * MAX_SHARE_BESIDE).toInt() else tile.width
            val side = min(tile.width, tile.height)
            // The plate's own padding holds back what the icon grows by. The
            // grid's size it keeps as near the edge as in a cell of its own.
            val grown = min(rows - cell.height + cell.iconPx, side - tile.padPx * 2)
            val own = min(cell.iconPx, side - cell.padPx * 2)
            val icon = min(max(grown, own), share).coerceAtLeast(1)
            val under = tile.height - icon - tile.padPx * 2
            return TileArrangement(
                beside, icon,
                labelRoomPx = (if (beside) tile.height - tile.padPx * 2 else under).coerceAtLeast(0),
                startPx = start(tile, cell, icon)
            )
        }

        // In line with the icons of the column it starts in, and no closer to
        // the side than to the tile's top.
        private fun start(tile: Tile, cell: Cell, icon: Int): Int {
            val margin = (tile.spanX * cell.width - tile.width) / 2f
            val column = (cell.width - cell.iconPx) / 2f - margin
            return min(column, (tile.height - icon) / 2f).roundToInt().coerceAtLeast(tile.padPx)
        }
    }
}
