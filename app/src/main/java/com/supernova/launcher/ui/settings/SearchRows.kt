package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.DrawerSearchRow
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SearchOrigin
import com.supernova.launcher.ui.WebSearch

// Nebula's rows for search.
object SearchRows {

    // Nebula (D1): web search for the searches no bar starts (a gesture,
    // the Home button, a shortcut), on the Search page. Each bar has its own.
    fun otherWeb(viewModel: LauncherViewModel) = SettingItem.Toggle(
        R.string.search_web_other,
        get = { it.searchWeb },
        set = { viewModel.setAll(WebSearch.otherWrites(viewModel.state.value.prefs, it)) }
    ).searchableBy(R.string.search_web_keywords)

    // A bar's own Search the web, on its page.
    fun barWeb(viewModel: LauncherViewModel, origin: SearchOrigin) = SettingItem.Toggle(
        R.string.search_web_bar,
        get = { WebSearch.on(it, origin) },
        set = { viewModel.setAll(WebSearch.barWrites(viewModel.state.value.prefs, origin, it)) }
    ).searchableBy(R.string.search_web_keywords)

    // A bar on or off (SearchBarSwitch), at the top of its page, over whose
    // theme it wears; the rows under it wait on it.
    fun shown(get: (LauncherPrefs) -> Boolean, set: (Boolean) -> Unit) =
        SettingItem.Toggle(R.string.search_bar_shown, get = get, set = set)

    // The drawer's search bar, and Search by index's button beside it or
    // the tabs: each its own switch (DrawerSearchRow).
    fun drawerBar(viewModel: LauncherViewModel) = shown(DrawerSearchRow::hasField) { on ->
        viewModel.save(DrawerSearchRow.withField(viewModel.state.value.prefs, on))
    }

    fun index(viewModel: LauncherViewModel) = SettingItem.Toggle(
        R.string.index_in_drawer,
        get = DrawerSearchRow::hasIndex,
        set = { on -> viewModel.save(DrawerSearchRow.withIndex(viewModel.state.value.prefs, on)) },
        subtitle = R.string.index_shown_summary
    ).searchableBy(R.string.index_in_drawer_keywords)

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
}

// A row about the button, greyed while it is off.
fun SettingItem.waitsOnIndex(): SettingItem = waitsOn(R.string.index_in_drawer) { !DrawerSearchRow.hasIndex(it) }
