package com.supernova.launcher.data

// Nebula: the drawer dock's cells and edits past adding and removing: a
// widget's width, a shortcut's name, an entry moved to a place.

// The cells a tab's entries take, less the empty ones between them.
// Nebula: a cell two share is one.
fun DrawerDock.used(tab: String?): Int =
    if (layered(tab)) spots(tab).flatMapTo(HashSet()) { it.column until it.end }.size
    else entriesFor(tab).filterNot(DrawerDock::isGap).sumOf { spanOf(it) }

fun DrawerDock.spanOf(key: String): Int = spans[key] ?: 1

// Whether one this wide fits beside what the tab has. Every empty cell is
// free, wherever it is: an added entry takes the first (withAdded), and what
// stands in a wide one's way moves along into the others (withWidget).
fun DrawerDock.fits(tab: String?, columns: Int, span: Int): Boolean = used(tab) + span <= columns

// Moved to index among the tab's entries (a drag in the dock, or on its
// Drawer groups page). Nebula: among its rows there (listed) where some lie
// over each other.
fun DrawerDock.withMoved(
    tab: String?,
    key: String,
    index: Int,
    rules: DrawerDockRules = DrawerDockRules()
): DrawerDock {
    val keys = entriesFor(tab)
    if (layered(tab) || key !in keys) return if (layered(tab)) withRowMoved(tab, key, index, rules) else this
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
    return (if (on) handedOut(scopes) else handedBack(scopes)).copy(perTab = on)
}

private fun DrawerDock.handedOut(scopes: List<String>): DrawerDock {
    val shared = entries[DrawerDock.SHARED].orEmpty()
    val held = scopes.flatMap { entries[it].orEmpty() }.toSet()
    val given = { index: Int, key: String -> DrawerDock.widgetOf(key) == null || (index == 0 && key !in held) }
    val empty = scopes.filter { it !in entries }
    // Nebula: where some lie over each other, each keeps its column.
    if (DrawerDock.SHARED in places) {
        val spots = spotsIn(DrawerDock.SHARED)
        return empty.foldIndexed(this) { index, dock, scope ->
            dock.withSpots(scope, spots.filter { given(index, it.key) })
        }
    }
    val filled = empty.mapIndexed { index, scope -> scope to gapsNumbered(shared.filter { given(index, it) }) }
    return copy(entries = entries + filled.filter { (_, keys) -> keys.isNotEmpty() })
}

private fun DrawerDock.handedBack(scopes: List<String>): DrawerDock {
    val first = scopes.firstOrNull { it in entries }
    return if (DrawerDock.SHARED in entries || first == null) this
    else copy(
        entries = entries + (DrawerDock.SHARED to entries.getValue(first)),
        places = places[first]?.let { places + (DrawerDock.SHARED to it) } ?: places
    )
}

// A widget that fits (fits), in the first empty cells side by side that are
// as many as it is wide, so the rest stay where they are. With none, from the
// first empty cell on, the ones in its way moved right.
fun DrawerDock.withWidget(tab: String?, key: String, span: Int, columns: Int): DrawerDock {
    val width = span.coerceAtLeast(1)
    val sized = copy(spans = spans + (key to width))
    val cells = sized.cells(tab, columns)
    val room = cells.windowed(width).indexOfFirst { run -> run.all { it == null } }
    return sized.withPlaced(tab, key, if (room >= 0) room else cells.indexOf(null), columns)
}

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
    return without(gone)
}
