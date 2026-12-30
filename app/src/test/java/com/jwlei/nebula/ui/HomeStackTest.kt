package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.ui.HomeStack.Piece.DOCK
import com.jwlei.nebula.ui.HomeStack.Piece.GRID
import com.jwlei.nebula.ui.HomeStack.Piece.SEARCH
import org.junit.Assert.assertEquals
import org.junit.Test

// The home screen's order: its search bar, grid and dock down the screen.
class HomeStackTest {

    private fun prefs(place: SearchBarPlacement, dock: Boolean = true): LauncherPrefs {
        val bars = SearchBarConfig().let { it.copy(desktop = it.desktop.copy(placement = place.name)) }
        return LauncherPrefs().withSearch { copy(searchBarConfig = bars.encode()) }
            .withDock { copy(dockEnabled = dock) }
    }

    private fun place(prefs: LauncherPrefs) =
        SearchBarPlacement.fromName(SearchBarConfig.decode(prefs.search.searchBarConfig).desktop.placement)

    @Test
    fun eachPlaceOfTheBarIsAnOrder() {
        assertEquals(listOf(SEARCH, GRID, DOCK), HomeStack.shown(prefs(SearchBarPlacement.TOP)))
        assertEquals(listOf(GRID, SEARCH, DOCK), HomeStack.shown(prefs(SearchBarPlacement.DOCK_ABOVE)))
        assertEquals(listOf(GRID, DOCK, SEARCH), HomeStack.shown(prefs(SearchBarPlacement.PERSISTENT)))
        assertEquals(listOf(GRID, DOCK, SEARCH), HomeStack.shown(prefs(SearchBarPlacement.DOCK_BELOW)))
    }

    @Test
    fun theBarIsDraggedThroughEachPlace() {
        val top = prefs(SearchBarPlacement.TOP)
        val over = HomeStack.moved(top, SEARCH, 1)
        assertEquals(SearchBarPlacement.DOCK_ABOVE, place(over))
        val under = HomeStack.moved(over, SEARCH, 2)
        assertEquals(SearchBarPlacement.PERSISTENT, place(under))
        assertEquals(SearchBarPlacement.TOP, place(HomeStack.moved(under, SEARCH, 0)))
    }

    @Test
    fun theDockStaysUnderTheGrid() {
        val top = prefs(SearchBarPlacement.TOP)
        assertEquals(listOf(SEARCH, GRID, DOCK), HomeStack.shown(HomeStack.moved(top, DOCK, 0)))
        assertEquals(listOf(SEARCH, GRID, DOCK), HomeStack.shown(HomeStack.moved(top, GRID, 2)))
    }

    // Placed over a dock that is off, the bar would be gone.
    @Test
    fun withoutADockTheBarIsAtOneEndOrTheOther() {
        val low = HomeStack.moved(prefs(SearchBarPlacement.TOP, dock = false), SEARCH, 1)
        assertEquals(SearchBarPlacement.PERSISTENT, place(low))
        assertEquals(listOf(GRID, SEARCH), HomeStack.shown(low))
        assertEquals(SearchBarPlacement.TOP, place(HomeStack.moved(low, GRID, 1)))
    }

    @Test
    fun aBarThatIsOffOrPlacedFreelyIsNotInIt() {
        listOf(SearchBarPlacement.NONE, SearchBarPlacement.WIDGET).map(::prefs).forEach {
            assertEquals(listOf(GRID, DOCK), HomeStack.shown(it))
            assertEquals(it, HomeStack.moved(it, SEARCH, 0))
            assertEquals(it, HomeStack.moved(it, DOCK, 0))
        }
    }
}
