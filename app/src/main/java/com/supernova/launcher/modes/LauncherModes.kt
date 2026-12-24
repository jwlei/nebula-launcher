package com.supernova.launcher.modes

import com.supernova.launcher.data.HomeLayout
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.WidgetUnits
import com.supernova.launcher.data.WorkspaceGeometry

// GRID is the home screen with its dock and the app drawer. The others are
// experimental: LIST an A-Z list, INDEX Search by index, each on a home
// screen of its own with room for widgets.
enum class LauncherMode { GRID, LIST, INDEX }

// What a mode puts on its home screen: grid items moved, resized, padded and
// removed as widgets are. They are stored as widgets with no widget id.
// LIST is the List launcher's frame (ListFrame), on its style's home screen
// or put on another's. LETTERS and SEARCH were pieces of their own before
// it; kept only to be read, and merged into it (ListFrameMerge). INDEX is
// Search by index's. BAR is the grid home screen's search bar placed freely
// (BarPiece), there while the bar's setting has it so (BarPieceSync).
enum class HomePiece {
    LIST, LETTERS, SEARCH, INDEX, BAR;

    val provider: String get() = PREFIX + name

    // Its item's id. Stored in layouts, so it stays as it is.
    val itemId: String get() = "piece-$name"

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
    // is laid out the first time. A style whose piece was taken off its home
    // screen gets it back here, when the style is picked: again, or after
    // another. That is the only way back, a style being nothing without it.
    fun switched(model: LauncherModel, mode: LauncherMode, room: PieceRoom): LauncherModel {
        val from = modeOf(model)
        if (from == mode) return withPieces(model, room)
        val kept = model.layouts[mode.name]
        val next = model.showing(kept ?: HomeLayout(items = PiecePlaces.first(mode, room))).copy(
            mode = if (mode == LauncherMode.GRID) "" else mode.name,
            layouts = model.layouts - mode.name + (from.name to model.layout())
        )
        val fresh = kept == null && mode == LauncherMode.LIST && room.dock
        return if (fresh) ListDock.filled(next, room.newId) else withPieces(next, room)
    }

    // The grid's home screen, whichever shows.
    fun grid(model: LauncherModel): LauncherModel =
        model.layouts[LauncherMode.GRID.name]?.takeIf { modeOf(model) != LauncherMode.GRID }
            ?.let(model::showing) ?: model

    // An edit meant for the grid's home screen, whichever shows.
    fun onGrid(model: LauncherModel, edit: (LauncherModel) -> LauncherModel): LauncherModel {
        if (modeOf(model) == LauncherMode.GRID) return edit(model)
        val edited = edit(grid(model))
        return model.copy(layouts = model.layouts + (LauncherMode.GRID.name to edited.layout()))
    }

    // An edit for every home screen: an app uninstalled, widget ids restored.
    // The screens that wait have theirs too (ScreenLayouts).
    fun onEvery(model: LauncherModel, edit: (LauncherModel) -> LauncherModel): LauncherModel =
        edit(model).copy(
            layouts = model.layouts.mapValues { (_, layout) -> edit(model.showing(layout)).layout() },
            screens = ScreenLayouts.onWaiting(model, edit)
        )

    fun itemsOf(model: LauncherModel): List<LauncherItem> =
        model.items + model.layouts.values.flatMap { it.items } + ScreenLayouts.waitingItems(model)

    // The pieces of the mode showing that were taken off, where they first
    // were, on the first page. Over what is there now, if it must be: a
    // widget can lie over another, and be moved.
    fun withPieces(model: LauncherModel, room: PieceRoom): LauncherModel {
        val cols = room.cols
        val rows = room.rows
        val held = model.items.mapNotNull { it.homePiece }
        val missing = PiecePlaces.first(modeOf(model), room).filterNot { it.homePiece in held }
        val placed = missing.fold(model) { current, piece ->
            val area = WorkspaceGeometry.itemRect(piece, cols, rows)
            val spot = if (WidgetUnits.fine(piece) || WorkspaceGeometry.isAreaFree(current, 0, area, cols, rows)) {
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
}

internal fun LauncherModel.layout() = HomeLayout(items, pageCount, defaultPage)

internal fun LauncherModel.showing(layout: HomeLayout): LauncherModel =
    copy(items = layout.items, pageCount = layout.pageCount, defaultPage = layout.defaultPage)
