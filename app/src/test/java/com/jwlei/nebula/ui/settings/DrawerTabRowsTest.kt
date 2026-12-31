package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerSearchRow
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.DrawerTabBar
import com.jwlei.nebula.ui.DrawerTabSet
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
    private val rows = DrawerTabRows(
        has = { has },
        groups = { listOf("g") },
        paged = { prefs.drawer.drawerStyle == DrawerStyle.PAGED_GRID },
        text = { it.toString() },
        edit = { prefs = DrawerExtras.with(prefs, it) }
    ) { prefs = LauncherPreferences.applied(prefs, listOf(it)) }
    private val swipe = rows.swiping().first() as SettingItem.Toggle
    private val loop = rows.swiping().last() as SettingItem.Toggle

    private val pages = LauncherPrefs(drawer = DrawerPrefs(drawerStyle = DrawerStyle.PAGED_GRID))
    private val pagesOn = DrawerExtras.with(pages) { copy(drawerPagesSwipeTabs = true) }

    private val none = DrawerTabSet.Has(groups = false, work = false, private = false)
    // No search button in the tabs' row.
    private val noButton = DrawerSearchRow.withIndex(prefs, false)

    @Test
    fun swipingIsOnWhileTheStoredSwitchIsOff() {
        assertTrue(swipe.get(LauncherPrefs()))
        assertTrue(swipe.get(LauncherPrefs(drawer = DrawerPrefs(drawerTabsNoSwipe = false))))
        assertFalse(swipe.get(LauncherPrefs(drawer = DrawerPrefs(drawerTabsNoSwipe = true))))
    }

    @Test
    fun aTapWritesTheOppositeOfWhatItShows() {
        swipe.set(false)
        assertEquals(LauncherPrefs(drawer = DrawerPrefs(drawerTabsNoSwipe = true)), prefs)

        swipe.set(true)
        assertEquals(LauncherPrefs(), prefs)
    }

    @Test
    fun loopTabsIsUnderSwipingAndGoesWithIt() {
        assertEquals(emptyList(), orphanNests(rows.swiping()))
        assertTrue(loop.shownIn(prefs))

        val hidden = assertNotNull(loop.hiddenBy(prefs.withDrawer { copy(drawerTabsNoSwipe = true) }))
        assertEquals(R.string.drawer_tabs_swipe, hidden.setting)
        assertEquals(SettingItem.HiddenBy.Needs.ON, hidden.needs)
    }

    // The same row over a value of its own, off until turned on.
    @Test
    fun inPagesSwipingIsOffUntilTurnedOn() {
        assertTrue(swipe.shownIn(pages))
        assertFalse(swipe.get(pages))
        assertFalse(swipe.get(pages.withDrawer { copy(drawerTabsNoSwipe = false) }))
        assertTrue(swipe.get(pagesOn))
        assertTrue(swipe.get(pagesOn.withDrawer { copy(drawerTabsNoSwipe = true) }))
    }

    @Test
    fun eachStyleKeepsItsOwnSwitch() {
        prefs = pages
        swipe.set(true)
        assertEquals(pagesOn, prefs)

        prefs = prefs.withDrawer { copy(drawerStyle = DrawerStyle.VERTICAL_GRID) }
        swipe.set(false)
        assertTrue(prefs.drawer.drawerTabsNoSwipe)
        assertTrue(DrawerExtras.of(prefs).drawerPagesSwipeTabs)
    }

    @Test
    fun loopTabsInPagesGoesWithThatSwitch() {
        assertEquals(R.string.drawer_tabs_swipe, loop.hiddenBy(pages)?.setting)
        assertTrue(loop.shownIn(pagesOn))
        assertTrue(loop.shownIn(pagesOn.withDrawer { copy(drawerTabsNoSwipe = true) }))
    }

    @Test
    fun eachStyleSaysWhatItsSwipeDoes() {
        assertEquals(R.string.drawer_tabs_swipe_summary.toString(), swipe.subtitleText?.invoke(prefs))
        assertEquals(R.string.drawer_tabs_swipe_pages_summary.toString(), swipe.subtitleText?.invoke(pages))
        assertEquals(R.string.drawer_tabs_swipe_summary, swipe.searchDescription)
    }

    // The default is the one of the style in use, and both values go back.
    @Test
    fun aResetPutsBothStylesBack() {
        val fresh = LauncherPrefs()
        val reset = assertNotNull(swipe.reset)
        assertFalse(swipe.get(reset.default(pagesOn, fresh)))
        assertFalse(reset.differs(pages, reset.default(pages, fresh)))
        assertTrue(reset.differs(pagesOn, reset.default(pagesOn, fresh)))

        prefs = pagesOn.withDrawer { copy(drawerTabsNoSwipe = true) }
        reset.apply(reset.default(prefs, fresh))
        assertEquals(pages, prefs)
    }

    // Greyed only where the drawer has tabs to swipe to.
    @Test
    fun loopPagesGivesWayToTabs() {
        assertNull(rows.noPageLoop(pages))
        assertEquals(R.string.needs_no_tab_swipe, rows.noPageLoop(pagesOn))
        assertNull(rows.noPageLoop(pagesOn.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE) }))

        has = none
        assertNull(rows.noPageLoop(pagesOn))
        has = none.copy(work = true)
        assertNotNull(rows.noPageLoop(pagesOn))
        assertNull(rows.noPageLoop(pagesOn.withDrawer { copy(drawerWorkTab = false) }))
    }

    // Pages keep the private space's tab with no other, and with the bar off.
    @Test
    fun aPrivateTabAloneIsOneToSwipeToInPages() {
        has = none.copy(private = true)
        val off = pagesOn.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE) }

        assertTrue(swipe.shownIn(pages))
        assertNull(swipe.waitingOn(off))
        assertNotNull(rows.noPageLoop(off))
        assertFalse(swipe.shownIn(LauncherPrefs(drawer = DrawerPrefs(drawerStyle = DrawerStyle.VERTICAL_GRID))))
    }

    @Test
    fun withTheBarOffTheyWaitOnIt() {
        val off = prefs.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE) }

        assertEquals(R.string.drawer_tab_bar_shown, swipe.waitingOn(off))
        assertNull(swipe.waitingOn(prefs.withDrawer { copy(drawerTabBar = DrawerTabBar.TOP) }))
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
        assertNull(rows.noBar(noButton.withDrawer { copy(drawerStyle = DrawerStyle.PAGED_GRID) }))
        assertNotNull(rows.noBar(noButton.withDrawer { copy(drawerStyle = DrawerStyle.VERTICAL_GRID) }))
    }
}
