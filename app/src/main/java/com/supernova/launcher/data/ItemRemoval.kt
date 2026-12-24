package com.supernova.launcher.data

// A home item's removal and the Undo that takes it back, pure for tests.
object ItemRemoval {

    // A folder goes with everything in it, the folders inside it included
    // (#369). An item removed from a folder can leave it with one, which
    // then takes the folder's place (#345); the Undo of that brings the
    // folder back through replaced().
    fun removed(current: LauncherModel, itemId: String): LauncherModel {
        val removedItem = current.items.firstOrNull { it.id == itemId }
        val removeIds = mutableSetOf(itemId)
        if (removedItem?.itemType == ItemType.FOLDER) {
            NestedFolders.contents(current.items, itemId).forEach { removeIds.add(it.id) }
        }
        val next = current.copy(items = current.items.filterNot { it.id in removeIds })
        return if (removedItem?.container == ContainerType.FOLDER) {
            LauncherRepository.withSparseFolderDissolved(next, removedItem.folderId)
        } else {
            next
        }
    }

    // What the Undo of removed() puts back through replaced(): every item
    // the removal took away or changed, as it was before. That is the item
    // and what it held, and where a folder gave way, the folder, the app
    // left in its place, and each folder above that went with it.
    fun taken(before: LauncherModel, itemId: String): List<LauncherItem> {
        val after = removed(before, itemId).items.associateBy { it.id }
        return before.items.filter { after[it.id] != it }
    }

    // The captured items replace whatever now has their ids, then go back
    // as LauncherRepository.restored() puts them.
    fun replaced(
        current: LauncherModel,
        items: List<LauncherItem>,
        cols: Int,
        rows: Int,
        dockSlots: Int
    ): LauncherModel {
        val ids = items.mapTo(mutableSetOf()) { it.id }
        val without = current.copy(items = current.items.filterNot { it.id in ids })
        return LauncherRepository.restored(without, items, cols, rows, dockSlots)
    }

    // Nebula: an app whose folder has gone since it was removed (the last
    // apps dragged out of it) comes back to the home page: held by no folder,
    // it would show nowhere.
    fun outOfLostFolders(current: LauncherModel, items: List<LauncherItem>): List<LauncherItem> {
        val folders = (current.items + items).filter { it.itemType == ItemType.FOLDER }.mapTo(HashSet()) { it.id }
        return items.map { item ->
            if (item.container != ContainerType.FOLDER || item.folderId in folders) {
                item
            } else {
                item.copy(
                    container = ContainerType.WORKSPACE, folderId = null, page = current.defaultPage,
                    cellX = 0, cellY = 0, workspaceX = null, workspaceY = null, rank = 0
                )
            }
        }
    }
}
