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
    fun `each app in each profile has its own, and none is kept for one set back`() {
        val menus = ShortcutMenus().with(0, "com.mail", ShortcutMenu().hiding(ada))
        assertTrue(menus.of(0, "com.mail").hides("ada"))
        assertFalse(menus.of(10, "com.mail").hides("ada"))
        assertEquals(menus, ShortcutMenus.decode(menus.encode()))
        assertEquals("", menus.with(0, "com.mail", ShortcutMenu()).encode())
    }
}
