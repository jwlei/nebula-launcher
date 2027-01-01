package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerBarPlacement
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.theme.SurfaceId
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

// Nebula: Settings as its search sees it, for the tests of whole phrases
// (EverydayPhrasesTest). The catalogue needs a phone to be built, so this is a
// copy of what matters to a search: each page's rows in the catalogue's order,
// with the description, the words, the controls inside, the depth and the row
// waited on that each has there. Read off SettingsCatalogue and the page files
// on 2026-12-27; the rows made for one item (a widget's or a folder's own
// page) and the styles' own pages are left out. The index is made of them by
// the code the real one is made by (SettingsSearchIndex.rows, MainPages), in
// the texts the app ships.
internal object SearchModel {

    private val main = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }

    val names: Map<Int, String> = R.string::class.java.fields.associate { it.getInt(null) to it.name }

    val english: Map<String, String> by lazy { texts("values") }
    val norwegian: Map<String, String> by lazy { english + texts("values-nb") }

    private fun texts(folder: String): Map<String, String> =
        File(main, "res/$folder").listFiles { file -> file.extension == "xml" }.orEmpty().flatMap { file ->
            val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
                .getElementsByTagName("string")
            (0 until nodes.length).map { nodes.item(it) as Element }
                .map { it.getAttribute("name") to it.textContent.replace("\\'", "'") }
        }.toMap()

    fun index(texts: Map<String, String>): SettingsSearchIndex {
        fun text(id: Int) = texts.getValue(names.getValue(id))
        val pointers = HowToRow.POINTERS.map { it.page to listOf(howTo(it.what)) }
        return SettingsSearchIndex(
            MainPages.entries(::text) +
                (PAGES + pointers).flatMap { (page, rows) -> SettingsSearchIndex.rows(page, rows, ::text) }
        )
    }

    private fun toggle(title: Int, about: Int = 0) =
        SettingItem.Toggle(title, get = { false }, set = {}, subtitle = about)
    private fun row(title: Int): SettingItem = SettingItem.Row(title, onClick = {})
    private fun link(title: Int): SettingItem = SettingItem.SectionLink(title, icon = 0, onClick = {})
    private fun label(title: Int): SettingItem = SettingItem.Header(title)
    private fun colors(surface: SurfaceId, title: Int = R.string.surface_colors): SettingItem =
        SettingItem.StyleTarget(title, surface, onClick = {}).findsInSheet(surface)

    // As HowToRow.row, which needs a Context for the line it shows.
    private fun howTo(what: HowToRow.HowTo): SettingItem =
        row(what.title).describedBy(what.how).searchableBy(what.words).apply { tells = true }

    // A page's own labels: the switch is the row before these.
    private fun ownLabels(): List<SettingItem> = listOf(
        toggle(R.string.labels_own).nested(),
        row(R.string.label_size).waitsOn(R.string.labels_own) { true }.nested(2),
        row(R.string.label_font).waitsOn(R.string.labels_own) { true }.nested(2),
        toggle(R.string.label_single_line).waitsOn(R.string.labels_own) { true }.nested(2)
    )

    private val launcher: List<SettingItem> = listOf(
        row(R.string.app_language).searchableBy(R.string.app_language_keywords),
        row(R.string.default_launcher),
        row(R.string.restart_link),
        toggle(R.string.undo_offer, R.string.undo_offer_summary),
        label(R.string.group_app_behavior),
        toggle(R.string.preview_auto_collapse, R.string.preview_auto_collapse_summary),
        toggle(R.string.results_keyboard, R.string.results_keyboard_summary),
        toggle(R.string.hold_to_reset, R.string.hold_to_reset_summary)
            .searchableBy(R.string.hold_to_reset_keywords),
        label(R.string.group_locks),
        toggle(R.string.one_lock, R.string.one_lock_summary),
        toggle(R.string.lock_buttons_hide, R.string.lock_buttons_hide_summary),
        row(R.string.padlock_place),
        label(R.string.group_hold),
        row(R.string.hold_menu).searchableBy(R.string.hold_keywords),
        row(R.string.hold_drag).searchableBy(R.string.hold_keywords),
        row(R.string.hold_unlock).searchableBy(R.string.hold_keywords),
        row(R.string.drag_waits),
        label(R.string.settings_look),
        row(R.string.settings_palette).searchableBy(R.string.material_surfaces),
        colors(SurfaceId.SETTINGS, R.string.settings_own_colors)
    ).onEach { it.searchableBy(R.string.was_launcher_settings) }

    private val animations: List<SettingItem> = listOf(
        toggle(R.string.disable_animations),
        row(R.string.animation_speed),
        row(R.string.launch_animation),
        toggle(R.string.open_from_icon, R.string.open_from_icon_summary)
            .searchableBy(R.string.open_from_icon_keywords),
        row(R.string.drawer_opening),
        row(R.string.drawer_closing),
        row(R.string.home_page_transition),
        row(R.string.drawer_page_transition).searchableBy(R.string.drawer_swipe_keywords),
        row(R.string.search_window_animation).describedBy(R.string.search_window_animation_how)
            .searchableBy(R.string.search_window_animation_keywords),
        row(R.string.folder_animation),
        toggle(R.string.home_steps_back, R.string.home_steps_back_summary)
            .searchableBy(R.string.home_steps_back_keywords),
        row(R.string.returning_home).searchableBy(R.string.returning_home_keywords)
    )

    private val hiddenApps: List<SettingItem> = listOf(
        row(R.string.choose_hidden_apps).searchableBy(R.string.hidden_apps),
        toggle(R.string.hidden_apps_in_search, R.string.search_hidden_apps_summary)
            .searchableBy(R.string.search_hidden_apps),
        toggle(R.string.search_hidden_badge, R.string.search_hidden_badge_summary).nested(),
        row(R.string.choose_private_apps).searchableBy(R.string.locked_apps),
        toggle(R.string.private_apps_in_search, R.string.private_apps_in_search_summary),
        row(R.string.unlock_lasts)
    )

    private val widgets: List<SettingItem> = listOf(
        label(R.string.widgets_every),
        row(R.string.style_corner_radius).searchableBy(R.string.widget_corner_radius),
        row(R.string.padding_margins).searchableBy(R.string.widget_padding),
        row(R.string.widget_precision).searchableBy(R.string.widget_precision_keywords),
        label(R.string.widget_look_theme),
        colors(SurfaceId.WIDGETS),
        toggle(R.string.surface_border)
    )

    private val editMode: List<SettingItem> = listOf(
        label(R.string.edit_buttons),
        toggle(R.string.edit_labels, R.string.edit_labels_summary).searchableBy(R.string.edit_mode_keywords),
        row(R.string.edit_order).searchableBy(R.string.edit_mode_keywords),
        toggle(R.string.edit_title, R.string.edit_title_summary).searchableBy(R.string.edit_mode_keywords),
        label(R.string.page_overview),
        row(R.string.previews_open).searchableBy(R.string.action_desktop_previews)
            .searchableBy(R.string.previews_remember)
    )

    private val drawerDock: List<SettingItem> = listOf(
        toggle(R.string.drawer_dock_show),
        toggle(R.string.drawer_dock_per_tab).waitsOn(R.string.drawer_dock_show) { true },
        row(R.string.drawer_dock_entries).searchableBy(R.string.drawer_dock_add),
        toggle(R.string.dock_bg_style),
        row(R.string.style_corner_radius).searchableBy(R.string.dock_corner_keywords),
        label(R.string.group_layout),
        width(R.string.surface_margin_side),
        row(R.string.search_bar_height).searchableBy(R.string.dock_height_keywords),
        row(R.string.drawer_dock_icon_scale),
        toggle(R.string.dock_labels)
    )

    private val home: List<SettingItem> = listOf(
        link(R.string.desktop_search_bar),
        link(R.string.widgets_page),
        label(R.string.group_layout),
        row(R.string.arrangement).searchableBy(R.string.search_bar_place),
        row(R.string.home_spacing),
        row(R.string.home_room_sides).nested(),
        row(R.string.home_room_above_bar)
            .searchableBy(R.string.search_bar_top_gap).hiddenWhen { SearchBarRooms.topHidden(it) }.nested(),
        row(R.string.home_room_top).nested(),
        row(R.string.home_room_bottom).nested(),
        // Down the screen from there (HomeChromeRows), each hidden but where it acts.
        row(R.string.home_room_between).searchableBy(R.string.search_bar_gap_keywords)
            .hiddenWhen { HomeChromeRows.notStacked(it) }.nested(),
        row(R.string.home_room_below_dock).searchableBy(R.string.search_bar_gap_keywords)
            .hiddenWhen { HomeChromeRows.dockNotLowest(it) }.nested(),
        row(R.string.home_room_below_bar).searchableBy(R.string.search_bar_gap_keywords)
            .hiddenWhen { HomeChromeRows.barNotLowest(it) }.nested(),
        row(R.string.desktop_grid).findsInside(R.string.grid_rows, R.string.grid_cols, R.string.icons_between_cells),
        link(R.string.launcher_style),
        label(R.string.group_icons_labels),
        link(R.string.settings_section_icons),
        toggle(R.string.home_labels)
    ) + ownLabels() + listOf(
        label(R.string.group_wallpaper),
        row(R.string.wallpaper_change).describedBy(R.string.wallpaper_change_summary),
        colors(SurfaceId.HOME, R.string.home_tint).searchableBy(R.string.surface_colors),
        row(R.string.status_dock_shade).describedBy(R.string.status_dock_shade_summary),
        row(R.string.wallpaper_scroll),
        toggle(R.string.wallpaper_zoom),
        row(R.string.backdrop_capture),
        row(R.string.capture_method).describedBy(R.string.capture_method_summary),
        label(R.string.group_pages),
        toggle(R.string.page_indicator),
        row(R.string.page_indicator_look).waitsOn(R.string.page_indicator) { false }
            .searchableBy(R.string.page_indicator).nested(),
        row(R.string.page_indicator_color).waitsOn(R.string.page_indicator) { false }.nested(),
        toggle(R.string.page_indicator_home, R.string.page_indicator_home_summary)
            .waitsOn(R.string.page_indicator) { false }.nested(),
        toggle(R.string.page_indicator_auto_hide, R.string.page_indicator_auto_hide_summary)
            .waitsOn(R.string.page_indicator) { false }.nested(),
        toggle(R.string.home_infinite_scroll, R.string.home_infinite_scroll_summary),
        howTo(HowToRow.HowTo.HOME_PAGE),
        toggle(R.string.remove_empty_pages, R.string.remove_empty_pages_summary_short),
        toggle(R.string.keep_empty_page, R.string.keep_empty_page_summary)
            .waitsOn(R.string.remove_empty_pages) { false }.nested(),
        label(R.string.group_editing),
        link(R.string.edit_mode),
        toggle(R.string.lock_home_layout, R.string.lock_home_layout_summary).keptAt {},
        toggle(R.string.desktop_auto_relock, R.string.relock_home_summary)
            .nested(level = 0, partOf = R.string.lock_home_layout).keptAt {},
        toggle(R.string.auto_add_apps),
        row(R.string.new_apps_to),
        row(R.string.drop_overlap).waitsOn(R.string.lock_home_layout) { it.home.desktopLocked },
        toggle(R.string.drag_actions, R.string.drop_targets_summary),
        toggle(R.string.show_blank_icons, R.string.show_blank_icons_summary),
        label(R.string.group_system),
        row(R.string.home_orientation).searchableBy(R.string.home_orientation_keywords),
        toggle(R.string.hide_status_bar),
        toggle(R.string.transparent_status, R.string.bar_black_when_off)
            .waitsOn(R.string.hide_status_bar) { false },
        row(R.string.status_bar_icons).waitsOn(R.string.transparent_status) { false }.nested(),
        toggle(R.string.transparent_nav, R.string.bar_black_when_off),
        row(R.string.nav_bar_buttons).waitsOn(R.string.transparent_nav) { false }.nested()
    )

    private val dockOff: (LauncherPrefs) -> Boolean = { !it.dock.dockEnabled }

    // Every row under Search window style's floating ones waits on it.
    private fun behindSearch(title: Int, name: Int): SettingItem = row(title)
        .searchableBy(R.string.dock_behind_keywords)
        .waitsOn(R.string.search_window_mode) { false }
        .nested(partOf = R.string.search_behind)
        .apply { fullName = name }

    private fun behindDock(title: Int, name: Int): SettingItem = row(title)
        .searchableBy(R.string.dock_behind_keywords)
        .nested(2, partOf = R.string.dock_behind)
        .apply { fullName = name }

    // Every row but the switch waits on it.
    private val dock: List<SettingItem> = listOf(toggle(R.string.dock_enabled)) + listOf(
        label(R.string.group_appearance),
        toggle(R.string.dock_bg_style),
        colors(SurfaceId.DOCK).nested(),
        row(R.string.style_corner_radius).searchableBy(R.string.dock_corner_keywords).nested(),
        toggle(R.string.dock_round_bottom, R.string.dock_round_bottom_summary)
            .searchableBy(R.string.dock_round_bottom_keywords).nested(),
        toggle(R.string.dock_bg_behind_nav).nested(),
        label(R.string.group_layout),
        width(R.string.was_dock_bg_margin_side),
        row(R.string.search_bar_height).searchableBy(R.string.dock_height_keywords),
        row(R.string.dock_columns),
        row(R.string.dock_rows),
        row(R.string.dock_row_gap),
        toggle(R.string.dock_expandable, R.string.dock_expandable_summary),
        row(R.string.dock_expanded_rows).nested(),
        toggle(R.string.dock_swipe_expands, R.string.dock_swipe_expands_summary).nested(),
        toggle(R.string.dock_close_on_launch, R.string.dock_close_on_launch_summary).nested(),
        row(R.string.dock_behind).searchableBy(R.string.dock_behind_keywords).nested(),
        behindDock(R.string.dock_behind_dim, R.string.dock_behind_dim_full),
        behindDock(R.string.dock_behind_blur, R.string.dock_behind_blur_full),
        row(R.string.dock_pages),
        toggle(R.string.dock_infinite),
        toggle(R.string.dock_remember_page, R.string.dock_remember_page_summary),
        row(R.string.padding_margins),
        row(R.string.dock_padding_side).nested(),
        row(R.string.dock_padding_top).nested(),
        row(R.string.dock_padding_bottom).nested(),
        toggle(R.string.dock_overlay, R.string.dock_overlay_room),
        toggle(R.string.dock_hide_on_launch, R.string.dock_hide_on_launch_summary).nested(),
        label(R.string.group_icons_labels),
        toggle(R.string.icon_size_own),
        row(R.string.dock_icon_scale).waitsOn(R.string.icon_size_own) { it.dock.dockMatchDesktop }.nested(),
        toggle(R.string.dock_labels),
        *ownLabels().toTypedArray()
    ).map { it.waitsOn(R.string.dock_enabled, dockOff) }

    private val drawer: List<SettingItem> = listOf(
        link(R.string.drawer_tabs_folders).findsInside(
            R.string.drawer_opens_on, R.string.new_tab, R.string.new_folder_group,
            R.string.group_hide_in_all, R.string.group_shown_in
        ),
        link(R.string.group_tab_bar),
        link(R.string.drawer_dock),
        link(R.string.drawer_search_bar),
        link(R.string.action_index_search),
        link(R.string.hidden_private_apps),
        label(R.string.group_appearance),
        colors(SurfaceId.DRAWER).searchableBy(R.string.drawer_bg_blur),
        row(R.string.drawer_bg_dim).searchableBy(R.string.drawer_bg_dim_keywords),
        toggle(R.string.drawer_screen_corners, R.string.drawer_screen_corners_summary)
            .searchableBy(R.string.drawer_screen_corners_keywords),
        label(R.string.group_layout),
        row(R.string.arrangement).searchableBy(R.string.search_bar_place).searchableBy(R.string.drawer_tab_bar),
        row(R.string.home_spacing),
        row(R.string.home_room_sides).searchableBy(R.string.drawer_padding_h).nested(),
        drawerGap(R.string.home_room_above_bar, DrawerBarPlacement.TOP, R.string.search_bar_top_gap),
        tabGap(R.string.drawer_room_above_tabs, atBottom = false),
        row(R.string.drawer_room_top).searchableBy(R.string.drawer_padding_v).nested(),
        row(R.string.drawer_room_bottom).searchableBy(R.string.drawer_padding_v).nested(),
        row(R.string.home_room_below_dock).searchableBy(R.string.drawer_bar_gap_keywords).hiddenWhen {
            needsOn(R.string.drawer_dock_show, !DrawerExtras.of(it).dock.enabled, R.string.drawer_dock)
        }.nested(),
        tabGap(R.string.drawer_room_below_tabs, atBottom = true),
        drawerGap(R.string.home_room_below_bar, DrawerBarPlacement.BOTTOM, R.string.was_search_bar_bottom_gap),
        row(R.string.drawer_style),
        row(R.string.drawer_grid).findsInside(
            R.string.grid_rows, R.string.grid_cols, R.string.grid_portrait, R.string.grid_landscape
        ),
        row(R.string.drawer_grow).describedBy(R.string.drawer_grow_how).searchableBy(R.string.drawer_grow_keywords),
        toggle(R.string.drawer_favorites_row, R.string.drawer_top_row_about),
        row(R.string.drawer_top_row_show_on).describedBy(R.string.drawer_top_row_every_tab_how)
            .searchableBy(R.string.drawer_favorites_row).nested(),
        row(R.string.drawer_top_row_position).describedBy(R.string.drawer_top_row_bottom_how)
            .searchableBy(R.string.drawer_favorites_row).nested(),
        row(R.string.drawer_top_rows).searchableBy(R.string.drawer_favorites_row).nested(),
        toggle(R.string.drawer_top_row_keep, R.string.drawer_top_row_keep_summary)
            .searchableBy(R.string.drawer_favorites_row).nested(),
        toggle(R.string.drawer_top_row_fill, R.string.drawer_top_row_fill_summary)
            .searchableBy(R.string.drawer_favorites_row).nested(),
        row(R.string.drawer_top_row_excluded).searchableBy(R.string.drawer_favorites_row).nested(),
        toggle(R.string.smart_folders_tabs, R.string.smart_folders_about),
        label(R.string.group_icons_labels),
        toggle(R.string.icon_size_own),
        row(R.string.drawer_icon_scale).waitsOn(R.string.icon_size_own) { it.drawer.drawerMatchDesktop }.nested(),
        toggle(R.string.drawer_labels)
    ) + ownLabels() + listOf(
        label(R.string.group_drawer_order),
        row(R.string.drawer_sort),
        toggle(R.string.drag_order, R.string.drag_order_about),
        toggle(R.string.drag_order_folders, R.string.drag_order_folders_about),
        toggle(R.string.drawer_sort_button, R.string.drawer_sort_button_about),
        row(R.string.index_button_side).waitsOn(R.string.drawer_sort_button) { false }
            .searchableBy(R.string.drawer_sort_button).searchableBy(R.string.sort_place_keywords).nested(),
        toggle(R.string.drawer_group_letters, R.string.drawer_group_letters_summary),
        row(R.string.folder_place),
        toggle(R.string.tab_order, R.string.tab_order_about),
        row(R.string.tab_order_sort).nested(),
        label(R.string.drawer_scrollbar),
        toggle(R.string.drawer_scrollbar),
        row(R.string.scroller_style).searchableBy(R.string.drawer_scrollbar),
        row(R.string.scroller_color).searchableBy(R.string.drawer_scrollbar),
        row(R.string.scroller_height).searchableBy(R.string.drawer_scrollbar).nested(),
        row(R.string.scroller_width).searchableBy(R.string.scroller_width_keywords).nested(),
        toggle(R.string.letters_bubble).searchableBy(R.string.drawer_scrollbar).nested(),
        toggle(R.string.letters_vibrate).searchableBy(R.string.drawer_scrollbar).nested(),
        toggle(R.string.scroller_hide, R.string.scroller_hide_summary).searchableBy(R.string.was_letters_hide),
        row(R.string.letter_place),
        label(R.string.group_pages),
        toggle(R.string.drawer_infinite),
        toggle(R.string.lock_drawer_order, R.string.lock_drawer_order_summary).keptAt {},
        toggle(R.string.desktop_auto_relock, R.string.relock_drawer_summary)
            .nested(level = 0, partOf = R.string.lock_drawer_order).keptAt {},
        label(R.string.group_drawer_opening),
        toggle(R.string.drawer_remember_position, R.string.drawer_remember_tab_summary),
        toggle(R.string.drawer_remember_scroll, R.string.drawer_remember_scroll_summary).nested(),
        toggle(R.string.drawer_close_on_launch, R.string.drawer_close_on_launch_summary),
        toggle(R.string.drawer_home_closes, R.string.drawer_home_closes_summary).nested(),
        toggle(R.string.drawer_auto_keyboard),
        toggle(R.string.drawer_swipe_indicator, R.string.drawer_swipe_indicator_summary),
        toggle(R.string.drawer_swipe_vibrate, R.string.drawer_swipe_haptic_summary),
        row(R.string.drawer_pull_to_search).describedBy(R.string.drawer_pull_how)
    )

    private val tabBar: List<SettingItem> = listOf(
        link(R.string.drawer_tabs_folders).findsInside(
            R.string.drawer_opens_on, R.string.new_tab, R.string.new_folder_group,
            R.string.group_hide_in_all, R.string.group_shown_in
        ),
        toggle(R.string.drawer_tab_bar_shown),
        label(R.string.group_appearance),
        row(R.string.tab_mark).waitsOn(R.string.drawer_tab_bar_shown) { false },
        row(R.string.drawer_tab_content).waitsOn(R.string.drawer_tab_bar_shown) { false },
        row(R.string.drawer_tab_align).waitsOn(R.string.drawer_tab_bar_shown) { false },
        row(R.string.drawer_tab_fit).waitsOn(R.string.drawer_tab_bar_shown) { false }
            .searchableBy(R.string.drawer_tab_fit_keywords),
        label(R.string.group_tabs_header),
        toggle(R.string.drawer_work_tab),
        toggle(R.string.drawer_hide_all_tab, R.string.drawer_hide_all_tab_about),
        toggle(R.string.drawer_tabs_swipe, R.string.drawer_tabs_swipe_summary),
        toggle(R.string.drawer_tabs_loop, R.string.drawer_tabs_loop_summary).nested()
    )

    private val search: List<SettingItem> = listOf(
        label(R.string.group_search_bars),
        link(R.string.desktop_search_bar),
        link(R.string.drawer_search_bar),
        link(R.string.feed_search_bar),
        link(R.string.action_index_search),
        label(R.string.group_search_finds),
        toggle(R.string.search_web_bar).searchableBy(R.string.search_web_keywords),
        row(R.string.search_web_provider).waitsOn(R.string.search_web_bar) { false },
        row(R.string.search_with_sites).waitsOn(R.string.search_web_bar) { false },
        toggle(R.string.search_contacts, R.string.search_contacts_note),
        row(R.string.search_also_finds),
        toggle(R.string.search_shortcuts, R.string.search_shortcuts_note).nested(),
        toggle(R.string.search_folders).nested(),
        toggle(R.string.search_cards, R.string.search_cards_note).nested(),
        toggle(R.string.search_calculator).nested(),
        link(R.string.hidden_private_apps),
        label(R.string.group_search_window),
        row(R.string.search_window_mode),
        row(R.string.search_behind).searchableBy(R.string.dock_behind_keywords)
            .waitsOn(R.string.search_window_mode) { false },
        behindSearch(R.string.dock_behind_dim, R.string.search_behind_dim_full),
        behindSearch(R.string.dock_behind_blur, R.string.search_behind_blur_full),
        toggle(R.string.search_apps_one_row, R.string.search_apps_one_row_note),
        toggle(R.string.search_window_hint),
        toggle(R.string.search_suggested_apps, R.string.search_suggested_apps_note),
        toggle(R.string.search_recent_searches, R.string.search_recent_searches_summary),
        toggle(R.string.search_keyboard_learns, R.string.search_keyboard_learns_summary)
            .searchableBy(R.string.search_keyboard_learns_keywords)
    )

    // The home screen's and the drawer's: the same rows, each on its page.
    private fun searchBar(surface: SurfaceId, hint: Int): List<SettingItem> = listOf(
        toggle(R.string.search_bar_show)
    ) + place(surface) + listOf(
        label(R.string.group_bar_contents),
        toggle(hint).waitsOn(R.string.search_bar_show) { false },
        toggle(R.string.search_bar_chip_voice).waitsOn(R.string.search_bar_show) { false },
        label(R.string.group_appearance),
        colors(surface).waitsOn(R.string.search_bar_show) { false },
        label(R.string.group_layout),
        width(R.string.surface_margin_side).waitsOn(R.string.search_bar_show) { false },
        row(R.string.search_bar_height).searchableBy(R.string.search_bar_height_keywords)
            .waitsOn(R.string.search_bar_show) { false }
    )

    // The drawer's is in Arrangement, on the App drawer page.
    private fun place(surface: SurfaceId): List<SettingItem> =
        if (surface != SurfaceId.SEARCH_BAR) emptyList()
        else listOf(row(R.string.search_bar_place).waitsOn(R.string.search_bar_show) { false })

    // In the App drawer page's Spacing, each hidden but at the bar's place.
    private fun drawerGap(title: Int, place: DrawerBarPlacement, was: Int): SettingItem =
        row(title).searchableBy(was).searchableBy(R.string.drawer_bar_gap_keywords)
            .hiddenWhen { SearchBarRooms.drawerGapHidden(it, place) }.nested()

    // Each hidden but at the tab bar's place (DrawerRoomRows).
    private fun tabGap(title: Int, atBottom: Boolean): SettingItem =
        row(title).searchableBy(R.string.drawer_bar_gap_keywords)
            .hiddenWhen { DrawerRoomRows.tabsHidden(it, tabs = true, atBottom) }.nested()

    // Each bar's and each dock's own (BarSizeRows).
    private fun width(was: Int): SettingItem =
        row(R.string.bar_width).searchableBy(R.string.bar_width_keywords).searchableBy(was)

    private val feed: List<SettingItem> = listOf(
        toggle(R.string.feed_show, R.string.feed_show_summary),
        toggle(R.string.feed_open_every_page, R.string.feed_edge_swipe_summary).waitsOn(R.string.feed_show) { false },
        toggle(R.string.feed_search_show, R.string.feed_search_show_summary).waitsOn(R.string.feed_show) { false },
        label(R.string.settings_section_cards),
        toggle(R.string.cards_media_title, R.string.feed_show_media),
        toggle(R.string.feed_calendar_title, R.string.feed_show_calendar),
        toggle(R.string.feed_contacts_title, R.string.feed_show_contacts),
        row(R.string.cards_add).describedBy(R.string.cards_add_summary),
        label(R.string.group_appearance),
        row(R.string.feed_background).searchableBy(R.string.feed_background_keywords),
        colors(SurfaceId.CARDS, R.string.feed_card_colors)
    )

    private val folders: List<SettingItem> = listOf(
        label(R.string.group_folder_icon),
        row(R.string.folder_icon_appearance),
        row(R.string.folder_icon_apps).describedBy(R.string.folder_prioritize_first_previews)
            .searchableBy(R.string.folder_prioritize_first).nested(),
        row(R.string.folder_app_size).describedBy(R.string.folder_app_size_over)
            .searchableBy(R.string.folder_preview_style).nested(),
        toggle(R.string.folder_icon_plate, R.string.folder_icon_plate_summary).nested(),
        row(R.string.folder_icon_shape).nested(2),
        toggle(R.string.folder_icon_outline).nested(2),
        toggle(R.string.folder_match_window_color, R.string.folder_match_window_color_summary).nested(2),
        row(R.string.folder_plate_color).nested(2),
        toggle(R.string.folder_badges),
        label(R.string.group_open_folder),
        row(R.string.folder_mode),
        row(R.string.folder_card_side),
        row(R.string.folder_card_across),
        toggle(R.string.folder_close_on_launch, R.string.folder_close_on_launch_summary),
        row(R.string.folder_behind).searchableBy(R.string.folder_behind_keywords),
        label(R.string.group_open_folder_look),
        colors(SurfaceId.FOLDER),
        toggle(R.string.folder_shadow),
        label(R.string.group_open_folder_layout),
        row(R.string.folder_columns_named),
        row(R.string.folder_scroll),
        row(R.string.color_gradient_direction).nested(),
        toggle(R.string.widget_folder_hint),
        row(R.string.menu_hint_look).nested(),
        toggle(R.string.folder_show_name, R.string.folder_show_name_summary),
        row(R.string.padding_margins),
        row(R.string.folder_gap_side).nested(),
        row(R.string.folder_gap_ends).nested(),
        label(R.string.group_open_folder_apps),
        toggle(R.string.icon_size_own),
        row(R.string.folder_icon_scale).waitsOn(R.string.icon_size_own) { it.folders.folderMatchDesktop }.nested(),
        toggle(R.string.folder_labels, R.string.folder_labels_summary),
        row(R.string.folder_label_at).nested()
    ) + ownLabels() + listOf(
        row(R.string.folder_own_styles_reset).searchableBy(R.string.folder_own_styles_keywords)
    )

    private val badgesOff: (LauncherPrefs) -> Boolean = { !it.badge.badges }

    private val icons: List<SettingItem> = listOf(
        link(R.string.group_badges),
        label(R.string.group_icons),
        row(R.string.icon_pack),
        row(R.string.icon_shape),
        row(R.string.icon_size),
        toggle(R.string.themed_icons).describedBy(R.string.themed_icons_summary),
        toggle(R.string.themed_icons_all, R.string.themed_icons_all_summary).nested(),
        row(R.string.themed_icon_colors).nested(),
        toggle(R.string.themed_icon_plate, R.string.themed_icon_plate_summary).nested(),
        toggle(R.string.icon_glass),
        toggle(R.string.icon_shadow),
        toggle(R.string.icon_swipe_indicator, R.string.icon_swipe_mark_summary)
            .searchableBy(R.string.icon_swipe_indicator_keywords),
        row(R.string.placed_icons).describedBy(R.string.placed_icons_summary),
        howTo(HowToRow.HowTo.APP),
        row(R.string.icons_fixes),
        row(R.string.old_style_icons).nested(),
        toggle(R.string.fit_large_icons, R.string.fit_large_icons_summary).nested(),
        row(R.string.reset_custom_icons).nested(),
        row(R.string.redraw_icons).describedBy(R.string.redraw_icons_summary).nested(),
        label(R.string.group_label_rows),
        row(R.string.label_size),
        row(R.string.label_font),
        row(R.string.label_color),
        toggle(R.string.label_shadow),
        row(R.string.label_shadow_color).nested(),
        toggle(R.string.label_single_line),
        row(R.string.reset_hidden_labels)
    )

    private val badges: List<SettingItem> = listOf(
        toggle(R.string.badges),
        row(R.string.badged_apps).waitsOn(R.string.badges, badgesOff),
        row(R.string.badge_test).describedBy(R.string.badge_test_summary).waitsOn(R.string.badges, badgesOff),
        toggle(R.string.new_app_dot, R.string.new_app_dot_summary),
        row(R.string.new_app_dot_fades).waitsOn(R.string.new_app_dot) { !it.badge.newAppDot }.nested(),
        label(R.string.group_appearance),
        row(R.string.badge_style).waitsOn(R.string.badges, badgesOff),
        row(R.string.badge_color).waitsOn(R.string.badges, badgesOff),
        row(R.string.badge_number_color).waitsOn(R.string.badges, badgesOff),
        row(R.string.badge_corner).waitsOn(R.string.badges, badgesOff),
        toggle(R.string.badge_outline_named).waitsOn(R.string.badges, badgesOff),
        row(R.string.badge_size).waitsOn(R.string.badges, badgesOff),
        toggle(R.string.badge_pops, R.string.badge_pops_summary).waitsOn(R.string.badges, badgesOff),
        label(R.string.group_layout),
        row(R.string.badge_position).waitsOn(R.string.badges, badgesOff),
        toggle(R.string.badge_on_corner, R.string.badge_on_corner_summary).waitsOn(R.string.badges, badgesOff)
    )

    private val popup: List<SettingItem> = listOf(
        label(R.string.group_menu_items),
        row(R.string.popup_menu_rows),
        row(R.string.popup_locked_rows),
        label(R.string.group_appearance),
        colors(SurfaceId.POPUP),
        toggle(R.string.popup_action_icons, R.string.popup_action_icons_summary),
        label(R.string.group_layout),
        row(R.string.popup_shape),
        toggle(R.string.popup_arrow, R.string.popup_arrow_summary),
        label(R.string.group_menu_opening),
        toggle(R.string.menu_hint, R.string.menu_hint_summary),
        row(R.string.menu_hint_look).nested(),
        row(R.string.menu_animation)
    )

    // Long-press menu items, whose rows are MenuItemRow's.
    private val menuItems: List<SettingItem> =
        com.jwlei.nebula.ui.MenuItemOrder.ticked.map(::menuItem) + label(R.string.popup_items_drawer_bars) +
        menuItem(com.jwlei.nebula.ui.PopupExtraRow.DRAWER_LOCK)

    private fun menuItem(row: com.jwlei.nebula.ui.PopupExtraRow): SettingItem = MenuItemRow(row) {}

    private val gestures: List<SettingItem> = listOf(
        label(R.string.group_one_finger),
        row(R.string.gesture_swipe_up),
        row(R.string.gesture_swipe_down),
        row(R.string.gesture_double_tap),
        row(R.string.gesture_swipe_left_last_page),
        row(R.string.gesture_swipe_right_first_page),
        row(R.string.gesture_double_tap_swipe_up),
        row(R.string.gesture_double_tap_swipe_down),
        howTo(HowToRow.HowTo.ICON_GESTURES),
        label(R.string.group_home_button),
        row(R.string.home_press_action),
        label(R.string.group_two_fingers),
        row(R.string.gesture_pinch_in),
        row(R.string.gesture_pinch_out),
        row(R.string.gesture_two_finger_swipe_up),
        row(R.string.gesture_two_finger_swipe_down),
        label(R.string.group_vibration),
        toggle(R.string.gestures_vibrate, R.string.gestures_vibrate_summary),
        toggle(R.string.swipe_down_vibrate, R.string.swipe_down_haptic_summary),
        label(R.string.action_lock_screen),
        row(R.string.lock_how),
        toggle(R.string.lock_with_root, R.string.lock_with_root_summary)
            .searchableBy(R.string.lock_with_root_keywords)
    )

    private val backup: List<SettingItem> = listOf(
        label(R.string.group_backup_save),
        row(R.string.export_backup).describedBy(R.string.export_backup_summary),
        row(R.string.share_backup).describedBy(R.string.share_backup_summary),
        row(R.string.backup_folder).describedBy(R.string.backup_folder_off),
        label(R.string.group_backup_restore),
        row(R.string.auto_backups).describedBy(R.string.auto_backups_back),
        row(R.string.import_backup).describedBy(R.string.import_backup_subtitle),
        label(R.string.group_backup_start_over),
        row(R.string.quick_start).describedBy(R.string.quick_start_summary),
        row(R.string.reset_to_default).describedBy(R.string.nebula_reset_to_default_subtitle)
    )

    private val about: List<SettingItem> = listOf(
        row(R.string.about_whats_new).describedBy(R.string.about_whats_new_summary),
        row(R.string.about_license),
        row(R.string.dev_builds).describedBy(R.string.dev_builds_summary),
        row(R.string.about_privacy).describedBy(R.string.about_privacy_summary),
        row(R.string.about_feedback).describedBy(R.string.about_feedback_summary)
    )

    private val labs: List<SettingItem> = listOf(
        toggle(R.string.launcher_styles_use, R.string.launcher_styles_summary),
        label(R.string.labs_tools),
        toggle(R.string.labs_show_component, R.string.labs_show_component_summary),
        toggle(R.string.labs_big_grid, R.string.labs_big_grid_summary),
        toggle(R.string.labs_export_png, R.string.labs_export_png_summary),
        row(R.string.labs_export_icons).describedBy(R.string.labs_export_icons_summary)
    )

    private val theme: List<SettingItem> = listOf(
        row(R.string.presets).describedBy(R.string.presets_summary),
        row(R.string.themes).describedBy(R.string.themes_summary),
        row(R.string.theme_mode),
        row(R.string.theme_schedule_times),
        label(R.string.style_group_theme),
        row(R.string.launcher_palette).searchableBy(R.string.material_surfaces),
        row(R.string.accent_color).waitsOn(R.string.launcher_palette) { false },
        colors(SurfaceId.DOCK, R.string.general_panels),
        row(R.string.reset_colors).describedBy(R.string.reset_colors_own_summary)
    )

    // In the order of SettingsCatalogue.sections, which rows of one rank keep.
    private val PAGES: List<Pair<Int, List<SettingItem>>> = listOf(
        R.string.launcher_settings to launcher,
        R.string.group_animations to animations,
        R.string.hidden_private_apps to hiddenApps,
        R.string.widgets_page to widgets,
        R.string.edit_mode to editMode,
        R.string.drawer_dock to drawerDock,
        R.string.settings_section_home to home,
        R.string.settings_section_dock to dock,
        R.string.settings_section_drawer to drawer,
        R.string.group_tab_bar to tabBar,
        R.string.settings_section_search to search,
        R.string.desktop_search_bar to searchBar(SurfaceId.SEARCH_BAR, R.string.search_bar_hint),
        R.string.drawer_search_bar to searchBar(SurfaceId.DRAWER_SEARCH_BAR, R.string.drawer_bar_hint),
        R.string.settings_section_feed to feed,
        R.string.settings_section_folders to folders,
        R.string.settings_section_icons to icons,
        R.string.group_badges to badges,
        R.string.group_popup to popup,
        R.string.popup_menu_rows to menuItems,
        R.string.gestures to gestures,
        R.string.settings_section_backup to backup,
        R.string.about to about,
        R.string.labs to labs,
        R.string.style_tab to theme
    )
}
