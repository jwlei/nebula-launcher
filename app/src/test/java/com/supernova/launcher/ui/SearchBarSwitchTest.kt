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
    fun aHomeBarNeverPlacedStartsUnderTheDock() {
        assertEquals("DOCK_BELOW", DesktopSearchBarConfig().withShown(true).placement)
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
}
