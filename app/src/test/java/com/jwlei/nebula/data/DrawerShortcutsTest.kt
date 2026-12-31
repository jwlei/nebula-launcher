package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerShortcutsTest {

    private val site = DrawerShortcut(
        0L, "org.mozilla.firefox", "https://example.org/a b?x=1,2|3@4", "Example", added = 7L
    )
    private val key = "0/org.mozilla.firefox/${DrawerShortcuts.classOf(site.id)}"
    private val browser = LaunchableApp("org.mozilla.firefox", "org.mozilla.App", "Firefox")

    @Test
    fun `an id comes back from an entry's class as it was`() {
        val app = DrawerShortcuts.entry(site)
        assertEquals(site.id, DrawerShortcuts.idOf(app.className))
        assertNull(DrawerShortcuts.idOf(browser.className))
    }

    // Keys are split at '/', stored lists at ',' and '|', a gesture's app at '@'.
    @Test
    fun `an entry's class has nothing a key is split at`() {
        assertTrue(DrawerShortcuts.classOf(site.id).none { it in "/,|@" })
    }

    @Test
    fun `the list has a shortcut only with its app, and as private as it`() {
        val listed = DrawerShortcuts.listed(listOf(browser.copy(privateSpace = true)), listOf(site))
        assertEquals(listOf("Firefox", "Example"), listed.map { it.label })
        assertTrue(listed.last().privateSpace)

        val other = listOf(browser.copy(packageName = "org.other"))
        assertEquals(other, DrawerShortcuts.listed(other, listOf(site)))
        assertSame(other, DrawerShortcuts.listed(other, emptyList()))
    }

    // The search in the phone's settings adds shortcuts and has no icon (#55).
    @Test
    fun `a shortcut of an app without an icon is listed, but not before the apps are`() {
        val apps = listOf(browser.copy(packageName = "org.other"))
        val owner = browser.copy(className = "", work = true)
        val listed = DrawerShortcuts.listed(apps, listOf(site)) { owner }
        assertEquals(apps + DrawerShortcuts.entry(site, owner), listed)
        assertTrue(listed.last().work)

        assertEquals(emptyList<LaunchableApp>(), DrawerShortcuts.listed(emptyList(), listOf(site)) { owner })
    }

    @Test
    fun `one put on the home screen is a shortcut there, and an app stays an app`() {
        val app = LauncherItem(id = "a", itemType = ItemType.APP, packageName = "p", className = "p.Main")
        val entry = DrawerShortcuts.entry(site)
        val item = app.copy(id = "s", packageName = entry.packageName, className = entry.className)
        val placed = DrawerShortcuts.placed(LauncherModel(items = listOf(app, item))) { _, id -> "picture of $id" }

        assertEquals(app, placed.items.first())
        val shortcut = placed.items.last()
        assertEquals(ItemType.SHORTCUT, shortcut.itemType)
        assertEquals(site.id, shortcut.shortcutId)
        assertEquals("picture of ${site.id}", shortcut.iconBase64)
        assertEquals(setOf("0/p/p.Main", key), DrawerShortcuts.byKey(placed.items).keys)
    }

    @Test
    fun `added again it takes the new name, and a removal finds it`() {
        val twice = DrawerExtras().withShortcut(site).withShortcut(site.copy(label = "New"))
        assertEquals(listOf("New"), twice.shortcuts.map { it.label })
        val pinned = twice.copy(topRow = TopRowPins(pins = listOf(key, "0/p/p.Main")))
        val removed = pinned.withoutShortcut(site)
        assertEquals(emptyList<DrawerShortcut>(), removed.shortcuts)
        assertEquals(listOf("0/p/p.Main"), removed.topRow.pins)
    }

    @Test
    fun `a restore moves it to the work profile's number here`() {
        val moved = DrawerExtras(shortcuts = listOf(site.copy(userSerial = 10L)))
            .withKeysMoved(app = { it }, shortcut = { it.replaceFirst("10/", "11/") })
        assertEquals(listOf(site.copy(userSerial = 11L)), moved.shortcuts)
    }

    @Test
    fun `its pin is asked for again after a restore`() {
        assertEquals(
            mapOf(ShortcutPins.Owner(site.packageName, 0L) to setOf(site.id)),
            ShortcutPins.wanted(emptyList(), listOf(site))
        )
    }

    @Test
    fun `a smart folder keeps the shortcut put in it`() {
        val category = SmartCategory.entries.first()
        val group = DrawerGroup(name = category.key, members = setOf(key, "0/p/gone"), smart = true, id = category.key)
        val proposal = SmartGroupPlan.proposals(
            listOf("0/p/p.Main" to category), listOf(group), emptySet(), emptyMap(), minApps = 1
        ).single()
        assertEquals(setOf(key), proposal.held)
    }
}
