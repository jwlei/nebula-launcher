package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerScrollStyle
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.DrawerTabOrder
import com.jwlei.nebula.ui.settings.SettingItem.HiddenBy.Needs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What hides the App drawer page's rows about the scrollbar and its letters:
// the settings search leads to the setting named, so which comes first counts.
class ScrollbarHidesTest {

    private val list = LauncherPrefs(
        drawer = DrawerPrefs(
            drawerStyle = DrawerStyle.VERTICAL_LIST,
            drawerFastScroller = true,
            drawerScrollStyle = DrawerScrollStyle.SCROLLBAR
        )
    )
    private val hides = listOf(::noScrollbar, ::noLetterColumn)

    private fun SettingItem.HiddenBy?.named() = this?.let { it.setting to it.needs }

    @Test
    fun aPagedDrawerHasNoneWhateverItsSwitchSays() {
        val paged = list.withDrawer { copy(drawerStyle = DrawerStyle.PAGED_GRID) }
        for (prefs in listOf(paged, paged.withDrawer { copy(drawerFastScroller = false) })) {
            hides.forEach { assertEquals(R.string.drawer_style to Needs.OTHER, it(prefs).named()) }
        }
    }

    @Test
    fun elseItsSwitchBringsItBack() {
        val off = list.withDrawer { copy(drawerFastScroller = false) }
        hides.forEach { assertEquals(R.string.drawer_scrollbar to Needs.ON, it(off).named()) }
    }

    @Test
    fun aPlainScrollbarHasItsRowsButNotTheLetters() {
        assertNull(noScrollbar(list))
        assertEquals(R.string.scroller_style to Needs.OTHER, noLetterColumn(list).named())
    }

    private fun LauncherPrefs.others(change: DrawerTabOrder.() -> DrawerTabOrder) = DrawerTabOrder.with(this, change)

    // With an order of their own the other tabs can have what All has not.
    @Test
    fun whatOnlyTheOtherTabsShowHasItsRowsToo() {
        val letters = list.others { copy(own = true, scrollStyle = DrawerScrollStyle.ALPHABET) }
        assertNull(noLetterColumn(letters))
        // All's plain bar is still there for its colour.
        assertNull(noPlainBar(letters))

        val off = list.withDrawer { copy(drawerFastScroller = false) }
        val bar = off.others { copy(own = true, scrollbar = true) }
        assertNull(noScrollbar(bar))
        assertNull(noPlainBar(bar))
        // The style of All's own waits for All's own bar.
        assertEquals(R.string.drawer_scrollbar to Needs.ON, noBar(bar).named())
    }

    // The scrollbar's own switch is enough, whatever the order's says.
    @Test
    fun theLettersShowWithOnlyTheScrollbarApart() {
        val bar = list.others { copy(ownBar = true, scrollStyle = DrawerScrollStyle.ALPHABET) }
        assertNull(noLetterColumn(bar))
        val order = list.others { copy(own = true, ownBar = false, scrollStyle = DrawerScrollStyle.ALPHABET) }
        assertEquals(R.string.scroller_style to Needs.OTHER, noLetterColumn(order).named())
    }

    @Test
    fun anOrderKeptForTheNextTimeBringsNoRows() {
        val kept = list.others { copy(own = false, scrollStyle = DrawerScrollStyle.ALPHABET) }
        assertEquals(R.string.scroller_style to Needs.OTHER, noLetterColumn(kept).named())
    }

    @Test
    fun whereEveryListHasTheLettersThePlainBarHasNoRows() {
        val letters = list.withDrawer { copy(drawerScrollStyle = DrawerScrollStyle.ALPHABET) }
        assertEquals(R.string.scroller_style to Needs.OTHER, noPlainBar(letters).named())
        assertEquals(R.string.scroller_style to Needs.OTHER, noPlainBar(letters.others { copy(own = true) }).named())
    }
}
