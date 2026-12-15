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

    @Test
    fun `a widget takes its width in cells`() {
        val widget = DrawerDock.widgetKey(7)
        val dock = DrawerDock().withAdded(null, app).withWidget(null, widget, 2)
        assertEquals(3, dock.used(null))
        assertTrue(dock.isFull(null, 3))
        assertFalse(dock.fits(null, 4, 2))
        assertEquals(7, DrawerDock.widgetOf(widget))
        assertTrue(dock.withRemoved(null, widget).spans.isEmpty())
    }

    @Test
    fun `a shortcut's id keeps its slashes, and its name goes with it`() {
        val key = DrawerDock.shortcutKey(10, "com.a", "id/with/slash")
        assertEquals(Triple(10L, "com.a", "id/with/slash"), DrawerDock.shortcutOf(key))
        assertNull(DrawerDock.shortcutOf(app))
        val dock = DrawerDock().withShortcut(null, key, "Call Mum")
        assertEquals("Call Mum", dock.names[key])
        assertTrue(dock.withRemoved(null, key).names.isEmpty())
    }

    @Test
    fun `an entry moves to the index given`() {
        val other = DrawerDock.appKey(0, "com.b", "com.b.Main")
        val dock = DrawerDock().withAdded(null, app).withAdded(null, folder).withAdded(null, other)
        assertEquals(listOf(other, app, folder), dock.withMoved(null, other, 0).entriesFor(null))
        assertEquals(listOf(folder, other, app), dock.withMoved(null, app, 9).entriesFor(null))
    }

    private val b = DrawerDock.appKey(0, "com.b", "com.b.Main")
    private val c = DrawerDock.appKey(0, "com.c", "com.c.Main")

    @Test
    fun `placed past the others, the cells between stay empty`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b).withAdded(null, c)
        val placed = dock.withPlaced(null, c, 3, 4)
        assertEquals(listOf(app, b, null, c), placed.cells(null, 4))
        assertEquals(listOf(app, b, DrawerDock.gapKey(2), c), placed.entriesFor(null))
    }

    @Test
    fun `moved onto one its size, the two trade places`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b).withPlaced(null, c, 3, 4)
        assertEquals(listOf(app, c, null, b), dock.withPlaced(null, c, 1, 4).cells(null, 4))
        assertEquals(listOf(b, app, null, c), dock.withPlaced(null, app, 1, 4).cells(null, 4))
    }

    @Test
    fun `put in from outside on another, that one moves right into the empty cell`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b).withPlaced(null, c, 3, 4)
        assertEquals(listOf(app, folder, b, c), dock.withPlaced(null, folder, 1, 4).cells(null, 4))
    }

    @Test
    fun `with no room to move into, it stays as it was`() {
        val full = DrawerDock().withAdded(null, app).withAdded(null, b).withAdded(null, c)
        assertEquals(full, full.withPlaced(null, folder, 0, 3))
    }

    @Test
    fun `removed, its cell stays empty, and a new one fills it`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b).withAdded(null, c).withRemoved(null, b)
        assertEquals(listOf(app, null, c), dock.cells(null, 3))
        assertEquals(listOf(app, folder, c), dock.withAdded(null, folder).cells(null, 3))
        assertTrue(dock.withRemoved(null, c).withRemoved(null, app).entries.isEmpty())
    }
}
