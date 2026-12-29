package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.modes.HomePiece
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LauncherStyleMenuTest {

    private fun prefs(mode: LauncherMode, on: Boolean = true) =
        LauncherPrefs(home = HomePrefs(homeScreens = HomeScreens(experimental = on, mode = mode).encode()))

    private fun row() = SettingItem.SectionLink(1, icon = 0, onClick = {})

    @Test
    fun aStylesRowShowsOnlyWhileItIsPicked() {
        val row = row().shownFor(LauncherMode.LIST)

        assertTrue(row.shownIn(prefs(LauncherMode.LIST)))
        assertFalse(row.shownIn(prefs(LauncherMode.INDEX)))
        assertFalse(row.shownIn(prefs(LauncherMode.GRID)))
    }

    @Test
    fun aHiddenRowLeadsToTheMenuOnTheMainList() {
        val why = assertNotNull(styleMissing(prefs(LauncherMode.GRID), setOf(LauncherMode.LIST)))

        assertEquals(R.string.launcher_style, why.setting)
        assertEquals(PageTrail.ROOT, why.pageFrom(own = R.string.home_list))
    }

    @Test
    fun withTheStylesOffItLeadsToLabs() {
        val why = assertNotNull(styleMissing(prefs(LauncherMode.LIST, on = false), setOf(LauncherMode.LIST)))

        assertEquals(R.string.launcher_styles_use, why.setting)
        assertEquals(R.string.labs, why.pageFrom(own = R.string.home_list))
    }

    // The four links and every row on their pages (shownWithList).
    @Test
    fun theListsPagesShowWhileAListIsOnTheHomeScreen() {
        val list = listOf(LauncherItem("list", ItemType.WIDGET, widgetProvider = HomePiece.LIST.provider))
        val other = listOf(
            LauncherItem("app", ItemType.APP), LauncherItem("index", ItemType.WIDGET, widgetProvider = "other/widget")
        )

        assertNull(listMissing(prefs(LauncherMode.LIST), emptyList()))
        assertNull(listMissing(prefs(LauncherMode.GRID), list))
        assertNull(listMissing(prefs(LauncherMode.GRID, on = false), other + list))
        assertNull(listMissing(prefs(LauncherMode.INDEX), list))
        assertNotNull(listMissing(prefs(LauncherMode.GRID), other))
        assertNotNull(listMissing(prefs(LauncherMode.LIST, on = false), emptyList()))
    }

    @Test
    fun aSettingWithNoPageOfItsOwnIsOnTheRowsPage() {
        val why = SettingItem.HiddenBy(1, SettingItem.HiddenBy.Needs.ON)

        assertEquals(R.string.home_list, why.pageFrom(own = R.string.home_list))
    }
}
