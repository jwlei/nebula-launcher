package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerAppsRoom.Room
import org.junit.Assert.assertEquals
import org.junit.Test

// The drawer's distances (DrawerAppsRoom) and the bars over its dock.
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

    @Test
    fun aSwipeBetweenTabsCarriesTheBarsWithTheDock() {
        assertEquals(25f, DrawerBarsOverDock.between(from = 0, to = 100, fraction = 0.25f), 0f)
        assertEquals(75f, DrawerBarsOverDock.between(from = 100, to = 0, fraction = 0.25f), 0f)
        assertEquals(100f, DrawerBarsOverDock.between(from = 0, to = 100, fraction = 1.5f), 0f)
    }
}
