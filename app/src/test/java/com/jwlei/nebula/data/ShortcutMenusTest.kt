package com.jwlei.nebula.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula (#69): which of an app's shortcuts are listed, and in what order.
class ShortcutMenusTest {
    private val published = listOf("compose", "scan", "ada", "bo")
    private val ada = HiddenShortcut("ada", "Ada")

    private fun ShortcutMenu.list(from: List<String> = published) = arranged(from) { it }

    @Test
    fun `an app left alone has them as it publishes them`() {
        assertEquals(published, ShortcutMenu().list())
    }

    @Test
    fun `a hidden one is left out until it is shown again`() {
        val menu = ShortcutMenu().hiding(ada)
        assertEquals(listOf("compose", "scan", "bo"), menu.list())
        assertEquals(ShortcutMenu(), menu.showing("ada"))
    }

    @Test
    fun `one hidden twice is kept once, by its newest name`() {
        val menu = ShortcutMenu().hiding(ada).hiding(HiddenShortcut("ada", "Ada L"))
        assertEquals(listOf(HiddenShortcut("ada", "Ada L")), menu.hidden)
    }

    @Test
    fun `the dragged order comes first, then the rest as the app has them`() {
        val menu = ShortcutMenu(order = listOf("bo", "gone", "compose"))
        assertEquals(listOf("bo", "compose", "scan", "ada"), menu.list())
    }

    @Test
    fun `what the app adds later is hidden while that is on, and what it had is not`() {
        val menu = ShortcutMenu().hiding(ada).hidingNew(true, published)
        assertEquals(listOf("compose", "scan", "bo"), menu.list(published + "otp"))
        // Nothing is written down for it, however many come.
        assertEquals(listOf(ada), menu.hidden)
        assertEquals(published + "otp", menu.hidingNew(false, published).showing("ada").list(published + "otp"))
    }

    @Test
    fun `a new one shown by hand stays shown, and can be hidden again`() {
        val shown = ShortcutMenu().hidingNew(true, published).showing("otp")
        assertFalse(shown.hides("otp"))
        assertTrue(shown.hiding(HiddenShortcut("otp", "Bank")).hides("otp"))
    }

    @Test
    fun `an added one comes first, and can be dragged among the app's own`() {
        val menu = ShortcutMenu(order = listOf("bo")).adding("nebula://action/RECENTS", "Recents")
        val id = menu.added.single().id
        assertEquals(listOf(id, "bo", "compose", "scan", "ada"), menu.list(listOf(id) + published))
        val dragged = menu.copy(order = listOf("compose", id))
        assertEquals(listOf("compose", id, "scan", "ada", "bo"), dragged.list(listOf(id) + published))
    }

    @Test
    fun `an added one is not new to an app whose new ones are hidden`() {
        val menu = ShortcutMenu().hidingNew(true, published).adding("com.maps|home@0", "Home")
        assertFalse(menu.hides(menu.added.single().id))
    }

    @Test
    fun `two that open the same are two, and removing one leaves no trace of it`() {
        val one = ShortcutMenu().adding("com.maps|home@0", "Home")
        val two = one.adding("com.maps|home@0", "Home")
        assertEquals(2, two.added.map { it.id }.distinct().size)
        assertEquals(one, two.dropping(two.added.first().id))
        assertEquals(ShortcutMenu(), one.dropping(one.added.single().id))
    }

    @Test
    fun `reset shows and orders the app's own again and keeps the added ones`() {
        val menu = ShortcutMenu(order = listOf("bo")).hiding(ada).adding("com.maps|home@0", "Home")
        assertEquals(ShortcutMenu(added = menu.added), menu.asPublished())
        // With nothing but added ones there is nothing to reset.
        val onlyAdded = ShortcutMenu().adding("com.maps|home@0", "Home")
        assertEquals(onlyAdded, onlyAdded.asPublished())
    }

    @Test
    fun `each app in each profile has its own, and none is kept for one set back`() {
        val menus = ShortcutMenus().with(0, "com.mail", ShortcutMenu().hiding(ada))
        assertTrue(menus.of(0, "com.mail").hides("ada"))
        assertFalse(menus.of(10, "com.mail").hides("ada"))
        assertEquals(menus, ShortcutMenus.decode(menus.encode()))
        assertEquals("", menus.with(0, "com.mail", ShortcutMenu()).encode())
    }

    @Test
    fun `a drag keeps the place of one that is not listed right now`() {
        val menu = ShortcutMenu(order = listOf("gone", "a", "quiet", "b"))
        assertEquals(listOf("gone", "b", "a", "quiet"), menu.reordered(listOf("b", "a")).order)
        assertEquals(listOf("b", "a"), ShortcutMenu().reordered(listOf("b", "a")).order)
    }
}
