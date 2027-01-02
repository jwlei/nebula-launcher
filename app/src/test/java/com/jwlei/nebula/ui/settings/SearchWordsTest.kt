package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.FolderArrangement
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.SurfaceId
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

    private fun row(title: Int): SettingItem = HowToRow.HowTo.entries.firstOrNull { it.title == title }
        ?.let { SettingItem.Row(title, onClick = {}).searchableBy(it.words) } ?: when (title) {
        R.string.drawer_tabs_folders -> SettingItem.SectionLink(title, icon = 0, onClick = {})
            .findsInside(
                R.string.drawer_opens_on, R.string.new_tab, R.string.new_folder_group,
                R.string.group_hide_in_all, R.string.all_hide_folder_apps, R.string.group_shown_in
            )
        R.string.surface_colors, R.string.feed_card_colors, R.string.general_panels ->
            SettingItem.StyleTarget(title, SurfaceId.DOCK, onClick = {}).findsInSheet(null)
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
            R.string.home_room_sides, R.string.home_room_top, R.string.home_room_bottom, R.string.drag_actions,
            R.string.arrangement, R.string.home_room_above_bar,
            R.string.home_room_between, R.string.home_room_below_dock, R.string.home_room_below_bar,
            R.string.home_labels,
            R.string.how_home_page, R.string.launcher_style
        ),
        R.string.edit_mode to listOf(R.string.previews_open),
        R.string.settings_section_dock to listOf(
            R.string.dock_enabled, R.string.dock_columns, R.string.surface_colors, R.string.dock_rows,
            R.string.dock_infinite, R.string.dock_remember_page, R.string.dock_padding_side, R.string.dock_overlay,
            R.string.dock_hide_on_launch, R.string.dock_padding_top, R.string.dock_padding_bottom,
            R.string.dock_row_gap, R.string.dock_labels,
            R.string.dock_expandable, R.string.dock_expanded_rows, R.string.dock_close_on_launch,
            R.string.dock_swipe_expands,
            R.string.dock_behind, R.string.bar_width, R.string.search_bar_height
        ),
        R.string.settings_section_drawer to listOf(
            R.string.drawer_style, R.string.drawer_sort, R.string.drawer_favorites_row, R.string.drawer_tabs_folders,
            R.string.scroller_style, R.string.scroller_hide, R.string.letter_place, R.string.folder_place,
            R.string.drawer_swipe_vibrate, R.string.arrangement, R.string.lock_drawer_order,
            R.string.drawer_infinite, R.string.scroller_height, R.string.scroller_width,
            R.string.drawer_close_on_launch, R.string.drawer_bg_dim, R.string.drawer_remember_position,
            R.string.drawer_sort_button, R.string.drawer_tabs_swipe, R.string.letter_first,
            R.string.letter_line, R.string.letters_room, R.string.letters_marks,
            R.string.home_room_sides, R.string.drawer_room_top, R.string.drawer_room_bottom, R.string.drawer_labels,
            R.string.drawer_work_tab, R.string.drawer_home_closes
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
            R.string.folder_behind_blur, R.string.how_folder
        ),
        R.string.settings_section_icons to listOf(
            R.string.icon_size, R.string.label_size, R.string.label_font, R.string.label_color,
            R.string.icon_shape, R.string.placed_icons, R.string.themed_icons,
            R.string.redraw_icons, R.string.icon_pack,
            R.string.how_app
        ),
        R.string.group_badges to listOf(
            R.string.badges, R.string.badge_number_color, R.string.badge_pops, R.string.badge_outline_named,
            R.string.new_app_dot
        ),
        R.string.group_popup to listOf(
            R.string.popup_menu_rows, R.string.popup_arrow, R.string.menu_hint, R.string.menu_hint_look,
            R.string.menu_animation
        ),
        R.string.gestures to listOf(
            R.string.gesture_double_tap, R.string.gesture_swipe_down, R.string.gesture_pinch_in, R.string.lock_how,
            R.string.gestures_vibrate, R.string.how_gestures
        ),
        R.string.widgets_page to listOf(
            R.string.widget_precision, R.string.how_widget, R.string.widget_stack_title, R.string.how_add_widget
        ),
        R.string.group_animations to listOf(
            R.string.use_animations, R.string.drawer_opening, R.string.drawer_closing,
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
        R.string.about to listOf(
            R.string.about_whats_new, R.string.dev_builds, R.string.about_feedback, R.string.about_license
        ),
        R.string.labs to listOf(R.string.launcher_styles_use, R.string.screen_landscape_restart),
        R.string.home_list to listOf(R.string.list_grow, R.string.list_apps_layout, R.string.list_page_behavior),
        R.string.list_page_backgrounds to listOf(R.string.list_container_border),
        R.string.list_page_letters to listOf(R.string.list_letter_color),
        R.string.list_page_behavior to listOf(R.string.list_letter_scroll)
    )

    private fun index(texts: Map<String, String>, pages: Map<Int, List<Int>> = this.pages): SettingsSearchIndex {
        fun text(id: Int) = texts.getValue(names.getValue(id))
        return SettingsSearchIndex(
            pages.flatMap { (page, titles) ->
                titles.flatMap(::rows).flatMap { row ->
                    (listOf(row.title) + row.searchTitles).map { title ->
                        val words = SettingsSearchIndex.wordsOf(row, title).joinToString(" ", transform = ::text)
                        val name = text(SettingsSearchIndex.nameOf(row, title))
                        SettingsSearchIndex.Entry(
                            page, row, text(page), name, haystack = "$name ${text(page)} $words"
                        ).apply { if (title != row.title) holder = text(SettingsSearchIndex.nameOf(row, row.title)) }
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
        R.string.surface_colors to listOf(
            "opacity", "transparency", "blur", "dock opacity", "dock blur", "gradient", "minimum contrast",
            "text color", "copy colors"
        ),
        R.string.feed_card_colors to listOf("card opacity"),
        R.string.general_panels to listOf("opacity", "blur"),
        R.string.theme_mode to listOf("sunset"),
        R.string.desktop_grid to listOf("grid size", "icons per row", "between cells", "half cells", "subgrid"),
        R.string.wallpaper_scroll to listOf("wallpaper"),
        R.string.wallpaper_change to listOf("change wallpaper", "set wallpaper", "background picture"),
        R.string.home_tint to listOf("opacity", "blur"),
        R.string.hide_status_bar to listOf(
            "full screen", "fullscreen", "notification bar", "status and navigation bars"
        ),
        R.string.page_indicator to listOf("page dots"),
        R.string.dock_columns to listOf("columns", "number of icons", "icons per row"),
        R.string.dock_overlay to listOf("dock on top"),
        R.string.dock_expandable to listOf("expandable dock", "foldable dock", "fold dock", "hidden rows"),
        R.string.dock_enabled to listOf("disable dock"),
        R.string.drawer_style to listOf("horizontal pages"),
        R.string.drawer_sort to listOf("most opened", "newest installed"),
        R.string.drawer_favorites_row to listOf("recent apps", "frequent apps", "suggested apps", "top row"),
        R.string.drawer_tabs_folders to listOf(
            "new folder", "new tab", "tab", "folder", "category", "categories",
            "also show its apps in all", "put it in"
        ),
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
        R.string.cards_own_style to listOf("custom style"),
        R.string.cards_media_title to listOf("music"),
        R.string.feed_calendar_title to listOf("agenda"),
        R.string.feed_contacts_title to listOf("favorites"),
        R.string.cards_add to listOf("widget"),
        R.string.folder_mode to listOf("immersive", "static", "folder position", "full screen folder"),
        R.string.folder_card_across to listOf("centered folder", "folder position"),
        R.string.folder_scroll to listOf("swipe folder pages"),
        R.string.folder_icon_apps to listOf(
            "folder icon style", "stack", "prioritize first icon", "layout", "content layout", "folder content",
            "arrangement", "apps in the folder icon"
        ),
        R.string.folder_app_size to listOf(
            "overspill", "overflow", "over the edge", "larger than the folder", "outside"
        ),
        R.string.folder_icon_plate to listOf("background", "plate", "transparent", "hide", "folder background"),
        R.string.folder_behind to listOf("behind open folder", "dim", "darken", "backdrop"),
        R.string.folder_behind_dim to listOf("darken", "dim", "behind the folder", "dim drawer folder"),
        R.string.folder_behind_blur to listOf("blur", "behind the folder", "blur drawer folder"),
        R.string.folder_own_styles_reset to listOf("one folder", "single folder"),
        R.string.home_labels to listOf("app names", "hide labels", "no labels"),
        // Every page's switch for its labels has the words, not the home screen's alone.
        R.string.dock_labels to listOf("hide dock labels", "dock app names"),
        R.string.drawer_labels to listOf("hide names", "text under icons"),
        R.string.label_size to listOf("font size", "text size"),
        R.string.label_font to listOf("custom font"),
        R.string.label_color to listOf("text color"),
        R.string.icon_shape to listOf("round icons"),
        R.string.placed_icons to listOf("dock icons", "folder icons"),
        R.string.themed_icons to listOf("monochrome", "material you"),
        R.string.badge_outline_named to listOf("badge outline"),
        R.string.badge_number_color to listOf("badge number"),
        R.string.badges to listOf("notification count", "dots"),
        R.string.badge_pops to listOf("dots", "badge animation", "notification dot"),
        R.string.popup_menu_rows to listOf(
            "context menu", "uninstall", "app info", "close app", "notifications in the long-press menu"
        ),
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
        R.string.use_animations to listOf("disable animations"),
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
        R.string.reset_to_default to listOf("factory", "start over", "reset everything"),
        R.string.about_whats_new to listOf("changelog", "release notes"),
        R.string.dev_builds to listOf("beta", "test build", "obtainium"),
        R.string.about_feedback to listOf("bug", "feedback", "report an issue", "suggest", "feature request"),
        R.string.launcher_styles_use to listOf(
            "a-z", "alphabet", "list", "index", "launcher style", "home screen style"
        ),
        R.string.launcher_style to listOf("list", "index", "launcher style", "home screen style"),
        R.string.redraw_icons to listOf("broken icons", "refresh icons"),
        R.string.list_container_border to listOf("app container border"),
        // Set on the home screen, not here (HowToRow).
        R.string.how_app to listOf("change icon", "icon picker", "rename app"),
        R.string.how_gestures to listOf("swipe on icon", "app gesture"),
        R.string.how_widget to listOf(
            "resize widget", "bigger widget", "widget style", "photo frame", "fine positioning"
        ),
        R.string.widget_stack_title to listOf("widget stack", "stack widgets"),
        R.string.how_add_widget to listOf("clock", "add widget", "at a glance"),
        R.string.how_folder to listOf("one folder", "folder style"),
        R.string.how_home_page to listOf("home page", "default page")
    )

    @Test
    fun plainEnglishWordsFindTheirRows() = assertEachFinds(index(english), englishWords)

    private val norwegianWords: Map<Int, List<String>> = mapOf(
        R.string.surface_colors to listOf(
            "gjennomsiktig", "gjennomsiktighet", "opasitet", "uskarphet", "dokk uskarp", "blur", "transparent",
            "tekstfarge", "minste kontrast"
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
        R.string.dock_padding_top to listOf("avstand øverst"),
        R.string.dock_padding_bottom to listOf("avstand nederst"),
        R.string.drawer_sort to listOf("mest åpnet"),
        R.string.drawer_favorites_row to listOf("nylig", "nylige apper"),
        R.string.drawer_tabs_folders to listOf(
            "ny mappe", "ny fane", "fane", "mappe", "kategori", "vis appene også i alle"
        ),
        R.string.drawer_swipe_vibrate to listOf("vibrasjon", "vibrering"),
        R.string.scroller_style to listOf("a-å", "a-z", "alfabet", "bokstavrad"),
        R.string.scroller_hide to listOf("skjul rullefelt"),
        R.string.choose_private_apps to listOf("passord", "fingeravtrykk", "pinkode", "lås"),
        R.string.search_web_provider to listOf("nettleser", "duckduckgo"),
        R.string.search_suggested_apps to listOf("forslag"),
        R.string.search_recent_searches to listOf("søkehistorikk", "historikk"),
        R.string.search_bar_show to listOf("fjern søkefelt", "skjul søkefelt"),
        R.string.search_bar_chip_voice to listOf("mikrofon"),
        R.string.index_in_drawer to listOf("a-å", "alfabet", "bokstaver", "registerknapp i appskuffen"),
        R.string.feed_show to listOf("nyheter", "discover"),
        R.string.cards_media_title to listOf("musikk"),
        R.string.feed_calendar_title to listOf("avtaler"),
        R.string.feed_contacts_title to listOf("favoritter"),
        R.string.cards_add to listOf("widget"),
        R.string.folder_mode to listOf("fullskjerm"),
        R.string.folder_card_across to listOf("midtstilt"),
        R.string.folder_icon_apps to listOf(
            "fremhev det første", "layout", "oppsett av innholdet", "mappeinnhold", "innhold i mappen",
            "appene i mappeikonet"
        ),
        R.string.folder_app_size to listOf(
            "over kanten", "utenfor", "større enn mappen", "stikker ut", "overspill"
        ),
        R.string.folder_icon_plate to listOf("bakgrunn", "plate", "gjennomsiktig", "skjul"),
        R.string.folder_behind to listOf("bak åpen mappe"),
        R.string.folder_behind_dim to listOf("mørkere", "bak mappen"),
        R.string.folder_behind_blur to listOf("uskarphet", "bak mappen"),
        R.string.home_labels to listOf("navn", "appnavn"),
        R.string.label_size to listOf("skriftstørrelse", "tekststørrelse", "font size"),
        R.string.label_font to listOf("font", "skrifttype"),
        R.string.label_color to listOf("tekstfarge"),
        R.string.icon_size to listOf("større ikoner"),
        R.string.icon_shape to listOf("runde ikoner"),
        R.string.placed_icons to listOf("dokkikoner", "mappeikoner"),
        R.string.themed_icons to listOf("monokrom"),
        R.string.badges to listOf("prikk", "merke"),
        R.string.badge_pops to listOf("prikk", "merke", "animasjon", "varselprikker"),
        R.string.popup_menu_rows to listOf("langt trykk", "avinstaller", "varsler i hurtigmenyen"),
        R.string.menu_hint to listOf("rulle", "hint", "flere rader", "rullefelt"),
        R.string.menu_hint_look to listOf("rulle", "hint", "scroll"),
        R.string.menu_animation to listOf("menyanimasjon", "langt trykk", "rader"),
        R.string.gesture_double_tap to listOf("slå av skjermen", "lommelykt", "skjermbilde"),
        R.string.gesture_swipe_down to listOf("hurtiginnstillinger"),
        R.string.gestures_vibrate to listOf("vibrasjon", "vibrering"),
        R.string.widget_precision to listOf("widget", "widgets", "widgeter", "flytte", "størrelse"),
        R.string.use_animations to listOf("deaktiver animasjoner"),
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
        R.string.about_feedback to listOf("feil", "tilbakemelding", "forslag"),
        R.string.launcher_styles_use to listOf("a-å", "alfabet", "liste", "forbokstav", "startskjermstil"),
        R.string.redraw_icons to listOf("ødelagte ikoner"),
        R.string.list_page_behavior to listOf("listens oppførsel"),
        R.string.list_container_border to listOf("kantlinje for appbeholderen")
    )

    @Test
    fun plainNorwegianWordsFindTheirRows() = assertEachFinds(index(norwegian), norwegianWords)

    // A row given a new name is still found by each one it had (OldNames), in
    // the language it had it in. A text with several has them after commas.
    @Test
    fun everyOldNameFindsItsRow() = assertOldNamesFind(english)

    @Test
    fun everyOldNorwegianNameFindsItsRow() = assertOldNamesFind(norwegian)

    private fun assertOldNamesFind(texts: Map<String, String>) {
        val index = oldNamesIndex(texts)
        val missed = OldNames.titles.flatMap { title ->
            val old = names.getValue(requireNotNull(OldNames.of(title)))
            texts.getValue(old).split(", ").filter { it.isBlank() || names.getValue(title) !in index.rows(it) }
                .map { "$old, \"$it\": ${names.getValue(title)}" }
        }
        assertEquals(emptyList(), missed)
    }

    private fun oldNamesIndex(texts: Map<String, String>) =
        index(texts, mapOf(R.string.about to OldNames.titles.toList()))

    // A row that lost its old name leaves the name's text behind, read by nothing.
    @Test
    fun noOldNameIsLeftWithoutItsRow() {
        val read = OldNames.titles.map { names.getValue(requireNotNull(OldNames.of(it))) }.toSet() + usedInCode

        assertEquals(emptyList(), english.keys.filter { it.startsWith("was_") && it !in read })
    }

    // The old names whose text something else reads too, another row or
    // Supernova: losing one of these leaves no text behind.
    @Test
    fun aRowThatSharesItsOldNamesTextKeepsIt() = assertEachFinds(
        oldNamesIndex(english),
        mapOf(
            R.string.launcher_palette to listOf("color palette"),
            R.string.lock_how to listOf("screen lock method"),
            R.string.list_container_border to listOf("app container"),
            R.string.folder_icon_apps to listOf("folder preview"),
            R.string.folder_gap_side to listOf("horizontal padding"),
            R.string.folder_gap_ends to listOf("vertical padding"),
            R.string.index_apps_padding_h to listOf("horizontal padding"),
            R.string.index_apps_padding_v to listOf("vertical padding"),
            R.string.cards_own_style to listOf("own style"),
            R.string.drawer_sort_button to listOf("sort buttons"),
            R.string.drawer_tabs_swipe to listOf("isolate tabs"),
            R.string.redraw_icons to listOf("clear icon cache"),
            R.string.undo_offer to listOf("undo bar", "undo bar after removing")
        )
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

    // What is in the colour sheet is found by the name it has there, on the
    // page whose sheet it is.
    @Test
    fun theColorSheetIsFoundByWhatIsInIt() {
        val index = index(english)
        val inSheet = listOf("gradient" to "Gradient", "dock opacity" to "Opacity", "contrast" to "Minimum contrast")
        for ((typed, name) in inSheet) {
            val hit = index.search(typed, LauncherPrefs()).single { it.entry.sectionLabel == "Dock" }
            assertEquals(name, hit.entry.itemLabel, typed)
            assertEquals(R.string.surface_colors, hit.entry.itemTitleRes, typed)
            assertFalse(hit.leads, typed)
        }
    }

    // A task typed as a sentence: what no setting says is left out, and the
    // rest finds the row, by the query the results are said to be for.
    @Test
    fun aSentenceFindsItsRowByTheWordsThatNameIt() {
        val sentences = listOf(
            Triple("change font", "font", R.string.label_font),
            Triple("make icons bigger", "icons bigger", R.string.icon_size),
            Triple("turn off feed", "feed", R.string.feed_show),
            Triple("work profile", "work", R.string.drawer_work_tab),
            Triple("change icon pack", "icon pack", R.string.icon_pack),
            Triple("how do I change the font", "font", R.string.label_font)
        )
        assertSentencesFind(index(english), sentences)
        assertSentencesFind(
            index(norwegian),
            listOf(
                Triple("endre skrifttype", "skrifttype", R.string.label_font),
                Triple("gjør ikonene større", "større", R.string.icon_size),
                Triple("bytt ikonpakke", "ikonpakke", R.string.icon_pack)
            )
        )
    }

    private fun assertSentencesFind(index: SettingsSearchIndex, sentences: List<Triple<String, String, Int>>) {
        for ((typed, shownFor, row) in sentences) {
            assertEquals(emptyList(), index.rows(typed), "$typed finds something as it is")
            val found = index.find(typed, LauncherPrefs())
            assertEquals(shownFor, found.corrected, typed)
            assertTrue(found.hits.any { it.entry.itemTitleRes == row }, typed)
        }
    }

    // What finds something as typed finds the same, in the same order.
    @Test
    fun aQueryThatFindsARowIsNotShortened() {
        for ((texts, table) in listOf(english to englishWords, norwegian to norwegianWords)) {
            val index = index(texts)
            for (typed in table.values.flatten() + "turn off animations") {
                val found = index.find(typed, LauncherPrefs())
                assertEquals(null, found.corrected, typed)
                assertEquals(
                    index.search(typed, LauncherPrefs()).map { it.entry }, found.hits.map { it.entry }, typed
                )
            }
        }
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

    // It stands on the Home screen page and goes for both docks.
    @Test
    fun overlappingIsFoundByTheDocksToo() {
        for (texts in listOf(english, norwegian)) {
            val index = index(texts)
            val name = texts.getValue("drop_overlap").substringBefore(' ')
            for (dock in listOf("settings_section_dock", "drawer_dock").map(texts::getValue)) {
                assertTrue("drop_overlap" in index.rows("$name $dock"), "$name $dock")
                assertTrue("drop_overlap" in index.rows(dock), dock)
            }
        }
    }

    // New folder and New tab are made on Manage tabs and folders: one hit, its link.
    @Test
    fun aPageWithoutRowsIsFoundByWhatIsMadeOnIt() {
        val hit = index(english).search("new folder", LauncherPrefs()).single()

        assertEquals(R.string.drawer_tabs_folders, hit.entry.itemTitleRes)
        assertEquals("New folder", hit.entry.itemLabel)
        assertTrue(hit.leads)
    }

    // A switch on that page whose name only holds the words doesn't go before
    // the page they name.
    @Test
    fun aSwitchOnALinkedPageLeadsOnlyByItsWholeName() {
        val hits = index(english).search("hide apps", LauncherPrefs())

        assertFalse(hits.first { it.entry.itemTitleRes == R.string.drawer_tabs_folders }.leads)
    }

    // The words, and the old names, go by a row's title: a row given a new one
    // would lose them without a sign.
    @Test
    fun everyTitleWithWordsIsStillARowsTitle() {
        val titles = (SearchWords.titles + OldNames.titles).map(names::getValue)

        assertEquals(emptyList(), titles.filter { it !in usedInCode })
    }

    // The texts the app reads, but for those that are only searched for.
    private val usedInCode: Set<String> by lazy {
        val sources = File(main, "java/com/jwlei/nebula").walk()
            .filter { it.extension == "kt" && it.name !in setOf("SearchWords.kt", "OldNames.kt") }
            .joinToString("\n") { it.readText() }
        Regex("""R\.string\.(\w+)""").findAll(sources).map { it.groupValues[1] }.toSet()
    }
}
