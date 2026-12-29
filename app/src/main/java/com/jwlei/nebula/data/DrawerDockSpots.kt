package com.jwlei.nebula.data

// Nebula: the drawer dock where entries lie over each other: a Background panel
// behind a widget, an app on one. What may lie over what is Dropping on a
// taken spot's choice, as on a page and in the home screen's dock
// (DockSpans.Overlap). A dock where nothing does is stored and laid out as it
// always was, side by side (DrawerDockCells); one where something does has
// each entry's column in DrawerDock.places, and its list is the order they
// are drawn in, a later one over an earlier one (DrawerDockLayers). Pure for tests.

// panels: the keys of the Background panels among the widgets (ui/DrawerDockPanels),
// which lie over and under anything with any choice.
data class DrawerDockRules(
    val overlap: DockSpans.Overlap = DockSpans.Overlap.NONE,
    val panels: Set<String> = emptySet()
) {
    // Whether an entry keeps others off its columns.
    fun keepsOff(key: String): Boolean = when {
        key in panels -> false
        overlap == DockSpans.Overlap.WIDGETS -> DrawerDock.widgetOf(key) == null
        else -> overlap == DockSpans.Overlap.NONE
    }
}

// An entry and the columns it takes.
data class DockSpot(val key: String, val column: Int, val span: Int) {
    val end: Int get() = column + span
    fun shares(other: DockSpot): Boolean = column < other.end && other.column < end
}

fun DrawerDock.layered(tab: String?): Boolean = scopeOf(tab) in places

// The tab's entries where they lie, the lowest first, empty cells left out.
fun DrawerDock.spots(tab: String?): List<DockSpot> = spotsIn(scopeOf(tab))

internal fun DrawerDock.spotsIn(scope: String): List<DockSpot> {
    val at = places[scope]
    val spots = mutableListOf<DockSpot>()
    var end = 0
    entries[scope].orEmpty().forEach { key ->
        val span = spanOf(key)
        // One with no column of its own (a list edited by hand) is after the others.
        val column = if (at == null) end else at[key]?.coerceIn(0, FURTHEST) ?: end
        if (!DrawerDock.isGap(key)) spots += DockSpot(key, column, span)
        if (at == null || !DrawerDock.isGap(key)) end = maxOf(end, column + span)
    }
    return spots
}

// The scope with these entries: with their columns while any two share one,
// else side by side with the empty cells between them.
internal fun DrawerDock.withSpots(scope: String, spots: List<DockSpot>): DrawerDock {
    val shared = spots.indices.any { a -> (a + 1..spots.lastIndex).any { b -> spots[a].shares(spots[b]) } }
    return when {
        spots.isEmpty() -> copy(entries = entries - scope, places = places - scope)
        shared -> copy(
            entries = entries + (scope to spots.map { it.key }),
            places = places + (scope to spots.associate { it.key to it.column })
        )
        else -> copy(entries = entries + (scope to sideBySide(spots)), places = places - scope)
    }
}

// Entries at columns of their own, as the stored list: an empty cell a gap.
internal fun sideBySide(spots: List<DockSpot>): List<String> {
    val keys = mutableListOf<String>()
    var column = 0
    spots.sortedBy { it.column }.forEach { spot ->
        while (column < spot.column) keys += DrawerDock.gapKey(column++)
        keys += spot.key
        column += spot.span
    }
    return keys
}

// Every scope's keys changed as `change` says, null for one that goes. Two
// that became one are one, where the lower was.
internal fun DrawerDock.withLayeredKeys(change: (String) -> String?): DrawerDock =
    places.keys.fold(this) { dock, scope ->
        dock.withSpots(
            scope,
            spotsIn(scope).mapNotNull { spot -> change(spot.key)?.let { spot.copy(key = it) } }.distinctBy { it.key }
        )
    }

// withAdded for such a dock: in the first empty cell, past the last if need be.
internal fun DrawerDock.withBareTaken(tab: String?, key: String): DrawerDock =
    spots(tab).let { withSpots(scopeOf(tab), it + DockSpot(key, firstBare(it), spanOf(key))) }

// The entries kept but not shown in columns, for the dock's "+n".
fun DrawerDock.waiting(tab: String?, columns: Int): List<String> =
    if (layered(tab)) spots(tab).filter { it.end > columns }.map { it.key } else overflow(entriesFor(tab), columns)

// The first cell with nothing in it, past the last one if need be.
internal fun firstBare(spots: List<DockSpot>): Int =
    generateSequence(0) { it + 1 }.first { column -> spots.none { column in it.column until it.end } }

// Past any drawer's columns: as far as a column read from a file goes.
private const val FURTHEST = 99
