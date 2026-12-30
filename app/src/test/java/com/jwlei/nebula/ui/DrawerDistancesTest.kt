package com.jwlei.nebula.ui

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.ui.DrawerAppsRoom.Room
import com.jwlei.nebula.ui.settings.DrawerBarPlaceRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The drawer's distances (DrawerAppsRoom) and its search bar over the dock.
class DrawerDistancesTest {

    private fun prefs(tabs: DrawerTabBar, top: Int = 0, under: Int = DrawerAppsRoom.UNSET) = LauncherPrefs(
        drawer = DrawerPrefs(drawerTabBar = tabs, drawerPaddingV = top, drawerPaddingBottom = under)
    )

    // Stored before the tab bar had its own: drawn as it was, outside the bar.
    @Test
    fun aTabBarTakesTheAppsRoomUntilItHasItsOwn() {
        assertEquals(Room(0, 20, 20), DrawerAppsRoom.of(prefs(DrawerTabBar.TOP, 20), tabs = true))
        assertEquals(Room(20, 0, 8), DrawerAppsRoom.of(prefs(DrawerTabBar.BOTTOM, 20, 8), tabs = true))
        assertEquals(Room(20, 8, 0), DrawerAppsRoom.of(prefs(DrawerTabBar.BOTTOM, 20, 8), tabs = false))
    }

    @Test
    fun eachDistanceMovesAlone() {
        val top = prefs(DrawerTabBar.TOP, 20)
        assertEquals(Room(12, 20, 20), DrawerAppsRoom.of(DrawerAppsRoom.withOver(top, true, 12), tabs = true))
        assertEquals(Room(0, 20, 5), DrawerAppsRoom.of(DrawerAppsRoom.withTabs(top, 5), tabs = true))
        assertEquals(Room(0, 7, 20), DrawerAppsRoom.of(DrawerAppsRoom.withUnder(top, true, 7), tabs = true))

        val low = prefs(DrawerTabBar.BOTTOM, 20, 8)
        assertEquals(Room(20, 12, 8), DrawerAppsRoom.of(DrawerAppsRoom.withUnder(low, true, 12), tabs = true))
        assertEquals(Room(20, 0, 5), DrawerAppsRoom.of(DrawerAppsRoom.withTabs(low, 5), tabs = true))
        assertEquals(Room(3, 0, 8), DrawerAppsRoom.of(DrawerAppsRoom.withOver(low, true, 3), tabs = true))
    }

    private fun placed(at: DrawerBarPlacement, dock: Boolean): LauncherPrefs {
        val bar = SearchBarConfig().let { it.copy(drawer = it.drawer.placedAt(at)) }
        return LauncherPrefs().withSearch { copy(searchBarConfig = bar.encode()) }
            .withDrawer { copy(drawerExtras = DrawerExtras(dock = DrawerDock(enabled = dock)).encode()) }
    }

    @Test
    fun aboveDockNeedsADock() {
        val over = placed(DrawerBarPlacement.ABOVE_DOCK, dock = true)
        assertEquals(DrawerBarPlacement.ABOVE_DOCK, DrawerSearchRow.fieldPlacement(over))
        val alone = placed(DrawerBarPlacement.ABOVE_DOCK, dock = false)
        assertEquals(DrawerBarPlacement.BOTTOM, DrawerSearchRow.fieldPlacement(alone))
        assertTrue(DrawerBarPlacement.ABOVE_DOCK in DrawerBarPlaceRow.offered(over))
        assertFalse(DrawerBarPlacement.ABOVE_DOCK in DrawerBarPlaceRow.offered(alone))
        assertEquals(R.string.search_bar_below_dock, DrawerBarPlaceRow.label(over, DrawerBarPlacement.BOTTOM))
        assertEquals(R.string.tab_bar_bottom, DrawerBarPlaceRow.label(alone, DrawerBarPlacement.BOTTOM))
    }

    // Turned off and on, the bar is back where it was.
    @Test
    fun aBarTurnedOffKeepsItsPlaceOverTheDock() {
        val bar = DrawerSearchBarConfig().placedAt(DrawerBarPlacement.ABOVE_DOCK)
        assertEquals(DrawerBarPlacement.ABOVE_DOCK, bar.withShown(false).place)
        assertEquals(bar.place, bar.withShown(false).withShown(true).place)
    }

    @Test
    fun aSwipeBetweenTabsCarriesTheBarWithTheDock() {
        assertEquals(25f, DrawerBarOverDock.between(from = 0, to = 100, fraction = 0.25f), 0f)
        assertEquals(75f, DrawerBarOverDock.between(from = 100, to = 0, fraction = 0.25f), 0f)
        assertEquals(100f, DrawerBarOverDock.between(from = 0, to = 100, fraction = 1.5f), 0f)
    }
}
