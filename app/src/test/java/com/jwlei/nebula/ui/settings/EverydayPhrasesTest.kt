package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: what people type into the settings search for the sixty commonest
// tasks, and the row each has to show (the findability review of 27 December
// 2026, two phrases a task, and the words it asked for). Searched by the real
// code over SearchModel's copy of the pages, with a fresh install's settings.
// A phrase here is a promise: one that stops finding its row fails with what
// it found instead.
class EverydayPhrasesTest {

    private val english = SearchModel.index(SearchModel.english)
    private val norwegian = SearchModel.index(SearchModel.norwegian)

    // What the results list shows for a query before anything in it is
    // tapped: the pages it names, then each page's first rows (SearchGroups),
    // and the rows found by their description where there is nothing else.
    private fun SettingsSearchIndex.shown(query: String): List<SettingsSearchIndex.Hit> {
        val hits = find(query, LauncherPrefs()).hits
        val layout = SearchGroups.of(hits)
        return layout.leads + layout.pages.flatMap { it.shown(open = false) } +
            layout.mentions.takeIf { it.size == hits.size }.orEmpty()
    }

    // The place of the row among them, from 1, or 0 where it isn't shown.
    private fun SettingsSearchIndex.placeOf(row: Int, query: String): Int =
        shown(query).indexOfFirst { it.entry.itemTitleRes == row } + 1

    private fun SettingsSearchIndex.told(query: String): String =
        shown(query).take(FIRST_RESULTS).joinToString { it.entry.itemLabel }

    private infix fun Int.by(place: Int) = this to place

    // Each phrase with its row and the place it has to have, or better.
    private fun assertShown(index: SettingsSearchIndex, table: Map<String, Pair<Int, Int>>) {
        val late = table.mapNotNull { (query, wanted) ->
            val (row, place) = wanted
            val at = index.placeOf(row, query)
            val where = if (at == 0) "not shown" else "number $at"
            "\"$query\": ${SearchModel.names[row]} is $where, wanted by $place, in: ${index.told(query)}"
                .takeIf { at == 0 || at > place }
        }
        assertEquals(emptyList(), late)
    }

    private fun first(vararg phrases: Pair<String, Int>) = phrases.associate { (query, row) -> query to (row by 1) }

