package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PartWrite
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.search.SearchTarget
import com.jwlei.nebula.ui.DrawerSearchRow
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.RecentSearches
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.isShown
import com.jwlei.nebula.ui.withShown

object SearchRows {

    // Search the web, on the Search page: for every search, whichever bar
    // or gesture starts it.
    fun web(viewModel: LauncherViewModel) = SettingItem.Toggle(
        R.string.search_web_bar,
        get = { it.search.searchWeb },
        set = { viewModel.set(Pref.searchWeb, it) }
    ).searchableBy(R.string.search_web_keywords)

    // A bar on or off (SearchBarSwitch), at the top of its page, over whose
    // theme it wears; the rows under it wait on it.
    fun shown(get: (LauncherPrefs) -> Boolean, set: (Boolean) -> Unit) =
        SettingItem.Toggle(R.string.search_bar_show, get = get, set = set)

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
    // the keyboard learns from searches. Stored as it was.
    fun keyboardLearns(viewModel: LauncherViewModel) = SettingItem.Toggle(
        R.string.search_keyboard_learns,
        get = { !it.search.searchPrivateKeyboard },
        set = { on -> viewModel.write(RecentSearches.learning(viewModel.state.value.prefs, on)) },
        subtitle = R.string.search_keyboard_learns_summary
    ).searchableBy(R.string.search_keyboard_learns_keywords)

    // What Nebula itself keeps, on the phone: a choice of its own, off until
    // it is turned on.
    fun recentSearches(viewModel: LauncherViewModel) = SettingItem.Toggle(
        R.string.search_recent_searches,
        get = RecentSearches::kept,
        set = { on -> viewModel.write(RecentSearches.keeping(viewModel.state.value.prefs, on)) },
        subtitle = R.string.search_recent_searches_summary
    )

    // Search with: the sites offered. A site the user added isn't deleted by a
    // reset, which couldn't be told from the row: it is unticked.
    fun sitesReset(viewModel: LauncherViewModel) = RowReset(
        { a, b -> SearchTarget.configured(a) != SearchTarget.configured(b) }
    ) { then -> viewModel.setAll(sitesAs(viewModel.state.value.prefs, then)) }

    internal fun sitesAs(prefs: LauncherPrefs, then: LauncherPrefs): List<PrefWrite<*>> {
        val ticked = SearchTarget.configured(then)
        return listOf(
            PrefWrite(Pref.searchChips, then.search.searchChips),
            PartWrite.searchBars(prefs) {
                copy(providers = providers.map { it.copy(enabled = it.copy(enabled = true) in ticked) })
            }
        )
    }

    private fun LauncherViewModel.write(prefs: LauncherPrefs) = setAll(RecentSearches.writes(prefs))

    private fun LauncherViewModel.save(row: LauncherPrefs) {
        val shown = SearchBarConfig.decode(row.search.searchBarConfig).drawer.isShown
        setAll(
            listOf(
                PartWrite.searchBars(row) { copy(drawer = drawer.withShown(shown)) },
                PrefWrite(Pref.drawerSearchShow, row.drawer.drawerSearchShow)
            )
        )
    }
}

// A row about the button, greyed while it is off.
fun SettingItem.waitsOnIndex(): SettingItem = waitsOn(R.string.index_in_drawer) { !DrawerSearchRow.hasIndex(it) }
