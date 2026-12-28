package com.supernova.launcher.data

// Nebula: what the drawer keeps by app in DrawerExtras, with each app's key
// changed as `app` says, and each shortcut's as `shortcut` does: the dock's
// entries with their names and gestures, and a tab's own order. The keys are
// "serial/package/class" and "serial/package/id"; one that isn't an app's
// (a folder's, a widget's) stays.
fun DrawerExtras.withKeysMoved(app: (String) -> String, shortcut: (String) -> String = { it }): DrawerExtras {
    val entry = { key: String -> movedEntry(key, app, shortcut) }
    // Nebula: where some lie over each other, each with its column.
    val layered = dock.withLayeredKeys(entry)
    val apart = dock.entries.filterKeys { it !in dock.places }.mapValues { (_, keys) -> movedEntries(keys, entry) }
    return copy(
        dock = layered.copy(
            entries = layered.entries + apart,
            names = dock.names.mapKeys { entry(it.key) },
            gestures = dock.gestures.mapKeys { entry(it.key) }
        ),
        orders = orders.mapValues { (_, keys) -> keys.map(app).distinct() },
        topRow = topRow.withKeysMoved(app),
        shortcuts = shortcuts.map { it.moved(shortcut) }
    )
}

private fun DrawerShortcut.moved(shortcut: (String) -> String): DrawerShortcut {
    val (serial, pkg, id) = DrawerDock.shortcutKey(userSerial, packageName, id)
        .let { movedEntry(it, { app -> app }, shortcut) }.let(DrawerDock::shortcutOf) ?: return this
    return copy(userSerial = serial, packageName = pkg, id = id)
}

// Two entries that became one app are one, and the empty cells keep a key each.
private fun movedEntries(keys: List<String>, entry: (String) -> String): List<String> {
    val moved = keys.map(entry)
    return if (moved == keys) keys else gapsNumbered(moved.distinct())
}

private fun movedEntry(key: String, app: (String) -> String, shortcut: (String) -> String): String {
    val held = key.substringAfter(':')
    val moved = when {
        DrawerDock.appOf(key) != null -> app(held)
        DrawerDock.shortcutOf(key) != null -> shortcut(held)
        else -> held
    }
    return if (moved == held) key else "${key.substringBefore(':')}:$moved"
}
