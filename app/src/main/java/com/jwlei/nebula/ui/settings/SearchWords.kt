package com.jwlei.nebula.ui.settings

import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.FolderArrangement
import com.jwlei.nebula.ui.ScrollEffect

// Nebula: the words people type for a row whose own texts say it otherwise
// ("font size" for Label size, "changelog" for What's new), which the
// settings search finds it by (SettingsSearchIndex.wordsOf). By title, as
// OldNames: a control found inside a row has words of its own, and a title
// on several pages has them on each. Words of one page's row alone go on that
// row (searchableBy), and a word that stands for another one everywhere
// goes in SearchSynonyms. Every word here should name what the row sets: one
// that only touches it makes the results longer, not better.
internal object SearchWords {

    // Each text of words, and the titles it is for.
    private val rows: Map<Int, List<Int>> = mapOf(
        // What is inside the colour sheet (InColorSheet has the rest).
        R.string.style_sheet_keywords to listOf(
            R.string.surface_colors, R.string.index_tile_colors, R.string.feed_card_colors,
            R.string.list_panel_colors, R.string.list_container_colors, R.string.list_letters_colors,
            R.string.general_panels, R.string.general_windows, R.string.general_bars
        ),
        // Two with a sheet of their own, without the text's colours.
        R.string.colors_keywords to listOf(R.string.home_tint, R.string.feed_background),
        R.string.glass_keywords to listOf(R.string.style_background_glass),
        R.string.theme_mode_keywords to listOf(R.string.theme_mode, R.string.theme_schedule_times),
        // Home screen and dock.
        R.string.grid_size_keywords to listOf(R.string.desktop_grid, R.string.drawer_grid),
        R.string.home_room_keywords to listOf(
            R.string.home_room_sides, R.string.home_room_top, R.string.home_room_bottom
        ),
        R.string.lock_layout_keywords to listOf(R.string.lock_home_layout),
        R.string.wallpaper_keywords to listOf(
            R.string.wallpaper_scroll, R.string.wallpaper_zoom, R.string.drawer_bg_dim
        ),
        R.string.change_wallpaper_keywords to listOf(R.string.wallpaper_change),
        R.string.hide_status_bar_keywords to listOf(R.string.hide_status_bar),
        // The fold these were in.
        R.string.system_bars_fold to listOf(
            R.string.hide_status_bar, R.string.transparent_status, R.string.transparent_nav
        ),
        R.string.page_indicator_keywords to listOf(
            R.string.page_indicator, R.string.page_indicator_look, R.string.page_indicator_home
        ),
        // On the Home screen page, and for both docks as well.
        R.string.settings_section_dock to listOf(R.string.drop_overlap),
        R.string.drawer_dock to listOf(R.string.drop_overlap),
        R.string.dock_count_keywords to listOf(R.string.dock_columns),
        R.string.dock_overlay_keywords to listOf(R.string.dock_overlay),
        R.string.dock_expandable_keywords to listOf(R.string.dock_expandable),
        // The ends' own words, which the titles were made of in Norwegian.
        R.string.tab_bar_top to listOf(R.string.dock_padding_top),
        R.string.tab_bar_bottom to listOf(R.string.dock_padding_bottom),
        // App drawer.
        R.string.drawer_frequent_row_keywords to listOf(R.string.drawer_favorites_row),
        // "Top row", its name until the apps in it could be pinned.
        R.string.drawer_frequent_row to listOf(R.string.drawer_favorites_row),
        R.string.smart_folders_keywords to listOf(R.string.smart_folders_tabs),
        R.string.drawer_sort_keywords to listOf(R.string.drawer_sort),
        R.string.drag_order_keywords to listOf(R.string.drag_order, R.string.drag_order_folders),
        R.string.drawer_keyboard_keywords to listOf(R.string.drawer_auto_keyboard),
        R.string.drawer_home_closes_keywords to listOf(R.string.drawer_home_closes),
        R.string.scroller_style_keywords to listOf(R.string.scroller_style),
        R.string.letter_place_keywords to listOf(R.string.letter_place),
        R.string.letter_scroll_keywords to listOf(R.string.list_letter_scroll),
        R.string.list_behavior_keywords to listOf(R.string.list_page_behavior),
        R.string.drawer_groups_keywords to listOf(R.string.drawer_tabs_folders),
        // On a tab's and a folder's own page, by what they were called.
        R.string.group_keep_in_main to listOf(R.string.group_hide_in_all),
        R.string.drawer_default_tab to listOf(R.string.drawer_opens_on),
        R.string.group_put_in to listOf(R.string.group_shown_in),
        R.string.private_apps_keywords to listOf(R.string.choose_private_apps),
        // Search.
        R.string.search_bar_show_keywords to listOf(R.string.search_bar_show),
        R.string.search_bar_place_keywords to listOf(R.string.search_bar_place),
        R.string.web_engine_keywords to listOf(R.string.search_web_provider),
        R.string.voice_search_keywords to listOf(R.string.search_bar_chip_voice),
        R.string.recent_searches_keywords to listOf(R.string.search_recent_searches),
        R.string.index_letters_keywords to listOf(R.string.index_in_drawer),
        // By the styles' names too, on the switch that brings them and on the
        // Home screen page's way to them.
        R.string.launcher_styles_keywords to listOf(R.string.launcher_styles_use, R.string.launcher_style),
        R.string.home_style_keywords to listOf(R.string.launcher_styles_use, R.string.launcher_style),
        R.string.mode_list to listOf(R.string.launcher_styles_use, R.string.launcher_style),
        R.string.mode_index to listOf(R.string.launcher_styles_use, R.string.launcher_style),
        // Feed.
        R.string.feed_enabled_keywords to listOf(R.string.feed_show),
        R.string.media_controls_keywords to listOf(R.string.cards_media_title),
        R.string.feed_calendar_keywords to listOf(R.string.feed_calendar_title),
        R.string.feed_contacts_keywords to listOf(R.string.feed_contacts_title),
        R.string.cards_add_keywords to listOf(R.string.cards_add),
        // On a widget's page, which search has no rows of.
        R.string.fine_position to listOf(R.string.how_widget),
        // Folders.
        R.string.folder_mode_keywords to listOf(R.string.folder_mode),
        R.string.folder_side_keywords to listOf(R.string.folder_card_side, R.string.folder_card_across),
        R.string.folder_animation_keywords to listOf(R.string.folder_animation),
        R.string.folder_animation_grow to listOf(R.string.folder_animation),
        R.string.folder_animation_fly to listOf(R.string.folder_animation),
        R.string.folder_animation_unfold to listOf(R.string.folder_animation),
        R.string.folder_animation_fan to listOf(R.string.folder_animation),
        R.string.folder_scroll_keywords to listOf(R.string.folder_scroll),
        R.string.folder_preview_keywords to listOf(R.string.folder_icon_apps),
        R.string.folder_app_size_keywords to listOf(R.string.folder_app_size),
        R.string.folder_icon_plate_keywords to listOf(R.string.folder_icon_plate),
        R.string.one_folder_keywords to listOf(R.string.folder_own_styles_reset),
        // Icons, labels and badges. Each page's switch for its labels, by the
        // same words: with them on one alone, "hide app names" led to that one.
        R.string.show_labels_keywords to listOf(
            R.string.home_labels, R.string.dock_labels, R.string.drawer_labels, R.string.folder_labels
        ),
        R.string.label_size_keywords to listOf(R.string.label_size, R.string.list_name_size),
        R.string.label_font_keywords to listOf(R.string.label_font),
        R.string.label_color_keywords to listOf(R.string.label_color),
        R.string.placed_icons_keywords to listOf(R.string.placed_icons),
        R.string.icon_shape_keywords to listOf(R.string.icon_shape),
        R.string.themed_icons_keywords to listOf(R.string.themed_icons),
        R.string.redraw_icons_keywords to listOf(R.string.redraw_icons),
        R.string.badge_keywords to listOf(
            R.string.badges, R.string.badge_style, R.string.badge_number_color,
            R.string.badge_outline_named, R.string.badge_pops, R.string.new_app_dot
        ),
        R.string.badge_pops_keywords to listOf(R.string.badge_pops),
        // Long-press menu and gestures.
        R.string.popup_rows_keywords to listOf(R.string.popup_menu_rows),
        // The switch that is now one of the items in it.
        R.string.popup_notifications to listOf(R.string.popup_menu_rows),
        R.string.menu_context_keywords to listOf(R.string.menu_context_at, R.string.menu_context_divider),
        R.string.menu_hint_keywords to listOf(R.string.menu_hint, R.string.menu_hint_look),
        R.string.menu_animation_keywords to listOf(R.string.menu_animation),
        R.string.double_tap_keywords to listOf(R.string.gesture_double_tap),
        R.string.swipe_down_keywords to listOf(R.string.gesture_swipe_down),
        R.string.home_button_keywords to listOf(R.string.home_press_action),
        R.string.pinch_keywords to listOf(R.string.gesture_pinch_in, R.string.gesture_pinch_out),
        // The system's name for what the row calls Vibrate.
        R.string.gestures_vibrate_keywords to listOf(R.string.gestures_vibrate),
        // Theme, animations and the launcher itself.
        R.string.theme_colors_keywords to listOf(R.string.accent_color, R.string.launcher_palette),
        R.string.home_page_transition_keywords to listOf(R.string.home_page_transition),
        R.string.default_launcher_keywords to listOf(R.string.default_launcher),
        // Backup, About and Labs.
        R.string.export_backup_keywords to listOf(R.string.export_backup, R.string.share_backup),
        R.string.auto_backups_keywords to listOf(R.string.auto_backups),
        R.string.backup_folder_keywords to listOf(R.string.backup_folder),
        R.string.import_backup_keywords to listOf(R.string.import_backup),
        R.string.quick_start_keywords to listOf(R.string.quick_start),
        R.string.reset_to_default_keywords to listOf(R.string.reset_to_default),
        R.string.whats_new_keywords to listOf(R.string.about_whats_new),
        R.string.dev_builds_keywords to listOf(R.string.dev_builds),
        R.string.report_issue_keywords to listOf(R.string.about_feedback),
        R.string.about_report_issue to listOf(R.string.about_feedback),
        // What a row offers or is part of, by the texts that name it there.
        R.string.settings_section_drawer to listOf(R.string.drawer_opening, R.string.drawer_closing),
        R.string.drawer_opening_keywords to listOf(R.string.drawer_opening),
        R.string.drawer_opening_rows to listOf(R.string.drawer_opening),
        R.string.drawer_opening_circle to listOf(R.string.drawer_opening),
        R.string.drawer_opening_dock to listOf(R.string.drawer_opening),
        R.string.drawer_opening_side to listOf(R.string.drawer_opening),
        R.string.drawer_closing_same to listOf(R.string.drawer_closing),
        R.string.drawer_closing_drop to listOf(R.string.drawer_closing),
        R.string.drawer_closing_dock to listOf(R.string.drawer_closing),
        R.string.drawer_closing_fade to listOf(R.string.drawer_closing),
        R.string.drawer_scrollbar to listOf(R.string.scroller_hide),
        R.string.subgrid to listOf(R.string.icons_between_cells),
        R.string.style_paged_grid to listOf(R.string.drawer_style),
        R.string.style_vertical_grid to listOf(R.string.drawer_style),
        R.string.style_vertical_list to listOf(R.string.drawer_style),
        R.string.sort_most_used to listOf(R.string.drawer_sort),
        R.string.sort_recently_used to listOf(R.string.drawer_sort),
        R.string.sort_install to listOf(R.string.drawer_sort),
        R.string.sort_updated to listOf(R.string.drawer_sort),
        R.string.chip_play_store to listOf(R.string.search_with_sites),
        R.string.chip_maps to listOf(R.string.search_with_sites),
        R.string.chip_youtube to listOf(R.string.search_with_sites),
        R.string.chip_wikipedia to listOf(R.string.search_with_sites),
        R.string.chip_spotify to listOf(R.string.search_with_sites)
    )

    // The row that opens a page of the arrangements, by each one's name.
    private val arrangements = FolderArrangement.CHOICES.map { R.string.folder_icon_apps to EnumLabels.of(it) }

    // The home screen's and the drawer's page transitions, by the names of
    // Nebula's own.
    private val transitions = listOf(ScrollEffect.WHEEL, ScrollEffect.COLUMNS, ScrollEffect.SWAP)
        .flatMap { listOf(R.string.home_page_transition to it, R.string.drawer_page_transition to it) }
        .map { (title, effect) -> title to EnumLabels.of(effect) }

    private val byTitle: Map<Int, List<Int>> =
        (rows.flatMap { (words, titles) -> titles.map { it to words } } + arrangements + transitions)
            .groupBy({ it.first }, { it.second })

    // The titles that have words, for the tests.
    val titles: Set<Int> get() = byTitle.keys

    fun of(@StringRes title: Int): List<Int> = byTitle[title].orEmpty()
}
