package com.supernova.launcher.modes

import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.WidgetUnits

// What the pieces are laid out in, and how.
class PieceRoom(
    val cols: Int,
    val rows: Int,
    val lettersOnLeft: Boolean = false,
    // Whether a list laid out the first time gets its dock (ListDock), and
    // the ids for what goes in it.
    val dock: Boolean = false,
    val newId: () -> String = { "" },
    val label: (HomePiece) -> String = { "" }
)

// Where a mode's pieces lie on the grid, until they are moved by hand.
internal object PiecePlaces {

    // Where the pieces start. The list has the lower two thirds, its letters
    // and search button down the side; Search by index the lower half.
    fun first(mode: LauncherMode, room: PieceRoom): List<LauncherItem> {
        val cols = room.cols
        val rows = room.rows
        fun piece(piece: HomePiece, x: Int, y: Int, spanX: Int, spanY: Int) = LauncherItem(
            id = "piece-${piece.name}", itemType = ItemType.WIDGET, cellX = x, cellY = y,
            spanX = spanX.coerceAtLeast(1), spanY = spanY.coerceAtLeast(1),
            widgetProvider = piece.provider, label = room.label(piece)
        )
        val top = rows / LIST_TOP
        return when (mode) {
            LauncherMode.GRID -> emptyList()
            LauncherMode.LIST -> listOf(
                piece(HomePiece.LIST, 0, top, cols - 1, rows - top),
                piece(HomePiece.LETTERS, cols - 1, top, 1, rows - top - 1),
                piece(HomePiece.SEARCH, cols - 1, rows - 1, 1, 1)
            ).let { if (room.lettersOnLeft) mirrored(it, cols) else it }
            // Counted in half cells when the rows don't halve.
            LauncherMode.INDEX -> listOf(
                if (rows % 2 == 0) {
                    piece(HomePiece.INDEX, 0, rows / 2, cols, rows / 2)
                } else {
                    WidgetUnits.withSteps(piece(HomePiece.INDEX, 0, rows, cols * 2, rows), WidgetUnits.Steps(2, 2))
                }
            )
        }
    }

    // The items with the letters on that side, the other pieces with them.
    fun withLettersOn(items: List<LauncherItem>, left: Boolean, cols: Int): List<LauncherItem> {
        val letters = items.firstOrNull { it.homePiece == HomePiece.LETTERS } ?: return items
        val onLeft = letters.cellX * 2 + letters.spanX < widthOf(letters, cols)
        return if (onLeft == left) items else mirrored(items, cols)
    }

    private fun mirrored(items: List<LauncherItem>, cols: Int): List<LauncherItem> = items.map { item ->
        if (item.homePiece == null) item else item.copy(cellX = widthOf(item, cols) - item.cellX - item.spanX)
    }

    // The grid's width in the cells the item is counted in.
    private fun widthOf(item: LauncherItem, cols: Int): Int = cols * WidgetUnits.of(item).x

    private const val LIST_TOP = 3
}
