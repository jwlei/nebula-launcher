package com.supernova.launcher.data

// Nebula: the drawer dock as the drawer's folders go and come back.

// The folders an edit of the groups takes away: deleted, or turned into a
// tab. A smart folder left out as they are made again, its category empty for
// now, is not one of them (LauncherPreferences.withSmartGroups): its cell
// waits for it, as after a restore whose apps are still coming in.
internal fun foldersGone(before: List<DrawerGroup>, after: List<DrawerGroup>): Set<String> =
    folderIds(before) - folderIds(after)

private fun folderIds(groups: List<DrawerGroup>): Set<String> =
    groups.filter { it.type == DrawerGroupType.FOLDER }.mapTo(HashSet()) { it.id }

fun DrawerDock.withoutFolders(ids: Set<String>): DrawerDock = without(ids.mapTo(HashSet(), DrawerDock::folderKey))

// Those keys out of every tab's dock and the shared one, each leaving its
// cell empty.
internal fun DrawerDock.without(gone: Set<String>): DrawerDock {
    if (entries.values.none { keys -> keys.any(gone::contains) }) return this
    val kept = entries
        .mapValues { (_, keys) -> gapsNumbered(keys.map { if (it in gone) DrawerDock.gapKey(0) else it }) }
        .filterValues { it.isNotEmpty() }
    return copy(
        entries = kept, names = names - gone, spans = spans - gone, gestures = gestures - gone,
        swipeOpen = swipeOpen - gone, providers = providers - gone
    )
}

// A deleted folder back (Undo): in the cell it had before in each dock that
// held it, or the first empty one if that was taken since, with its own
// swipes and double tap.
fun DrawerDock.withFolderBack(before: DrawerDock, id: String): DrawerDock {
    val key = DrawerDock.folderKey(id)
    val back = before.entries.filterValues { key in it }
        .mapValues { (scope, keys) -> putBack(entries[scope].orEmpty(), key, keys.indexOf(key)) }
    return copy(
        entries = entries + back,
        gestures = gestures + before.gestures.filterKeys { it == key },
        swipeOpen = swipeOpen + before.swipeOpen.filter { it == key }
    )
}

private fun putBack(keys: List<String>, key: String, at: Int): List<String> {
    if (key in keys) return keys
    // Empty cells at the end aren't stored: they are counted in again.
    val cells = keys + List((at + 1 - keys.size).coerceAtLeast(0)) { DrawerDock.gapKey(0) }
    val free = if (DrawerDock.isGap(cells[at])) at else cells.indexOfFirst(DrawerDock::isGap)
    return gapsNumbered(if (free < 0) cells + key else cells.toMutableList().apply { set(free, key) })
}
