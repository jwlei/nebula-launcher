package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.ui.HomeStack.Piece.DOCK
import com.jwlei.nebula.ui.HomeStack.Piece.GRID
import com.jwlei.nebula.ui.HomeStack.Piece.SEARCH

// Nebula: the home screen's order, as the app drawer's (DrawerStack): the
// search bar, the grid and the dock from the top down. It is stored as the
// bar's placement alone, which its own page sets too. Pure, for tests.
internal object HomeStack {

    enum class Piece { SEARCH, GRID, DOCK }

    private val pieces = PieceOrder(GRID, DOCK)

    // All three, those not there at the place they come back to.
    fun of(prefs: LauncherPrefs): List<Piece> = when (bar(prefs).place) {
        SearchBarPlacement.TOP -> listOf(SEARCH, GRID, DOCK)
        SearchBarPlacement.DOCK_ABOVE -> listOf(GRID, SEARCH, DOCK)
        else -> listOf(GRID, DOCK, SEARCH)
    }

    // The bar only where it has a place of its own: not off, not placed
    // freely on a page.
    fun shown(prefs: LauncherPrefs): List<Piece> = of(prefs).filter {
        when (it) {
            SEARCH -> SearchBarFoot.slot(prefs) != null
            GRID -> true
            DOCK -> prefs.dock.dockEnabled
        }
    }

    fun moved(prefs: LauncherPrefs, piece: Piece, to: Int): LauncherPrefs {
        val now = of(prefs)
        val next = pieces.moved(now, shown(prefs), piece, to)
        return if (next == now) prefs else with(prefs, next)
    }

    fun with(prefs: LauncherPrefs, order: List<Piece>): LauncherPrefs {
        val place = when {
            order.first() == SEARCH -> SearchBarPlacement.TOP
            // Over a dock that is off there would be no bar at all.
            order.last() == DOCK && prefs.dock.dockEnabled -> SearchBarPlacement.DOCK_ABOVE
            else -> SearchBarPlacement.PERSISTENT
        }
        val bars = SearchBarConfig.decode(prefs.search.searchBarConfig)
        return prefs.withSearch { copy(searchBarConfig = bars.copy(desktop = bars.desktop.placedAt(place)).encode()) }
    }

    private fun bar(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
}
