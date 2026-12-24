package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// K2: a renamed row is still found by what it was called.
class OldNamesTest {

    @Test
    fun aRenamedRowKeepsItsOldName() {
        assertEquals(R.string.was_old_style_icons, OldNames.of(R.string.old_style_icons))
        assertEquals(R.string.was_launcher_palette, OldNames.of(R.string.launcher_palette))
        assertEquals(R.string.was_status_dock_shade, OldNames.of(R.string.status_dock_shade))
        assertEquals(R.string.was_search_suggested_apps, OldNames.of(R.string.search_suggested_apps))
        assertNull(OldNames.of(R.string.themed_icons))
    }

    @Test
    fun theIconAndLongPressMenuRowsKeepTheirOldNames() {
        assertEquals(R.string.was_home_labels, OldNames.of(R.string.home_labels))
        assertEquals(R.string.was_label_shadow_color, OldNames.of(R.string.label_shadow_color))
        assertEquals(R.string.was_text_shadow_strength, OldNames.of(R.string.text_shadow_strength))
        assertEquals(R.string.was_themed_icons_all, OldNames.of(R.string.themed_icons_all))
        assertEquals(R.string.was_themed_icon_colors, OldNames.of(R.string.themed_icon_colors))
        assertEquals(R.string.was_themed_icon_plate, OldNames.of(R.string.themed_icon_plate))
        assertEquals(R.string.was_badge_number_color, OldNames.of(R.string.badge_number_color))
        assertEquals(R.string.was_badge_outline, OldNames.of(R.string.badge_outline_named))
        assertEquals(R.string.was_popup_shape, OldNames.of(R.string.popup_shape))
    }

    // The drawer's scrollbar and folders by what they were called before its
    // lists by letter.
    @Test
    fun theDrawersScrollbarAndFoldersKeepTheirOldNames() {
        assertEquals(R.string.was_drawer_scrollbar, OldNames.of(R.string.drawer_scrollbar))
        assertEquals(R.string.was_scroller_hide, OldNames.of(R.string.scroller_hide))
        assertEquals(R.string.was_folder_place, OldNames.of(R.string.folder_place))
        // The A-Z list's page has the letters alone, under the name they had.
        assertEquals(R.string.was_letters_hide, OldNames.of(R.string.letters_hide))
    }

    // Swipe between tabs is the old switch the other way round, and Sort
    // button says how many there are: both by Supernova's own texts.
    @Test
    fun theDrawersOtherRowsKeepTheirOldNames() {
        assertEquals(R.string.drawer_isolate_tabs, OldNames.of(R.string.drawer_tabs_swipe))
        assertEquals(R.string.drawer_sort_buttons, OldNames.of(R.string.drawer_sort_button))
        assertEquals(R.string.was_drawer_remember_position, OldNames.of(R.string.drawer_remember_position))
        assertEquals(R.string.was_drawer_bg_dim, OldNames.of(R.string.drawer_bg_dim))
        assertEquals(R.string.was_letter_first, OldNames.of(R.string.letter_first))
        assertEquals(R.string.was_letter_line, OldNames.of(R.string.letter_line))
        assertEquals(R.string.was_letters_room, OldNames.of(R.string.letters_room))
        assertEquals(R.string.was_letters_marks, OldNames.of(R.string.letters_marks))
    }

    @Test
    fun theWidgetsStepKeepsItsOldName() {
        assertEquals(R.string.was_widget_precision, OldNames.of(R.string.widget_precision))
    }

    // By Supernova's own name for it, which every language has.
    @Test
    fun theUndoSwitchKeepsItsOldName() {
        assertEquals(R.string.undo_remove, OldNames.of(R.string.undo_offer))
    }

    // The letters' width has one name on both of its pages, and each keeps
    // the one it had there. By their texts: SearchWordsTest.
    @Test
    fun theLettersWidthKeepsTheNameItHadOnEachPage() {
        assertEquals(R.string.was_scroller_width, OldNames.of(R.string.scroller_width))
        assertEquals(R.string.was_list_letters_width, OldNames.of(R.string.list_letters_width))
    }

    // A row's own words and an old name both count: each call adds.
    @Test
    fun searchWordsAddUp() {
        val row = SettingItem.Toggle(R.string.themed_icons, get = { false }, set = {})
            .searchableBy(R.string.glass_keywords).searchableBy(R.string.index_place_keywords)

        assertEquals(listOf(R.string.glass_keywords, R.string.index_place_keywords), row.keywords)
    }

    // K1: a dialog's settings are found by their own names, at its row.
    @Test
    fun aDialogsSettingsAreFoundAtItsRow() {
        val row = SettingItem.Row(R.string.folder_icon_appearance, onClick = {})
            .findsInside(R.string.folder_icon_shape, R.string.folder_plate_color)

        assertEquals(listOf(R.string.folder_icon_shape, R.string.folder_plate_color), row.searchTitles)
    }
}
