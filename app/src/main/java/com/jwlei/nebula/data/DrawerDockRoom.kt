package com.jwlei.nebula.data

// Nebula: room in the drawer dock where entries may lie over each other
// (DrawerDockSpots): for one more, and for one put at a column.

// One more entry, with no place asked for (a menu, the pickers): where one
// goes in a dock side by side; else in the first empty cells side by side that
// are as many as it is wide, else over Background panels alone, else with the others
// moved along (Room.place). A Background panel with no empty cells goes behind what
// is there, and another widget over what it may lie over. null: no room.
fun DrawerDock.adding(
    tab: String?,
    key: String,
    columns: Int,
    rules: DrawerDockRules = DrawerDockRules(),
    span: Int = 1
): DrawerDock? {
    val widget = DrawerDock.widgetOf(key) != null
    val apart = !layered(tab)
    return when {
        holds(tab, key) -> this
        apart && fits(tab, columns, span) ->
            if (widget) withWidget(tab, key, span, columns) else withAdded(tab, key)
        // Nothing here lies over anything: full.
        apart && (spots(tab).map { it.key } + key).all(rules::keepsOff) -> null
        else -> Room(if (widget) copy(spans = spans + (key to span)) else this, tab, key, columns, rules).place()
    }
}

// The same for an item let go at a column of the dock (a drag from the list):
// there, where it may lie over what is in it. at: null with no column.
fun DrawerDock.dropped(tab: String?, key: String, columns: Int, rules: DrawerDockRules, at: Int?): DrawerDock? {
    if (holds(tab, key) || at == null || at !in 0 until columns) return adding(tab, key, columns, rules)
    val spot = DockSpot(key, at, 1)
    val under = spots(tab).filter { it.shares(spot) }
    val lands = rules.overlap == DockSpans.Overlap.ANYTHING ||
        under.isNotEmpty() && under.none { rules.keepsOff(it.key) }
    return if (lands) withSpots(scopeOf(tab), spots(tab) + spot) else adding(tab, key, columns, rules)
}

// The room for one more in a dock where entries may share a column.
private class Room(
    private val dock: DrawerDock,
    private val tab: String?,
    private val key: String,
    private val columns: Int,
    private val rules: DrawerDockRules
) {
    private val spots = dock.spots(tab)
    private val span = dock.spanOf(key)
    private val panel = key in rules.panels

    fun place(): DrawerDock? = over { false } ?: over { it.key in rules.panels } ?: when {
        panel -> behind()
        else -> pushedIn() ?: over { !rules.keepsOff(it.key) }.takeIf { DrawerDock.widgetOf(key) != null }
    }

    // Over what `lies` allows alone, in the first columns with nothing else.
    private fun over(lies: (DockSpot) -> Boolean): DrawerDock? = (0..columns - span).asSequence()
        .map { column -> DockSpot(key, column, span) }
        .firstOrNull { spot -> spots.none { it.shares(spot) && !lies(it) } }
        ?.let { dock.withSpots(dock.scopeOf(tab), spots + it) }

    private fun bare(): Int? =
        (0 until columns).firstOrNull { column -> spots.none { column in it.column until it.end } }

    private fun behind(): DrawerDock? = (bare() ?: 0).coerceAtMost(columns - span).takeIf { it >= 0 }
        ?.let { dock.withSpots(dock.scopeOf(tab), listOf(DockSpot(key, it, span)) + spots) }

    private fun pushedIn(): DrawerDock? = bare()?.takeIf { span <= columns }
        ?.let { dock.placedOver(tab, key, it.coerceAtMost(columns - span), columns, rules) }
}

// Put at column where entries may share one (withPlaced): on top of what it
// may lie over, which stays. One that keeps others off it trades places with
// it if they are the same size, else moves right, and the next one with it.
// null: no room for them to.
internal fun DrawerDock.placedOver(
    tab: String?,
    key: String,
    column: Int,
    columns: Int,
    rules: DrawerDockRules
): DrawerDock? {
    val moving = DockSpot(key, column.coerceIn(0, (columns - spanOf(key)).coerceAtLeast(0)), spanOf(key))
    val (own, others) = spots(tab).partition { it.key == key }
    val solid = others.filter { rules.keepsOff(it.key) && key !in rules.panels }
    val moved = when {
        solid.none { it.shares(moving) } -> emptyMap()
        else -> traded(solid, moving, own.firstOrNull()) ?: pushed(solid, moving, columns)
    } ?: return null
    val (still, shifted) = others.partition { it.key !in moved }
    val raised = shifted.map { it.copy(column = moved.getValue(it.key)) }
    return withSpots(scopeOf(tab), still + raised + moving)
}

// The one of its size in its way, to where it came from, if nothing there
// keeps that one off.
private fun traded(solid: List<DockSpot>, moving: DockSpot, from: DockSpot?): Map<String, Int>? {
    val other = solid.singleOrNull { it.shares(moving) }?.takeIf { it.copy(key = moving.key) == moving }
    if (other == null || from == null) return null
    return mapOf(other.key to from.column).takeIf { solid.none { it != other && it.shares(from) } }
}

// What is in its way moved along to the right. One that waits past the
// columns may go further; one shown stays in them.
private fun pushed(solid: List<DockSpot>, moving: DockSpot, columns: Int): Map<String, Int>? {
    val placed = mutableListOf(moving)
    solid.sortedBy { it.column }.forEach { spot ->
        var at = spot
        while (true) at = at.copy(column = placed.firstOrNull { it.shares(at) }?.end ?: break)
        if (at.end > columns && spot.end <= columns) return null
        if (at != spot) placed += at
    }
    return placed.drop(1).associate { it.key to it.column }
}
