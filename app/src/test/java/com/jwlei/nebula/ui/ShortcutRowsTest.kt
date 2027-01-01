package com.jwlei.nebula.ui

import com.jwlei.nebula.data.HiddenShortcut
import com.jwlei.nebula.data.ShortcutMenu
import com.jwlei.nebula.ui.ShortcutRows.Row
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula (#69): what Manage shortcuts lists.
class ShortcutRowsTest {
    private val published = listOf("new" to "New message", "ada" to "Ada", "otp" to "Bank")

    @Test
    fun `a hidden one the app no longer offers is listed by the name it had`() {
        val menu = ShortcutMenu(hidden = listOf(HiddenShortcut("bo", "Bo"), HiddenShortcut("ada", "Old name")))
        val rows = ShortcutRows.of(menu, published)
        assertEquals(listOf("New message", "Bank"), rows.shown.map { it.label })
        assertEquals(listOf(Row("bo", "Bo", shown = false), Row("ada", "Ada", shown = false)), rows.hidden)
    }

    @Test
    fun `an app that offers none lists what was added to it`() {
        val rows = ShortcutRows.of(ShortcutMenu().adding("com.maps|home@0", "Home"), emptyList())
        assertEquals(listOf("Home" to "com.maps|home@0"), rows.shown.map { it.label to it.target })
        assertEquals(emptyList(), rows.hidden)
    }

    @Test
    fun `one hidden for being new is listed as hidden, once`() {
        val menu = ShortcutMenu(
            hidden = listOf(HiddenShortcut("ada", "Ada")), order = listOf("new"), hideNew = true, known = listOf("new")
        )
        val rows = ShortcutRows.of(menu, published)
        assertEquals(listOf("new"), rows.shown.map { it.id })
        assertEquals(listOf("ada", "otp"), rows.hidden.map { it.id })
    }
}
