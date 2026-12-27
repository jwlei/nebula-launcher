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

    // Its place in a tab's own order (DrawerExtras.orders, by the rows' keys),
    // which puts a row it doesn't know last: where the app it was made on
    // stands, or first for one made from a menu.
    fun placed(order: List<String>, folderId: String, onto: String?): List<String> {
        val at = if (onto == null) 0 else order.indexOf(onto)
        return if (at < 0) order else order.toMutableList().apply { add(at, "$ROW$folderId") }
    }

    // That order without it again (Undo).
    fun unplaced(order: List<String>, folderId: String): List<String> = order - "$ROW$folderId"

    // What a folder's row is known by there, before its id.
    const val ROW = "folder/"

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
            spanX = item.spanX, spanY = item.spanY, tileBackground = item.tileBackground, tileStyle = item.tileStyle,
            rank = item.rank, label = name
        )
        val member = item.copy(
            container = ContainerType.FOLDER, folderId = folderId, workspaceX = null, workspaceY = null, rank = 0
        )
        val items = current.items.flatMap { if (it.id == itemId) listOf(placed, member) else listOf(it) }
        return FolderChecklist.applied(current.copy(items = items), folderId, others, emptySet())
    }
}
