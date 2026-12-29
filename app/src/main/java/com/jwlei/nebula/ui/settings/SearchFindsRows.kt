package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.ListWords
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchFinds
import com.jwlei.nebula.ui.SearchTopHit

// Nebula: the Search page's switches for what it added to search (SearchFinds).
object SearchFindsRows {

    fun quickActions(viewModel: LauncherViewModel) = finds(
        viewModel, R.string.search_quick_actions, R.string.search_quick_actions_summary, { it.actions }
    ) { copy(actions = it) }

    fun phoneSettings(viewModel: LauncherViewModel) = finds(
        viewModel, R.string.search_phone_settings, R.string.search_phone_settings_summary, { it.phoneSettings }
    ) { copy(phoneSettings = it) }

    // Under Search app shortcuts, which has none on the card either while off.
    fun topShortcuts(viewModel: LauncherViewModel) = finds(
        viewModel, R.string.search_top_shortcuts, R.string.search_top_shortcuts_summary, { it.topShortcuts }
    ) { copy(topShortcuts = it) }.hiddenWhen { needsOn(R.string.search_shortcuts, !it.search.searchShortcuts) }
        .hiddenWhen { needsOn(R.string.search_top_card, !SearchTopHit.showsCard(it)) }

    // Off, the best match is a tile like the others.
    fun topCard(viewModel: LauncherViewModel) = finds(
        viewModel, R.string.search_top_card, R.string.search_top_card_summary, { it.topCard }
    ) { copy(topCard = it) }

    // Nebula (I2): the Also finds fold's value: the kinds that are on, or Off.
    fun summary(context: Context, prefs: LauncherPrefs): String =
        ListWords.join(context, kindsOn(prefs).map(context::getString))
            .ifEmpty { context.getString(R.string.mode_off) }

    // Each kind's short name, in the fold's order.
    internal fun kindsOn(prefs: LauncherPrefs): List<Int> {
        val finds = SearchBarConfig.decode(prefs.search.searchBarConfig).finds
        return listOf(
            R.string.popup_row_shortcuts to prefs.search.searchShortcuts,
            R.string.settings_section_folders to prefs.search.searchFolders,
            R.string.settings_section_cards to prefs.search.searchCards,
            R.string.search_calculator to prefs.search.searchCalculator,
            R.string.search_quick_actions to finds.actions,
            R.string.search_phone_settings to finds.phoneSettings
        ).filter { (_, on) -> on }.map { (name, _) -> name }
    }

    private fun finds(
        viewModel: LauncherViewModel,
        title: Int,
        summary: Int,
        get: (SearchFinds) -> Boolean,
        change: SearchFinds.(Boolean) -> SearchFinds
    ) = SettingItem.Toggle(
        title,
        get = { get(SearchBarConfig.decode(it.search.searchBarConfig).finds) },
        set = { on ->
            val bars = SearchBarConfig.decode(viewModel.state.value.prefs.search.searchBarConfig)
            viewModel.set(Pref.searchBarConfig, bars.copy(finds = bars.finds.change(on)).encode())
        },
        subtitle = summary
    )
}
