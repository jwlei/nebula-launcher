package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerSearchRow
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.DrawerTabSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// The App drawer page's rows about its tabs: Swipe between tabs over the pref
// that says the opposite, and what each waits for.
class DrawerTabRowsTest {

    private var has = DrawerTabSet.Has(groups = true, work = false, private = false)
    private var prefs = LauncherPrefs()
    private val rows = DrawerTabRows({ has }) { prefs = LauncherPreferences.applied(prefs, listOf(it)) }
    private val swipe = rows.swiping().first() as SettingItem.Toggle
    private val loop = rows.swiping().last() as SettingItem.Toggle

    private val none = DrawerTabSet.Has(groups = false, work = false, private = false)
    // No search button in the tabs' row.
    private val noButton = DrawerSearchRow.withIndex(prefs, false)

    @Test
    fun swipingIsOnWhileTheStoredSwitchIsOff() {
        assertTrue(swipe.get(LauncherPrefs()))
        assertTrue(swipe.get(LauncherPrefs(drawerTabsNoSwipe = false)))
        assertFalse(swipe.get(LauncherPrefs(drawerTabsNoSwipe = true)))
    }

    @Test
    fun aTapWritesTheOppositeOfWhatItShows() {
        swipe.set(false)
        assertEquals(LauncherPrefs(drawerTabsNoSwipe = true), prefs)

        swipe.set(true)
        assertEquals(LauncherPrefs(), prefs)
    }

    @Test
    fun loopTabsIsUnderSwipingAndGoesWithIt() {
        assertEquals(emptyList(), orphanNests(rows.swiping()))
        assertTrue(loop.shownIn(prefs))

        val hidden = assertNotNull(loop.hiddenBy(prefs.copy(drawerTabsNoSwipe = true)))
        assertEquals(R.string.drawer_tabs_swipe, hidden.setting)
        assertEquals(SettingItem.HiddenBy.Needs.ON, hidden.needs)
    }

    @Test
    fun neitherIsForPages() {
        val pages = prefs.copy(drawerStyle = DrawerStyle.PAGED_GRID)

        assertEquals(R.string.drawer_style, swipe.hiddenBy(pages)?.setting)
        assertEquals(R.string.drawer_style, loop.hiddenBy(pages)?.setting)
    }

    @Test
    fun withTheBarOffTheyWaitOnIt() {
        val off = prefs.copy(drawerTabBar = DrawerTabBar.NONE)

        assertEquals(R.string.drawer_tab_bar_shown, swipe.waitingOn(off))
        assertNull(swipe.waitingOn(prefs.copy(drawerTabBar = DrawerTabBar.TOP)))
    }

    // Left out until there is a tab, and search says where one is made.
    @Test
    fun theTabsRowsWaitForATab() {
        assertNull(rows.noTabs(prefs))
        assertNull(rows.noOwnTabs(prefs))

        has = none.copy(work = true)
        assertNull(rows.noTabs(prefs))
        assertEquals(R.string.drawer_tabs_folders, rows.noOwnTabs(prefs)?.setting)

        has = none
        assertEquals(R.string.drawer_tabs_folders, rows.noTabs(prefs)?.setting)
        assertEquals(R.string.drawer_tabs_folders, swipe.hiddenBy(prefs)?.setting)
    }

    // The bar's place is the search button's too, and a lone private tab's.
    @Test
    fun theBarsPlaceStaysWhileAnythingIsInItsRow() {
        has = none
        assertEquals(R.string.drawer_tabs_folders, rows.noBar(noButton)?.setting)

        has = none.copy(private = true)
        assertNull(rows.noBar(noButton.copy(drawerStyle = DrawerStyle.PAGED_GRID)))
        assertNotNull(rows.noBar(noButton.copy(drawerStyle = DrawerStyle.VERTICAL_GRID)))
    }
}
