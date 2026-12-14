package com.supernova.launcher.modes

import com.supernova.launcher.data.HomeLayout
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.WorkspaceGeometry

// GRID is the home screen with its dock and the app drawer. The others are
// experimental: LIST an A-Z list, INDEX Search by index, each on a home
// screen of its own with room for widgets.
enum class LauncherMode { GRID, LIST, INDEX }

// What a mode puts on its home screen: grid items moved, resized, padded and
// removed as widgets are. They are stored as widgets with no widget id.
enum class HomePiece(val mode: LauncherMode) {
    LIST(LauncherMode.LIST),
    LETTERS(LauncherMode.LIST),
    SEARCH(LauncherMode.LIST),
    INDEX(LauncherMode.INDEX);

    val provider: String get() = PREFIX + name

    companion object {
        private const val PREFIX = "nebula.piece/"

        fun of(provider: String?): HomePiece? =
            provider?.takeIf { it.startsWith(PREFIX) }?.let { key -> entries.firstOrNull { it.provider == key } }
    }
}

val LauncherItem.homePiece: HomePiece?
    get() = if (itemType == ItemType.WIDGET) HomePiece.of(widgetProvider) else null

// The home screens' layouts, one a mode. The one in use is the model's own
// items and pages, so everything that edits a home screen edits that; the
// others wait in LauncherModel.layouts and come back as they were left.
object LauncherModes {

    fun modeOf(model: LauncherModel): LauncherMode =
        LauncherMode.entries.firstOrNull { it.name == model.mode } ?: LauncherMode.GRID

    // model showing mode: the layout it had is kept, and mode's comes back, or
    // is laid out the first time.
    fun switched(
        model: LauncherModel,
        mode: LauncherMode,
        cols: Int,
        rows: Int,
        label: (HomePiece) -> String = { "" }
    ): LauncherModel {
        val from = modeOf(model)
        if (from == mode) return model
        val next = model.layouts[mode.name] ?: HomeLayout(items = pieces(mode, cols, rows, label))
        return show(model, next).copy(
            mode = if (mode == LauncherMode.GRID) "" else mode.name,
            layouts = model.layouts - mode.name + (from.name to layoutOf(model))
        )
    }

    // The grid's home screen, whichever shows.
    fun grid(model: LauncherModel): LauncherModel =
        model.layouts[LauncherMode.GRID.name]?.takeIf { modeOf(model) != LauncherMode.GRID }
            ?.let { show(model, it) } ?: model

    // An edit meant for the grid's home screen, whichever shows.
    fun onGrid(model: LauncherModel, edit: (LauncherModel) -> LauncherModel): LauncherModel {
        if (modeOf(model) == LauncherMode.GRID) return edit(model)
        val edited = edit(grid(model))
        return model.copy(layouts = model.layouts + (LauncherMode.GRID.name to layoutOf(edited)))
    }

    // An edit for every home screen: an app uninstalled, widget ids restored.
    fun onEvery(model: LauncherModel, edit: (LauncherModel) -> LauncherModel): LauncherModel =
        edit(model).copy(layouts = model.layouts.mapValues { (_, layout) -> layoutOf(edit(show(model, layout))) })

    fun itemsOf(model: LauncherModel): List<LauncherItem> = model.items + model.layouts.values.flatMap { it.items }

    // The pieces of the mode showing that were taken off, where they first
    // were, on the first page. Over what is there now, if it must be: a
    // widget can lie over another, and be moved.
    fun withPieces(model: LauncherModel, cols: Int, rows: Int, label: (HomePiece) -> String): LauncherModel {
        val held = model.items.mapNotNull { it.homePiece }
        val missing = pieces(modeOf(model), cols, rows, label).filterNot { it.homePiece in held }
        val placed = missing.fold(model) { current, piece ->
            val area = WorkspaceGeometry.itemRect(piece, cols, rows)
            val spot = if (piece.halfCells || WorkspaceGeometry.isAreaFree(current, 0, area, cols, rows)) {
                null
            } else {
                WorkspaceGeometry.findFreeCell(current, 0, piece.spanX, piece.spanY, cols, rows)
            }
            current.copy(
                items = current.items + (spot?.let { (x, y) -> piece.copy(cellX = x, cellY = y) } ?: piece)
            )
        }
        return placed
    }

    // Where the pieces start. The list has the lower two thirds, its letters
    // and search button down the side; Search by index the lower half.
    private fun pieces(
        mode: LauncherMode,
        cols: Int,
        rows: Int,
        label: (HomePiece) -> String
    ): List<LauncherItem> {
        fun piece(piece: HomePiece, x: Int, y: Int, spanX: Int, spanY: Int) = LauncherItem(
            id = "piece-${piece.name}", itemType = ItemType.WIDGET, cellX = x, cellY = y,
            spanX = spanX.coerceAtLeast(1), spanY = spanY.coerceAtLeast(1),
            widgetProvider = piece.provider, label = label(piece)
        )
        val top = rows / LIST_TOP
        return when (mode) {
            LauncherMode.GRID -> emptyList()
            LauncherMode.LIST -> listOf(
                piece(HomePiece.LIST, 0, top, cols - 1, rows - top),
                piece(HomePiece.LETTERS, cols - 1, top, 1, rows - top - 1),
                piece(HomePiece.SEARCH, cols - 1, rows - 1, 1, 1)
            )
            // Counted in half cells when the rows don't halve.
            LauncherMode.INDEX -> listOf(
                if (rows % 2 == 0) {
                    piece(HomePiece.INDEX, 0, rows / 2, cols, rows / 2)
                } else {
                    piece(HomePiece.INDEX, 0, rows, cols * 2, rows).copy(halfCells = true)
                }
            )
        }
    }

    private fun layoutOf(model: LauncherModel) = HomeLayout(model.items, model.pageCount, model.defaultPage)

    private fun show(model: LauncherModel, layout: HomeLayout): LauncherModel =
        model.copy(items = layout.items, pageCount = layout.pageCount, defaultPage = layout.defaultPage)

    private const val LIST_TOP = 3
}
