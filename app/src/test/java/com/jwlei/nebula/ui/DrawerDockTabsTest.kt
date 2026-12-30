package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPiece
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerDockTabsTest {
    private val prefs = LauncherPrefs()

    @Test
    fun `All leads, then the group tabs, Work and the private space`() {
        assertEquals(
            listOf(null, "g", "work", "private"),
            DrawerDockTabs.keys(prefs, listOf("g"), work = true, private = true)
        )
        assertEquals(listOf<String?>(null), DrawerDockTabs.keys(prefs, emptyList(), work = false, private = false))
    }

    @Test
    fun `All comes last while it is hidden`() {
        val hidden = prefs.withDrawer { copy(drawerHideAllTab = true) }

        assertEquals(listOf("g", "work", null), DrawerDockTabs.keys(hidden, listOf("g"), work = true, private = false))
        // With no group tab, or the bar off, All shows whatever hides it.
        assertEquals(listOf(null, "work"), DrawerDockTabs.keys(hidden, emptyList(), work = true, private = false))
        val off = hidden.withDrawer { copy(drawerTabBar = DrawerTabBar.NONE) }
        assertEquals(listOf(null, "g"), DrawerDockTabs.keys(off, listOf("g"), work = false, private = false))
    }

    private val overDock = listOf(DrawerPiece.SEARCH, DrawerPiece.APPS, DrawerPiece.TABS, DrawerPiece.DOCK)
    private val someDocks = mapOf(DrawerDock.MAIN to listOf("a"), "g" to emptyList())

    private fun moves(
        order: List<DrawerPiece> = overDock,
        dock: DrawerDock = DrawerDock(enabled = true, perTab = true, entries = someDocks),
        shown: List<String?> = listOf(null, "g")
    ): Boolean = DrawerDockTabs.moveBar(
        DrawerStack.with(prefs.withDrawer { copy(drawerExtras = DrawerExtras(dock = dock).encode()) }, order), shown
    )

    @Test
    fun `the tab bar moves where it stands over a dock that only some tabs have`() {
        assertTrue(moves())
        // At the top, or under the dock, nothing pushes it.
        assertFalse(moves(listOf(DrawerPiece.TABS, DrawerPiece.SEARCH, DrawerPiece.APPS, DrawerPiece.DOCK)))
        assertFalse(moves(listOf(DrawerPiece.SEARCH, DrawerPiece.APPS, DrawerPiece.DOCK, DrawerPiece.TABS)))
    }

    @Test
    fun `it stays where every tab has a dock, or none has`() {
        val dock = DrawerDock(enabled = true, perTab = true)
        assertFalse(moves(dock = dock.copy(entries = mapOf(DrawerDock.MAIN to listOf("a"), "g" to listOf("b")))))
        assertFalse(moves(dock = dock))
        assertFalse(moves(dock = dock.copy(perTab = false, entries = someDocks)))
        assertFalse(moves(dock = dock.copy(enabled = false, entries = someDocks)))
        // The one without a dock is a tab that isn't there.
        assertFalse(moves(shown = listOf(null)))
    }

    @Test
    fun `only the tabs the bar holds count`() {
        val tabs = DrawerTabSet.Tabs(all = false, work = true, groups = true, private = false, new = false)
        assertEquals(listOf<String?>("g", "work"), DrawerDockTabs.shown(tabs, listOf("g")))
    }
}
