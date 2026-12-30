package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPreferences
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.withMenu
import com.jwlei.nebula.ui.PopupExtraRow.DRAWER_LOCK
import com.jwlei.nebula.ui.PopupExtraRow.HIDE
import com.jwlei.nebula.ui.PopupExtraRow.NOTIFICATIONS
import com.jwlei.nebula.ui.PopupExtraRow.SAVE_APK
import com.jwlei.nebula.ui.PopupExtraRow.UNINSTALL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The two menus' ticks (Long-press menu items), as they are stored and read.
class PopupMenusTest {

    private val fresh = LauncherPrefs()

    // As they were when one switch had notifications off for every menu.
    private val switchedOff = fresh.withMenu {
        copy(popupNotifications = false, popupItemsHome = "SAVE_APK", popupItemsDrawer = "HIDE")
    }

    private fun LauncherPrefs.after(change: PopupMenus.() -> PopupMenus): LauncherPrefs =
        LauncherPreferences.applied(this, listOf(PartWrite.menus(this, change)))

    @Test
    fun `untouched, both menus are their defaults`() {
        assertEquals(PopupMenus(PopupRows.homeDefaults, PopupRows.drawerDefaults), PopupMenus.of(fresh))
        assertTrue(PopupMenus.of(fresh).notifies)
    }

    @Test
    fun `notifications switched off before stay off in both menus`() {
        val menus = PopupMenus.of(switchedOff)

        assertFalse(NOTIFICATIONS in menus.home || NOTIFICATIONS in menus.drawer || menus.notifies)
    }

    @Test
    fun `ticked for one menu, they stay off in the other`() {
        val home = PopupMenus.of(switchedOff.after { withHome(NOTIFICATIONS, true) })
        val drawer = PopupMenus.of(switchedOff.after { withDrawer(NOTIFICATIONS, true) })

        assertEquals(true to false, (NOTIFICATIONS in home.home) to (NOTIFICATIONS in home.drawer))
        assertEquals(false to true, (NOTIFICATIONS in drawer.home) to (NOTIFICATIONS in drawer.drawer))
    }

    @Test
    fun `another tick leaves notifications off where they were`() {
        val before = PopupMenus.of(switchedOff)

        assertEquals(before.withHome(UNINSTALL, true), PopupMenus.of(switchedOff.after { withHome(UNINSTALL, true) }))
    }

    @Test
    fun `every tick goes off and on again by itself`() {
        PopupRows.homeChoices.forEach { row ->
            listOf(true, false).forEach { on ->
                val expected = PopupMenus.of(fresh).withHome(row, on)
                assertEquals(expected, PopupMenus.of(fresh.after { withHome(row, on) }), "$row $on")
            }
        }
        (PopupRows.drawerChoices - HIDE).forEach { row ->
            listOf(true, false).forEach { on ->
                val expected = PopupMenus.of(fresh).withDrawer(row, on)
                assertEquals(expected, PopupMenus.of(fresh.after { withDrawer(row, on) }), "$row $on")
            }
        }
    }

    // Two ticks before the first is back from the store: the prefs on screen
    // are still those before both.
    @Test
    fun `a quick second tick keeps the first`() {
        val both = LauncherPreferences.applied(
            fresh,
            listOf(
                PartWrite.menus(fresh) { withHome(SAVE_APK, true) },
                PartWrite.menus(fresh) { withDrawer(DRAWER_LOCK, false) }
            )
        )

        assertEquals(
            PopupMenus.of(fresh).withHome(SAVE_APK, true).withDrawer(DRAWER_LOCK, false), PopupMenus.of(both)
        )
    }

    @Test
    fun `a row is reset in both menus and the others stay`() {
        val changed = PopupMenus.of(fresh).withHome(NOTIFICATIONS, false).withDrawer(NOTIFICATIONS, false)
            .withHome(SAVE_APK, true)

        assertEquals(
            PopupMenus.of(fresh).withHome(SAVE_APK, true), changed.withRowOf(NOTIFICATIONS, PopupMenus.of(fresh))
        )
    }
}
