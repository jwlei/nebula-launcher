package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: the Sort button is in the tab bar's row while there is one, on the
// side picked, by the search bar if that is picked and shown, and in a strip
// over the apps without either (#32).
class DrawerSortPlaceTest {

    private val on = DrawerSearchRow.withIndex(LauncherPrefs(drawer = DrawerPrefs(drawerSortButtons = true)), false)
    private val noBar = DrawerSearchRow.withField(on, false)

    private fun LauncherPrefs.side(side: DrawerSortSide) = DrawerExtras.with(this) { copy(sortSide = side) }

    private fun LauncherPrefs.placed(tabs: Boolean) = DrawerSortPlace.of(this, hasTabs = tabs)

    @Test
    fun withTabsItIsBesideThem() {
        assertEquals(DrawerSortPlace.TABS_END, on.placed(tabs = true))
        assertEquals(DrawerSortPlace.TABS_START, on.side(DrawerSortSide.START).placed(tabs = true))
    }

    @Test
    fun withoutThatRowItIsOverTheApps() {
        assertEquals(DrawerSortPlace.LIST, on.placed(tabs = false))
        assertEquals(DrawerSortPlace.LIST, on.side(DrawerSortSide.START).placed(tabs = false))
    }

    // Search by index's button has the row to itself without tabs.
    @Test
    fun itJoinsSearchByIndexInARowWithoutTabs() {
        val index = DrawerSearchRow.withIndex(on, true)
        val byTabs = IndexButtonPlace.with(index, IndexButtonPlace.TABS_START)
        val inBar = IndexButtonPlace.with(DrawerSearchRow.withField(index, true), IndexButtonPlace.BAR_END)

        assertEquals(DrawerSortPlace.TABS_END, byTabs.placed(tabs = false))
        assertEquals(DrawerSortPlace.LIST, inBar.placed(tabs = false))
    }

    @Test
    fun itHasThePlacesSearchByIndexHas() {
        assertEquals(IndexButtonPlace.entries.toList(), DrawerSortSide.entries.map { it.place })
        for (place in IndexButtonPlace.entries) assertEquals(place, DrawerSortSide.at(place).place)
    }

    @Test
    fun withASearchBarItIsWhereItIsSetByIt() {
        for (tabs in listOf(true, false)) {
            assertEquals(DrawerSortPlace.BAR_START, on.side(DrawerSortSide.BAR_START).placed(tabs))
            assertEquals(DrawerSortPlace.BAR_BESIDE_END, on.side(DrawerSortSide.BAR_BESIDE_END).placed(tabs))
            assertEquals(DrawerSortPlace.BAR_END, on.side(DrawerSortSide.BAR_END).placed(tabs))
        }
    }

    // As Search by index's button does; that one has a row without tabs.
    @Test
    fun withoutTheSearchBarItKeepsItsSideByTheTabs() {
        assertEquals(DrawerSortPlace.TABS_START, noBar.side(DrawerSortSide.BAR_START).placed(tabs = true))
        assertEquals(DrawerSortPlace.TABS_END, noBar.side(DrawerSortSide.BAR_BESIDE_END).placed(tabs = true))
        assertEquals(DrawerSortPlace.TABS_END, noBar.side(DrawerSortSide.BAR_END).placed(tabs = true))
        assertEquals(DrawerSortPlace.LIST, noBar.side(DrawerSortSide.BAR_END).placed(tabs = false))
    }

    @Test
    fun offItIsNowhere() {
        val off = on.withDrawer { copy(drawerSortButtons = false) }
        assertEquals(DrawerSortPlace.OFF, off.placed(tabs = true))
        assertEquals(DrawerSortPlace.OFF, off.placed(tabs = false))
        assertEquals(DrawerSortPlace.OFF, off.side(DrawerSortSide.BAR_END).placed(tabs = true))
    }
}
