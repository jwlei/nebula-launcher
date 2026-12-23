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

// One dock per tab on or off, with nothing gone from the dock on the way.
// tabs: the drawer's tabs in the bar's order (DrawerDockTabs). On, each tab
// with no dock of its own starts with the shared one's entries, which stay
// stored as they were; a widget is one view, so only the first tab that gets
// them takes it. Off, the shared dock is back as it was left, or, never
// filled, starts with the first dock a tab has; the tabs keep theirs for the
// next time.
fun DrawerDock.withPerTab(on: Boolean, tabs: List<String?>): DrawerDock {
    if (on == perTab) return this
    val scopes = tabs.map { it ?: DrawerDock.MAIN }
    return copy(perTab = on, entries = if (on) handedOut(scopes) else handedBack(scopes))
}

private fun DrawerDock.handedOut(scopes: List<String>): Map<String, List<String>> {
    val shared = entries[DrawerDock.SHARED].orEmpty()
    val held = scopes.flatMap { entries[it].orEmpty() }.toSet()
    val filled = scopes.filter { it !in entries }.mapIndexed { index, scope ->
        scope to gapsNumbered(shared.filter { DrawerDock.widgetOf(it) == null || (index == 0 && it !in held) })
    }
    return entries + filled.filter { (_, keys) -> keys.isNotEmpty() }
}

private fun DrawerDock.handedBack(scopes: List<String>): Map<String, List<String>> {
    val first = scopes.firstNotNullOfOrNull { entries[it] }
    return if (DrawerDock.SHARED in entries || first == null) entries else entries + (DrawerDock.SHARED to first)
}

fun DrawerDock.withWidget(tab: String?, key: String, span: Int): DrawerDock =
    withAdded(tab, key).copy(spans = spans + (key to span.coerceAtLeast(1)))
