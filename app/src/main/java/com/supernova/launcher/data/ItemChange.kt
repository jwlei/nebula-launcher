package com.supernova.launcher.data

import com.supernova.launcher.modes.HomePlace

// Nebula: what one change did to the home screen's items, for its Undo: the
// ones it took away or changed, as they were, the ids of the ones it
// brought, and the home screen it was made on. Select apps does all three
// at once.
class ItemChange(val items: List<LauncherItem>, val addedIds: Set<String>, val home: HomePlace) {

    // The new ones go, and the others come back as ItemRemoval.replaced()
    // puts them, a folder that gave way included.
    fun undone(current: LauncherModel, cols: Int, rows: Int, dockSlots: Int): LauncherModel =
        ItemRemoval.replaced(
            current.copy(items = current.items.filterNot { it.id in addedIds }), items, cols, rows, dockSlots
        )

    companion object {
        fun between(before: LauncherModel, after: LauncherModel): ItemChange {
            val was = before.items.mapTo(HashSet()) { it.id }
            val now = after.items.associateBy { it.id }
            return ItemChange(before.items.filter { now[it.id] != it }, now.keys - was, HomePlace.of(before))
        }
    }
}
