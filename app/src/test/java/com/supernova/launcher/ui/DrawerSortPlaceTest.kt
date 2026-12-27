package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: the Sort button is in the tab bar's row while there is one, on the
// side picked, and in a strip over the apps without one (#32).
class DrawerSortPlaceTest {

    private val on = DrawerSearchRow.withIndex(LauncherPrefs(drawerSortButtons = true), false)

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
    fun offItIsNowhere() {
        val off = on.copy(drawerSortButtons = false)
        assertEquals(DrawerSortPlace.OFF, off.placed(tabs = true))
        assertEquals(DrawerSortPlace.OFF, off.placed(tabs = false))
    }
}