    // The first result is the row.
    private val firstResult: Map<String, Pair<Int, Int>> = first(
        "make icons bigger" to R.string.icon_size,
        "icon size" to R.string.icon_size,
        "more columns" to R.string.desktop_grid,
        "more rows" to R.string.desktop_grid,
        "home screen grid" to R.string.desktop_grid,
        "change wallpaper" to R.string.wallpaper_change,
        "add a widget" to R.string.how_add_widget,
        "change the icon pack" to R.string.icon_pack,
        "icon pack" to R.string.icon_pack,
        "remove the search bar" to R.string.search_bar_show,
        "hide search bar" to R.string.search_bar_show,
        "double tap to lock" to R.string.gesture_double_tap,
        "swipe down for notifications" to R.string.gesture_swipe_down,
        "notification panel" to R.string.gesture_swipe_down,
        "open notifications" to R.string.gesture_swipe_down,
        "black theme" to R.string.theme_mode,
        "notification dots" to R.string.badges,
        "badges" to R.string.group_badges,
        "change app icon" to R.string.how_app,
        "rename an app" to R.string.how_app,
        "themed icons" to R.string.themed_icons,
        "icon shape" to R.string.icon_shape,
        "square icons" to R.string.icon_shape,
        "more columns in the drawer" to R.string.drawer_grid,
        "drawer columns" to R.string.drawer_grid,
        "move the search bar to the bottom" to R.string.search_bar_place,
        "search bar position" to R.string.search_bar_place,
        "move search bar" to R.string.search_bar_place,
        "search bar closer to the dock" to R.string.home_room_between,
        "distance from dock" to R.string.home_room_between,
        "distance from top" to R.string.home_room_above_bar,
        "wider search bar" to R.string.bar_width,
        "narrower search bar" to R.string.bar_width,
        "dock width" to R.string.bar_width,
        "background side margin" to R.string.bar_width,
        "dock height" to R.string.search_bar_height,
        "taller dock" to R.string.search_bar_height,
        "space above apps" to R.string.drawer_room_top,
        "thinner search bar" to R.string.search_bar_height,
        "search bar height" to R.string.search_bar_height,
        "search bar thickness" to R.string.search_bar_height,
        "taller search bar" to R.string.search_bar_height,
        "remove google feed" to R.string.feed_show,
        "google discover" to R.string.feed_show,
        "lock the layout" to R.string.lock_home_layout,
        "lock app drawer" to R.string.lock_drawer_order,
        "stop icons moving" to R.string.lock_home_layout,
        "keep icons in place" to R.string.lock_home_layout,
        "back up my layout" to R.string.export_backup,
        "save my layout" to R.string.export_backup,
        "restore layout" to R.string.auto_backups,
        "sort apps" to R.string.drawer_sort,
        "sort by most used" to R.string.drawer_sort,
        "full screen folder" to R.string.folder_mode,
        "turn off animations" to R.string.play_animations,
        "transparent dock" to R.string.dock_bg_style,
        "dock transparency" to R.string.dock_bg_style,
        "hide the dock" to R.string.dock_enabled,
        "remove dock" to R.string.dock_enabled,
        "more apps in the dock" to R.string.dock_columns,
        "dock icons" to R.string.dock_columns,
        "expandable dock" to R.string.dock_expandable,
        "expand the dock" to R.string.dock_expandable,
        "swipe up on the dock" to R.string.dock_expandable,
        "transparent app drawer" to R.string.surface_colors,
        "resize an app icon" to R.string.how_icon_size,
        "make one icon bigger" to R.string.how_icon_size,
        "one icon bigger" to R.string.how_icon_size,
        // Label font and Label size are in the Icon labels card.
        "change the font" to R.string.label_font,
        "bigger text" to R.string.label_size,
        "home button" to R.string.home_press_action,
        "home key" to R.string.home_press_action,
        "add tabs" to R.string.drawer_tabs_folders,
        "add a tab" to R.string.drawer_tabs_folders,
        "new tab" to R.string.drawer_tabs_folders,
        "categories" to R.string.drawer_tabs_folders,
        "turn off smart folders" to R.string.smart_folders_tabs,
        "folders made by itself" to R.string.smart_folders_tabs,
        "lock apps with fingerprint" to R.string.choose_private_apps,
        "search engine" to R.string.search_web_provider,
        "accent color" to R.string.accent_color,
        "change colors" to R.string.launcher_palette,
        "stop keyboard opening" to R.string.drawer_auto_keyboard,
        "keyboard opens automatically" to R.string.drawer_auto_keyboard,
        "keep drawer open" to R.string.drawer_home_closes,
        "home button closes the drawer" to R.string.drawer_home_closes,
        "drawer stays open" to R.string.drawer_home_closes,
        "hide the status bar" to R.string.hide_status_bar,
        "wallpaper scrolling" to R.string.wallpaper_scroll,
        "scroll wallpaper" to R.string.wallpaper_scroll,
        "page transition" to R.string.home_page_transition,
        "swipe animation" to R.string.home_page_transition,
        "hide page dots" to R.string.page_indicator,
        "main page" to R.string.how_home_page,
        "default page" to R.string.how_home_page,
        "icon spacing" to R.string.desktop_grid,
        "widget size" to R.string.how_widget,
        "resize widget" to R.string.how_widget,
        "folder background" to R.string.folder_icon_plate,
        "app gesture" to R.string.how_gestures,
        "infinite scrolling" to R.string.home_infinite_scroll,
        "loop pages" to R.string.home_infinite_scroll,
        "rotate the home screen" to R.string.home_orientation,
        "default launcher" to R.string.default_launcher,
        "default home app" to R.string.default_launcher,
        "uninstall" to R.string.uninstall,
        "start over" to R.string.reset_to_default,
        "reset everything" to R.string.reset_to_default
    )

    @Test
    fun aPhraseForATaskFindsItsRowFirst() = assertShown(english, firstResult)

    // The row is among the first results, after what the comment names.
    private val amongTheFirst: Map<String, Pair<Int, Int>> = mapOf(
        // The page itself, and a switch whose name starts with Show.
        "hide an app" to (R.string.choose_hidden_apps by 3),
        "hide apps" to (R.string.choose_hidden_apps by 3),
        // Its page, and the App drawer page's lock and relock, which have both words.
        "app lock" to (R.string.choose_private_apps by 4),
        // The link to the Widgets page and the rows that start with the word.
        "widgets" to (R.string.how_add_widget by 5),
        // Every page's switch for its labels: the drawer dock's page comes first.
        "turn off labels" to (R.string.home_labels by 2),
        "hide app names" to (R.string.home_labels by 3),
        // How Nebula locks the screen, which has both words in its name.
        "lock screen" to (R.string.gesture_double_tap by 2),
        // Dark mode schedule, which starts with the words.
        "dark mode" to (R.string.theme_mode by 2),
        // Icon background: "background" holds "round".
        "round icons" to (R.string.icon_shape by 2),
        // The Feed page, and the link to its search bar.
        "turn off the feed" to (R.string.feed_show by 3),
        // The page of the name.
        // After the Space below dock of the home screen and of the drawer.
        "distance from bottom" to (R.string.home_room_below_bar by 3),
        "backup" to (R.string.export_backup by 2),
        "faster animations" to (R.string.animation_speed by 2),
        "long press menu" to (R.string.popup_menu_rows by 2),
        // Wallpaper dim, whose words say "background".
        "drawer background" to (R.string.surface_colors by 2),
        // Copy automatic backups to a folder, with both words in its name.
        "automatic folders" to (R.string.smart_folders_tabs by 2),
        // Rows of recent apps, and Search's Suggested apps.
        "remove recent apps from the drawer" to (R.string.drawer_favorites_row by 2),
        "suggested apps" to (R.string.drawer_favorites_row by 2),
        // Search's and Settings' own keyboard rows, on pages that come before.
        "keyboard" to (R.string.drawer_auto_keyboard by 3),
        // The two Folders rows named Space between icons.
        "space between icons" to (R.string.desktop_grid by 3),
        // Mark icons with swipe actions.
        "swipe on an icon" to (R.string.how_gestures by 2),
        // The drawer grid's Landscape.
        "landscape" to (R.string.home_orientation by 2),
        // The App drawer's rows that vibrate.
        "turn off vibration" to (R.string.gestures_vibrate by 3),
        "haptic feedback" to (R.string.gestures_vibrate by 2),
        // Home screen's rows about apps: Add new apps to Home has both words,
        // Let icons and widgets overlap one in an old name, and its page's.
        "home app" to (R.string.default_launcher by 5),
        // Reset all colors, and Reset folders with their own settings.
        "reset all" to (R.string.reset_to_default by 3),
        "change colors" to (R.string.accent_color by 2)
    )

