package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.ui.IconActionPlan.Kind.ADD_TO_HOME
import com.jwlei.nebula.ui.IconActionPlan.Kind.APP_INFO
import com.jwlei.nebula.ui.IconActionPlan.Kind.EDIT
import com.jwlei.nebula.ui.IconActionPlan.Kind.MOVE_ITEM
import com.jwlei.nebula.ui.IconActionPlan.Kind.REMOVE
import com.jwlei.nebula.ui.IconActionPlan.Kind.UNINSTALL
import org.junit.Assert.assertEquals
import org.junit.Test

// A screen reader's actions on an icon, most used first (#615).
class IconActionPlanTest {

    private fun placed(
        type: ItemType = ItemType.APP,
        locked: Boolean = false,
        moves: Boolean = true,
        hasAppInfo: Boolean = true,
        uninstallable: Boolean = true
    ) = IconActionPlan.placed(type, locked, moves, hasAppInfo, uninstallable)

    @Test
    fun `a home app leads with Move item and Remove, then Uninstall, App info and Edit`() {
        assertEquals(listOf(MOVE_ITEM, REMOVE, UNINSTALL, APP_INFO, EDIT), placed())
    }

    @Test
    fun `an app that came with the phone has no Uninstall`() {
        assertEquals(listOf(MOVE_ITEM, REMOVE, APP_INFO, EDIT), placed(uninstallable = false))
    }

    @Test
    fun `a shortcut is never uninstalled from its icon`() {
        assertEquals(listOf(MOVE_ITEM, REMOVE, APP_INFO, EDIT), placed(type = ItemType.SHORTCUT))
    }

    @Test
    fun `a folder moves, goes and is edited, with no app to show or uninstall`() {
        assertEquals(listOf(MOVE_ITEM, REMOVE, EDIT), placed(type = ItemType.FOLDER))
    }

    @Test
    fun `a widget moves like an icon and keeps Remove and App info`() {
        assertEquals(listOf(MOVE_ITEM, REMOVE, APP_INFO), placed(type = ItemType.WIDGET))
        assertEquals(listOf(REMOVE, APP_INFO), placed(type = ItemType.WIDGET, locked = true))
    }

    @Test
    fun `on a locked desktop nothing moves, Remove stays to say why it can't, and Uninstall works`() {
        assertEquals(listOf(REMOVE, UNINSTALL, APP_INFO, EDIT), placed(locked = true))
    }

    @Test
    fun `an icon with nowhere to move has no Move item`() {
        assertEquals(listOf(REMOVE, UNINSTALL, APP_INFO, EDIT), placed(moves = false))
    }

    @Test
    fun `a drawer app leads with Add to Home, then Uninstall, App info and Edit`() {
        assertEquals(listOf(ADD_TO_HOME, UNINSTALL, APP_INFO, EDIT), IconActionPlan.drawer(true, true))
    }

    @Test
    fun `a drawer app has no Add to Home where its menu has none, nor Uninstall for a system app`() {
        assertEquals(listOf(APP_INFO, EDIT), IconActionPlan.drawer(toHome = false, uninstallable = false))
        assertEquals(listOf(ADD_TO_HOME, APP_INFO, EDIT), IconActionPlan.drawer(toHome = true, uninstallable = false))
    }
}
