package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R

// Nebula (K2): every row renamed in the naming pass (J1) keeps its old name
// as words the settings search finds it by (SettingsSearchIndex), so a
// search for what a row used to be called still lands on it.
internal object OldNames {

    private val byTitle: Map<Int, Int> = mapOf(
        R.string.old_style_icons to R.string.was_old_style_icons,
        R.string.fit_large_icons to R.string.was_fit_large_icons,
        R.string.drawer_swipe_vibrate to R.string.was_drawer_swipe_vibrate,
        R.string.swipe_down_vibrate to R.string.was_swipe_down_vibrate,
        R.string.letters_vibrate to R.string.was_letters_vibrate,
        R.string.letters_hide to R.string.was_letters_hide,
        R.string.letters_bubble to R.string.was_letters_bubble,
        R.string.letters_side to R.string.was_letters_side,
        R.string.search_bar_show to R.string.was_search_bar_show,
        R.string.feed_search_show to R.string.was_feed_search_show,
        R.string.drawer_dock_show to R.string.was_drawer_dock_show,
        R.string.own_style_switch to R.string.was_own_style_switch,
        R.string.list_panel_own_style to R.string.was_list_panel_own_style,
        R.string.list_container_own_style to R.string.was_list_container_own_style,
        R.string.list_letters_own_style to R.string.was_list_letters_own_style,
        R.string.labels_own to R.string.was_labels_own,
        R.string.icon_size_own to R.string.was_icon_size_same,
        R.string.surface_own_drawer to R.string.was_surface_own_drawer,
        R.string.screen_wide_use to R.string.was_screen_wide_use,
        R.string.screen_landscape_use to R.string.was_screen_landscape_use,
        R.string.group_popup to R.string.was_group_popup,
        R.string.popup_menu_rows to R.string.was_group_popup,
        R.string.popup_notifications to R.string.was_group_popup,
        R.string.desktop_grid to R.string.was_desktop_grid,
        R.string.desktop_search_bar to R.string.was_desktop_search_bar,
        R.string.folder_mode to R.string.was_folder_mode,
        R.string.home_return_default_page to R.string.was_home_return_default_page,
        R.string.search_bar_shadow_named to R.string.was_search_bar_shadow_named,
        R.string.search_bar_place to R.string.was_search_bar_place,
        R.string.scroller_color to R.string.was_scroller_color,
        R.string.scroller_style to R.string.was_scroller_style,
        R.string.scroller_height to R.string.was_scroller_height,
        R.string.drawer_scrollbar to R.string.was_drawer_scrollbar,
        R.string.scroller_hide to R.string.was_scroller_hide,
        R.string.folder_place to R.string.was_folder_place,
        R.string.badge_corner to R.string.was_badge_corner,
        R.string.list_text_color to R.string.was_list_text_color,
        R.string.folder_columns_named to R.string.was_folder_columns_named,
        R.string.index_columns to R.string.was_folder_columns_named,
        R.string.home_infinite_scroll to R.string.was_home_infinite_scroll,
        R.string.dock_infinite to R.string.was_dock_infinite,
        R.string.drawer_infinite to R.string.was_drawer_infinite,
        R.string.search_bar_hint to R.string.was_search_bar_hint,
        R.string.drawer_bar_hint to R.string.was_drawer_bar_hint,
        R.string.search_window_hint to R.string.was_search_window_hint,
        R.string.launcher_palette to R.string.was_launcher_palette,
        R.string.home_page_transition to R.string.was_home_page_transition,
        R.string.drawer_page_transition to R.string.was_drawer_page_transition,
        R.string.status_dock_shade to R.string.was_status_dock_shade,
        R.string.index_button_shadow to R.string.was_search_bar_shadow_named,
        R.string.settings_palette to R.string.was_launcher_palette,
        R.string.search_suggested_apps to R.string.was_search_suggested_apps,
        R.string.lock_home_layout to R.string.was_lock_home_layout,
        R.string.lock_drawer_order to R.string.was_lock_drawer_order,
        R.string.drawer_tabs_folders to R.string.was_drawer_tabs_folders,
        R.string.folder_card_side to R.string.was_folder_card_side,
        R.string.scroller_width to R.string.was_scroller_width,
        R.string.list_letters_width to R.string.was_list_letters_width,
        R.string.drawer_opening to R.string.was_drawer_opening,
        R.string.drawer_close_on_launch to R.string.was_drawer_close_on_launch,
        R.string.dock_hide_on_launch to R.string.was_dock_hide_on_launch
    )

    @StringRes
    fun of(@StringRes title: Int): Int? = byTitle[title]
}
