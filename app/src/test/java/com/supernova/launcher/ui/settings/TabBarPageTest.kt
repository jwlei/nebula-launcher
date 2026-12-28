package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.DrawerTabContent
import com.supernova.launcher.ui.DrawerTabStyle
import kotlin.test.Test
import kotlin.test.assertEquals

// What the links to the Tab bar page say of the bar.
class TabBarPageTest {

    private val prefs = LauncherPrefs(
        drawerTabBar = DrawerTabBar.BOTTOM, drawerTabStyle = DrawerTabStyle.BUBBLE,
        drawerTabContent = DrawerTabContent.ICON
    )

    @Test
    fun itsPlaceStyleAndWhatTheTabsShow() {
        assertEquals(
            listOf(
                EnumLabels.of(DrawerTabBar.BOTTOM), EnumLabels.of(DrawerTabStyle.BUBBLE),
                EnumLabels.of(DrawerTabContent.ICON)
            ),
            TabBarPage.stateOf(prefs, noTabs = false)
        )
    }

    @Test
    fun offOrWithoutTabsItSaysThat() {
        assertEquals(listOf(R.string.tab_bar_empty), TabBarPage.stateOf(prefs, noTabs = true))
        val off = prefs.copy(drawerTabBar = DrawerTabBar.NONE)
        assertEquals(listOf(R.string.mode_off), TabBarPage.stateOf(off, noTabs = true))
    }
}
