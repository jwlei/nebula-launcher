package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerDockTest {
    private val app = DrawerDock.appKey(0, "com.a", "com.a.Main")
    private val folder = DrawerDock.folderKey("g1")

    @Test
    fun `a shared dock is the same in every tab`() {
        val dock = DrawerDock(enabled = true).withAdded(null, app).withAdded("tab1", folder)
        assertEquals(listOf(app, folder), dock.entriesFor(null))
        assertEquals(listOf(app, folder), dock.entriesFor("work"))
    }

    @Test
    fun `per tab, each tab has its own, the shared one kept for later`() {
        val shared = DrawerDock(enabled = true).withAdded(null, app)
        val perTab = shared.copy(perTab = true).withAdded("tab1", folder)
        assertEquals(listOf(folder), perTab.entriesFor("tab1"))
        assertTrue(perTab.entriesFor(null).isEmpty())
        assertEquals(listOf(app), perTab.copy(perTab = false).entriesFor("tab1"))
    }

    @Test
    fun `adding twice keeps one, removing the last empties its scope`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, app)
        assertEquals(listOf(app), dock.entriesFor(null))
        assertTrue(dock.withRemoved(null, app).entries.isEmpty())
    }

    @Test
    fun `full at the drawer's columns`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, folder)
        assertTrue(dock.isFull(null, 2))
        assertFalse(dock.isFull(null, 3))
    }

    @Test
    fun `a deleted folder leaves every tab`() {
        val dock = DrawerDock(perTab = true).withAdded("a", folder).withAdded("b", folder).withAdded("b", app)
        val after = dock.withoutEverywhere(folder)
        assertEquals(mapOf("b" to listOf(app)), after.entries)
    }

    @Test
    fun `keys say what they hold`() {
        assertEquals("g1", DrawerDock.folderOf(folder))
        assertNull(DrawerDock.folderOf(app))
        assertEquals("0/com.a/com.a.Main", DrawerDock.appOf(app))
    }

    @Test
    fun `stored and read back, nothing stored while off and empty`() {
        val extras = DrawerExtras(DrawerDock(enabled = true, perTab = true).withAdded("t", app))
        assertEquals(extras, DrawerExtras.decode(extras.encode()))
        assertEquals("", DrawerExtras().encode())
        assertEquals(DrawerExtras(), DrawerExtras.decode("not json"))
    }
}
