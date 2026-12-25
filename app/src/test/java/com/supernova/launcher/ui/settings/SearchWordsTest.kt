package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.data.LauncherPrefs
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.w3c.dom.Element

// Nebula: the plain words people type find the row they mean, in the texts
// the app ships in English and Norwegian (SearchWords, SearchSynonyms). The
// index is made of the rows below, each on its page, with the words the real
// one gives them (SettingsSearchIndex.wordsOf): the catalogue itself needs a
// phone to be built.
class SearchWordsTest {

    private val main = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }

    private fun texts(folder: String): Map<String, String> =
        File(main, "res/$folder").listFiles { file -> file.extension == "xml" }.orEmpty().flatMap { file ->
            val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
                .getElementsByTagName("string")
            (0 until nodes.length).map { nodes.item(it) as Element }
                .map { it.getAttribute("name") to it.textContent.replace("\\'", "'") }
        }.toMap()

    private val names: Map<Int, String> = R.string::class.java.fields.associate { it.getInt(null) to it.name }
    private val english = texts("values")
    private val norwegian = english + texts("values-nb")

    private fun row(title: Int): SettingItem = when (title) {
        R.string.drawer_tabs_folders -> SettingItem.SectionLink(title, icon = 0, onClick = {})
            .findsInside(
                R.string.new_tab, R.string.new_folder_group, R.string.group_keep_in_list, R.string.group_shown_in
            )
        R.string.desktop_grid -> SettingItem.Row(title, onClick = {}).findsInside(R.string.icons_between_cells)
        R.string.widget_precision -> SettingItem.Row(title, onClick = {})
            .searchableBy(R.string.widget_precision_keywords)
        R.string.folder_behind ->
            SettingItem.Row(title, onClick = {}).searchableBy(R.string.folder_behind_keywords)
        R.string.search_window_animation -> SettingItem.Row(title, onClick = {})
            .searchableBy(R.string.search_window_animation_keywords)
        R.string.home_steps_back -> SettingItem.Row(title, onClick = {})
            .searchableBy(R.string.home_steps_back_keywords)
        R.string.returning_home -> SettingItem.Row(title, onClick = {}).searchableBy(R.string.returning_home_keywords)
        else -> SettingItem.Row(title, onClick = {})
    }

    // The rows of a title: two of each bar behind an open folder.
    private fun rows(title: Int): List<SettingItem> = when (title) {
        R.string.folder_behind_dim -> listOf(R.string.folder_behind_dim_home, R.string.folder_behind_dim_drawer)
        R.string.folder_behind_blur -> listOf(R.string.folder_behind_blur_home, R.string.folder_behind_blur_drawer)
        else -> emptyList()
    }.map { name ->
        SettingItem.Row(title, onClick = {}).searchableBy(R.string.folder_behind_keywords)
            .apply { fullName = name }
    }.ifEmpty { listOf(row(title)) }

    private val pages: Map<Int, List<Int>> = mapOf(
        R.string.style_tab to listOf(R.string.theme_mode, R.string.general_panels, R.string.reset_colors),
        R.string.settings_section_home to listOf(
            R.string.desktop_grid, R.string.wallpaper_scroll, R.string.hide_status_bar, R.string.nav_bar_buttons,
            R.string.page_indicator, R.string.lock_home_layout, R.string.drop_overlap,
            R.string.home_infinite_scroll, R.string.wallpaper_change, R.string.home_tint, R.string.status_dock_shade,
            R.string.home_room_sides, R.string.home_room_ends, R.string.drag_actions
        ),
        R.string.edit_mode to listOf(R.string.previews_open),
        R.string.settings_section_dock to listOf(
            R.string.dock_enabled, R.string.dock_columns, R.string.surface_colors, R.string.dock_rows,
            R.string.dock_infinite, R.string.dock_remember_page, R.string.dock_padding_side, R.string.dock_overlay,
            R.string.dock_hide_on_launch, R.string.dock_padding_top, R.string.dock_padding_bottom,
            R.string.dock_bg_padding_top, R.string.dock_bg_padding_bottom
        ),
        R.string.settings_section_drawer to listOf(
            R.string.drawer_style, R.string.drawer_sort, R.string.drawer_frequent_row, R.string.drawer_tabs_folders,
            R.string.scroller_style, R.string.scroller_hide, R.string.letter_place, R.string.folder_place,
            R.string.drawer_swipe_vibrate, R.string.drawer_tab_bar, R.string.lock_drawer_order,
            R.string.drawer_infinite, R.string.scroller_height, R.string.scroller_width,
            R.string.drawer_close_on_launch, R.string.drawer_bg_dim, R.string.drawer_remember_position,
            R.string.drawer_sort_button, R.string.drawer_tabs_swipe, R.string.letter_first,
            R.string.letter_line, R.string.letters_room, R.string.letters_marks,
            R.string.index_apps_padding_h, R.string.index_apps_padding_v
        ),
        R.string.hidden_private_apps to listOf(R.string.choose_hidden_apps, R.string.choose_private_apps),
        R.string.settings_section_search to listOf(
            R.string.search_web_provider, R.string.search_suggested_apps, R.string.search_recent_searches,
            R.string.search_with_sites
        ),
        R.string.desktop_search_bar to listOf(R.string.search_bar_show, R.string.search_bar_chip_voice),
        R.string.action_index_search to listOf(
            R.string.index_in_drawer, R.string.index_button_side, R.string.index_rows, R.string.index_fixed_size,
            R.string.index_fill, R.string.index_apps_match
        ),
        R.string.settings_section_feed to listOf(
            R.string.feed_show, R.string.feed_open_every_page, R.string.cards_own_style,
            R.string.cards_media_title, R.string.feed_calendar_title,
            R.string.feed_contacts_title, R.string.cards_add, R.string.feed_card_colors
        ),
        R.string.settings_section_folders to listOf(
            R.string.folder_mode, R.string.folder_card_across, R.string.folder_scroll, R.string.folder_icon_apps,
            R.string.folder_own_styles_reset, R.string.folder_card_side, R.string.folder_look_grow,
            R.string.folder_gap_side, R.string.folder_gap_ends, R.string.folder_app_size,
            R.string.folder_icon_plate, R.string.folder_behind, R.string.folder_behind_dim,
            R.string.folder_behind_blur
        ),
        R.string.settings_section_icons to listOf(
            R.string.icon_size, R.string.show_labels, R.string.label_size, R.string.label_font, R.string.label_color,
            R.string.icon_shape, R.string.themed_icons, R.string.badges, R.string.badge_number_color,
            R.string.badge_pops, R.string.badge_outline_named, R.string.redraw_icons
        ),
        R.string.group_popup to listOf(
            R.string.popup_menu_rows, R.string.popup_arrow, R.string.menu_hint, R.string.menu_hint_look,
            R.string.menu_animation
        ),
        R.string.gestures to listOf(
            R.string.gesture_double_tap, R.string.gesture_swipe_down, R.string.gesture_pinch_in, R.string.lock_how,
            R.string.gestures_vibrate
        ),
        R.string.widgets_page to listOf(R.string.widget_precision),
        R.string.group_animations to listOf(
            R.string.disable_animations, R.string.drawer_opening, R.string.drawer_closing,
            R.string.home_page_transition, R.string.drawer_page_transition,
            R.string.search_window_animation,
            R.string.folder_animation,
            R.string.home_steps_back,
            R.string.returning_home
        ),
        R.string.launcher_settings to listOf(R.string.undo_offer, R.string.preview_auto_collapse),
        R.string.settings_section_backup to listOf(
            R.string.export_backup, R.string.auto_backups, R.string.backup_folder, R.string.import_backup,
            R.string.quick_start, R.string.reset_to_default
        ),
        R.string.about to listOf(R.string.about_whats_new, R.string.about_report_issue, R.string.about_license),
        R.string.labs to listOf(R.string.launcher_styles_use, R.string.screen_landscape_restart),
        R.string.home_list to listOf(R.string.list_grow, R.string.list_apps_layout, R.string.list_page_behavior),
        R.string.list_page_backgrounds to listOf(R.string.list_container_border),
        R.string.list_page_letters to listOf(R.string.list_letter_color),
        R.string.list_page_behavior to listOf(R.string.list_letter_scroll)
    )

    private fun index(texts: Map<String, String>): SettingsSearchIndex {
        fun text(id: Int) = texts.getValue(names.getValue(id))
        return SettingsSearchIndex(
            pages.flatMap { (page, titles) ->
                titles.flatMap(::rows).flatMap { row ->
                    (listOf(row.title) + row.searchTitles).map { title ->
                        val words = SettingsSearchIndex.wordsOf(row, title).joinToString(" ", transform = ::text)
                        val name = text(SettingsSearchIndex.nameOf(row, title))
                        SettingsSearchIndex.Entry(
                            page, row, text(page), name, haystack = "$name ${text(page)} $words"
                        )
                    }
                }
            }
        )
    }

    // The names of the rows a query leads to.
    private fun SettingsSearchIndex.rows(query: String): List<String> =
        search(query, LauncherPrefs()).map { names.getValue(it.entry.itemTitleRes) }.distinct()

    private fun assertEachFinds(index: SettingsSearchIndex, table: Map<Int, List<String>>) {
        val missed = table.flatMap { (row, typed) ->
            typed.filter { names.getValue(row) !in index.rows(it) }.map { "$it: ${names.getValue(row)}" }
        }
        assertEquals(emptyList(), missed)
    }

    private val englishWords: Map<Int, List<String>> = mapOf(
        R.string.surface_colors to listOf("opacity", "transparency", "blur", "dock opacity", "dock blur"),
        R.string.feed_card_colors to listOf("card opacity"),
        R.string.general_panels to listOf("opacity", "blur"),
        R.string.theme_mode to listOf("sunset"),
        R.string.desktop_grid to listOf("grid size", "icons per row", "between cells", "half cells", "subgrid"),
        R.string.wallpaper_scroll to listOf("wallpaper"),
        R.string.wallpaper_change to listOf("change wallpaper", "set wallpaper", "background picture"),
        R.string.home_tint to listOf("opacity", "blur"),
        R.string.hide_status_bar to listOf("full screen", "fullscreen", "notification bar"),
        R.string.page_indicator to listOf("page dots"),
        R.string.dock_columns to listOf("columns", "number of icons", "icons per row"),
        R.string.dock_overlay to listOf("dock on top"),
        R.string.dock_enabled to listOf("disable dock"),
        R.string.drawer_style to listOf("horizontal pages"),
        R.string.drawer_sort to listOf("most opened", "newest installed"),
        R.string.drawer_frequent_row to listOf("recent apps", "frequent apps", "suggested apps"),
        R.string.drawer_tabs_folders to listOf("new folder", "new tab", "tab", "folder", "category", "categories"),
        R.string.scroller_style to listOf("a-z", "alphabet", "alphabet list", "letter bar"),
        R.string.scroller_hide to listOf("hide scrollbar"),
        R.string.letter_place to listOf("jump to letter"),
        R.string.choose_private_apps to listOf("password", "fingerprint", "pin", "app lock"),
        R.string.search_web_provider to listOf("duckduckgo", "bing", "browser"),
        R.string.search_suggested_apps to listOf("suggestions"),
        R.string.search_recent_searches to listOf("search history", "history"),
        R.string.search_with_sites to listOf("wikipedia", "youtube"),
        R.string.search_bar_show to listOf("google bar", "google search bar", "remove search bar"),
        R.string.search_bar_chip_voice to listOf("microphone"),
        R.string.index_in_drawer to listOf("a-z", "alphabet"),
        R.string.feed_show to listOf("discover", "news", "minus one"),
        R.string.cards_media_title to listOf("music"),
        R.string.feed_calendar_title to listOf("agenda"),
        R.string.feed_contacts_title to listOf("favorites"),
        R.string.cards_add to listOf("widget"),
        R.string.folder_mode to listOf("immersive", "static", "folder position", "full screen folder"),
        R.string.folder_card_across to listOf("centered folder", "folder position"),
        R.string.folder_scroll to listOf("swipe folder pages"),
        R.string.folder_icon_apps to listOf(
            "folder icon style", "stack", "prioritize first icon", "layout", "content layout", "folder content",
            "arrangement"
        ),
        R.string.folder_app_size to listOf(
            "overspill", "overflow", "over the edge", "larger than the folder", "outside"
        ),
        R.string.folder_icon_plate to listOf("background", "plate", "transparent", "hide", "folder background"),
        R.string.folder_behind to listOf("behind open folder", "dim", "darken", "backdrop"),
        R.string.folder_behind_dim to listOf("darken", "dim", "behind the folder", "dim drawer folder"),
        R.string.folder_behind_blur to listOf("blur", "behind the folder", "blur drawer folder"),
        R.string.folder_own_styles_reset to listOf("one folder", "single folder"),
        R.string.show_labels to listOf("app names"),
        R.string.label_size to listOf("font size", "text size"),
        R.string.label_font to listOf("custom font"),
        R.string.label_color to listOf("text color"),
        R.string.icon_shape to listOf("round icons"),
        R.string.themed_icons to listOf("monochrome", "material you"),
        R.string.badge_outline_named to listOf("badge outline"),
        R.string.badge_number_color to listOf("badge number"),
        R.string.badges to listOf("notification count", "dots"),
        R.string.badge_pops to listOf("dots", "badge animation", "notification dot"),
        R.string.popup_menu_rows to listOf("context menu", "uninstall", "app info", "close app"),
        R.string.menu_hint to listOf("scroll", "more", "hint", "scrollbar", "overflow", "arrow"),
        R.string.menu_hint_look to listOf("scroll", "more", "hint", "scrollbar", "fade"),
        R.string.menu_animation to listOf("menu animation", "popup animation", "long-press", "cascade", "unroll"),
        R.string.gesture_double_tap to listOf(
            "sleep", "double tap to sleep", "turn off screen", "flashlight", "torch", "screenshot"
        ),
        R.string.gesture_swipe_down to listOf("notifications", "quick settings"),
        R.string.gesture_pinch_in to listOf("zoom"),
        R.string.gestures_vibrate to listOf("haptic", "haptic feedback", "vibration"),
        R.string.widget_precision to listOf("resize", "align"),
        R.string.disable_animations to listOf("disable animations"),
        R.string.drawer_opening to listOf(
            "drawer animation", "none", "instant", "no animation",
            "rows rise", "circle", "card from dock", "slide from side"
        ),
        R.string.drawer_closing to listOf("same as opening", "drop away", "into the dock", "fade out", "app drawer"),
        R.string.home_page_transition to listOf("wheel", "columns follow", "swap in place"),
        R.string.drawer_page_transition to listOf("wheel", "columns follow", "swap in place"),
        R.string.search_window_animation to listOf("search animation", "search opening", "expand"),
        R.string.folder_animation to listOf("folder opening", "close folder", "unfold", "fly out", "fan", "grow"),
        R.string.home_steps_back to listOf("steps back", "shrink", "zoom out", "dim"),
        R.string.returning_home to listOf("returning", "icons settle", "rows settle", "unlock", "close app"),
        R.string.export_backup to listOf("transfer", "save"),
        R.string.auto_backups to listOf("restore", "undo", "history"),
        R.string.backup_folder to listOf("sync", "cloud"),
        R.string.import_backup to listOf("restore", "nova", "transfer", "migrate"),
        R.string.quick_start to listOf("wizard", "setup"),
        R.string.reset_to_default to listOf("factory", "start over"),
        R.string.about_whats_new to listOf("changelog", "release notes"),
        R.string.about_report_issue to listOf("bug", "feedback"),
        R.string.launcher_styles_use to listOf("a-z", "alphabet"),
        R.string.redraw_icons to listOf("broken icons", "refresh icons")
    )

    @Test
    fun plainEnglishWordsFindTheirRows() = assertEachFinds(index(english), englishWords)

    private val norwegianWords: Map<Int, List<String>> = mapOf(
        R.string.surface_colors to listOf(
            "gjennomsiktig", "gjennomsiktighet", "opasitet", "uskarphet", "dokk uskarp", "blur", "transparent"
        ),
        R.string.theme_mode to listOf("solnedgang"),
        R.string.home_steps_back to listOf("trekker seg tilbake", "krympe", "mørkere"),
        R.string.returning_home to listOf("tilbake til startskjermen", "låse opp", "rader"),
        R.string.desktop_grid to listOf("ikoner per rad", "rutenettstørrelse"),
        R.string.wallpaper_scroll to listOf("bakgrunnsbilde", "wallpaper"),
        R.string.wallpaper_change to listOf("bytt bakgrunn", "velg bakgrunnsbilde", "change wallpaper"),
        R.string.hide_status_bar to listOf("statuslinje", "fullskjerm", "varslingsfelt"),
        R.string.nav_bar_buttons to listOf("navigasjonslinje"),
        R.string.page_indicator to listOf("prikker"),
        R.string.dock_columns to listOf("kolonner", "antall ikoner"),
        R.string.dock_overlay to listOf("vis oppå"),
        R.string.dock_enabled to listOf("skjul dokken", "deaktiver dokken"),
        R.string.drawer_sort to listOf("mest åpnet"),
        R.string.drawer_frequent_row to listOf("nylig", "nylige apper"),
        R.string.drawer_tabs_folders to listOf("ny mappe", "ny fane", "fane", "mappe", "kategori"),
        R.string.drawer_swipe_vibrate to listOf("vibrasjon", "vibrering"),
        R.string.scroller_style to listOf("a-å", "a-z", "alfabet", "bokstavrad"),
        R.string.scroller_hide to listOf("skjul rullefelt"),
        R.string.choose_private_apps to listOf("passord", "fingeravtrykk", "pinkode", "lås"),
        R.string.search_web_provider to listOf("nettleser", "duckduckgo"),
        R.string.search_suggested_apps to listOf("forslag"),
        R.string.search_recent_searches to listOf("søkehistorikk", "historikk"),
        R.string.search_bar_show to listOf("fjern søkefelt", "skjul søkefelt"),
        R.string.search_bar_chip_voice to listOf("mikrofon"),
        R.string.index_in_drawer to listOf("a-å", "alfabet", "bokstaver"),
        R.string.feed_show to listOf("nyheter", "discover"),
        R.string.cards_media_title to listOf("musikk"),
        R.string.feed_calendar_title to listOf("avtaler"),
        R.string.feed_contacts_title to listOf("favoritter"),
        R.string.cards_add to listOf("widget"),
        R.string.folder_mode to listOf("fullskjerm"),
        R.string.folder_card_across to listOf("midtstilt"),
        R.string.folder_icon_apps to listOf(
            "fremhev det første", "layout", "oppsett av innholdet", "mappeinnhold", "innhold i mappen"
        ),
        R.string.folder_app_size to listOf(
            "over kanten", "utenfor", "større enn mappen", "stikker ut", "overspill"
        ),
        R.string.folder_icon_plate to listOf("bakgrunn", "plate", "gjennomsiktig", "skjul"),
        R.string.folder_behind to listOf("bak åpen mappe"),
        R.string.folder_behind_dim to listOf("mørkere", "bak mappen"),
        R.string.folder_behind_blur to listOf("uskarphet", "bak mappen"),
        R.string.show_labels to listOf("navn", "appnavn"),
        R.string.label_size to listOf("skriftstørrelse", "tekststørrelse", "font size"),
        R.string.label_font to listOf("font", "skrifttype"),
        R.string.label_color to listOf("tekstfarge"),
        R.string.icon_size to listOf("større ikoner"),
        R.string.icon_shape to listOf("runde ikoner"),
        R.string.themed_icons to listOf("monokrom"),
        R.string.badges to listOf("prikk", "merke"),
        R.string.badge_pops to listOf("prikk", "merke", "animasjon", "varselprikker"),
        R.string.popup_menu_rows to listOf("langt trykk", "avinstaller"),
        R.string.menu_hint to listOf("rulle", "hint", "flere rader", "rullefelt"),
        R.string.menu_hint_look to listOf("rulle", "hint", "scroll"),
        R.string.menu_animation to listOf("menyanimasjon", "langt trykk", "rader"),
        R.string.gesture_double_tap to listOf("slå av skjermen", "lommelykt", "skjermbilde"),
        R.string.gesture_swipe_down to listOf("hurtiginnstillinger"),
        R.string.gestures_vibrate to listOf("vibrasjon", "vibrering"),
        R.string.widget_precision to listOf("widget", "widgets", "widgeter", "flytte", "størrelse"),
        R.string.disable_animations to listOf("deaktiver animasjoner"),
        R.string.drawer_opening to listOf(
            "ingen", "umiddelbart", "uten animasjon", "ingen animasjon",
            "rad for rad", "sirkel", "kort fra dokken", "skyv inn fra siden"
        ),
        R.string.drawer_closing to listOf("samme som åpning", "synk bort", "inn i dokken", "ton ut"),
        R.string.home_page_transition to listOf("hjul", "kolonne for kolonne", "bytt på stedet"),
        R.string.drawer_page_transition to listOf("hjul", "kolonne for kolonne", "bytt på stedet"),
        R.string.search_window_animation to listOf("animasjon søkevindu", "åpning søkevindu"),
        R.string.folder_animation to listOf("åpne mappe", "lukke mappe", "brettes ut", "flyr ut", "vifte"),
        R.string.export_backup to listOf("backup", "overfør"),
        R.string.auto_backups to listOf("backup", "gjenopprett", "restore"),
        R.string.import_backup to listOf("backup", "gjenopprett", "gjenoppretting", "nova"),
        R.string.about_whats_new to listOf("endringslogg"),
        R.string.about_report_issue to listOf("feil", "tilbakemelding"),
        R.string.launcher_styles_use to listOf("a-å", "alfabet"),
        R.string.redraw_icons to listOf("ødelagte ikoner")
    )

    @Test
    fun plainNorwegianWordsFindTheirRows() = assertEachFinds(index(norwegian), norwegianWords)

    // A row given a new name is still found by the one it had (OldNames), in
    // the language it had it in.
    @Test
    fun oldNamesFindTheirRows() = assertEachFinds(index(english), oldNames)

    @Test
    fun oldNorwegianNamesFindTheirRows() = assertEachFinds(index(norwegian), oldNorwegianNames)

    private val oldNames = mapOf(
        R.string.lock_home_layout to listOf("lock home", "lock home screen layout"),
        R.string.lock_how to listOf("screen lock method"),
        R.string.letter_place to listOf("position of the picked letter"),
        R.string.list_letter_scroll to listOf("scrolling between letters", "snap"),
        R.string.list_grow to listOf("favorites start from"),
        R.string.list_apps_layout to listOf("apps under each letter"),
        R.string.list_container_border to listOf("app container border"),
        R.string.list_letter_color to listOf("text color"),
        R.string.lock_drawer_order to listOf("lock drawer", "lock drawer order"),
        R.string.drop_overlap to listOf("allow overlap when placing", "allow placing items over widgets"),
        R.string.home_tint to listOf("colors and background"),
        R.string.status_dock_shade to listOf("status bar and dock shade", "show shadow"),
        R.string.home_room_sides to listOf("horizontal page padding"),
        R.string.home_room_ends to listOf("vertical page padding"),
        R.string.home_steps_back to listOf("home steps back"),
        R.string.drag_actions to listOf("drag drop targets"),
        R.string.previews_open to listOf("remember previews layout"),
        R.string.drawer_tabs_folders to listOf("drawer groups", "also show its apps in all", "put it in"),
        R.string.folder_card_side to listOf("window opens", "one row offset"),
        R.string.folder_card_across to listOf("across the screen"),
        R.string.folder_look_grow to listOf("grows from"),
        R.string.folder_behind to listOf("behind an open folder"),
        R.string.folder_behind_dim to listOf("darken behind the folder"),
        R.string.folder_behind_blur to listOf("blur behind the folder"),
        R.string.folder_icon_apps to listOf("folder preview", "apps in the folder icon"),
        R.string.folder_gap_side to listOf("horizontal padding"),
        R.string.folder_gap_ends to listOf("vertical padding"),
        R.string.index_apps_padding_h to listOf("horizontal padding"),
        R.string.index_apps_padding_v to listOf("vertical padding"),
        R.string.folder_own_styles_reset to listOf("reset all", "custom style"),
        R.string.scroller_height to listOf("scrollbar height"),
        R.string.scroller_width to listOf("scrollbar width"),
        R.string.home_infinite_scroll to listOf("infinite scroll", "infinite scroll on home"),
        R.string.search_with_sites to listOf("search provider chips"),
        R.string.index_in_drawer to listOf("index button in app drawer"),
        R.string.index_button_side to listOf("index button placement"),
        R.string.index_fixed_size to listOf("keep one size"),
        R.string.index_fill to listOf("apps start from"),
        R.string.index_apps_match to listOf("a letter's apps"),
        R.string.feed_show to listOf("show before the first page"),
        R.string.feed_open_every_page to listOf("left-edge swipe"),
        R.string.cards_own_style to listOf("custom style", "own style"),
        R.string.dock_infinite to listOf("infinite scroll in the dock"),
        R.string.dock_columns to listOf("dock slots"),
        R.string.widget_precision to listOf("widget precision"),
        R.string.dock_padding_side to listOf("horizontal padding", "side margin"),
        R.string.dock_remember_page to listOf("remember position"),
        R.string.drawer_infinite to listOf("infinite scroll in the drawer"),
        R.string.drawer_opening to listOf("transition animation"),
        R.string.drawer_close_on_launch to listOf("automatically close"),
        R.string.drawer_bg_dim to listOf("background dim"),
        R.string.drawer_remember_position to listOf("remember tab position"),
        R.string.drawer_sort_button to listOf("sort buttons"),
        R.string.drawer_tabs_swipe to listOf("isolate tabs"),
        R.string.letter_first to listOf("rows to put first"),
        R.string.letter_line to listOf("show separator after"),
        R.string.letters_room to listOf("keep the letters' space"),
        R.string.letters_marks to listOf("folder and private space icons"),
        R.string.dock_hide_on_launch to listOf("automatically close"),
        R.string.redraw_icons to listOf("clear icon cache"),
        R.string.backup_folder to listOf("copy to a folder"),
        R.string.screen_landscape_restart to listOf("landscape: start again"),
        R.string.undo_offer to listOf("undo bar", "undo bar after removing")
    )

    private val oldNorwegianNames = mapOf(
        R.string.widget_precision to listOf("modulpresisjon"),
        R.string.lock_home_layout to listOf("lås startskjermen"),
        R.string.lock_how to listOf("metode for skjermlås"),
        R.string.letter_place to listOf("plassering av valgt bokstav"),
        R.string.list_letter_scroll to listOf("rulling mellom bokstaver"),
        R.string.list_grow to listOf("favorittene begynner fra"),
        R.string.list_apps_layout to listOf("apper under hver bokstav"),
        R.string.list_page_behavior to listOf("listens oppførsel"),
        R.string.list_container_border to listOf("kantlinje for appbeholderen"),
        R.string.list_letter_color to listOf("tekstfarge"),
        R.string.lock_drawer_order to listOf("lås skuffen", "lås rekkefølgen i skuffen"),
        R.string.drop_overlap to listOf("tillat overlapp ved plassering", "tillat elementer oppå moduler"),
        R.string.home_tint to listOf("farger og bakgrunn"),
        R.string.status_dock_shade to listOf("toning bak statusfeltet og dokken"),
        R.string.home_room_sides to listOf("vannrett sideavstand"),
        R.string.home_room_ends to listOf("loddrett sideavstand"),
        R.string.home_steps_back to listOf("startskjermen trekker seg tilbake"),
        R.string.drag_actions to listOf("slippmål ved dra"),
        R.string.previews_open to listOf("husk visningen av sideoversikten"),
        R.string.drawer_tabs_folders to listOf("grupper i skuffen", "vis appene også i alle"),
        R.string.index_in_drawer to listOf("registerknapp i appskuffen"),
        R.string.search_with_sites to listOf("søkeknapper"),
        R.string.index_rows to listOf("rader"),
        R.string.index_fixed_size to listOf("behold én størrelse"),
        R.string.index_fill to listOf("appene begynner fra"),
        R.string.folder_card_side to listOf("vinduet åpnes"),
        R.string.folder_card_across to listOf("bortover skjermen"),
        R.string.folder_look_grow to listOf("vokser fra"),
        R.string.folder_behind to listOf("bak en åpen mappe"),
        R.string.folder_behind_dim to listOf("gjør mørkere bak mappen"),
        R.string.folder_behind_blur to listOf("uskarphet bak mappen"),
        R.string.folder_icon_apps to listOf("mappeforhåndsvisning", "appene i mappeikonet"),
        R.string.folder_gap_side to listOf("vannrett avstand"),
        R.string.folder_gap_ends to listOf("loddrett avstand"),
        R.string.index_apps_padding_h to listOf("vannrett avstand"),
        R.string.index_apps_padding_v to listOf("loddrett avstand"),
        R.string.folder_own_styles_reset to listOf("tilbakestill alle"),
        R.string.scroller_height to listOf("høyde på rullefeltet"),
        R.string.scroller_width to listOf("bredde på rullefeltet"),
        R.string.home_infinite_scroll to listOf("uendelig rulling", "infinite scroll"),
        R.string.feed_show to listOf("vis før den første siden"),
        R.string.feed_open_every_page to listOf("sveip fra venstre kant"),
        R.string.dock_infinite to listOf("uendelig rulling i dokken"),
        R.string.dock_columns to listOf("plasser i dokken"),
        R.string.dock_padding_side to listOf("vannrett avstand", "sidemarg"),
        R.string.dock_padding_top to listOf("avstand øverst"),
        R.string.dock_padding_bottom to listOf("avstand nederst"),
        R.string.dock_bg_padding_top to listOf("avstand øverst i bakgrunnen"),
        R.string.dock_bg_padding_bottom to listOf("avstand nederst i bakgrunnen"),
        R.string.dock_remember_page to listOf("husk posisjonen"),
        R.string.drawer_infinite to listOf("uendelig rulling i skuffen"),
        R.string.drawer_opening to listOf("overgangsanimasjon"),
        R.string.drawer_close_on_launch to listOf("lukk automatisk"),
        R.string.drawer_bg_dim to listOf("dempet bakgrunn"),
        R.string.drawer_remember_position to listOf("husk fanen"),
        R.string.drawer_tabs_swipe to listOf("lås fanene"),
        R.string.letter_first to listOf("rader som kommer først"),
        R.string.letters_room to listOf("behold plassen til bokstavene"),
        R.string.dock_hide_on_launch to listOf("lukk automatisk"),
        R.string.redraw_icons to listOf("tøm ikonbufferen"),
        R.string.backup_folder to listOf("kopier til en mappe"),
        R.string.screen_landscape_restart to listOf("liggende: start på nytt"),
        R.string.undo_offer to listOf("angre-felt", "angre-felt etter fjerning")
    )

    // Both places have a Darken and a Blur: a hit says whose it is, and with
    // a place typed it is that one, without the other place's.
    @Test
    fun theBarsBehindAFolderAreToldApartByTheirPlace() {
        fun SettingsSearchIndex.names(query: String) = search(query, LauncherPrefs()).map { it.entry.itemLabel }
        val en = index(english)
        val (home, drawer) = listOf("Darken on the home screen", "Darken in the app drawer")
        assertEquals(listOf(home, drawer), en.names("darken").filter { it == home || it == drawer })
        for ((query, own, other) in listOf(
            Triple("darken home", home, drawer),
            Triple("app drawer darken", drawer, home),
            Triple("blur app drawer", "Blur in the app drawer", "Blur on the home screen")
        )) {
            assertEquals(own, en.names(query).first(), query)
            assertFalse(other in en.names(query), query)
        }
        val nb = index(norwegian)
        assertEquals("Mørkere på startskjermen", nb.names("mørkere startskjerm").first())
        assertEquals("Uskarpt i appskuffen", nb.names("uskarpt skuffen").first())
    }

    // The undo switch moved from the Home screen page.
    @Test
    fun theUndoBarIsFoundOnLanguageAndApp() {
        val hit = index(english).search("undo bar", LauncherPrefs()).single()

        assertEquals(R.string.undo_offer, hit.entry.itemTitleRes)
        assertEquals("Language and app", hit.entry.sectionLabel)
    }

    // A word finds the few rows about it: the rest of a page stays out.
    @Test
    fun aWordFindsOnlyTheRowsAboutIt() {
        val inEnglish = index(english)
        assertEquals(listOf("label_size"), inEnglish.rows("font size"))
        assertEquals(listOf("choose_private_apps"), inEnglish.rows("password"))
        assertEquals(listOf("gesture_double_tap"), inEnglish.rows("turn off screen"))
        assertEquals(listOf("import_backup"), inEnglish.rows("nova"))
        assertEquals(
            setOf("surface_colors", "home_tint", "feed_card_colors", "general_panels"),
            inEnglish.rows("opacity").toSet()
        )

        val inNorwegian = index(norwegian)
        assertEquals(setOf("auto_backups", "import_backup"), inNorwegian.rows("gjenopprett").toSet())
        assertEquals(listOf("choose_private_apps"), inNorwegian.rows("passord"))
    }

    // By its own name, never put right to another word of the index.
    @Test
    fun everyArrangementOfAFoldersIconIsFoundByItsName() {
        for (texts in listOf(english, norwegian)) {
            val index = index(texts)
            val named = FolderArrangement.CHOICES.map { texts.getValue(names.getValue(EnumLabels.of(it))) }
            for (typed in named + named.map { it.lowercase().replace(Regex("[,()]"), "") } + "3x3") {
                val found = index.find(typed, LauncherPrefs())
                assertEquals(null, found.corrected, typed)
                assertTrue(found.hits.any { it.entry.itemTitleRes == R.string.folder_icon_apps }, typed)
            }
        }
    }

    // å is no a: "lås" was in every "Plassering".
    @Test
    fun lockInNorwegianIsNotInPlacement() {
        val found = index(norwegian).rows("lås")

        assertTrue("lock_home_layout" in found, "$found")
        assertEquals(emptyList(), found.filter { it in setOf("letter_place", "folder_place", "drop_overlap") })
    }

    // New folder and New tab are made on Drawer tabs and folders: one hit, its link.
    @Test
    fun aPageWithoutRowsIsFoundByWhatIsMadeOnIt() {
        val hit = index(english).search("new folder", LauncherPrefs()).single()

        assertEquals(R.string.drawer_tabs_folders, hit.entry.itemTitleRes)
        assertEquals("New folder", hit.entry.itemLabel)
        assertTrue(hit.leads)
    }

    // The words go by a row's title: a row given a new one would lose them
    // without a sign.
    @Test
    fun everyTitleWithWordsIsStillARowsTitle() {
        val sources = File(main, "java/com/supernova/launcher").walk()
            .filter { it.extension == "kt" && it.name !in setOf("SearchWords.kt", "OldNames.kt") }
            .joinToString("\n") { it.readText() }
        val used = Regex("""R\.string\.(\w+)""").findAll(sources).map { it.groupValues[1] }.toSet()

        assertEquals(emptyList(), SearchWords.titles.map(names::getValue).filter { it !in used })
    }
}
