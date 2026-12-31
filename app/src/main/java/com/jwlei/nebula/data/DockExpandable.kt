package com.jwlei.nebula.data

// Nebula: what the Dock page's Expandable dock and the rows beside it store,
// so that the rows of the expanded dock (pref dockExpandedRows) are always
// more than the ones always showing (dockRows) while the switch is on.
// DockRows is what the dock reads of it.
object DockExpandable {

    private const val TURNED_ON_MORE = 2

    // Whether the dock has rows left to expand to at all: with all five
    // always showing the switch has nothing to do.
    fun canExpand(prefs: LauncherPrefs): Boolean = DockRows.shown(prefs) < DockRows.MAX

    // The expanded size as Expandable dock is turned on: the stored one
    // where it is above the rows always showing, else two rows more.
    fun expandedOnTurningOn(shown: Int, stored: Int): Int =
        if (stored > shown) stored.coerceAtMost(DockRows.MAX) else (shown + TURNED_ON_MORE).coerceAtMost(DockRows.MAX)

    // The expanded size as the rows always showing become `shown`: pushed up
    // to one row more where they reach it, so the page never says a size the
    // dock can't have.
    fun expandedOver(shown: Int, stored: Int): Int =
        if (stored > shown) stored.coerceAtMost(DockRows.MAX) else (shown + 1).coerceAtMost(DockRows.MAX)

    // What Dock rows set to `rows` stores: with Expandable dock on the
    // expanded size stays above them (expandedOver).
    fun rowsWrites(prefs: LauncherPrefs, rows: Int): List<PrefWrite<*>> = listOfNotNull(
        PrefWrite(Pref.dockRows, rows),
        PrefWrite(Pref.dockExpandedRows, expandedOver(rows, prefs.dock.dockExpandedRows))
            .takeIf { prefs.dock.dockExpandable && it.value != prefs.dock.dockExpandedRows }
    )

    // What Expandable dock turned on or off stores: on, with an expanded
    // size to expand to (expandedOnTurningOn); off, that size is kept for
    // the next time.
    fun expandableWrites(prefs: LauncherPrefs, on: Boolean): List<PrefWrite<*>> = listOfNotNull(
        PrefWrite(Pref.dockExpandable, on),
        PrefWrite(Pref.dockExpandedRows, expandedOnTurningOn(DockRows.shown(prefs), prefs.dock.dockExpandedRows))
            .takeIf { on && it.value != prefs.dock.dockExpandedRows }
    )

    // What Rows when expanded goes back to: the dock as it is with these rows
    // always showing and the switch turned on for the first time. With the
    // switch off its stored size isn't read, and is no change.
    fun expandedDefault(now: LauncherPrefs, fresh: LauncherPrefs): LauncherPrefs =
        if (now.dock.dockExpandable) {
            val rows = DockRows.shown(now)
            fresh.withDock {
                copy(dockRows = rows, dockExpandable = true, dockExpandedRows = expandedOnTurningOn(rows, stored = 0))
            }
        } else {
            now
        }
}
