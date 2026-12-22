package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: the links to the List's pages (HomeListPage): all four in its card
// on the main list (LauncherStyleMenu), and those after the first at the end
// of that page, which is where Settings in the list's own menu leads. Whoever
// lists them says when they show (shownWithList).
internal class ListPageLinks(
    private val actions: SettingsCatalogue.Actions,
    private val text: (Int) -> String
) {

    fun all(): List<SettingItem> = listOf(
        link(R.string.home_list, R.drawable.ic_settings_style, R.string.home_list_settings_summary)
    ) + others()

    fun others(): List<SettingItem> = listOf(
        link(HomeListPage.BACKGROUNDS, R.drawable.ic_settings_style, R.string.list_page_backgrounds_summary),
        link(HomeListPage.LETTERS, R.drawable.ic_settings_search, R.string.list_page_letters_summary),
        link(HomeListPage.BEHAVIOR, R.drawable.ic_settings_gestures, R.string.list_page_behavior_summary)
    )

    private fun link(@StringRes page: Int, icon: Int, @StringRes summary: Int): SettingItem = SettingItem.SectionLink(
        page, icon, subtitle = { text(summary) }, onClick = { actions.openSection(page) }
    )
}
