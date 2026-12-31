package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPiece
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withSearch

// Nebula: App drawer's Arrangement: the search bar, the tab bar, the apps and
// the dock, from the top of the drawer down. Which end each bar is at is still
// the bar's own (DrawerTabBar, DrawerBarPlacement), as Supernova stores it;
// what comes first at one end is DrawerExtras.bars. Pure, for tests.
internal object DrawerStack {

    private val pieces = PieceOrder(DrawerPiece.APPS, DrawerPiece.DOCK)

    // How the bars always stood until an order is set.
    private val ON_TOP = listOf(DrawerPiece.SEARCH, DrawerPiece.TABS, DrawerPiece.DOCK)
    private val BELOW = listOf(DrawerPiece.DOCK, DrawerPiece.TABS, DrawerPiece.SEARCH)

    // All four, those turned off at the place they come back to.
    fun of(prefs: LauncherPrefs): List<DrawerPiece> {
        val stored = stored(prefs)
        val (below, above) = ON_TOP.partition { atBottom(prefs, it) }
        return above.sortedBy((stored ?: ON_TOP)::indexOf) + DrawerPiece.APPS +
            below.sortedBy((stored ?: BELOW)::indexOf)
    }

    private fun stored(prefs: LauncherPrefs): List<DrawerPiece>? =
        DrawerExtras.of(prefs).bars.takeIf { it.size == ON_TOP.size && it.toSet() == ON_TOP.toSet() }

    // Those the drawer has now, which are the ones to put in order.
    fun shown(prefs: LauncherPrefs): List<DrawerPiece> = of(prefs).filter { isOn(prefs, it) }

    // piece dragged to a place among those shown. What is off keeps its place
    // among the bars, counted from the top, and a bar that is off its end too:
    // each comes back where it last was.
    fun moved(prefs: LauncherPrefs, piece: DrawerPiece, to: Int): LauncherPrefs {
        val shown = shown(prefs)
        if (piece !in shown) return prefs
        val next = pieces.moved(shown, shown, piece, to)
        val left = (next - DrawerPiece.APPS).iterator()
        val before = stored(prefs) ?: (of(prefs) - DrawerPiece.APPS)
        return placed(prefs, next, before.map { if (it in shown) left.next() else it })
    }

    fun with(prefs: LauncherPrefs, order: List<DrawerPiece>): LauncherPrefs =
        placed(prefs, order, order - DrawerPiece.APPS)

    // order: which end each bar is at; one that isn't in it stays at its own.
    private fun placed(prefs: LauncherPrefs, order: List<DrawerPiece>, stored: List<DrawerPiece>): LauncherPrefs {
        val below = order.drop(order.indexOf(DrawerPiece.APPS) + 1)
        val tabs = when {
            prefs.drawer.drawerTabBar == DrawerTabBar.NONE -> DrawerTabBar.NONE
            DrawerPiece.TABS in below -> DrawerTabBar.BOTTOM
            else -> DrawerTabBar.TOP
        }
        val bars = SearchBarConfig.decode(prefs.search.searchBarConfig)
        val place = when (DrawerPiece.SEARCH) {
            in below -> DrawerBarPlacement.BOTTOM
            in order -> DrawerBarPlacement.TOP
            else -> bars.drawer.place
        }
        val placed = if (bars.drawer.place == place) bars else bars.copy(drawer = bars.drawer.placedAt(place))
        return DrawerExtras.with(prefs) { copy(bars = stored) }
            .withDrawer { copy(drawerTabBar = tabs) }
            .withSearch { copy(searchBarConfig = placed.encode()) }
    }

    // The bars under the apps that stand over the dock; none without one.
    fun overDock(prefs: LauncherPrefs): List<DrawerPiece> =
        if (!isOn(prefs, DrawerPiece.DOCK)) emptyList()
        else of(prefs).run { subList(indexOf(DrawerPiece.APPS) + 1, indexOf(DrawerPiece.DOCK)) }

    private fun atBottom(prefs: LauncherPrefs, piece: DrawerPiece): Boolean = when (piece) {
        DrawerPiece.SEARCH -> DrawerBarPlacement.of(prefs) == DrawerBarPlacement.BOTTOM
        DrawerPiece.TABS -> DrawerSearchRow.tabsAtBottom(prefs)
        else -> true
    }

    private fun isOn(prefs: LauncherPrefs, piece: DrawerPiece): Boolean = when (piece) {
        DrawerPiece.SEARCH -> DrawerSearchRow.hasField(prefs)
        DrawerPiece.TABS -> prefs.drawer.drawerTabBar != DrawerTabBar.NONE
        DrawerPiece.APPS -> true
        DrawerPiece.DOCK -> DrawerExtras.of(prefs).dock.enabled
    }
}
