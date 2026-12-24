package com.supernova.launcher.modes

import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.WidgetUnits

// What the pieces are laid out in, and how.
class PieceRoom(
    val cols: Int,
    val rows: Int,
    // Whether a list laid out the first time gets its dock (ListDock), and
    // the ids for what goes in it.
    val dock: Boolean = false,
    val newId: () -> String = { "" },
    val label: (HomePiece) -> String = { "" }
)

// Where a mode's pieces lie on the grid, until they are moved by hand.
object PiecePlaces {

    // Where the pieces start. The List launcher has the lower two thirds;
    // Search by index the lower half.
    fun first(mode: LauncherMode, room: PieceRoom): List<LauncherItem> {
        val cols = room.cols
        val rows = room.rows
        fun piece(piece: HomePiece, cell: Pair<Int, Int>, spans: Pair<Int, Int>) =
            item(piece, cell, spans, room.label(piece))
        val top = rows / LIST_TOP
        return when (mode) {
            LauncherMode.GRID -> emptyList()
            LauncherMode.LIST -> listOf(piece(HomePiece.LIST, 0 to top, cols to rows - top))
            // Counted in half cells when the rows don't halve.
            LauncherMode.INDEX -> listOf(
                if (rows % 2 == 0) {
                    piece(HomePiece.INDEX, 0 to rows / 2, cols to rows / 2)
                } else {
                    WidgetUnits.withSteps(piece(HomePiece.INDEX, 0 to rows, cols * 2 to rows), WidgetUnits.Steps(2, 2))
                }
            )
        }
    }

    // The List launcher put on a home screen from the widget picker,
    // under a new id each time.
    fun listLauncher(page: Int, cell: Pair<Int, Int>, spans: Pair<Int, Int>, label: String): LauncherItem =
        item(HomePiece.LIST, cell, spans, label, page).copy(id = java.util.UUID.randomUUID().toString())

    // The home search bar placed freely: a row of the page, edge to edge.
    // One a home screen, so it goes by the piece's own id.
    fun bar(page: Int, row: Int, cols: Int, label: String): LauncherItem =
        item(HomePiece.BAR, 0 to row.coerceAtLeast(0), cols to 1, label, page)

    // cell and spans as x to y.
    private fun item(piece: HomePiece, cell: Pair<Int, Int>, spans: Pair<Int, Int>, label: String, page: Int = 0) =
        LauncherItem(
            id = piece.itemId, itemType = ItemType.WIDGET, page = page,
            cellX = cell.first, cellY = cell.second,
            spanX = spans.first.coerceAtLeast(1), spanY = spans.second.coerceAtLeast(1),
            widgetProvider = piece.provider, label = label
        )

    private const val LIST_TOP = 3
}
