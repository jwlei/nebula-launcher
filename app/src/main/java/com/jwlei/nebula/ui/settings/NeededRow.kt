package com.jwlei.nebula.ui.settings

import android.provider.Settings
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs

// Nebula: where a greyed row's tap leads: the row that decides whether it
// works, which pulses once it is in view (SettingsAdapter). page: the page that
// row is on, OWN for the greyed row's own. row: 0 where the page itself is the
// place. phone: a page of the phone's settings, where Android decides.
data class NeededRow(
    @StringRes val row: Int,
    @StringRes val page: Int = OWN,
    val phone: String? = null
) {
    // What a screen reader says the tap shows, 0 for nothing.
    @get:StringRes
    val name: Int get() = if (row != 0) row else page

    companion object {
        const val OWN = 0

        // For a row as it is now: null while it works, and for one no
        // setting can bring back (LEADS_NOWHERE).
        fun of(item: SettingItem, prefs: LauncherPrefs): NeededRow? {
            val reason = item.blockedBy(prefs) ?: return item.waitingOn(prefs)?.let(::waitedOn)
            // The tabs' own order has a Sort order of its own.
            val tabsSort = reason == R.string.needs_sort_not_custom && item.title == R.string.tab_order_letters
            return if (tabsSort) NeededRow(R.string.tab_order_sort) else forReason(reason)
        }

        // A lock is on no page but at its button, which the settings find by
        // the row (SettingsActivity.showNeeded).
        private fun waitedOn(@StringRes row: Int): NeededRow =
            if (row == Lock.HOME.row) NeededRow(row, R.string.settings_section_home) else NeededRow(row)

        fun forReason(@StringRes reason: Int): NeededRow? = PLACES[reason]

        private val PLACES: Map<Int, NeededRow> = mapOf(
            R.string.needs_badges to NeededRow(R.string.badges, BadgesPage.TITLE),
            R.string.old_style_icons_all_themed to
                NeededRow(R.string.themed_icons_all, R.string.settings_section_icons),
            R.string.needs_animations_off to NeededRow(R.string.disable_animations, R.string.group_animations),
            R.string.needs_dock to NeededRow(R.string.dock_enabled, R.string.settings_section_dock),
            R.string.needs_bar_by_dock to NeededRow(R.string.search_bar_place, R.string.desktop_search_bar),
            R.string.needs_bar_to_order to NeededRow(R.string.search_bar_place, R.string.desktop_search_bar),
            R.string.dock_expandable_all_rows to NeededRow(R.string.dock_rows),
            R.string.needs_bar_off_dock_bottom to
                NeededRow(R.string.search_bar_place, R.string.desktop_search_bar),
            R.string.needs_drawer_search_bar to NeededRow(R.string.search_bar_show, R.string.drawer_search_bar),
            R.string.needs_swipe_up_drawer to NeededRow(R.string.gesture_swipe_up, R.string.gestures),
            R.string.gesture_left_right_looping to
                NeededRow(R.string.home_infinite_scroll, R.string.settings_section_home),
            R.string.needs_screen_rotation to NeededRow(R.string.home_orientation, R.string.settings_section_home),
            R.string.desktop_locked_toast to NeededRow(R.string.lock_home_layout, R.string.settings_section_home),
            R.string.needs_list_scrolls to NeededRow(R.string.list_scrolls, HomeListPage.BEHAVIOR),
            R.string.needs_drawer_labels to NeededRow(R.string.drawer_labels, R.string.settings_section_drawer),
            R.string.needs_sort_not_custom to NeededRow(R.string.drawer_sort, R.string.settings_section_drawer),
            R.string.needs_no_remembered_tab to
                NeededRow(R.string.drawer_remember_position, R.string.settings_section_drawer),
            R.string.needs_tab_bar_on to NeededRow(R.string.drawer_tab_bar_shown, TabBarPage.TITLE),
            R.string.needs_all_tab_shown to NeededRow(R.string.drawer_hide_all_tab, TabBarPage.TITLE),
            R.string.needs_no_tab_swipe to NeededRow(R.string.drawer_tabs_swipe, TabBarPage.TITLE),
            // Each tab's dock is on that tab's page: the list of them.
            R.string.drawer_dock_entries_on_tabs to NeededRow(0, R.string.drawer_tabs_folders),
            R.string.needs_two_line_labels to NeededRow(R.string.label_single_line),
            R.string.needs_phone_animations to NeededRow(0, phone = Settings.ACTION_ACCESSIBILITY_SETTINGS),
            R.string.orientation_system_owned to NeededRow(0, phone = Settings.ACTION_DISPLAY_SETTINGS)
        )

        // The reasons that are the phone's nature, or a widget's place on the
        // home screen: these rows take no tap.
        val LEADS_NOWHERE: Set<Int> = setOf(
            R.string.needs_wide_screen, R.string.needs_built_in_bar, R.string.folder_behind_blur_unsupported,
            R.string.dock_behind_blur_unsupported
        )
    }
}
