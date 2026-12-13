package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.DrawerSearchRow
import com.supernova.launcher.ui.LauncherViewModel

// Nebula's rows for search.
object SearchRows {

    // Web search, one switch for every search: on the Search page and on both
    // bars' pages, where people look for it.
    fun web(viewModel: LauncherViewModel) = SettingItem.Toggle(
        R.string.search_web,
        get = { it.searchWeb },
        set = { viewModel.set(Pref.searchWeb, it) }
    )

    // A bar on or off (SearchBarSwitch), at the top of its page, over whose
    // theme it wears; the rows under it wait on it.
    fun shown(get: (LauncherPrefs) -> Boolean, set: (Boolean) -> Unit) =
        SettingItem.Toggle(R.string.search_bar_shown, get = get, set = set)

    // The drawer's search bar, and Search by index's button beside it or on
    // its own: each its own switch (DrawerSearchRow).
    fun drawerBar(viewModel: LauncherViewModel) = shown(DrawerSearchRow::hasField) { on ->
        viewModel.save(DrawerSearchRow.withField(viewModel.state.value.prefs, on))
    }

    fun index(viewModel: LauncherViewModel) = SettingItem.Toggle(
        R.string.index_shown,
        get = DrawerSearchRow::hasIndex,
        set = { on -> viewModel.save(DrawerSearchRow.withIndex(viewModel.state.value.prefs, on)) },
        subtitle = R.string.index_shown_summary
    )

    // Private keyboard mode said the other way round, as what it allows: on,
    // the keyboard learns from searches and Nebula may keep them
    // (RecentSearches), which is the row under it. Stored as it was.
    fun keyboardLearns(viewModel: LauncherViewModel) = SettingItem.Toggle(
        R.string.search_keyboard_learns,
        get = { !it.searchPrivateKeyboard },
        set = { viewModel.set(Pref.searchPrivateKeyboard, !it) }
    ).searchableBy(R.string.search_keyboard_learns_keywords)

    fun recentSearches(viewModel: LauncherViewModel) = SettingItem.Toggle(
        R.string.search_recent_searches,
        get = { it.searchHistory },
        set = { viewModel.set(Pref.searchHistory, it) }
    ).waitsOn(R.string.search_keyboard_learns) { it.searchPrivateKeyboard }.nested()

    private fun LauncherViewModel.save(row: LauncherPrefs) = setAll(
        listOf(
            PrefWrite(Pref.searchBarConfig, row.searchBarConfig),
            PrefWrite(Pref.drawerSearchShow, row.drawerSearchShow)
        )
    )

    // Search by index's page, from the App drawer and Search pages.
    fun indexLink(context: Context, actions: SettingsCatalogue.Actions) = SettingItem.Row(
        R.string.action_index_search,
        subtitle = { context.getString(R.string.index_page_summary) },
        onClick = { actions.openSection(R.string.action_index_search) }
    )
}

// A row about the button, greyed while it is off.
fun SettingItem.waitsOnIndex(): SettingItem = waitsOn(R.string.index_shown) { !DrawerSearchRow.hasIndex(it) }
