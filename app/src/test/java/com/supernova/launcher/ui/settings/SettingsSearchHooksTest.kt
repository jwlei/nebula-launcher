package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Nebula: the small rules around the settings search and the rows it lists
// (ChangedPage, SearchOpens, SameAsTitles, SurfaceRows.followedLabel).
class SettingsSearchHooksTest {

    @Test
    fun theChangedListIsASearchWithNothingTypedAndHasItsOwnTitle() {
        assertTrue(ChangedPage.shows(searchActive = true, query = ""))
        assertTrue(ChangedPage.shows(searchActive = true, query = null))
        assertFalse(ChangedPage.shows(searchActive = true, query = "dock"))
        assertFalse(ChangedPage.shows(searchActive = false, query = ""))

        assertEquals(R.string.changed_settings, ChangedPage.title(styleTab = true, changed = true))
        assertEquals(R.string.style_tab, ChangedPage.title(styleTab = true, changed = false))
        assertEquals(R.string.settings, ChangedPage.title(styleTab = false, changed = false))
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

    @Test
    fun aHitOnAPickersRowOpensThePicker() {
        var opened = false
        val choose = SettingItem.Row(R.string.choose_private_apps, onClick = { opened = true })

        SearchOpens.pickerOf(choose)?.invoke()

        assertTrue(opened)
        assertNull(SearchOpens.pickerOf(SettingItem.Row(R.string.export_backup, onClick = {})))
        assertNull(SearchOpens.pickerOf(null))
    }

    @Test
    fun eachSameLookAsRowHasATitleOfItsOwn() {
        val surfaces = listOf(
            SurfaceId.DOCK, SurfaceId.DRAWER, SurfaceId.DRAWER_DOCK, SurfaceId.FOLDER, SurfaceId.POPUP,
            SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.CARDS, SurfaceId.INDEX, SurfaceId.LETTERS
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
    }
}
