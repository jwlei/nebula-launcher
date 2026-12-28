package com.supernova.launcher.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula: the pages Settings' main list opens, each with its icon and the line
// under its name there. The settings search lists each as a result of its own,
// found by its name or that line, which leads to the page (entries).
internal object MainPages {

    class Page(@DrawableRes val icon: Int, @StringRes val blurb: Int)

    val ALL: Map<Int, Page> = mapOf(
        R.string.settings_section_home to Page(R.drawable.ic_settings_home, R.string.section_home_summary),
        R.string.settings_section_dock to Page(R.drawable.ic_settings_dock, R.string.section_dock_subtitle),
        R.string.settings_section_drawer to Page(R.drawable.ic_settings_drawer, R.string.section_drawer_summary),
        R.string.settings_section_search to Page(R.drawable.ic_settings_search, R.string.section_search_summary),
        R.string.settings_section_feed to Page(R.drawable.ic_settings_feed, R.string.section_feed_subtitle),
        R.string.settings_section_folders to Page(R.drawable.ic_settings_folders, R.string.section_folders_subtitle),
        R.string.group_popup to Page(R.drawable.ic_settings_popup, R.string.section_popup_subtitle),
        R.string.style_tab to Page(R.drawable.ic_tab_style, R.string.section_style_subtitle),
        R.string.settings_section_icons to Page(R.drawable.ic_settings_icons, R.string.section_icons_subtitle),
        R.string.gestures to Page(R.drawable.ic_settings_gestures, R.string.section_gestures_subtitle),
        R.string.settings_section_backup to Page(R.drawable.ic_settings_backup, R.string.section_backup_subtitle),
        R.string.about to Page(R.drawable.ic_settings_about, R.string.section_about_subtitle),
        R.string.labs to Page(R.drawable.ic_settings_labs, R.string.section_labs_summary),
        R.string.permissions to Page(R.drawable.ic_settings_permissions, R.string.section_permissions_subtitle),
        R.string.launcher_settings to Page(R.drawable.ic_settings_launcher, R.string.section_launcher_subtitle),
        R.string.group_animations to Page(R.drawable.ic_settings_animations, R.string.section_animations_subtitle),
        R.string.hidden_private_apps to Page(R.drawable.ic_settings_private, R.string.section_hidden_private_subtitle)
    )

    // A page's own row, on no page itself: it is named by its title alone.
    fun row(@StringRes title: Int, @StringRes blurb: Int): SettingItem =
        SettingItem.SectionLink(title, icon = 0, onClick = {}).describedBy(blurb).apply { tells = true }

    // In the texts that text gives: a Context's, or the tests' from the files.
    fun entries(text: (Int) -> String): List<SettingsSearchIndex.Entry> = ALL.map { (title, page) ->
        val name = text(title)
        val row = row(title, page.blurb)
        val words = SettingsSearchIndex.wordsOf(row, title).joinToString(" ", transform = text)
        SettingsSearchIndex.Entry(
            title, row, name, name, haystack = "$name $words", description = text(page.blurb)
        ).at(RowSpot(0), "").asPage()
    }
}
