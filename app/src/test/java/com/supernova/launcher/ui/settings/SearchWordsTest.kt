package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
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
            .findsInside(R.string.new_tab, R.string.new_folder_group)
        R.string.desktop_grid -> SettingItem.Row(title, onClick = {}).findsInside(R.string.icons_between_cells)
        R.string.widget_precision -> SettingItem.Row(title, onClick = {})
            .searchableBy(R.string.widget_precision_keywords)
        else -> SettingItem.Row(title, onClick = {})
    }

    private val pages: Map<Int, List<Int>> = mapOf(
        R.string.style_tab to listOf(R.string.theme_mode, R.string.general_panels, R.string.reset_colors),
        R.string.settings_section_home to listOf(
            R.string.desktop_grid, R.string.wallpaper_scroll, R.string.hide_status_bar, R.string.nav_bar_buttons,
            R.string.page_indicator, R.string.lock_home_layout, R.string.overlap_when_placing,
            R.string.home_infinite_scroll
        ),
        R.string.settings_section_dock to listOf(
            R.string.dock_enabled, R.string.dock_count, R.string.surface_colors, R.string.dock_rows,
            R.string.dock_infinite, R.string.dock_hide_on_launch
        ),
        R.string.settings_section_drawer to listOf(
            R.string.drawer_style, R.string.drawer_sort, R.string.drawer_frequent_row, R.string.drawer_tabs_folders,
            R.string.scroller_style, R.string.scroller_hide, R.string.letter_place, R.string.folder_place,
            R.string.drawer_swipe_vibrate, R.string.drawer_tab_bar, R.string.lock_drawer_order,
            R.string.drawer_infinite, R.string.scroller_height, R.string.scroller_width, R.string.drawer_close_on_launch
        ),
        R.string.hidden_private_apps to listOf(R.string.choose_hidden_apps, R.string.choose_private_apps),
        R.string.settings_section_search to listOf(
            R.string.search_web_provider, R.string.search_suggested_apps, R.string.search_recent_searches,
            R.string.search_chips
        ),
        R.string.desktop_search_bar to listOf(R.string.search_bar_show, R.string.search_bar_chip_voice),
        R.string.action_index_search to listOf(R.string.index_in_drawer),
        R.string.settings_section_feed to listOf(
            R.string.feed_enabled, R.string.cards_media_title, R.string.feed_calendar_title,
            R.string.feed_contacts_title, R.string.cards_add, R.string.feed_card_colors
        ),
        R.string.settings_section_folders to listOf(
            R.string.folder_mode, R.string.folder_card_across, R.string.folder_scroll, R.string.folder_preview_style,
            R.string.folder_own_styles_reset, R.string.folder_card_side
        ),
        R.string.settings_section_icons to listOf(
            R.string.icon_size, R.string.show_labels, R.string.label_size, R.string.label_font, R.string.label_color,
            R.string.icon_shape, R.string.themed_icons, R.string.badges, R.string.badge_text_color,
            R.string.badge_outline
        ),
        R.string.group_popup to listOf(R.string.popup_menu_rows, R.string.popup_arrow),
        R.string.gestures to listOf(
            R.string.gesture_double_tap, R.string.gesture_swipe_down, R.string.gesture_pinch_in, R.string.lock_method
        ),
        R.string.widgets_page to listOf(R.string.widget_precision, R.string.widget_overlap),
        R.string.group_animations to listOf(R.string.disable_animations, R.string.drawer_opening),
        R.string.settings_section_backup to listOf(
            R.string.export_backup, R.string.auto_backups, R.string.backup_folder, R.string.import_backup,
            R.string.quick_start, R.string.reset_to_default
        ),
        R.string.about to listOf(R.string.about_whats_new, R.string.about_report_issue, R.string.about_license),
        R.string.labs to listOf(R.string.launcher_styles_use, R.string.labs_clear_icon_cache)
    )

    private fun index(texts: Map<String, String>): SettingsSearchIndex {
        fun text(id: Int) = texts.getValue(names.getValue(id))
        return SettingsSearchIndex(
            pages.flatMap { (page, titles) ->
                titles.map(::row).flatMap { row ->
                    (listOf(row.title) + row.searchTitles).map { title ->
                        val words = SettingsSearchIndex.wordsOf(row, title).joinToString(" ", transform = ::text)
                        SettingsSearchIndex.Entry(
                            page, row, text(page), text(title), haystack = "${text(title)} ${text(page)} $words"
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
        R.string.hide_status_bar to listOf("full screen", "fullscreen", "notification bar"),
        R.string.page_indicator to listOf("page dots"),
        R.string.dock_count to listOf("columns", "number of icons", "icons per row"),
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
        R.string.search_chips to listOf("wikipedia", "youtube"),
        R.string.search_bar_show to listOf("google bar", "google search bar", "remove search bar"),
        R.string.search_bar_chip_voice to listOf("microphone"),
        R.string.index_in_drawer to listOf("a-z", "alphabet"),
        R.string.feed_enabled to listOf("discover", "news", "minus one"),
        R.string.cards_media_title to listOf("music"),
        R.string.feed_calendar_title to listOf("agenda"),
        R.string.feed_contacts_title to listOf("favorites"),
        R.string.cards_add to listOf("widget"),
        R.string.folder_mode to listOf("immersive", "static", "folder position", "full screen folder"),
        R.string.folder_card_across to listOf("centered folder", "folder position"),
        R.string.folder_scroll to listOf("swipe folder pages"),
        R.string.folder_preview_style to listOf("folder icon style", "stack"),
        R.string.folder_own_styles_reset to listOf("one folder", "single folder"),
        R.string.show_labels to listOf("app names"),
        R.string.label_size to listOf("font size", "text size"),
        R.string.label_font to listOf("custom font"),
        R.string.label_color to listOf("text color"),
        R.string.icon_shape to listOf("round icons"),
        R.string.themed_icons to listOf("monochrome", "material you"),
        R.string.badge_outline to listOf("badge outline"),
        R.string.badge_text_color to listOf("badge number"),
        R.string.badges to listOf("notification count", "dots"),
        R.string.popup_menu_rows to listOf("context menu", "uninstall", "app info", "close app"),
        R.string.gesture_double_tap to listOf(
            "sleep", "double tap to sleep", "turn off screen", "flashlight", "torch", "screenshot"
        ),
        R.string.gesture_swipe_down to listOf("notifications", "quick settings"),
        R.string.gesture_pinch_in to listOf("zoom"),
        R.string.widget_precision to listOf("resize", "align"),
        R.string.disable_animations to listOf("disable animations"),
        R.string.drawer_opening to listOf("drawer animation"),
        R.string.export_backup to listOf("transfer", "save"),
        R.string.auto_backups to listOf("restore", "undo", "history"),
        R.string.backup_folder to listOf("sync", "cloud"),
        R.string.import_backup to listOf("restore", "nova", "transfer", "migrate"),
        R.string.quick_start to listOf("wizard", "setup"),
        R.string.reset_to_default to listOf("factory", "start over"),
        R.string.about_whats_new to listOf("changelog", "release notes"),
        R.string.about_report_issue to listOf("bug", "feedback"),
        R.string.launcher_styles_use to listOf("a-z", "alphabet"),
        R.string.labs_clear_icon_cache to listOf("broken icons")
    )

    @Test
    fun plainEnglishWordsFindTheirRows() = assertEachFinds(index(english), englishWords)

    private val norwegianWords: Map<Int, List<String>> = mapOf(
        R.string.surface_colors to listOf(
            "gjennomsiktig", "gjennomsiktighet", "opasitet", "uskarphet", "dokk uskarp", "blur", "transparent"
        ),
        R.string.theme_mode to listOf("solnedgang"),
        R.string.desktop_grid to listOf("ikoner per rad", "rutenettstørrelse"),
        R.string.wallpaper_scroll to listOf("bakgrunnsbilde", "wallpaper"),
        R.string.hide_status_bar to listOf("statuslinje", "fullskjerm", "varslingsfelt"),
        R.string.nav_bar_buttons to listOf("navigasjonslinje"),
        R.string.page_indicator to listOf("prikker"),
        R.string.dock_count to listOf("kolonner", "antall ikoner"),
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
        R.string.feed_enabled to listOf("nyheter", "discover"),
        R.string.cards_media_title to listOf("musikk"),
        R.string.feed_calendar_title to listOf("avtaler"),
        R.string.feed_contacts_title to listOf("favoritter"),
        R.string.cards_add to listOf("widget"),
        R.string.folder_mode to listOf("fullskjerm"),
        R.string.folder_card_across to listOf("midtstilt"),
        R.string.show_labels to listOf("navn", "appnavn"),
        R.string.label_size to listOf("skriftstørrelse", "tekststørrelse", "font size"),
        R.string.label_font to listOf("font", "skrifttype"),
        R.string.label_color to listOf("tekstfarge"),
        R.string.icon_size to listOf("større ikoner"),
        R.string.icon_shape to listOf("runde ikoner"),
        R.string.themed_icons to listOf("monokrom"),
        R.string.badges to listOf("prikk", "merke"),
        R.string.popup_menu_rows to listOf("langt trykk", "avinstaller"),
        R.string.gesture_double_tap to listOf("slå av skjermen", "lommelykt", "skjermbilde"),
        R.string.gesture_swipe_down to listOf("hurtiginnstillinger"),
        R.string.widget_precision to listOf("widget", "widgets", "widgeter", "flytte", "størrelse"),
        R.string.disable_animations to listOf("deaktiver animasjoner"),
        R.string.export_backup to listOf("backup", "overfør"),
        R.string.auto_backups to listOf("backup", "gjenopprett", "restore"),
        R.string.import_backup to listOf("backup", "gjenopprett", "gjenoppretting", "nova"),
        R.string.about_whats_new to listOf("endringslogg"),
        R.string.about_report_issue to listOf("feil", "tilbakemelding"),
        R.string.launcher_styles_use to listOf("a-å", "alfabet"),
        R.string.labs_clear_icon_cache to listOf("ødelagte ikoner")
    )

    @Test
    fun plainNorwegianWordsFindTheirRows() = assertEachFinds(index(norwegian), norwegianWords)

    // A row given a new name is still found by the one it had (OldNames), in
    // the language it had it in.
    @Test
    fun oldNamesFindTheirRows() {
        assertEachFinds(
            index(english),
            mapOf(
                R.string.lock_home_layout to listOf("lock home", "lock home screen layout"),
                R.string.lock_drawer_order to listOf("lock drawer", "lock drawer order"),
                R.string.drawer_tabs_folders to listOf("drawer groups"),
                R.string.folder_card_side to listOf("window opens", "one row offset"),
                R.string.scroller_height to listOf("scrollbar height"),
                R.string.scroller_width to listOf("scrollbar width"),
                R.string.home_infinite_scroll to listOf("infinite scroll", "infinite scroll on home"),
                R.string.dock_infinite to listOf("infinite scroll in the dock"),
                R.string.drawer_infinite to listOf("infinite scroll in the drawer"),
                R.string.drawer_opening to listOf("transition animation"),
                R.string.drawer_close_on_launch to listOf("automatically close"),
                R.string.dock_hide_on_launch to listOf("automatically close")
            )
        )
        assertEachFinds(
            index(norwegian),
            mapOf(
                R.string.lock_home_layout to listOf("lås startskjermen"),
                R.string.lock_drawer_order to listOf("lås skuffen", "lås rekkefølgen i skuffen"),
                R.string.drawer_tabs_folders to listOf("grupper i skuffen"),
                R.string.index_in_drawer to listOf("registerknapp i appskuffen"),
                R.string.folder_card_side to listOf("vinduet åpnes"),
                R.string.scroller_height to listOf("høyde på rullefeltet"),
                R.string.scroller_width to listOf("bredde på rullefeltet"),
                R.string.home_infinite_scroll to listOf("uendelig rulling", "infinite scroll"),
                R.string.dock_infinite to listOf("uendelig rulling i dokken"),
                R.string.drawer_infinite to listOf("uendelig rulling i skuffen"),
                R.string.drawer_opening to listOf("overgangsanimasjon"),
                R.string.drawer_close_on_launch to listOf("lukk automatisk"),
                R.string.dock_hide_on_launch to listOf("lukk automatisk")
            )
        )
    }

    // A word finds the few rows about it: the rest of a page stays out.
    @Test
    fun aWordFindsOnlyTheRowsAboutIt() {
        val inEnglish = index(english)
        assertEquals(listOf("label_size"), inEnglish.rows("font size"))
        assertEquals(listOf("choose_private_apps"), inEnglish.rows("password"))
        assertEquals(listOf("gesture_double_tap"), inEnglish.rows("turn off screen"))
        assertEquals(listOf("import_backup"), inEnglish.rows("nova"))
        assertEquals(setOf("surface_colors", "feed_card_colors", "general_panels"), inEnglish.rows("opacity").toSet())

        val inNorwegian = index(norwegian)
        assertEquals(setOf("auto_backups", "import_backup"), inNorwegian.rows("gjenopprett").toSet())
        assertEquals(listOf("choose_private_apps"), inNorwegian.rows("passord"))
    }

    // å is no a: "lås" was in every "Plassering".
    @Test
    fun lockInNorwegianIsNotInPlacement() {
        val found = index(norwegian).rows("lås")

        assertTrue("lock_home_layout" in found, "$found")
        assertEquals(emptyList(), found.filter { it in setOf("letter_place", "folder_place", "overlap_when_placing") })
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