    @Test
    fun aPhraseForATaskShowsItsRowAmongTheFirst() {
        assertShown(english, amongTheFirst)
        assertEquals(emptyList(), amongTheFirst.filterValues { (_, place) -> place > FIRST_RESULTS }.keys.toList())
    }

    // Known misses: a task said as a whole sentence, of which each word finds
    // rows on its own and all of them together none. Only the words that find
    // nothing, the fillers and the switches are left out of a sentence
    // (SearchPhrase.shorter), so these stay empty-handed. One that starts to
    // find its row belongs in a table above.
    private val knownMisses: Map<String, Int> = mapOf(
        "endless scrolling between pages" to R.string.home_infinite_scroll,
        "use another search engine" to R.string.search_web_provider,
        "bring it over from nova" to R.string.import_backup,
        "choose which page is the main one" to R.string.how_home_page,
        // No word for it: its words are landscape, portrait and rotate.
        "let the home screen turn sideways" to R.string.home_orientation,
        // Nothing in it names Smart folders.
        "get rid of the folders i didn't make" to R.string.smart_folders_tabs
    )

    @Test
    fun aKnownMissIsStillOne() {
        val found = knownMisses.filter { (query, row) -> english.placeOf(row, query) in 1..FIRST_RESULTS }

        assertEquals(emptyList(), found.keys.toList())
    }

    // The same tasks as a Norwegian would type them, for the words added in
    // Norwegian: each shows its row among the first results.
    private val inNorwegian: Map<String, Int> = mapOf(
        "skjul dokken" to R.string.dock_enabled,
        "fjern dokken" to R.string.dock_enabled,
        "flere kolonner" to R.string.desktop_grid,
        "avstand mellom ikoner" to R.string.desktop_grid,
        "flytt søkefeltet" to R.string.search_bar_place,
        "posisjon søkefelt" to R.string.search_bar_place,
        "google feed" to R.string.feed_show,
        "hold ikoner på plass" to R.string.lock_home_layout,
        "ta backup" to R.string.export_backup,
        "gjenopprett oppsettet" to R.string.auto_backups,
        "mest brukt" to R.string.drawer_sort,
        "flere apper i dokken" to R.string.dock_columns,
        "ikoner i dokken" to R.string.dock_columns,
        "tastaturet åpnes automatisk" to R.string.drawer_auto_keyboard,
        "varslingspanel" to R.string.gesture_swipe_down,
        "standard launcher" to R.string.default_launcher,
        "tilbakestill alt" to R.string.reset_to_default,
        "automatiske mapper" to R.string.smart_folders_tabs,
        "hjemknapp" to R.string.home_press_action,
        "legg til fane" to R.string.drawer_tabs_folders,
        "endre farger" to R.string.accent_color,
        "skjul etiketter" to R.string.home_labels,
        "slå av etiketter" to R.string.home_labels,
        "sveipeanimasjon" to R.string.home_page_transition,
        "uendelig rulling" to R.string.home_infinite_scroll,
        "varselmerker" to R.string.badges
    )

    @Test
    fun aNorwegianPhraseShowsItsRowAmongTheFirst() =
        assertShown(norwegian, inNorwegian.mapValues { (_, row) -> row by FIRST_RESULTS })

    // What "turn off labels" is shown for, and that it says so.
    @Test
    fun aSentenceThatOnlyDescriptionsHoldIsSearchedByItsShorterForm() {
        val asTyped = english.search("turn off labels", LauncherPrefs())
        val found = english.find("turn off labels", LauncherPrefs())

        assertEquals(emptyList(), asTyped.filterNot { it.byDescription }.map { it.entry.itemLabel })
        assertEquals("off labels", found.corrected)
        assertEquals(
            setOf(R.string.home_labels, R.string.dock_labels, R.string.drawer_labels, R.string.folder_labels),
            found.hits.filterNot { it.byDescription }.map { it.entry.itemTitleRes }.toSet()
        )
    }

    private companion object {
        // A page lists four rows before its "more", and five where that is all.
        const val FIRST_RESULTS = 5
    }
}
