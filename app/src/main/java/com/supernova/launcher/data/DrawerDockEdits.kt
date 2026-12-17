package com.supernova.launcher.data

// Nebula: the drawer dock's cells and edits past adding and removing: a
// widget's width, a shortcut's name, an entry moved to a place.

// The cells a tab's entries take.
fun DrawerDock.used(tab: String?): Int = entriesFor(tab).sumOf { spanOf(it) }

fun DrawerDock.spanOf(key: String): Int = spans[key] ?: 1

// Whether one this wide fits beside what the tab has. An added entry takes
// the first empty cell (withAdded), so with one there, that cell is free.
fun DrawerDock.fits(tab: String?, columns: Int, span: Int): Boolean {
    val free = if (entriesFor(tab).any(DrawerDock::isGap)) 1 else 0
    return used(tab) - free + span <= columns
}

// Moved to index among the tab's entries (a drag in the dock, or on its
// Drawer groups page).
fun DrawerDock.withMoved(tab: String?, key: String, index: Int): DrawerDock {
    val keys = entriesFor(tab)
    if (key !in keys) return this
    val rest = keys - key
    return with(tab, rest.toMutableList().apply { add(index.coerceIn(0, rest.size), key) })
}

// A shortcut, with the name it shows under.
fun DrawerDock.withShortcut(tab: String?, key: String, name: String): DrawerDock =
    withAdded(tab, key).copy(names = names + (key to name))

fun DrawerDock.withWidget(tab: String?, key: String, span: Int): DrawerDock =
    withAdded(tab, key).copy(spans = spans + (key to span.coerceAtLeast(1)))
