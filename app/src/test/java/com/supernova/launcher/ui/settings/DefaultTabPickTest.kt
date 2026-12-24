package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.AllTab
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerTabBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Default tab's options, as the App drawer page and the Drawer groups page
// list them.
class DefaultTabPickTest {

    private val prefs = LauncherPrefs(drawerTabBar = DrawerTabBar.TOP)
    private val tabs = listOf(DrawerGroup("Games", emptySet(), id = "#1"), DrawerGroup("Social", emptySet(), id = "#2"))

    private val text = { id: Int ->
        when (id) {
            R.string.drawer_all -> "All"
            R.string.drawer_first_tab -> "First tab"
            else -> error("no text for $id")
        }
    }

    private fun pick(prefs: LauncherPrefs) = DefaultTabPick(prefs, tabs, text)

    private fun DefaultTabPick.labels() = options.map(::label)

    private val moved = DrawerExtras.with(prefs) { copy(allTab = AllTab("Everything", before = setOf("#1"))) }

    @Test
    fun theOptionsAreInTheBarsOrderUnderTheirNames() {
        assertEquals(listOf("All", "Games", "Social"), pick(prefs).labels())
        assertEquals(listOf("", "#1", "#2"), pick(prefs).options)
        assertEquals(listOf("Games", "Everything", "Social"), pick(moved).labels())
    }

    // The first tab is no tab to name a place for: it leads.
    @Test
    fun withAllHiddenTheFirstTabLeadsWhereverAllStood() {
        val hidden = pick(moved.copy(drawerHideAllTab = true))
        assertEquals(listOf("First tab", "Games", "Social"), hidden.labels())
        assertFalse(hidden.onAll)
    }

    // The option marked, which is no longer the first one when All has moved.
    @Test
    fun allIsInForceWhileNoTabThatExistsIsPicked() {
        assertEquals(DefaultTabPick.ALL, pick(moved).current)
        assertEquals(DefaultTabPick.ALL, pick(moved.copy(drawerDefaultTab = "#gone")).current)
        assertTrue(pick(moved.copy(drawerDefaultTab = "#gone")).onAll)
        assertEquals("#1", pick(moved.copy(drawerDefaultTab = "#1")).current)
        assertFalse(pick(moved.copy(drawerDefaultTab = "#1")).onAll)
    }
}
