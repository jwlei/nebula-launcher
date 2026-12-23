package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerScrollStyle
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.settings.SettingItem.HiddenBy.Needs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What hides the App drawer page's rows about the scrollbar and its letters:
// the settings search leads to the setting named, so which comes first counts.
class ScrollbarHidesTest {

    private val list = LauncherPrefs(
        drawerStyle = DrawerStyle.VERTICAL_LIST, drawerFastScroller = true,
        drawerScrollStyle = DrawerScrollStyle.SCROLLBAR
    )
    private val hides = listOf(::noScrollbar, ::noLetterColumn)

    private fun SettingItem.HiddenBy?.named() = this?.let { it.setting to it.needs }

    @Test
    fun aPagedDrawerHasNoneWhateverItsSwitchSays() {
        val paged = list.copy(drawerStyle = DrawerStyle.PAGED_GRID)
        for (prefs in listOf(paged, paged.copy(drawerFastScroller = false))) {
            hides.forEach { assertEquals(R.string.drawer_style to Needs.OTHER, it(prefs).named()) }
        }
    }

    @Test
    fun elseItsSwitchBringsItBack() {
        val off = list.copy(drawerFastScroller = false)
        hides.forEach { assertEquals(R.string.drawer_scrollbar to Needs.ON, it(off).named()) }
    }

    @Test
    fun aPlainScrollbarHasItsRowsButNotTheLetters() {
        assertNull(noScrollbar(list))
        assertEquals(R.string.scroller_style to Needs.OTHER, noLetterColumn(list).named())
    }
}
