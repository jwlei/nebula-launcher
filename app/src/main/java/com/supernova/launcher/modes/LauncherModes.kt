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
    fun switched(model: LauncherModel, mode: LauncherMode, room: PieceRoom): LauncherModel {
        val from = modeOf(model)
        if (from == mode) return model
        val kept = model.layouts[mode.name]
        val next = model.showing(kept ?: HomeLayout(items = PiecePlaces.first(mode, room))).copy(
            mode = if (mode == LauncherMode.GRID) "" else mode.name,
            layouts = model.layouts - mode.name + (from.name to model.layout())
        )
        return if (kept == null && mode == LauncherMode.LIST && room.dock) ListDock.filled(next, room.newId) else next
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

    // The A-Z list's letters on that side of the screen, with the list and
    // the search button changing sides too. Widgets stay, and so does
    // everything when the letters are there already, or were taken off.
    fun withLettersOn(model: LauncherModel, left: Boolean, cols: Int): LauncherModel =
        onEvery(model) { it.copy(items = PiecePlaces.withLettersOn(it.items, left, cols)) }
}

internal fun LauncherModel.layout() = HomeLayout(items, pageCount, defaultPage)

internal fun LauncherModel.showing(layout: HomeLayout): LauncherModel =
    copy(items = layout.items, pageCount = layout.pageCount, defaultPage = layout.defaultPage)
