package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPiece
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withSearch

// Nebula: App drawer's Bar order: the search bar, the tab bar, the apps and
// the dock, from the top of the drawer down. Which end each bar is at is still
// the bar's own (DrawerTabBar, DrawerBarPlacement), as Supernova stores it;
// what comes first at one end is DrawerExtras.bars. Pure, for tests.
internal object DrawerStack {

    // How the bars always stood until an order is set.
    private val ON_TOP = listOf(DrawerPiece.SEARCH, DrawerPiece.TABS, DrawerPiece.DOCK)
    private val BELOW = listOf(DrawerPiece.DOCK, DrawerPiece.TABS, DrawerPiece.SEARCH)

    // All four, those turned off at the place they come back to.
    fun of(prefs: LauncherPrefs): List<DrawerPiece> {
        val stored = DrawerExtras.of(prefs).bars.takeIf { it.toSet() == ON_TOP.toSet() }
        val (below, above) = ON_TOP.partition { atBottom(prefs, it) }
        return above.sortedBy((stored ?: ON_TOP)::indexOf) + DrawerPiece.APPS +
            below.sortedBy((stored ?: BELOW)::indexOf)
    }

    // Those the drawer has now, which are the ones to put in order.
    fun shown(prefs: LauncherPrefs): List<DrawerPiece> = of(prefs).filter { isOn(prefs, it) }

    // piece dragged to a place among those shown. The dock stays under the
    // apps: dropped over them it lands right below, and they stop right above.
    fun moved(prefs: LauncherPrefs, piece: DrawerPiece, to: Int): LauncherPrefs {
        val shown = shown(prefs)
        if (piece !in shown) return prefs
        val next = underApps((shown - piece).toMutableList().apply { add(to.coerceIn(0, size), piece) }, piece)
        // Those turned off keep their places among the others.
        val left = next.iterator()
        val all = of(prefs).map { if (it in shown) left.next() else it }
        return with(prefs, underApps(all, DrawerPiece.DOCK))
    }

    fun with(prefs: LauncherPrefs, order: List<DrawerPiece>): LauncherPrefs {
        val below = order.drop(order.indexOf(DrawerPiece.APPS) + 1)
        val tabs = when {
            prefs.drawer.drawerTabBar == DrawerTabBar.NONE -> DrawerTabBar.NONE
            DrawerPiece.TABS in below -> DrawerTabBar.BOTTOM
            else -> DrawerTabBar.TOP
        }
        val place = if (DrawerPiece.SEARCH in below) DrawerBarPlacement.BOTTOM else DrawerBarPlacement.TOP
        val bars = SearchBarConfig.decode(prefs.search.searchBarConfig)
        val placed = if (bars.drawer.place == place) bars else bars.copy(drawer = bars.drawer.placedAt(place))
        return DrawerExtras.with(prefs) { copy(bars = order - DrawerPiece.APPS) }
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

    private fun underApps(order: List<DrawerPiece>, moved: DrawerPiece): List<DrawerPiece> {
        val dock = order.indexOf(DrawerPiece.DOCK)
        if (dock < 0 || dock > order.indexOf(DrawerPiece.APPS)) return order
        val (piece, beside, after) =
            if (moved == DrawerPiece.APPS) Triple(DrawerPiece.APPS, DrawerPiece.DOCK, 0)
            else Triple(DrawerPiece.DOCK, DrawerPiece.APPS, 1)
        return (order - piece).toMutableList().apply { add(indexOf(beside) + after, piece) }
    }
}
