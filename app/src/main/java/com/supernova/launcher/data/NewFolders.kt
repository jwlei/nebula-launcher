package com.supernova.launcher.data

// Nebula: folders made by hand, with Smart folders on or off.
object NewFolders {

    // A drawer folder just made, ahead of the other folders, and held by the
    // tab it was made in (its id; null: the main list). The others keep the
    // order they have, numbered or by name.
    fun added(stored: List<DrawerGroup>, folder: DrawerGroup, tab: String?): List<DrawerGroup> {
        val first = minOf(0, stored.minOfOrNull { it.order } ?: 0) - 1
        val held = stored.map {
            if (it.id == tab && it.type == DrawerGroupType.TAB) {
                it.copy(members = it.members + TabFolders.keyOf(folder.id))
            } else {
                it
            }
        }
        return held + folder.copy(order = first)
    }

    // A folder in the place of an icon on the home screen or the dock, with
    // that icon first in it and the others (each with its new item's id)
    // after. With no others nothing changes: one app makes no folder.
    fun around(
        current: LauncherModel,
        itemId: String,
        folder: Pair<String, String>,
        others: List<Pair<LaunchableApp, String>>
    ): LauncherModel {
        val item = current.items.firstOrNull { it.id == itemId && it.container != ContainerType.FOLDER }
        if (item == null || others.isEmpty()) return current
        val (folderId, name) = folder
        val placed = LauncherItem(
            id = folderId, itemType = ItemType.FOLDER, container = item.container, page = item.page,
            cellX = item.cellX, cellY = item.cellY, workspaceX = item.workspaceX, workspaceY = item.workspaceY,
            spanX = item.spanX, spanY = item.spanY, rank = item.rank, label = name
        )
        val member = item.copy(
            container = ContainerType.FOLDER, folderId = folderId, workspaceX = null, workspaceY = null, rank = 0
        )
        val items = current.items.flatMap { if (it.id == itemId) listOf(placed, member) else listOf(it) }
        return FolderChecklist.applied(current.copy(items = items), folderId, others, emptySet())
    }
}
