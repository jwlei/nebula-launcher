package com.supernova.launcher.ui

import kotlin.math.min
import kotlin.math.roundToInt

// Nebula: how an icon or a folder larger than one cell sets its parts in its
// tile (LargeIcons.kt, #19): the icon as large as the tile's shorter side
// allows, the label under it, or beside it in a tile at least twice as wide
// as it is tall. `startPx`: the icon's gap to the tile's side, beside a label.
internal data class TileArrangement(val beside: Boolean, val iconPx: Int, val labelRoomPx: Int, val startPx: Int) {

    // The tile as it is laid out: its size, and how many cells that is, in
    // parts of one while it is being resized.
    data class Tile(val width: Int, val height: Int, val spanX: Float, val spanY: Float)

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
            // on the last row's label line. A plate's margins take from the
            // rows, not from an icon there is room for.
            val rowsFill = (tile.height - cell.height + cell.iconPx)
                .coerceAtLeast(min(cell.iconPx, tile.height - cell.padPx * 2))
            val beside = labelled && tile.spanX >= WIDE * tile.spanY
            val room = if (beside) (tile.width * MAX_SHARE_BESIDE).toInt() else tile.width - cell.padPx * 2
            val icon = min(rowsFill, room).coerceAtLeast(1)
            val under = tile.height - icon - cell.padPx * 2
            return TileArrangement(
                beside, icon,
                labelRoomPx = (if (beside) tile.height - cell.padPx * 2 else under).coerceAtLeast(0),
                startPx = start(tile, cell, icon)
            )
        }

        // In line with the icons of the column it starts in, and no closer to
        // the side than to the tile's top.
        private fun start(tile: Tile, cell: Cell, icon: Int): Int {
            val margin = (tile.spanX * cell.width - tile.width) / 2f
            val column = (cell.width - cell.iconPx) / 2f - margin
            return min(column, (tile.height - icon) / 2f).roundToInt().coerceAtLeast(cell.padPx)
        }
    }
}
