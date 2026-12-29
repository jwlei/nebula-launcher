package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withSearch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The drawer's search bar and its Search by index button are switched apart.
class DrawerSearchRowTest {

    @Test
    fun resultsStandOnTheBarOnlyWhereItIsAtTheBottom() {
        fun up(placement: String, picked: Boolean) = SearchGrowUp.inDrawer(
            LauncherPrefs(
                search = SearchPrefs(
                    searchBarConfig = SearchBarConfig(
                        drawer = DrawerSearchBarConfig(placement = placement, resultsUp = picked)
                    ).encode()
                )
            )
        )
        assertTrue(up("BOTTOM", picked = true))
        assertFalse(up("BOTTOM", picked = false))
        assertFalse(up("TOP", picked = true))
    }

    private fun prefs(field: Boolean, index: Boolean): LauncherPrefs =
        DrawerSearchRow.withIndex(DrawerSearchRow.withField(LauncherPrefs(), field), index)

    private fun holds(prefs: LauncherPrefs) = DrawerSearchRow.hasField(prefs) to DrawerSearchRow.hasIndex(prefs)

    private fun rowShown(prefs: LauncherPrefs) = SearchBarConfig.decode(prefs.search.searchBarConfig).drawer.isShown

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
            search = SearchPrefs(
                searchBarConfig = SearchBarConfig(drawer = DrawerSearchBarConfig(placement = "BOTTOM")).encode()
            )
        )
        val off = DrawerSearchRow.withField(bottom, false)
        val index = DrawerSearchRow.withIndex(off, true)

        assertFalse(rowShown(off))
        assertTrue(rowShown(index))
        assertEquals(DrawerBarPlacement.BOTTOM, SearchBarConfig.decode(index.search.searchBarConfig).drawer.place)
    }

    private fun inBar(prefs: LauncherPrefs, side: DrawerIndexButton): LauncherPrefs {
        val bars = SearchBarConfig.decode(prefs.search.searchBarConfig)
        return prefs.withSearch {
            copy(searchBarConfig = bars.copy(drawer = bars.drawer.copy(indexButton = side)).encode())
        }
    }

    private fun places(prefs: LauncherPrefs) = DrawerSearchRow.besideField(prefs) to DrawerSearchRow.besideTabs(prefs)

    @Test
    fun theButtonIsBesideTheTabsUntilTheSearchBarHasIt() {
        val both = prefs(field = true, index = true)

        assertEquals(DrawerIndexButton.OFF to DrawerIndexButton.END, places(both))
        assertEquals(
            DrawerIndexButton.OFF to DrawerIndexButton.START,
            places(both.withDrawer { copy(drawerIndexButton = DrawerIndexButton.START) })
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
            drawer = DrawerPrefs(
                drawerTabBar = DrawerTabBar.NONE
            ),
            search = SearchPrefs(
                searchBarConfig = SearchBarConfig(drawer = DrawerSearchBarConfig(placement = "BOTTOM")).encode()
            )
        )

        assertTrue(DrawerSearchRow.tabsAtBottom(DrawerSearchRow.withIndex(bottom, true)))
        assertFalse(DrawerSearchRow.tabsAtBottom(bottom))
    }

    @Test
    fun aHiddenRowFromBeforeTheTwoSwitchesHoldsNeither() {
        val hidden = LauncherPrefs(
            search = SearchPrefs(
                searchBarConfig = SearchBarConfig(drawer = DrawerSearchBarConfig(enabled = false)).encode()
            ),
            drawer = DrawerPrefs(
                drawerSearchShow = DrawerSearchShow.BOTH
            )
        )

        assertEquals(false to false, holds(hidden))
        assertEquals(true to false, holds(DrawerSearchRow.withField(hidden, true)))
    }

    // H3: the two old values read as one place, so nothing moves.
    @Test
    fun theTwoOldValuesReadAsOnePlace() {
        val both = prefs(field = true, index = true)
        assertEquals(IndexButtonPlace.TABS_END, IndexButtonPlace.of(both))
        assertEquals(
            IndexButtonPlace.TABS_START,
            IndexButtonPlace.of(both.withDrawer { copy(drawerIndexButton = DrawerIndexButton.START) })
        )
        assertEquals(IndexButtonPlace.BAR_START, IndexButtonPlace.of(inBar(both, DrawerIndexButton.START)))
        assertEquals(IndexButtonPlace.BAR_END, IndexButtonPlace.of(inBar(both, DrawerIndexButton.END)))
    }

    @Test
    fun theOnePlaceDecidesOverTheOldValues() {
        val old = inBar(prefs(field = true, index = true), DrawerIndexButton.START)
        val tabs = IndexButtonPlace.with(old, IndexButtonPlace.TABS_START)
        assertEquals(DrawerIndexButton.OFF to DrawerIndexButton.START, places(tabs))
        val startTabs = old.withDrawer { copy(drawerIndexButton = DrawerIndexButton.START) }
        val bar = IndexButtonPlace.with(startTabs, IndexButtonPlace.BAR_END)
        assertEquals(DrawerIndexButton.END to DrawerIndexButton.OFF, places(bar))
        // The search bar off: by the tab bar, on the same side.
        assertEquals(DrawerIndexButton.OFF to DrawerIndexButton.END, places(DrawerSearchRow.withField(bar, false)))
    }

    @Test
    fun aPlaceSurvivesTheStore() {
        val placed = IndexButtonPlace.with(prefs(field = true, index = true), IndexButtonPlace.BAR_START)
        val read = SearchBarConfig.decode(SearchBarConfig.decode(placed.search.searchBarConfig).encode())
        assertEquals(IndexButtonPlace.BAR_START, read.drawer.indexPlace)
    }
}
