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

fun DrawerDock.withShortcut(tab: String?, key: String, name: String): DrawerDock =
    withAdded(tab, key).copy(names = names + (key to name))

// One dock per tab on or off. tabs: the drawer's in the bar's order
// (DrawerDockTabs). On, each tab with no dock of its own starts with the
// shared one's entries, which stay stored; a widget is one view, so only the
// first such tab takes it. Off, the shared dock is back as it was left, or,
// never filled, starts with the first dock a tab has; the tabs keep theirs for
// the next time.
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

// An uninstalled app's entries and shortcuts, out of every tab's dock and the
// shared one. Each cell is left empty as withRemoved leaves it, so the rest
// stay where they are, and what was kept by those keys goes with them. A
// widget is not found here: its key holds an id, not its app.
fun DrawerDock.withoutPackage(userSerial: Long, packageName: String): DrawerDock {
    val owner = "$userSerial/$packageName/"
    val gone = entries.values.flatten().filterTo(HashSet()) { key ->
        DrawerDock.appOf(key)?.startsWith(owner) == true ||
            DrawerDock.shortcutOf(key)?.let { (serial, name) -> serial == userSerial && name == packageName } == true
    }
    if (gone.isEmpty()) return this
    val kept = entries
        .mapValues { (_, keys) -> gapsNumbered(keys.map { if (it in gone) DrawerDock.gapKey(0) else it }) }
        .filterValues { it.isNotEmpty() }
    return copy(
        entries = kept, names = names - gone, spans = spans - gone, gestures = gestures - gone,
        swipeOpen = swipeOpen - gone, providers = providers - gone
    )
}
