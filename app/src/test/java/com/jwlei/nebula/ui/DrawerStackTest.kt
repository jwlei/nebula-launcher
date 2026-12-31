package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPiece
import com.jwlei.nebula.data.DrawerPiece.APPS
import com.jwlei.nebula.data.DrawerPiece.DOCK
import com.jwlei.nebula.data.DrawerPiece.SEARCH
import com.jwlei.nebula.data.DrawerPiece.TABS
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withSearch
import org.junit.Assert.assertEquals
import org.junit.Test

// Arrangement: how the drawer's bars, apps and dock stand down the screen.
class DrawerStackTest {

    private fun prefs(
        tabs: DrawerTabBar = DrawerTabBar.TOP,
        bar: DrawerBarPlacement = DrawerBarPlacement.TOP,
        dock: Boolean = true
    ): LauncherPrefs {
        val bars = SearchBarConfig().let { it.copy(drawer = it.drawer.placedAt(bar)) }
        return LauncherPrefs().withSearch { copy(searchBarConfig = bars.encode()) }.withDrawer {
            copy(drawerTabBar = tabs, drawerExtras = DrawerExtras(dock = DrawerDock(enabled = dock)).encode())
        }
    }

    // Until an order is set, an update moves nothing.
    @Test
    fun aSetupFromBeforeStandsAsItDid() {
        assertEquals(listOf(SEARCH, TABS, APPS, DOCK), DrawerStack.of(prefs()))
        val low = prefs(DrawerTabBar.BOTTOM, DrawerBarPlacement.BOTTOM)
        assertEquals(listOf(APPS, DOCK, TABS, SEARCH), DrawerStack.of(low))
        assertEquals(listOf(TABS, APPS, DOCK, SEARCH), DrawerStack.of(prefs(bar = DrawerBarPlacement.BOTTOM)))
        assertEquals(emptyList<DrawerPiece>(), DrawerStack.overDock(low))
    }

    // Every order with the dock under the apps can be set and read back.
    @Test
    fun everyOrderIsKept() {
        val orders = permutations(DrawerPiece.entries).filter { it.indexOf(APPS) < it.indexOf(DOCK) }
        assertEquals(12, orders.size)
        orders.forEach { assertEquals(it, DrawerStack.of(DrawerStack.with(prefs(), it))) }
    }

    @Test
    fun aBarIsDraggedOverTheDock() {
        val over = DrawerStack.moved(DrawerStack.moved(prefs(), SEARCH, 2), TABS, 2)
        assertEquals(listOf(APPS, SEARCH, TABS, DOCK), DrawerStack.of(over))
        assertEquals(listOf(SEARCH, TABS), DrawerStack.overDock(over))
        assertEquals(DrawerBarPlacement.BOTTOM, DrawerSearchRow.fieldPlacement(over))
        assertEquals(DrawerTabBar.BOTTOM, over.drawer.drawerTabBar)
    }

    @Test
    fun theDockStaysUnderTheApps() {
        assertEquals(listOf(SEARCH, TABS, APPS, DOCK), DrawerStack.of(DrawerStack.moved(prefs(), DOCK, 0)))
        assertEquals(listOf(SEARCH, TABS, APPS, DOCK), DrawerStack.of(DrawerStack.moved(prefs(), APPS, 3)))
        val low = DrawerStack.with(prefs(), listOf(APPS, SEARCH, DOCK, TABS))
        assertEquals(listOf(SEARCH, APPS, DOCK, TABS), DrawerStack.of(DrawerStack.moved(low, APPS, 3)))
    }

    // Those turned off aren't in the list, and neither come on nor get in the way.
    @Test
    fun whatIsOffStaysOff() {
        val noDock = prefs(dock = false)
        assertEquals(listOf(SEARCH, TABS, APPS), DrawerStack.shown(noDock))
        assertEquals(listOf(APPS, SEARCH, TABS), DrawerStack.shown(DrawerStack.moved(noDock, APPS, 0)))
        assertEquals(emptyList<DrawerPiece>(), DrawerStack.overDock(DrawerStack.moved(noDock, APPS, 0)))
        val noTabs = prefs(tabs = DrawerTabBar.NONE)
        assertEquals(DrawerTabBar.NONE, DrawerStack.moved(noTabs, SEARCH, 2).drawer.drawerTabBar)
        assertEquals(listOf(APPS, DOCK, SEARCH), DrawerStack.shown(DrawerStack.moved(noTabs, SEARCH, 2)))
        val noBar = prefs(bar = DrawerBarPlacement.HIDDEN)
        assertEquals(DrawerBarPlacement.HIDDEN, DrawerSearchRow.fieldPlacement(DrawerStack.moved(noBar, TABS, 2)))
    }

    private fun dock(prefs: LauncherPrefs, on: Boolean) =
        DrawerExtras.with(prefs) { copy(dock = dock.copy(enabled = on)) }

    // Turned off, whatever is dragged meanwhile, and on again.
    @Test
    fun theDockComesBackWhereItWas() {
        val under = dock(DrawerStack.with(prefs(), listOf(TABS, APPS, DOCK, SEARCH)), on = false)
        val away = DrawerStack.moved(under, SEARCH, 0)
        assertEquals(listOf(SEARCH, TABS, APPS), DrawerStack.shown(away))
        assertEquals(listOf(SEARCH, TABS, APPS, DOCK), DrawerStack.shown(dock(away, on = true)))
        val back = DrawerStack.moved(away, SEARCH, 2)
        assertEquals(listOf(TABS, APPS, DOCK, SEARCH), DrawerStack.shown(dock(back, on = true)))
        val last = DrawerStack.moved(prefs(dock = false), SEARCH, 2)
        assertEquals(listOf(TABS, APPS, SEARCH, DOCK), DrawerStack.shown(dock(last, on = true)))
    }

    @Test
    fun aSearchBarThatIsOffKeepsItsEnd() {
        val top = Triple(DrawerBarPlacement.TOP, listOf(TABS, SEARCH, APPS, DOCK), 1)
        val low = Triple(DrawerBarPlacement.BOTTOM, listOf(APPS, SEARCH, TABS, DOCK), 0)
        listOf(top, low).forEach { (end, order, to) ->
            val set = DrawerStack.with(prefs(), order)
            val bars = SearchBarConfig.decode(set.search.searchBarConfig)
            val hidden = bars.copy(drawer = bars.drawer.withShown(false)).encode()
            val moved = DrawerStack.moved(set.withSearch { copy(searchBarConfig = hidden) }, TABS, to)
            assertEquals(DrawerBarPlacement.HIDDEN, DrawerSearchRow.fieldPlacement(moved))
            assertEquals(end, DrawerBarPlacement.of(moved))
        }
    }

    private fun <T> permutations(of: List<T>): List<List<T>> =
        if (of.isEmpty()) listOf(emptyList())
        else of.flatMap { first -> permutations(of - first).map { listOf(first) + it } }
}
