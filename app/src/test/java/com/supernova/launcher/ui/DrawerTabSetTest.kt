package com.supernova.launcher.ui

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Which tabs the drawer's bar holds, for the drawer and its settings preview.
class DrawerTabSetTest {

    private val prefs = LauncherPrefs(drawerTabBar = DrawerTabBar.TOP)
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
        val off = prefs.copy(drawerTabBar = DrawerTabBar.NONE, drawerHideAllTab = true)
        val has = DrawerTabSet.Has(groups = true, work = true, private = true)
        assertNull(tabs(has, prefs = off))
        assertEquals(listOf(true, false, false, true), shown(tabs(has, paged = true, prefs = off)))
    }

    @Test
    fun hideAllNeedsAGroupTab() {
        val hiding = prefs.copy(drawerHideAllTab = true)
        assertFalse(tabs(DrawerTabSet.Has(groups = true, work = false, private = false), prefs = hiding)!!.all)
        assertTrue(tabs(DrawerTabSet.Has(groups = false, work = true, private = false), prefs = hiding)!!.all)
    }

    // Default tab with no group picked: All, or the first tab while All is
    // hidden. With the bar off, All is what the drawer shows either way.
    @Test
    fun theDefaultTabIsNotCalledAllWhileAllIsHidden() {
        val hiding = prefs.copy(drawerHideAllTab = true)
        assertEquals(R.string.drawer_all, DrawerTabSet.startLabel(prefs))
        assertEquals(R.string.drawer_first_tab, DrawerTabSet.startLabel(hiding))
        assertEquals(R.string.drawer_all, DrawerTabSet.startLabel(hiding.copy(drawerTabBar = DrawerTabBar.NONE)))
    }
}
