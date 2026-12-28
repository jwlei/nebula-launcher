package com.supernova.launcher.data

// Nebula: the drawer dock as cells, one per drawer column, some of them
// empty ("x x o x"), and an entry put at one of them (a drag along the dock).

// The tab's cells, column by column: the key in each (a wide one in every
// column it spans), null where the cell is empty. Nebula: the top one's where
// some lie over each other (DrawerDockLayers).
fun DrawerDock.cells(tab: String?, columns: Int): List<String?> {
    val out = MutableList<String?>(columns) { null }
    if (layered(tab)) {
        spots(tab).filter { it.end <= columns }
            .forEach { spot -> for (column in spot.column until spot.end) out[column] = spot.key }
        return out
    }
    var at = 0
    for (key in entriesFor(tab).take(fitting(tab, columns))) {
        val span = spanOf(key)
        if (!DrawerDock.isGap(key)) repeat(span) { out[at + it] = key }
        at += span
    }
    return out
}

// The column an app or folder let go on the dock goes in: the one dropped
// gives it, or its own when it is there already. null with no room for it.
// at: the column the finger is over.
fun DrawerDock.landingColumn(
    tab: String?,
    key: String,
    columns: Int,
    rules: DrawerDockRules = DrawerDockRules(),
    at: Int? = null
): Int? = dropped(tab, key, columns, rules, at)?.spots(tab)?.firstOrNull { it.key == key && it.end <= columns }?.column

// How many of the tab's entries fit in columns, from the first. The rest are
// kept, unshown, for a wider drawer (more columns, landscape, smaller icons).
fun DrawerDock.fitting(tab: String?, columns: Int): Int = fitting(entriesFor(tab), columns)

// The same for a tab's keys already read (the row sliding in with a tab).
fun DrawerDock.fitting(keys: List<String>, columns: Int): Int {
    var at = 0
    keys.forEachIndexed { index, key ->
        val span = spanOf(key)
        if (at + span > columns) return index
        at += span
    }
    return keys.size
}

// The entries kept but not shown, past the columns, empty cells left out:
// the dock's "+n" lists them (DrawerDockRow).
fun DrawerDock.overflow(keys: List<String>, columns: Int): List<String> =
    keys.drop(fitting(keys, columns)).filterNot(DrawerDock::isGap)

// Put at column, from within the dock or outside it. Moved within the dock,
// it trades places with one of its size there; else what is there moves right
// into the empty cells, the rest staying put. With no room for it, as it was.
// The entries that don't fit in columns stay after the ones placed.
// Nebula: over what the rules let it lie over, which stays (placedOver).
fun DrawerDock.withPlaced(
    tab: String?,
    key: String,
    column: Int,
    columns: Int,
    rules: DrawerDockRules = DrawerDockRules()
): DrawerDock {
    val span = spanOf(key)
    val start = column.coerceIn(0, (columns - span).coerceAtLeast(0))
    if (layered(tab) || liesOver(tab, DockSpot(key, start, span), rules)) {
        return placedOver(tab, key, start, columns, rules) ?: this
    }
    val cells = cells(tab, columns)
    val placed = swapped(cells, key, start, span) ?: pushed(cells, key, start, span, columns)
    val waiting = entriesFor(tab).drop(fitting(tab, columns)).filter { it != key }
    return placed?.let { with(tab, gapsNumbered(laidOut(it) + waiting)) } ?: this
}

// The two traded, for one of its size where it goes, moved within the dock.
private fun DrawerDock.swapped(cells: List<String?>, key: String, start: Int, span: Int): Map<Int, String>? {
    val under = cells.subList(start, start + span).toSet().singleOrNull()
    val swapped = under?.takeIf { it != key && spanOf(it) == span && key in cells } ?: return null
    return mapOf(start to key, cells.indexOf(key) to swapped) + placedExcept(cells, key, swapped)
}

// What is where it goes moved along to the right; null with no room.
private fun DrawerDock.pushed(
    cells: List<String?>,
    key: String,
    start: Int,
    span: Int,
    columns: Int
): Map<Int, String>? {
    val others = cells.withIndex()
        .mapNotNull { (at, cell) -> cell?.takeIf { it != key }?.let { at to it } }
        .distinctBy { it.second }
    val placed = mutableMapOf(start to key)
    var free = 0
    for ((at, other) in others) {
        val width = spanOf(other)
        var pos = maxOf(at, free)
        if (pos < start + span && pos + width > start) pos = start + span
        if (pos + width > columns) return null
        placed[pos] = other
        free = pos + width
    }
    return placed
}

// Every other key at the column it starts in.
private fun placedExcept(cells: List<String?>, vararg keys: String): Map<Int, String> =
    cells.withIndex().mapNotNull { (at, cell) -> cell?.takeIf { it !in keys }?.let { at to it } }
        .distinctBy { it.second }.toMap()

// Keys at their columns, as the stored list: an empty cell a gap.
private fun DrawerDock.laidOut(placed: Map<Int, String>): List<String> =
    sideBySide(placed.map { (at, key) -> DockSpot(key, at, spanOf(key)) })
