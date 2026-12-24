package com.supernova.launcher.ui.settings.groups

import com.supernova.launcher.R
import com.supernova.launcher.data.AllTab
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerTabBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The rows of the Drawer groups page's Tabs card.
class GroupTabsCardTest {

    private val prefs = LauncherPrefs(drawerTabBar = DrawerTabBar.TOP, drawerRememberPosition = false)

    private val tabs = listOf("Games", "Social").map {
        GroupListRow.Group(DrawerGroup(it, emptySet()), emptyList(), folders = 0, kept = true, isDefault = false)
    }

    private val text = { id: Int ->
        when (id) {
            R.string.drawer_all -> "All"
            R.string.drawer_first_tab -> "First tab"
            else -> error("no text for $id")
        }
    }

    private fun card(prefs: LauncherPrefs, tabs: List<GroupListRow.Group> = this.tabs) =
        GroupListBuilder.tabsCard(prefs, tabs, text)

    private fun all(prefs: LauncherPrefs, tabs: List<GroupListRow.Group> = this.tabs) =
        card(prefs, tabs).filterIsInstance<GroupListRow.All>().single()

    private fun with(tab: AllTab) = DrawerExtras.with(prefs) { copy(allTab = tab) }

    @Test
    fun allStandsWhereItDoesInTheBarOverNewTabAndDefaultTab() {
        assertEquals(
            listOf("all", "group:Games", "group:Social", "add:${DrawerGroupType.TAB}", "default"),
            card(prefs).map { it.key }
        )
        assertEquals(
            listOf("group:Games", "all", "group:Social"),
            card(with(AllTab(before = setOf("Games")))).map { it.key }.take(3)
        )
        assertEquals(
            listOf("group:Games", "group:Social", "all"),
            card(with(AllTab(before = setOf("Games", "Social", "gone")))).map { it.key }.take(3)
        )
    }

    // Folders only: a page of its own all the same, but no tab to open on.
    @Test
    fun withNoTabThereIsAllAndNoDefaultToPick() {
        val card = card(prefs.copy(drawerHideAllTab = true), tabs = emptyList())
        assertEquals(listOf("all", "add:${DrawerGroupType.TAB}"), card.map { it.key })
        val all = all(prefs.copy(drawerHideAllTab = true), tabs = emptyList())
        assertFalse(all.isDefault)
        assertFalse(all.hidden)
    }

    @Test
    fun allGoesByItsOwnName() {
        assertEquals("All", all(prefs).name)
        assertEquals("Everything", all(with(AllTab(name = "Everything"))).name)
    }

    @Test
    fun allIsMarkedDefaultWhileTheDrawerOpensOnIt() {
        assertTrue(all(prefs).isDefault)
        assertTrue(all(prefs.copy(drawerDefaultTab = "gone")).isDefault)
        assertFalse(all(prefs.copy(drawerDefaultTab = "Social")).isDefault)
    }

    @Test
    fun allSaysItIsHiddenAndIsThenNoDefault() {
        val hidden = all(prefs.copy(drawerHideAllTab = true))
        assertTrue(hidden.hidden)
        assertFalse(hidden.isDefault)
        // With the bar off the drawer shows All, whatever hides its tab.
        assertFalse(all(prefs.copy(drawerHideAllTab = true, drawerTabBar = DrawerTabBar.NONE)).hidden)
    }

    @Test
    fun defaultTabNamesTheTabOrSaysWhyItHasNoSay() {
        fun row(prefs: LauncherPrefs) = card(prefs).last()
        assertEquals(GroupListRow.DefaultTab("All", waits = null), row(prefs))
        assertEquals(GroupListRow.DefaultTab("Social", waits = null), row(prefs.copy(drawerDefaultTab = "Social")))
        assertEquals(GroupListRow.DefaultTab("First tab", waits = null), row(prefs.copy(drawerHideAllTab = true)))
        assertEquals(
            GroupListRow.DefaultTab("All", R.string.needs_tab_not_remembered),
            row(prefs.copy(drawerRememberPosition = true))
        )
        assertEquals(
            GroupListRow.DefaultTab("All", R.string.needs_drawer_tab_bar),
            row(prefs.copy(drawerTabBar = DrawerTabBar.NONE))
        )
    }
}
