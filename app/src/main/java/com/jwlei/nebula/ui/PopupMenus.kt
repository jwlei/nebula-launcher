package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite

// Nebula: the optional rows the long-press menus are set to have, on the home
// screen and in the app drawer (Long-press menu items). Notifications was one
// switch for both (popupNotifications): off there it is off in each, until
// either is ticked, which leaves the switch on and says it in the lists.
data class PopupMenus(val home: Set<PopupExtraRow>, val drawer: Set<PopupExtraRow>) {

    val notifies: Boolean
        get() = PopupExtraRow.NOTIFICATIONS in home || PopupExtraRow.NOTIFICATIONS in drawer

    fun withHome(row: PopupExtraRow, on: Boolean) = copy(home = home.set(row, on))

    fun withDrawer(row: PopupExtraRow, on: Boolean) = copy(drawer = drawer.set(row, on))

    // The row in both menus as another setup has it.
    fun withRowOf(row: PopupExtraRow, other: PopupMenus) =
        withHome(row, row in other.home).withDrawer(row, row in other.drawer)

    fun writes(): List<PrefWrite<*>> = listOf(
        PrefWrite(Pref.popupNotifications, true),
        PrefWrite(Pref.popupItemsHome, PopupRows.encode(home)),
        PrefWrite(Pref.popupItemsDrawer, PopupRows.encode(drawer))
    )

    companion object {
        fun of(prefs: LauncherPrefs): PopupMenus {
            val off = if (prefs.menu.popupNotifications) emptySet() else setOf(PopupExtraRow.NOTIFICATIONS)
            return PopupMenus(
                PopupRows.decode(prefs.menu.popupItemsHome, PopupRows.homeDefaults) - off,
                PopupRows.decode(prefs.menu.popupItemsDrawer, PopupRows.drawerDefaults) - off
            )
        }

        private fun Set<PopupExtraRow>.set(row: PopupExtraRow, on: Boolean) = if (on) this + row else this - row
    }
}
