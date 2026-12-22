package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

// One dock per tab turned on and off (DrawerDock.withPerTab): nothing in the
// dock is lost or there twice on the way.
class DrawerDockPerTabTest {
    private val app = DrawerDock.appKey(0, "com.a", "com.a.Main")
    private val other = DrawerDock.appKey(0, "com.b", "com.b.Main")
    private val folder = DrawerDock.folderKey("g1")
    private val widget = DrawerDock.widgetKey(7)
    private val tabs = listOf(null, "games", "work")

    private fun dock(vararg entries: Pair<String, List<String>>, perTab: Boolean = false) =
        DrawerDock(enabled = true, perTab = perTab, entries = mapOf(*entries))

    @Test
    fun `on, All and every tab start with the shared dock, gaps and all`() {
        val shared = listOf(app, DrawerDock.gapKey(1), folder)
        val on = dock(DrawerDock.SHARED to shared).withPerTab(true, tabs)

        assertTrue(on.perTab)
        tabs.forEach { assertEquals(shared, on.entriesFor(it)) }
        assertEquals(shared, on.entries[DrawerDock.SHARED])
    }

    @Test
    fun `a tab with a dock of its own keeps it`() {
        val on = dock(DrawerDock.SHARED to listOf(app), "games" to listOf(other)).withPerTab(true, tabs)

        assertEquals(listOf(other), on.entriesFor("games"))
        assertEquals(listOf(app), on.entriesFor(null))
        assertEquals(listOf(app), on.entriesFor("work"))
    }

    @Test
    fun `a widget goes to the first tab alone, the rest moving up`() {
        val shared = dock(DrawerDock.SHARED to listOf(widget, app)).copy(spans = mapOf(widget to 2))
        val on = shared.withPerTab(true, tabs)

        assertEquals(listOf(widget, app), on.entriesFor(null))
        assertEquals(listOf(app), on.entriesFor("games"))
        assertEquals(mapOf(widget to 2), on.spans)
        // With All hidden the first tab is a group's.
        val hidden = shared.withPerTab(true, listOf("games", "work", null))
        assertEquals(listOf(widget, app), hidden.entriesFor("games"))
        assertEquals(listOf(app), hidden.entriesFor(null))
    }

    @Test
    fun `a widget a tab has already is not given to another`() {
        val on = dock(DrawerDock.SHARED to listOf(widget, app), DrawerDock.MAIN to listOf(widget))
            .withPerTab(true, tabs)

        assertEquals(listOf(app), on.entriesFor("games"))
        assertEquals(listOf(widget), on.entriesFor(null))
    }

    @Test
    fun `off, the shared dock is as it was left, and on again each tab's is`() {
        val on = dock(DrawerDock.SHARED to listOf(app, folder)).withPerTab(true, tabs)
            .withAdded("games", other).withRemoved(null, folder)
        val off = on.withPerTab(false, tabs)

        tabs.forEach { assertEquals(listOf(app, folder), off.entriesFor(it)) }
        assertEquals(on, off.withPerTab(true, tabs))
    }

    @Test
    fun `off with a shared dock never filled takes the first tab's`() {
        val off = dock("games" to listOf(app), "work" to listOf(other), perTab = true).withPerTab(false, tabs)

        assertEquals(listOf(app), off.entriesFor(null))
        assertEquals(listOf(other), off.entries["work"])
    }

    @Test
    fun `an empty dock stays empty, and the same way again changes nothing`() {
        assertTrue(dock().withPerTab(true, tabs).entries.isEmpty())
        assertTrue(dock(perTab = true).withPerTab(false, tabs).entries.isEmpty())
        val on = dock(DrawerDock.SHARED to listOf(app), perTab = true)
        assertSame(on, on.withPerTab(true, tabs))
    }

    // The id is let go only once no dock has the widget (LauncherActivity).
    @Test
    fun `a widget taken off a tab is still the shared dock's`() {
        val on = dock(DrawerDock.SHARED to listOf(widget)).withPerTab(true, tabs)

        assertEquals(setOf(7), on.withRemoved(null, widget).widgetIds())
    }
}
