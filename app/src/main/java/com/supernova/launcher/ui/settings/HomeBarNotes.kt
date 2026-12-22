package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.ui.HomeBarTap
import com.supernova.launcher.ui.SearchBarPlacement

// Nebula: the notes that say when a setting is not about the bar the home
// screen shows: the search window's, while a tap on the bar opens the app
// drawer; and the bar's own page's, while a widget stands in for it or the
// launcher style has none. Its look still counts then: the Feed's bar and the
// search window's field wear it (FeedController, SearchFieldLook).
internal object HomeBarNotes {

    fun opensDrawer(context: Context): SettingItem =
        note(context, R.string.search_bar_opens_drawer_note, ::isAboutDrawer)

    fun replaced(context: Context): SettingItem = note(context, R.string.search_bar_replaced_note, ::isReplaced)

    fun noPlace(context: Context): SettingItem =
        note(context, R.string.search_bar_no_place_note) { !hasPlace(it) }

    // Whether the built-in bar is on the home screen and opens the drawer.
    fun isAboutDrawer(prefs: LauncherPrefs): Boolean =
        placement(prefs) != SearchBarPlacement.NONE && !isReplaced(prefs) && HomeBarTap.opensDrawer(prefs)

    // A widget in the bar's fixed place (Replace in its menu). A bar placed
    // freely is the bar itself.
    fun isReplaced(prefs: LauncherPrefs): Boolean =
        prefs.searchBarWidgetId != 0 &&
            placement(prefs) !in setOf(SearchBarPlacement.NONE, SearchBarPlacement.WIDGET)

    // The List and Index styles have a search of their own.
    fun hasPlace(prefs: LauncherPrefs): Boolean = HomeScreens.mode(prefs) == LauncherMode.GRID

    private fun placement(prefs: LauncherPrefs): SearchBarPlacement =
        SearchBarPlacement.onHome(prefs, SearchBarPrefs.desktopBar(prefs))

    private fun note(context: Context, @StringRes text: Int, shows: (LauncherPrefs) -> Boolean): SettingItem =
        SettingItem.Row(
            0,
            onClick = {},
            visibleIf = shows,
            titleText = context.getString(text),
            look = SettingItem.RowLook(role = SettingItem.RowRole.NOTICE, end = 0)
        )
}

// One of the bar's buttons: on the home screen's bar alone, so greyed while a
// widget has its place. The Feed's bar has buttons of its own.
internal fun SettingItem.needsBuiltInBar(): SettingItem = blockedWhen { prefs ->
    R.string.needs_built_in_bar.takeIf { HomeBarNotes.isReplaced(prefs) }
}
