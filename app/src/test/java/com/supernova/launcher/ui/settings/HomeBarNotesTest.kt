package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SearchWindowMode
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.DrawerSearchShow
import com.supernova.launcher.ui.HomeBarTap
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchBarPlacement
import com.supernova.launcher.ui.SearchFinds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// When the search pages say that a setting is not about the bar the home
// screen shows, and what the Also finds fold says it has.
class HomeBarNotesTest {

    private fun prefs(placement: SearchBarPlacement = SearchBarPlacement.PERSISTENT) = LauncherPrefs(
        searchBarConfig = SearchBarConfig(DesktopSearchBarConfig(placement = placement.name)).encode()
    )

    private fun LauncherPrefs.styled(mode: LauncherMode) =
        copy(homeScreens = HomeScreens(experimental = true, mode = mode).encode())

    @Test
    fun theBarOpensTheDrawerUnlessTheWindowFloatsOrTheDrawerHasNoBar() {
        assertTrue(HomeBarTap.opensDrawer(prefs()))
        assertFalse(HomeBarTap.opensDrawer(prefs().copy(searchWindowMode = SearchWindowMode.WINDOW)))
        assertFalse(HomeBarTap.opensDrawer(prefs().copy(drawerSearchShow = DrawerSearchShow.INDEX)))
    }

    @Test
    fun theWindowsNoteIsForABarThatIsThere() {
        assertTrue(HomeBarNotes.isAboutDrawer(prefs()))
        assertFalse(HomeBarNotes.isAboutDrawer(prefs(SearchBarPlacement.NONE)))
        assertFalse(HomeBarNotes.isAboutDrawer(prefs().copy(searchBarWidgetId = 7)))
        assertFalse(HomeBarNotes.isAboutDrawer(prefs().styled(LauncherMode.INDEX)))
    }

    @Test
    fun aWidgetStandsInOnlyForABarInAFixedPlace() {
        assertFalse(HomeBarNotes.isReplaced(prefs()))
        assertTrue(HomeBarNotes.isReplaced(prefs().copy(searchBarWidgetId = 7)))
        assertFalse(HomeBarNotes.isReplaced(prefs(SearchBarPlacement.WIDGET).copy(searchBarWidgetId = 7)))
        assertFalse(HomeBarNotes.isReplaced(prefs(SearchBarPlacement.NONE).copy(searchBarWidgetId = 7)))
    }

    @Test
    fun onlyTheGridHasAPlaceForTheBar() {
        assertTrue(HomeBarNotes.hasPlace(prefs()))
        assertFalse(HomeBarNotes.hasPlace(prefs().styled(LauncherMode.LIST)))
    }

    @Test
    fun alsoFindsNamesTheKindsThatAreOn() {
        val none = LauncherPrefs(
            searchShortcuts = false, searchFolders = false, searchCards = false, searchCalculator = false,
            searchBarConfig = SearchBarConfig(finds = SearchFinds(actions = false, phoneSettings = false)).encode()
        )

        assertEquals(emptyList(), SearchFindsRows.kindsOn(none))
        // Contacts have a row of their own above it.
        assertEquals(emptyList(), SearchFindsRows.kindsOn(none.copy(searchContacts = true)))
        assertEquals(
            listOf(R.string.settings_section_folders, R.string.search_calculator),
            SearchFindsRows.kindsOn(none.copy(searchFolders = true, searchCalculator = true))
        )
    }
}
