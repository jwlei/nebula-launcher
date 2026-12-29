package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.settings.PreviewKind
import com.jwlei.nebula.ui.settings.SearchBarRooms
import com.jwlei.nebula.ui.withShown
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What the search bar's page shows by its bar, and which distance it offers.
class BarStageTest {

    private fun prefs(place: SearchBarPlacement, dock: Boolean = true, shown: Boolean = true) = LauncherPrefs(
        dock = DockPrefs(dockEnabled = dock),
        search = SearchPrefs(
            searchBarConfig = SearchBarConfig(
                DesktopSearchBarConfig(placement = place.name).withShown(shown)
            ).encode()
        )
    )

    private fun stage(prefs: LauncherPrefs) = BarStage.of(prefs, onPage = true)

    @Test
    fun aBarByAShownDockStandsWithIt() {
        assertEquals(BarStage.DOCK, stage(prefs(SearchBarPlacement.DOCK_ABOVE)))
        assertEquals(BarStage.DOCK, stage(prefs(SearchBarPlacement.DOCK_BELOW)))
        assertEquals(BarStage.DOCK, stage(prefs(SearchBarPlacement.PERSISTENT)))
    }

    @Test
    fun withTheDockOffNoneIsShown() {
        assertEquals(BarStage.NOWHERE, stage(prefs(SearchBarPlacement.DOCK_ABOVE, dock = false)))
        assertEquals(BarStage.ALONE, stage(prefs(SearchBarPlacement.PERSISTENT, dock = false)))
    }

    @Test
    fun aBarAtTheTopStandsUnderTheStatusBar() {
        assertEquals(BarStage.STATUS_BAR, stage(prefs(SearchBarPlacement.TOP)))
        assertEquals(BarStage.STATUS_BAR, stage(prefs(SearchBarPlacement.TOP, dock = false)))
    }

    @Test
    fun otherwiseTheBarIsAlone() {
        assertEquals(BarStage.ALONE, stage(prefs(SearchBarPlacement.WIDGET)))
        assertEquals(BarStage.ALONE, stage(prefs(SearchBarPlacement.DOCK_ABOVE, shown = false)))
        assertEquals(BarStage.ALONE, BarStage.of(prefs(SearchBarPlacement.DOCK_ABOVE), onPage = false))
        val list = prefs(SearchBarPlacement.DOCK_ABOVE).withHome {
            copy(homeScreens = HomeScreens(experimental = true, mode = LauncherMode.LIST).encode())
        }
        assertEquals(BarStage.ALONE, stage(list))
    }

    @Test
    fun theWallpapersLabelStandsWhereThatPreviewHasRoom() {
        fun label(place: SearchBarPlacement) = BarStage.labelledAs(PreviewKind.SEARCH_BAR, prefs(place))
        assertEquals(PreviewKind.DOCK, label(SearchBarPlacement.DOCK_ABOVE))
        assertEquals(PreviewKind.HOME, label(SearchBarPlacement.TOP))
        assertEquals(PreviewKind.SEARCH_BAR, label(SearchBarPlacement.WIDGET))
        assertEquals(PreviewKind.FEED, BarStage.labelledAs(PreviewKind.FEED, prefs(SearchBarPlacement.TOP)))
    }

    @Test
    fun aDistanceShowsOnlyAtItsPlace() {
        for (row in listOf(SearchBarPlacement.DOCK_ABOVE, SearchBarPlacement.TOP)) {
            for (place in SearchBarPlacement.OFFERED) {
                val by = SearchBarRooms.gapHidden(prefs(place), row)?.setting
                assertEquals(if (place == row) null else R.string.search_bar_place, by)
            }
            assertEquals(R.string.search_bar_show, SearchBarRooms.gapHidden(prefs(row, shown = false), row)?.setting)
        }
        assertNull(SearchBarRooms.gapHidden(prefs(SearchBarPlacement.TOP), SearchBarPlacement.TOP))
    }
}
