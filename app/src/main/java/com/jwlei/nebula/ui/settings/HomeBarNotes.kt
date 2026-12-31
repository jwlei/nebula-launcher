package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.ui.HomeBarTap
import com.jwlei.nebula.ui.SearchBarPlacement

// Nebula: the notes that say when a setting is not about the bar the home
// screen shows: the search window's, while a tap on the bar opens the app
// drawer; and the bar's own page's, while a widget stands in for it or the
// launcher style has none. Its look still counts then: the Feed's bar and the
// search window's field wear it (FeedController, SearchFieldLook).
internal object HomeBarNotes {

    fun opensDrawer(context: Context): SettingItem =
        noticeRow(context.getString(R.string.search_bar_opens_drawer_note), ::isAboutDrawer)

    fun replaced(context: Context): SettingItem =
        noticeRow(context.getString(R.string.search_bar_replaced_note), ::isReplaced)

    fun noPlace(context: Context): SettingItem =
        noticeRow(context.getString(R.string.search_bar_no_place_note)) { !hasPlace(it) }

    // Whether the built-in bar is on the home screen and opens the drawer.
    fun isAboutDrawer(prefs: LauncherPrefs): Boolean =
        placement(prefs) != SearchBarPlacement.NONE && !isReplaced(prefs) && HomeBarTap.opensDrawer(prefs)

    // A widget in the bar's fixed place (Replace in its menu). A bar placed
    // freely is the bar itself.
    fun isReplaced(prefs: LauncherPrefs): Boolean =
        prefs.search.searchBarWidgetId != 0 &&
            placement(prefs) !in setOf(SearchBarPlacement.NONE, SearchBarPlacement.WIDGET)

    // The List and Index styles have a search of their own.
    fun hasPlace(prefs: LauncherPrefs): Boolean = HomeScreens.mode(prefs) == LauncherMode.GRID

    private fun placement(prefs: LauncherPrefs): SearchBarPlacement =
        SearchBarPlacement.onHome(prefs, SearchBarPrefs.desktopBar(prefs))
}

// One of the bar's buttons: on the home screen's bar alone, so greyed while a
// widget has its place. The Feed's bar has buttons of its own.
internal fun SettingItem.needsBuiltInBar(): SettingItem = blockedWhen { prefs ->
    R.string.needs_built_in_bar.takeIf { HomeBarNotes.isReplaced(prefs) }
}
