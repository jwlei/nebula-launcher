package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The drawer's search bar and its Search by index button are switched apart.
class DrawerSearchRowTest {

    private fun prefs(field: Boolean, index: Boolean): LauncherPrefs =
        DrawerSearchRow.withIndex(DrawerSearchRow.withField(LauncherPrefs(), field), index)

    private fun holds(prefs: LauncherPrefs) = DrawerSearchRow.hasField(prefs) to DrawerSearchRow.hasIndex(prefs)

    private fun rowShown(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.searchBarConfig).drawer.isShown

    @Test
    fun eitherSwitchLeavesTheOtherAsItIs() {
        for (field in listOf(true, false)) {
            for (index in listOf(true, false)) {
                val start = prefs(field, index)

                assertEquals(field to index, holds(start))
                assertEquals(!field to index, holds(DrawerSearchRow.withField(start, !field)))
                assertEquals(field to !index, holds(DrawerSearchRow.withIndex(start, !index)))
            }
        }
    }

    @Test
    fun theRowGoesWithTheLastOfThemAndComesBackWhereItWas() {
        val bottom = LauncherPrefs(
            searchBarConfig = SearchBarConfig(drawer = DrawerSearchBarConfig(placement = "BOTTOM")).encode()
        )
        val off = DrawerSearchRow.withField(bottom, false)
        val index = DrawerSearchRow.withIndex(off, true)

        assertFalse(rowShown(off))
        assertTrue(rowShown(index))
        assertEquals(DrawerBarPlacement.BOTTOM, SearchBarConfig.decode(index.searchBarConfig).drawer.place)
    }

    private fun inBar(prefs: LauncherPrefs, side: DrawerIndexButton): LauncherPrefs {
        val bars = SearchBarConfig.decode(prefs.searchBarConfig)
        return prefs.copy(searchBarConfig = bars.copy(drawer = bars.drawer.copy(indexButton = side)).encode())
    }

    private fun places(prefs: LauncherPrefs) = DrawerSearchRow.besideField(prefs) to DrawerSearchRow.besideTabs(prefs)

    @Test
    fun theButtonIsBesideTheTabsUntilTheSearchBarHasIt() {
        val both = prefs(field = true, index = true)

        assertEquals(DrawerIndexButton.OFF to DrawerIndexButton.END, places(both))
        assertEquals(
            DrawerIndexButton.OFF to DrawerIndexButton.START,
            places(both.copy(drawerIndexButton = DrawerIndexButton.START))
        )
        assertEquals(
            DrawerIndexButton.START to DrawerIndexButton.OFF, places(inBar(both, DrawerIndexButton.START))
        )
        assertEquals(DrawerIndexButton.OFF to DrawerIndexButton.OFF, places(prefs(field = true, index = false)))
    }

    @Test
    fun itNeverTakesTheSearchBarsPlace() {
        val both = inBar(prefs(field = true, index = true), DrawerIndexButton.START)
        val alone = DrawerSearchRow.withField(both, false)

        assertEquals(DrawerBarPlacement.HIDDEN, DrawerSearchRow.fieldPlacement(alone))
        assertEquals(DrawerIndexButton.OFF to DrawerIndexButton.END, places(alone))
        assertEquals(places(both), places(DrawerSearchRow.withField(alone, true)))
    }

    @Test
    fun withTheTabBarOffTheButtonKeepsToTheSearchBarsEnd() {
        val bottom = LauncherPrefs(
            drawerTabBar = DrawerTabBar.NONE,
            searchBarConfig = SearchBarConfig(drawer = DrawerSearchBarConfig(placement = "BOTTOM")).encode()
        )

        assertTrue(DrawerSearchRow.tabsAtBottom(DrawerSearchRow.withIndex(bottom, true)))
        assertFalse(DrawerSearchRow.tabsAtBottom(bottom))
    }

    @Test
    fun aHiddenRowFromBeforeTheTwoSwitchesHoldsNeither() {
        val hidden = LauncherPrefs(
            searchBarConfig = SearchBarConfig(drawer = DrawerSearchBarConfig(enabled = false)).encode(),
            drawerSearchShow = DrawerSearchShow.BOTH
        )

        assertEquals(false to false, holds(hidden))
        assertEquals(true to false, holds(DrawerSearchRow.withField(hidden, true)))
    }
}
