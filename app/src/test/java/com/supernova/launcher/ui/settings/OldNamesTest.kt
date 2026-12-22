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
