package com.supernova.launcher.data

// Nebula: the order of the drawer dock's entries that lie over each other
// (DrawerDockSpots): as rows of a list, and which is on top.

// The entries as rows of a list (settings' DockEntriesCard): as stored, or
// left to right with the lower one first and a row for each empty cell.
fun DrawerDock.listed(tab: String?): List<String> = if (layered(tab)) rows(tab).map { it.key } else entriesFor(tab)

private fun DrawerDock.rows(tab: String?): List<DockSpot> {
    val spots = spots(tab)
    val bare = (0 until spots.maxOf { it.end }).filter { column -> spots.none { column in it.column until it.end } }
    return (spots + bare.map { DockSpot(DrawerDock.gapKey(it), it, 1) }).sortedBy { it.column }
}

// withMoved for such a dock: to the column of the row it was moved to, or
// under or over the ones that start in its own.
internal fun DrawerDock.withRowMoved(tab: String?, key: String, index: Int, rules: DrawerDockRules): DrawerDock {
    val rows = rows(tab)
    val from = rows.indexOfFirst { it.key == key }
    val to = index.coerceIn(rows.indices)
    val column = rows[to].column
    val end = rows.maxOf { it.end }
    return when {
        from < 0 || from == to -> this
        column == rows[from].column -> restacked(tab, key, toFront = to > from)
        // With no room in the columns it has, the ones pushed go past them.
        else -> placedOver(tab, key, column, end, rules)
            ?: placedOver(tab, key, column, end + rows.sumOf { it.span }, rules) ?: this
    }
}

// What Bring to front and Send to back would change, as on a page.
fun DrawerDock.stacking(tab: String?, key: String): WorkspaceGeometry.Stacking {
    val spots = spots(tab)
    val at = spots.indexOfFirst { it.key == key }
    val sharing = spots.indices.filter { at >= 0 && it != at && spots[it].shares(spots[at]) }
    return WorkspaceGeometry.Stacking(below = sharing.any { it < at }, above = sharing.any { it > at })
}

fun DrawerDock.restacked(tab: String?, key: String, toFront: Boolean): DrawerDock {
    val (own, rest) = spots(tab).partition { it.key == key }
    return if (!layered(tab)) this else withSpots(scopeOf(tab), if (toFront) rest + own else own + rest)
}

// Whether it comes on another's columns in a dock with any that may share them.
internal fun DrawerDock.liesOver(tab: String?, moving: DockSpot, rules: DrawerDockRules): Boolean {
    val others = spots(tab).filter { it.key != moving.key }
    return others.any { it.shares(moving) } && (others + moving).any { !rules.keepsOff(it.key) }
}
