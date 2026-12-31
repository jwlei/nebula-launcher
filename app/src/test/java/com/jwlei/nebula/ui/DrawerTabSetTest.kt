package com.jwlei.nebula.ui

import com.jwlei.nebula.R
import com.jwlei.nebula.data.AllTab
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Which tabs the drawer's bar holds, for the drawer and its settings preview.
class DrawerTabSetTest {

    private val prefs = LauncherPrefs(drawer = DrawerPrefs(drawerTabBar = DrawerTabBar.TOP))
    private fun tabs(has: DrawerTabSet.Has, paged: Boolean = false, prefs: LauncherPrefs = this.prefs) =
        DrawerTabSet.of(prefs, has, paged)

    private fun shown(tabs: DrawerTabSet.Tabs?) =
        tabs?.let { listOf(it.all, it.work, it.groups, it.private) }

    @Test
    fun nothingToTabIsNoBar() = assertNull(tabs(DrawerTabSet.Has(groups = false, work = false, private = false)))

    @Test
    fun groupsWorkAndPrivateAllShow() {
        val all = tabs(DrawerTabSet.Has(groups = true, work = true, private = true))
        assertEquals(listOf(true, true, true, true), shown(all))
    }

    @Test
    fun newAppsBringUpTheBarWithAllBesideThem() {
        val has = DrawerTabSet.Has(groups = false, work = false, private = false, new = true)
        assertEquals(true, tabs(has)?.let { it.new && it.all })
        assertNull(tabs(has, prefs = prefs.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE) }))
    }

    @Test
    fun aLonePrivateSpaceIsASectionNotATab() {
        val has = DrawerTabSet.Has(groups = false, work = false, private = true)
        assertNull(tabs(has))
        assertTrue(DrawerTabSet.privateSection(prefs, has, paged = false))
    }

    @Test
    fun thePagedStyleKeepsThePrivateTabWithAll() {
        val has = DrawerTabSet.Has(groups = false, work = false, private = true)
        assertEquals(listOf(true, false, true, true), shown(tabs(has, paged = true)))
        assertFalse(DrawerTabSet.privateSection(prefs, has, paged = true))
    }

    @Test
    fun theBarOffDropsGroupsAndWorkAndKeepsAll() {
        val off = prefs.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE, drawerHideAllTab = true) }
        val has = DrawerTabSet.Has(groups = true, work = true, private = true)
        assertNull(tabs(has, prefs = off))
        assertEquals(listOf(true, false, false, true), shown(tabs(has, paged = true, prefs = off)))
    }

    @Test
    fun hideAllNeedsAGroupTab() {
        val hiding = prefs.withDrawer { copy(drawerHideAllTab = true) }
        assertFalse(tabs(DrawerTabSet.Has(groups = true, work = false, private = false), prefs = hiding)!!.all)
        assertTrue(tabs(DrawerTabSet.Has(groups = false, work = true, private = false), prefs = hiding)!!.all)
    }

    // Default tab with no group picked: All, or the first tab while All is
    // hidden. With the bar off, All is what the drawer shows either way.
    @Test
    fun theDefaultTabIsNotCalledAllWhileAllIsHidden() {
        val hiding = prefs.withDrawer { copy(drawerHideAllTab = true) }
        assertEquals("All", DrawerTabSet.startLabel(prefs, text))
        assertEquals("First tab", DrawerTabSet.startLabel(hiding, text))
        assertEquals("All", DrawerTabSet.startLabel(hiding.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE) }, text))
    }

    private val text = { id: Int ->
        when (id) {
            R.string.drawer_all -> "All"
            R.string.drawer_first_tab -> "First tab"
            else -> error("no text for $id")
        }
    }

    @Test
    fun allGoesByTheNameItWasGivenWhereverItIsNamed() {
        val named = DrawerExtras.with(prefs) { copy(allTab = AllTab(name = "Everything")) }
        assertEquals("Everything", DrawerTabSet.allName(named, text))
        assertEquals("Everything", DrawerTabSet.startLabel(named, text))
        assertEquals("First tab", DrawerTabSet.startLabel(named.withDrawer { copy(drawerHideAllTab = true) }, text))
        assertEquals("All", DrawerTabSet.allName(prefs, text))
    }

    private fun opensOn(picked: String, all: Boolean = true, allAt: Int = 0) = DrawerTabSet.opensOn(
        DrawerTabSlot.order(all, listOf("games", "social"), work = true, private = false, allAt = allAt), picked
    ) { it }

    @Test
    fun withNoTabPickedTheDrawerOpensOnAllWhereverItStands() {
        assertEquals(0, opensOn(""))
        assertEquals(1, opensOn("", allAt = 1))
        assertEquals(2, opensOn("", allAt = 2))
        // A picked tab since deleted, or turned into a folder.
        assertEquals(2, opensOn("gone", allAt = 2))
    }

    @Test
    fun withAllHiddenTheDrawerOpensOnTheFirstTab() {
        assertEquals(0, opensOn("", all = false))
        assertEquals(0, opensOn("gone", all = false, allAt = 2))
    }

    @Test
    fun thePickedTabIsFoundOnEitherSideOfAll() {
        assertEquals(0, opensOn("games", allAt = 1))
        assertEquals(2, opensOn("social", allAt = 1))
        assertEquals(1, opensOn("social", all = false))
    }

    private fun offersDefault(tab: String?, picked: String, prefs: LauncherPrefs = this.prefs) =
        DrawerTabSet.offersDefault(prefs.withDrawer { copy(drawerDefaultTab = picked) }, tab, listOf("games", "social"))

    // null is All, as in the drawer.
    @Test
    fun aTabsMenuOffersTheDefaultOnlyWhereItIsNotTheDefaultAlready() {
        assertFalse(offersDefault(null, picked = ""))
        assertTrue(offersDefault("games", picked = ""))
        assertTrue(offersDefault(null, picked = "games"))
        assertFalse(offersDefault("games", picked = "games"))
        assertTrue(offersDefault("social", picked = "games"))
    }

    // A picked tab since deleted, or turned into a folder: the drawer opens on All.
    @Test
    fun allIsTheDefaultWhileThePickedTabIsGone() {
        assertFalse(offersDefault(null, picked = "gone"))
        assertTrue(offersDefault("games", picked = "gone"))
    }

    @Test
    fun noTabsMenuOffersTheDefaultWhileThatSettingHasNoSay() {
        val remembers = prefs.withDrawer { copy(drawerRememberPosition = true) }
        val off = prefs.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE) }
        assertFalse(offersDefault("games", picked = "", prefs = remembers))
        assertFalse(offersDefault(null, picked = "games", prefs = remembers))
        assertFalse(offersDefault(null, picked = "games", prefs = off))
    }
}
