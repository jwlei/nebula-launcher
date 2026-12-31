package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerTabBar
import com.jwlei.nebula.ui.DrawerTabContent
import com.jwlei.nebula.ui.DrawerTabStyle
import kotlin.test.Test
import kotlin.test.assertEquals

// What the links to the Tab bar page say of the bar.
class TabBarPageTest {

    private val prefs = LauncherPrefs(
        drawer = DrawerPrefs(
            drawerTabBar = DrawerTabBar.BOTTOM,
            drawerTabStyle = DrawerTabStyle.BUBBLE,
            drawerTabContent = DrawerTabContent.ICON
        )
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
        val off = prefs.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE) }
        assertEquals(listOf(R.string.mode_off), TabBarPage.stateOf(off, noTabs = true))
    }
}
