package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchFinds

// Nebula: the Search page's switches for what it added to search (SearchFinds).
object SearchFindsRows {

    fun quickActions(viewModel: LauncherViewModel) = finds(
        viewModel, R.string.search_quick_actions, R.string.search_quick_actions_summary, { it.actions }
    ) { copy(actions = it) }

    fun phoneSettings(viewModel: LauncherViewModel) = finds(
        viewModel, R.string.search_phone_settings, R.string.search_phone_settings_summary, { it.phoneSettings }
    ) { copy(phoneSettings = it) }

    // Nebula (I2): the Also finds fold's value: how many of its kinds are on.
    fun summary(context: android.content.Context, prefs: com.supernova.launcher.data.LauncherPrefs): String {
        val finds = SearchBarConfig.decode(prefs.searchBarConfig).finds
        val on = listOf(
            prefs.searchContacts, prefs.searchShortcuts, prefs.searchFolders, prefs.searchCards,
            prefs.searchCalculator, finds.actions, finds.phoneSettings
        )
        return context.getString(R.string.search_also_finds_value, on.count { it }, on.size)
    }

    private fun finds(
        viewModel: LauncherViewModel,
        title: Int,
        summary: Int,
        get: (SearchFinds) -> Boolean,
        change: SearchFinds.(Boolean) -> SearchFinds
    ) = SettingItem.Toggle(
        title,
        get = { get(SearchBarConfig.decode(it.searchBarConfig).finds) },
        set = { on ->
            val bars = SearchBarConfig.decode(viewModel.state.value.prefs.searchBarConfig)
            viewModel.set(Pref.searchBarConfig, bars.copy(finds = bars.finds.change(on)).encode())
        },
        subtitle = summary
    )
}
