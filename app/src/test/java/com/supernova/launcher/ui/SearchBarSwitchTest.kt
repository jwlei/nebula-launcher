package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// A search bar turned off and on again stands where it stood.
class SearchBarSwitchTest {

    @Test
    fun theHomeBarComesBackWhereItWas() {
        val off = DesktopSearchBarConfig(placement = "TOP").withShown(false)

        assertFalse(off.isShown)
        assertEquals(SearchBarPlacement.TOP, off.place)
        assertEquals("TOP", off.withShown(true).placement)
    }

    @Test
    fun aHomeBarNeverPlacedStartsAtTheBottom() {
        assertEquals("PERSISTENT", DesktopSearchBarConfig().withShown(true).placement)
    }

    // Settings offers Top, Above dock, Bottom and Home screen widget: a bar
    // still stored as Below dock shows there as Bottom.
    @Test
    fun aBarStoredBelowTheDockShowsAsBottom() {
        val stored = DesktopSearchBarConfig(placement = "DOCK_BELOW")
        assertEquals(SearchBarPlacement.DOCK_BELOW, stored.place)
        assertEquals(SearchBarPlacement.PERSISTENT, stored.place.offered)
        val shown = SearchBarPlacement.entries.map { it.offered } - SearchBarPlacement.NONE
        assertEquals(true, SearchBarPlacement.OFFERED.containsAll(shown))
    }

    @Test
    fun placingABarThatIsOffLeavesItOff() {
        val home = DesktopSearchBarConfig().placedAt(SearchBarPlacement.TOP)
        val drawer = DrawerSearchBarConfig().withShown(false).placedAt(DrawerBarPlacement.BOTTOM)

        assertFalse(home.isShown)
        assertEquals("TOP", home.withShown(true).placement)
        assertFalse(drawer.isShown)
        assertEquals("BOTTOM", drawer.withShown(true).placement)
    }

    @Test
    fun theDrawersBarKeepsItsOldFlagInStep() {
        val off = DrawerSearchBarConfig(placement = "BOTTOM").withShown(false)

        assertFalse(off.enabled)
        assertEquals(DrawerBarPlacement.HIDDEN, DrawerBarPlacement.fromConfig(off))
        assertTrue(off.withShown(true).enabled)
        assertEquals(DrawerBarPlacement.BOTTOM, DrawerBarPlacement.fromConfig(off.withShown(true)))
    }

    @Test
    fun aDrawerBarHiddenBeforeTheSwitchComesBackAtTheTop() {
        assertEquals(DrawerBarPlacement.TOP, DrawerSearchBarConfig(enabled = false).withShown(true).place)
    }

    // Placed freely, from Settings or the bar's menu: the fixed place it had
    // is kept, through being turned off and on, for Back to its fixed place.
    @Test
    fun aBarPlacedFreelyKeepsItsFixedPlaceForTheWayBack() {
        val top = DesktopSearchBarConfig(placement = "TOP")
        val free = top.placedAt(SearchBarPlacement.WIDGET)
        assertEquals("WIDGET", free.placement)
        assertEquals(SearchBarPlacement.TOP, free.fixedPlace)
        val again = free.withShown(false).withShown(true)
        assertEquals("WIDGET", again.placement)
        assertEquals(SearchBarPlacement.TOP, again.fixedPlace)
        assertEquals("TOP", again.placedAt(again.fixedPlace).placement)
        // One that never had a fixed place goes to the bottom.
        assertEquals(SearchBarPlacement.PERSISTENT, DesktopSearchBarConfig(placement = "WIDGET").fixedPlace)
    }
}
