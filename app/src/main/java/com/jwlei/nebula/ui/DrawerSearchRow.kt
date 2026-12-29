package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withSearch

// Nebula: the drawer's search bar and its Search by index button as two
// switches, each on its own page. They are kept as one state: hidden when
// there is neither, else which there are (DrawerSearchShow). So neither
// switch moves the other, and a setup from before there were two still reads.
// The button sits beside the tabs, or beside the search bar while that is on
// and its page says so; never in the search bar's place.
object DrawerSearchRow {

    fun hasField(prefs: LauncherPrefs): Boolean = shown(prefs) && prefs.drawer.drawerSearchShow.field

    fun hasIndex(prefs: LauncherPrefs): Boolean = shown(prefs) && prefs.drawer.drawerSearchShow.index

    // The side of the search bar the button is on, OFF when it isn't there.
    fun besideField(prefs: LauncherPrefs): DrawerIndexButton {
        val place = IndexButtonPlace.of(prefs)
        return if (place.bar && hasField(prefs) && hasIndex(prefs)) place.side else DrawerIndexButton.OFF
    }

    // The side of the tab bar it is on otherwise, OFF when it isn't there.
    // Without tabs, it has their row to itself. A bar's place with the bar
    // off keeps its side; until the place is set, the tab bar's own side.
    fun besideTabs(prefs: LauncherPrefs): DrawerIndexButton {
        if (!hasIndex(prefs) || besideField(prefs) != DrawerIndexButton.OFF) return DrawerIndexButton.OFF
        val own = SearchBarConfig.decode(prefs.search.searchBarConfig).drawer.indexPlace
        return own?.side ?: prefs.drawer.drawerIndexButton.side
    }

    // HIDDEN while the search bar is off, whether or not the button is on.
    fun fieldPlacement(prefs: LauncherPrefs): DrawerBarPlacement =
        if (hasField(prefs)) {
            DrawerBarPlacement.fromConfig(SearchBarConfig.decode(prefs.search.searchBarConfig).drawer)
        } else {
            DrawerBarPlacement.HIDDEN
        }

    // Whether the tabs' row is under the list. With the tab bar off, the
    // button alone in it keeps to the search bar's end.
    fun tabsAtBottom(prefs: LauncherPrefs): Boolean = when (prefs.drawer.drawerTabBar) {
        DrawerTabBar.BOTTOM -> true
        DrawerTabBar.TOP -> false
        DrawerTabBar.NONE ->
            besideTabs(prefs) != DrawerIndexButton.OFF && fieldPlacement(prefs) == DrawerBarPlacement.BOTTOM
    }

    fun withField(prefs: LauncherPrefs, on: Boolean): LauncherPrefs = holding(prefs, on, hasIndex(prefs))

    fun withIndex(prefs: LauncherPrefs, on: Boolean): LauncherPrefs = holding(prefs, hasField(prefs), on)

    private fun shown(prefs: LauncherPrefs): Boolean =
        SearchBarConfig.decode(prefs.search.searchBarConfig).drawer.isShown

    // An empty row keeps what it held last: nothing reads it until then.
    private fun holding(prefs: LauncherPrefs, field: Boolean, index: Boolean): LauncherPrefs {
        val bars = SearchBarConfig.decode(prefs.search.searchBarConfig)
        val row = bars.copy(drawer = bars.drawer.withShown(field || index))
        val held = DrawerSearchShow.entries.firstOrNull { it.field == field && it.index == index }
        return prefs
            .withSearch { copy(searchBarConfig = row.encode()) }
            .withDrawer { copy(drawerSearchShow = held ?: prefs.drawer.drawerSearchShow) }
    }
}
