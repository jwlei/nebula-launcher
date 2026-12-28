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
    // Nebula: where some lie over each other, the rest keep their columns.
    val layered = withLayeredKeys { key -> key.takeIf { it !in gone } }
    val kept = layered.entries
        .mapValues { (_, keys) -> gapsNumbered(keys.map { if (it in gone) DrawerDock.gapKey(0) else it }) }
        .filterValues { it.isNotEmpty() }
    return layered.copy(
        entries = kept, names = names - gone, spans = spans - gone, gestures = gestures - gone,
        swipeOpen = swipeOpen - gone, providers = providers - gone
    )
}

// A deleted folder back (Undo): in the cell it had before in each dock that
// held it, or the first empty one if that was taken since, with its own
// swipes and double tap.
fun DrawerDock.withFolderBack(before: DrawerDock, id: String): DrawerDock {
    val key = DrawerDock.folderKey(id)
    val held = before.entries.filterValues { key in it }
    val (layered, apart) = held.entries.partition { it.key in before.places || it.key in places }
    val laid = layered.fold(this) { dock, (scope, _) -> dock.withSpotBack(before, scope, key) }
    val back = apart.associate { it.key to it.value }
        .mapValues { (scope, keys) -> putBack(entries[scope].orEmpty(), key, keys.indexOf(key)) }
    return laid.copy(
        entries = laid.entries + back,
        gestures = gestures + before.gestures.filterKeys { it == key },
        swipeOpen = swipeOpen + before.swipeOpen.filter { it == key }
    )
}

// Nebula: the same where some lie over each other: in its column, over and
// under what it was, unless something else has come there since.
private fun DrawerDock.withSpotBack(before: DrawerDock, scope: String, key: String): DrawerDock {
    val then = before.spotsIn(scope)
    val at = then.indexOfFirst { it.key == key }
    val spot = then[at]
    val shared = then.filter { it.shares(spot) }.map { it.key }
    val now = spotsIn(scope)
    val taken = now.any { it.shares(spot) && it.key !in shared }
    val column = if (taken) firstBare(now) else spot.column
    val under = then.take(at).map { it.key }
    val place = now.indexOfLast { it.key in under } + 1
    return if (now.any { it.key == key }) this
    else withSpots(scope, now.take(place) + spot.copy(column = column) + now.drop(place))
}

private fun putBack(keys: List<String>, key: String, at: Int): List<String> {
    if (key in keys) return keys
    // Empty cells at the end aren't stored: they are counted in again.
    val cells = keys + List((at + 1 - keys.size).coerceAtLeast(0)) { DrawerDock.gapKey(0) }
    val free = if (DrawerDock.isGap(cells[at])) at else cells.indexOfFirst(DrawerDock::isGap)
    return gapsNumbered(if (free < 0) cells + key else cells.toMutableList().apply { set(free, key) })
}
