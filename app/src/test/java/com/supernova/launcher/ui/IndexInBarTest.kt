package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula: the Search by index button at the search bar's right end is drawn
// inside the bar; at its left or by the tabs it stays where it was.
class IndexInBarTest {

    private fun placed(place: IndexButtonPlace, show: DrawerSearchShow = DrawerSearchShow.BOTH): LauncherPrefs =
        IndexButtonPlace.with(LauncherPrefs(drawerSearchShow = show), place)

    @Test
    fun atTheBarsRightEndItIsInsideTheBar() {
        val prefs = placed(IndexButtonPlace.BAR_END)
        assertTrue(IndexInBar.inside(prefs))
        assertEquals(DrawerIndexButton.OFF, IndexInBar.beside(prefs))
        assertEquals(DrawerIndexButton.OFF, DrawerSearchRow.besideTabs(prefs))
    }

    @Test
    fun atTheBarsLeftItStaysBesideTheBar() {
        val prefs = placed(IndexButtonPlace.BAR_START)
        assertFalse(IndexInBar.inside(prefs))
        assertEquals(DrawerIndexButton.START, IndexInBar.beside(prefs))
    }

    @Test
    fun byTheTabsItIsNotInTheBar() {
        val prefs = placed(IndexButtonPlace.TABS_END)
        assertFalse(IndexInBar.inside(prefs))
        assertEquals(DrawerIndexButton.OFF, IndexInBar.beside(prefs))
        assertEquals(DrawerIndexButton.END, DrawerSearchRow.besideTabs(prefs))
    }

    // With the search bar off there is no bar to be inside: it goes by the tabs.
    @Test
    fun withoutTheSearchBarItGoesByTheTabs() {
        val prefs = placed(IndexButtonPlace.BAR_END, DrawerSearchShow.INDEX)
        assertFalse(IndexInBar.inside(prefs))
        assertEquals(DrawerIndexButton.END, DrawerSearchRow.besideTabs(prefs))
    }

    @Test
    fun turnedOffItIsNowhere() {
        val prefs = placed(IndexButtonPlace.BAR_END, DrawerSearchShow.BAR)
        assertFalse(IndexInBar.inside(prefs))
        assertEquals(DrawerIndexButton.OFF, DrawerSearchRow.besideTabs(prefs))
    }
}
