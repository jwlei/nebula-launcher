package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LauncherStyleMenuTest {

    private fun prefs(mode: LauncherMode, on: Boolean = true) =
        LauncherPrefs(homeScreens = HomeScreens(experimental = on, mode = mode).encode())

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

    @Test
    fun aSettingWithNoPageOfItsOwnIsOnTheRowsPage() {
        val why = SettingItem.HiddenBy(1, SettingItem.HiddenBy.Needs.ON)

        assertEquals(R.string.home_list, why.pageFrom(own = R.string.home_list))
    }
}
