package com.supernova.launcher.data

import com.supernova.launcher.modes.HomePlace
import com.supernova.launcher.modes.ScreenLayouts

// Nebula: where an Undo puts home items back: the home screen they were taken
// from, on its own grid and dock. The phone can have been turned or unfolded,
// or the launcher style changed, while the Undo bar showed; the home screen
// that shows by then is left alone. Pure, for tests.
class UndoHome(
    private val place: HomePlace,
    private val cols: Int,
    private val rows: Int,
    // Over all the dock's pages.
    private val dockSlots: Int
) {
    // Removed items, as LauncherRepository.restored puts them.
    fun restored(model: LauncherModel, items: List<LauncherItem>): LauncherModel =
        edited(model) { LauncherRepository.restored(it, items, cols, rows, dockSlots) }

    // Items taken away or changed, as ItemRemoval.replaced puts them.
    fun replaced(model: LauncherModel, items: List<LauncherItem>): LauncherModel =
        edited(model) { ItemRemoval.replaced(it, items, cols, rows, dockSlots) }

    fun undone(model: LauncherModel, change: ItemChange): LauncherModel =
        edited(model) { change.undone(it, cols, rows, dockSlots) }

    // A sorted folder's own order. It moves nothing on the page, so no spot
    // is fitted.
    fun reordered(model: LauncherModel, folderId: String, orderedIds: List<String>): LauncherModel =
        place.edited(model) { FolderSort.reordered(it, folderId, orderedIds) }

    // It starts from the home screen as it is shown on its grid, and saves
    // the fitted spots only once something changes.
    private fun edited(model: LauncherModel, undo: (LauncherModel) -> LauncherModel): LauncherModel =
        place.edited(model) { current ->
            val shown = WorkspaceGeometry.fitted(current, cols, rows)
            val next = undo(shown)
            if (next == shown) current else next
        }

    companion object {
        // prefs: as stored, not as the screen that shows draws them.
        fun of(prefs: LauncherPrefs, place: HomePlace): UndoHome {
            val own = ScreenLayouts.onScreen(prefs, place.screen.key)
            return UndoHome(place, own.gridCols, own.gridRows, DockRows.slots(own))
        }
    }
}
