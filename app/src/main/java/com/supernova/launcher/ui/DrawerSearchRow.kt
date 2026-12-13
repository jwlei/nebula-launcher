package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs

// Nebula: the drawer's search row as two switches, the search bar and the
// Search by index button, each on its own page. They are kept as one state,
// as the drawer draws it: the row hidden when it holds neither, else what it
// holds (DrawerSearchShow). So neither switch moves the other, and a setup
// from before there were two reads as it looked.
object DrawerSearchRow {

    fun hasField(prefs: LauncherPrefs): Boolean = shown(prefs) && prefs.drawerSearchShow.field

    fun hasIndex(prefs: LauncherPrefs): Boolean = shown(prefs) && prefs.drawerSearchShow.index

    fun withField(prefs: LauncherPrefs, on: Boolean): LauncherPrefs = holding(prefs, on, hasIndex(prefs))

    fun withIndex(prefs: LauncherPrefs, on: Boolean): LauncherPrefs = holding(prefs, hasField(prefs), on)

    private fun shown(prefs: LauncherPrefs): Boolean = SearchBarConfig.decode(prefs.searchBarConfig).drawer.isShown

    // An empty row keeps what it held last: nothing reads it until then.
    private fun holding(prefs: LauncherPrefs, field: Boolean, index: Boolean): LauncherPrefs {
        val bars = SearchBarConfig.decode(prefs.searchBarConfig)
        val row = bars.copy(drawer = bars.drawer.withShown(field || index))
        val held = DrawerSearchShow.entries.firstOrNull { it.field == field && it.index == index }
        return prefs.copy(searchBarConfig = row.encode(), drawerSearchShow = held ?: prefs.drawerSearchShow)
    }
}
