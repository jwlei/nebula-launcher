package com.supernova.launcher.data.imports

// A drawer folder put on the home screen or in the dock. The backup keeps it
// as a folder (or an icon) whose activity names the drawer folder in place of
// a class: "pkg/FOLDER:id", or "pkg/FOLDER:-2nn", the place its apps are kept
// in, for id nn. It comes over as Super Launcher places a drawer folder on home: a
// folder of its own, with the drawer folder's name, icon and apps. One whose
// drawer folder is gone is left out, not made an empty folder. Nebula: one
// inside a home folder comes over the same way, and so do the drawer folders
// a drawer folder holds.
internal object DrawerFolderItems {

    fun expanded(layout: ForeignLayout): ForeignLayout {
        val folders = layout.groups.orEmpty().filter { it.folder }.associateBy { it.id }
        // Ids for the items made here, clear of the backup's own.
        val opener = Opener(folders, (layout.items.maxOfOrNull { it.id } ?: 0L) + 1)
        val gone = layout.items.count { item -> folderId(item)?.let { it !in folders } == true }
        val items = layout.items.flatMap { item ->
            val id = folderId(item)
            when {
                id == null -> listOf(item)
                else -> folders[id]?.let { opener.opened(item, it, hashSetOf(id)) }.orEmpty()
            }
        }
        return layout.copy(items = items, unread = layout.unread + gone)
    }

    // The drawer folder an item opens, by its id; null for anything else.
    private fun folderId(item: ForeignItem): Long? = DrawerGroupTables.folderId(item.intent?.component?.second)

    private class Opener(private val folders: Map<Long, ForeignGroup>, private var nextId: Long) {

        // The item as a folder, then what it holds, its folders after its
        // apps. [opened] are the drawer folders already in it: each comes
        // once, so folders that hold each other end there.
        fun opened(item: ForeignItem, group: ForeignGroup, opened: MutableSet<Long>): List<ForeignItem> {
            val folder = item.copy(
                kind = ForeignKind.FOLDER,
                title = group.title.ifBlank { item.title },
                intent = null,
                icon = group.icon
            )
            val apps = group.apps.mapIndexed { rank, app -> app(app, folder.id, rank) }
            val held = group.folders.mapNotNull(folders::get)
                .filter { (it.apps.isNotEmpty() || it.folders.isNotEmpty()) && opened.add(it.id) }
            return listOf(folder) + apps + held.flatMapIndexed { index, inner ->
                opened(held(folder.id, apps.size + index), inner, opened)
            }
        }

        private fun held(folderId: Long, rank: Int) = ForeignItem(
            id = nextId++, kind = ForeignKind.FOLDER, place = ForeignPlace.FOLDER, parentId = folderId, rank = rank
        )

        private fun app(app: ForeignApp, folderId: Long, rank: Int) = ForeignItem(
            id = nextId++,
            kind = ForeignKind.APP,
            place = ForeignPlace.FOLDER,
            parentId = folderId,
            rank = rank,
            intent = IntentText(
                raw = "",
                action = null,
                categories = emptyList(),
                packageName = app.packageName,
                component = app.className?.let { app.packageName to it },
                extras = emptyMap()
            ),
            userSerial = app.userSerial
        )
    }
}
