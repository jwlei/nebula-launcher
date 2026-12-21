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
        fun piece(piece: HomePiece, x: Int, y: Int, spanX: Int, spanY: Int) = LauncherItem(
            id = "piece-${piece.name}", itemType = ItemType.WIDGET, cellX = x, cellY = y,
            spanX = spanX.coerceAtLeast(1), spanY = spanY.coerceAtLeast(1),
            widgetProvider = piece.provider, label = room.label(piece)
        )
        val top = rows / LIST_TOP
        return when (mode) {
            LauncherMode.GRID -> emptyList()
            LauncherMode.LIST -> listOf(piece(HomePiece.LIST, 0, top, cols, rows - top))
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

    // The List launcher put on a home screen from the widget picker: cell
    // and spans as x to y.
    fun listLauncher(page: Int, cell: Pair<Int, Int>, spans: Pair<Int, Int>, label: String) = LauncherItem(
        id = java.util.UUID.randomUUID().toString(), itemType = ItemType.WIDGET, page = page,
        cellX = cell.first, cellY = cell.second,
        spanX = spans.first.coerceAtLeast(1), spanY = spans.second.coerceAtLeast(1),
        widgetProvider = HomePiece.LIST.provider, label = label
    )

    // The home search bar placed freely: a row of the page, edge to edge.
    // One a home screen, so it goes by the piece's own id.
    fun bar(page: Int, row: Int, cols: Int, label: String) = LauncherItem(
        id = "piece-${HomePiece.BAR.name}", itemType = ItemType.WIDGET, page = page,
        cellX = 0, cellY = row.coerceAtLeast(0), spanX = cols.coerceAtLeast(1), spanY = 1,
        widgetProvider = HomePiece.BAR.provider, label = label
    )

    private const val LIST_TOP = 3
}
