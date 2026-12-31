package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.data.SearchWindowMode
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.DrawerSearchShow
import com.jwlei.nebula.ui.HomeBarTap
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.SearchFinds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// When the search pages say that a setting is not about the bar the home
// screen shows, and what the Also finds fold says it has.
class HomeBarNotesTest {

    private fun prefs(placement: SearchBarPlacement = SearchBarPlacement.PERSISTENT) = LauncherPrefs(
        search = SearchPrefs(
            searchBarConfig = SearchBarConfig(DesktopSearchBarConfig(placement = placement.name)).encode()
        )
    )

    private fun LauncherPrefs.styled(mode: LauncherMode) =
        withHome { copy(homeScreens = HomeScreens(experimental = true, mode = mode).encode()) }

    @Test
    fun theBarOpensTheDrawerUnlessTheWindowFloatsOrTheDrawerHasNoBar() {
        assertTrue(HomeBarTap.opensDrawer(prefs()))
        assertFalse(HomeBarTap.opensDrawer(prefs().withSearch { copy(searchWindowMode = SearchWindowMode.WINDOW) }))
        assertFalse(HomeBarTap.opensDrawer(prefs().withDrawer { copy(drawerSearchShow = DrawerSearchShow.INDEX) }))
    }

    @Test
    fun theWindowsNoteIsForABarThatIsThere() {
        assertTrue(HomeBarNotes.isAboutDrawer(prefs()))
        assertFalse(HomeBarNotes.isAboutDrawer(prefs(SearchBarPlacement.NONE)))
        assertFalse(HomeBarNotes.isAboutDrawer(prefs().withSearch { copy(searchBarWidgetId = 7) }))
        assertFalse(HomeBarNotes.isAboutDrawer(prefs().styled(LauncherMode.INDEX)))
    }

    @Test
    fun aWidgetStandsInOnlyForABarInAFixedPlace() {
        assertFalse(HomeBarNotes.isReplaced(prefs()))
        assertTrue(HomeBarNotes.isReplaced(prefs().withSearch { copy(searchBarWidgetId = 7) }))
        assertFalse(HomeBarNotes.isReplaced(prefs(SearchBarPlacement.WIDGET).withSearch {
            copy(searchBarWidgetId = 7)
        }))
        assertFalse(HomeBarNotes.isReplaced(prefs(SearchBarPlacement.NONE).withSearch { copy(searchBarWidgetId = 7) }))
    }

    @Test
    fun onlyTheGridHasAPlaceForTheBar() {
        assertTrue(HomeBarNotes.hasPlace(prefs()))
        assertFalse(HomeBarNotes.hasPlace(prefs().styled(LauncherMode.LIST)))
    }

    @Test
    fun alsoFindsNamesTheKindsThatAreOn() {
        val none = LauncherPrefs(
            search = SearchPrefs(
                searchShortcuts = false,
                searchFolders = false,
                searchCards = false,
                searchCalculator = false,
                searchBarConfig = SearchBarConfig(finds = SearchFinds(actions = false, phoneSettings = false)).encode()
            )
        )

        assertEquals(emptyList(), SearchFindsRows.kindsOn(none))
        // Contacts have a row of their own above it.
        assertEquals(emptyList(), SearchFindsRows.kindsOn(none.withSearch { copy(searchContacts = true) }))
        assertEquals(
            listOf(R.string.settings_section_folders, R.string.search_calculator),
            SearchFindsRows.kindsOn(none.withSearch { copy(searchFolders = true, searchCalculator = true) })
        )
    }
}
