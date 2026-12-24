package com.supernova.launcher.data

import com.supernova.launcher.modes.HomePlace

// Nebula: what one change did to the home screen's items, for its Undo: those
// it took away or changed, as they were, the ids of those it brought, and the
// home screen it was made on. Select apps does all three at once.
class ItemChange(val items: List<LauncherItem>, val addedIds: Set<String>, val home: HomePlace) {

    // The new ones go, and the others come back as ItemRemoval.replaced()
    // puts them, a folder that gave way included.
    fun undone(current: LauncherModel, cols: Int, rows: Int, dockSlots: Int): LauncherModel =
        ItemRemoval.replaced(
            current.copy(items = current.items.filterNot { it.id in addedIds }), items, cols, rows, dockSlots
        )

    companion object {
        // home: the one it was made on, where that isn't the one that shows.
        fun between(before: LauncherModel, after: LauncherModel, home: HomePlace = HomePlace.of(before)): ItemChange {
            val was = before.items.mapTo(HashSet()) { it.id }
            val now = after.items.associateBy { it.id }
            return ItemChange(before.items.filter { now[it.id] != it }, now.keys - was, home)
        }
    }
}
