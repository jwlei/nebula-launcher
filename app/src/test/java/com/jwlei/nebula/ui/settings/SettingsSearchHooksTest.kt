package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Nebula: the small rules around the settings search and the rows it lists
// (ChangedPage, SearchOpens, SameAsTitles, SurfaceRows.followedLabel), and the
// words a row gives it.
class SettingsSearchHooksTest {

    @Test
    fun theChangedListIsASearchWithNothingTyped() {
        assertTrue(ChangedPage.shows(searchActive = true, query = ""))
        assertTrue(ChangedPage.shows(searchActive = true, query = null))
        assertFalse(ChangedPage.shows(searchActive = true, query = "dock"))
        assertFalse(ChangedPage.shows(searchActive = false, query = ""))
    }

    @Test
    fun theChangedListIsShownAsAPageOnlyOverTheMainLists() {
        assertTrue(ChangedPage.asPage(searchActive = true, query = "", inSection = false))
        assertFalse(ChangedPage.asPage(searchActive = true, query = "", inSection = true))
        assertFalse(ChangedPage.asPage(searchActive = true, query = "dock", inSection = false))
        assertFalse(ChangedPage.asPage(searchActive = false, query = null, inSection = false))
    }

    @Test
    fun themeOpenedFromItsRowIsShownAsAPageAndTheTabShowsItAsATab() {
        assertEquals(R.string.style_tab, ChangedPage.pageTitle(changed = false, themeFromRow = true))
        assertEquals(R.string.changed_settings, ChangedPage.pageTitle(changed = true, themeFromRow = true))
        assertNull(ChangedPage.pageTitle(changed = false, themeFromRow = false))
    }

    // Backup and About had a More menu that could only say there was nothing to reset.
    @Test
    fun onlyAPageWithSomethingToResetHasTheMenu() {
        val link = SettingItem.Row(R.string.export_backup, onClick = {})
        val switch = SettingItem.Toggle(R.string.labs_big_grid, get = { it.labs.labsBigGrid }, set = {})

        assertTrue(ChangedPage.canReset(SettingsSection(R.string.labs, listOf(link, switch)), item = null))
        assertFalse(ChangedPage.canReset(SettingsSection(R.string.settings_section_backup, listOf(link)), item = null))
        assertFalse(ChangedPage.canReset(SettingsSection(R.string.drawer_tabs_folders, emptyList()), item = null))
        assertFalse(ChangedPage.canReset(null, item = null))
    }

    @Test
    fun aHitOnAPickersRowOpensThePicker() {
        var opened = false
        val choose = SettingItem.Row(R.string.choose_private_apps, onClick = { opened = true })

        SearchOpens.pickerOf(choose)?.invoke()

        assertTrue(opened)
        assertNull(SearchOpens.pickerOf(SettingItem.Row(R.string.export_backup, onClick = {})))
        assertNull(SearchOpens.pickerOf(null))
    }

    // Relock automatically, in the menu of a lock's button.
    @Test
    fun aSettingKeptInAPlaceOfItsOwnIsListedButNotOnItsPage() {
        var opened = false
        val relock = SettingItem.Toggle(
            R.string.desktop_auto_relock, get = { it.home.desktopAutoRelock }, set = {}
        ).keptAt { opened = true }

        SearchOpens.placeOf(relock)?.invoke()

        assertTrue(opened)
        assertFalse(relock.shownIn(LauncherPrefs()))
        assertTrue(relock.worksIn(LauncherPrefs()))
        assertNull(SearchOpens.placeOf(SettingItem.Row(R.string.export_backup, onClick = {})))
    }

    @Test
    fun theHoldHintComesWithALockUntilTheMenuWasOpened() {
        assertTrue(LockHoldHint.due(locked = true, learned = false))
        assertFalse(LockHoldHint.due(locked = false, learned = false))
        assertFalse(LockHoldHint.due(locked = true, learned = true))
    }

    @Test
    fun eachSameLookAsRowHasATitleOfItsOwn() {
        val surfaces = listOf(
            SurfaceId.DOCK, SurfaceId.DRAWER, SurfaceId.DRAWER_DOCK, SurfaceId.FOLDER, SurfaceId.POPUP,
            SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.CARDS, SurfaceId.INDEX, SurfaceId.LETTERS,
            SurfaceId.INDEX_TILE, SurfaceId.LIST_PANEL, SurfaceId.LIST_APPS, SurfaceId.WIDGETS
        )
        val titles = surfaces.map(SameAsTitles::of)

        assertEquals(surfaces.size, titles.toSet().size)
        titles.forEach { assertNotEquals(R.string.surface_same_as_row, it) }
    }

    @Test
    fun aSurfaceWithoutOwnStyleNamesWhatItFollows() {
        // The dock follows its kind, Panels; the drawer dock the drawer.
        assertEquals(SurfaceGroup.PANELS, SurfaceGroup.of(SurfaceId.DOCK))
        assertEquals(EnumLabels.of(SurfaceGroup.PANELS), SurfaceRows.followedLabel(SurfaceId.DOCK))
        assertEquals(EnumLabels.of(SurfaceId.DRAWER), SurfaceRows.followedLabel(SurfaceId.DRAWER_DOCK))
        // "Cards" alone says too little away from the feed's own page.
        assertEquals(R.string.surface_feed_cards, SurfaceRows.followedLabel(SurfaceId.WIDGETS))
    }

    // Each call adds to a row's own words.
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
