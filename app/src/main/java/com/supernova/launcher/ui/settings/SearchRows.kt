package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel

// Nebula's rows for search.
object SearchRows {

    // Web search, one switch for every search: on the Search page and on both
    // bars' pages, where people look for it.
    fun web(viewModel: LauncherViewModel) = SettingItem.Toggle(
        R.string.search_web,
        get = { it.searchWeb },
        set = { viewModel.set(Pref.searchWeb, it) },
        subtitle = R.string.search_web_summary
    )

    // A bar on or off (SearchBarSwitch), first on its page; the rows under it
    // wait on it.
    fun shown(get: (LauncherPrefs) -> Boolean, set: (Boolean) -> Unit) =
        SettingItem.Toggle(R.string.search_bar_shown, get = get, set = set)

    // Search by index's page, from the App drawer and Search pages.
    fun indexLink(context: Context, actions: SettingsCatalogue.Actions) = SettingItem.Row(
        R.string.action_index_search,
        subtitle = { context.getString(R.string.index_page_summary) },
        onClick = { actions.openSection(R.string.action_index_search) }
    )

    // Search by index shows in the drawer, with its colours, blur and label
    // font: where those are set.
    fun indexLook(context: Context, actions: SettingsCatalogue.Actions) = SettingItem.Row(
        R.string.index_look,
        subtitle = {
            context.getString(R.string.general_follows, context.getString(R.string.settings_section_drawer))
        },
        onClick = { actions.openSection(R.string.settings_section_drawer) }
    )
}
