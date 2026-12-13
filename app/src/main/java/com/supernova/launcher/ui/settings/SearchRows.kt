package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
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
}
