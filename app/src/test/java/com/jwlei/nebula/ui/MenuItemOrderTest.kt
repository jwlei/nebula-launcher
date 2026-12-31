package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withMenu
import com.jwlei.nebula.ui.MenuItemOrder.Choice
import com.jwlei.nebula.ui.MenuItemOrder.Fixed
import com.jwlei.nebula.ui.MenuItemOrder.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

// The one order the long-press menu's settings page and preview share.
class MenuItemOrderTest {

    private val shortcuts = Choice(PopupExtraRow.SHORTCUTS)
    private val pin = Choice(PopupExtraRow.FAVORITES_ROW)

    @Test
    fun `the contextual entries go to the end with the position at the bottom`() {
        val top = MenuItemOrder.of(MenuZone.TOP)
        val bottom = MenuItemOrder.of(MenuZone.BOTTOM)

        assertEquals(listOf(shortcuts, pin, Rule, Fixed.ADD_TO), top.subList(1, 5))
        assertEquals(listOf(Choice(PopupExtraRow.UNINSTALL), Rule, shortcuts, pin), bottom.takeLast(4))
        assertEquals(top.toSet(), bottom.toSet())
        assertEquals(top.first(), bottom.first())
    }

    // Drawer lock is in the menus of the drawer's tabs and search bar.
    @Test
    fun `every item that can be ticked is in it once`() {
        assertEquals(PopupExtraRow.entries.toSet() - PopupExtraRow.DRAWER_LOCK, MenuItemOrder.ticked.toSet())
        assertEquals(MenuItemOrder.ticked.size, MenuItemOrder.ticked.toSet().size)
    }

    @Test
    fun `the line is there as Divider has it, and never in Pills`() {
        val prefs = LauncherPrefs()
        val pills = prefs.withMenu { copy(popupStyle = PopupMenuStyle.PILLS) }

        assertEquals(true, MenuItemOrder.ruled(prefs))
        assertEquals(false, MenuItemOrder.ruled(DrawerExtras.with(prefs) { copy(menuContextDivider = false) }))
        assertEquals(false, MenuItemOrder.ruled(pills))
    }
}
