package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// The room under the home screen's grid: one distance, to the dock or to a
// search bar over it, that nobody who hasn't set it sees change.
class GridRoomTest {

    private fun prefs(place: SearchBarPlacement, dock: Boolean = true) = LauncherPrefs(
        dock = DockPrefs(dockEnabled = dock),
        search = SearchPrefs(
            searchBarConfig = SearchBarConfig(desktop = DesktopSearchBarConfig(placement = place.name)).encode()
        )
    )

    private val dockOnly = prefs(SearchBarPlacement.NONE)
    private val barOverDock = prefs(SearchBarPlacement.DOCK_ABOVE)

    private fun chrome(
        prefs: LauncherPrefs,
        slot: BarSlot?,
        dots: Boolean = false,
        landscape: Boolean = false
    ) = BottomChrome.layout(
        BottomChrome.Spec(
            density = 1f, landscape = landscape, navInset = 48, dockEnabled = true, dockOverlay = false,
            dockBehindNav = false, dockFullBleed = false, dockHeight = DOCK, dockIconInset = 6,
            dockBare = false, slot = slot, arrowWanted = false, arrowHeight = 0, indicatorOn = dots,
            pagePadding = pagePadding(prefs, landscape), pageRoomSet = GridRoom.isSet(prefs)
        )
    )

    // From the grid's last row down to the top of the bar, or of the dock.
    private fun room(
        prefs: LauncherPrefs,
        slot: BarSlot?,
        dots: Boolean = false,
        landscape: Boolean = false
    ): Int {
        val chrome = chrome(prefs, slot, dots, landscape)
        val under = if (slot == null) chrome.dockBottom + DOCK else chrome.barBottom + BottomChrome.SEARCH_BAR_HEIGHT_DP
        return chrome.pagerBottom + pagePadding(prefs, landscape) - under
    }

    private fun pagePadding(prefs: LauncherPrefs, landscape: Boolean) =
        pagePaddingVPx(GridRoom.pageBottom(prefs), 1f, landscape)

    @Test
    fun theNumberShownIsTheDistanceDrawn() {
        assertEquals(12, GridRoom.bottom(dockOnly))
        assertEquals(12, room(dockOnly, null))
        assertEquals(29, GridRoom.bottom(barOverDock))
        assertEquals(29, room(barOverDock, BarSlot.ABOVE_DOCK))
        assertEquals(29, GridRoom.bottom(prefs(SearchBarPlacement.PERSISTENT, dock = false)))
        assertEquals(12, GridRoom.bottom(prefs(SearchBarPlacement.PERSISTENT)))
    }

    @Test
    fun setItIsTheSameToTheDockAndToTheBar() {
        for (dp in listOf(0, 8, 40)) {
            assertEquals(dp, room(GridRoom.withBottom(dockOnly, dp), null))
            assertEquals(dp, room(GridRoom.withBottom(barOverDock, dp), BarSlot.ABOVE_DOCK))
        }
    }

    // 4 clear of what is under them and 12 tall.
    @Test
    fun theDotsKeepTheirRoom() {
        assertEquals(16, room(GridRoom.withBottom(dockOnly, 0), null, dots = true))
        assertEquals(16, room(GridRoom.withBottom(barOverDock, 0), BarSlot.ABOVE_DOCK, dots = true))
    }

    @Test
    fun theDotsStayPutUntilTheRoomIsTooSmallForThem() {
        val before = chrome(barOverDock, BarSlot.ABOVE_DOCK, dots = true)
        // The top moved, and the bottom held.
        val same = GridRoom.withTop(barOverDock, 0)
        assertEquals(29, GridRoom.bottom(same))
        assertEquals(before.indicatorBottom, chrome(same, BarSlot.ABOVE_DOCK, dots = true).indicatorBottom)
    }

    @Test
    fun movingOneEndLeavesTheOther() {
        val moved = GridRoom.withTop(dockOnly, 40)
        assertEquals(40, moved.home.desktopPaddingV)
        assertEquals(12, GridRoom.bottom(moved))
        assertEquals(12, GridRoom.withBottom(dockOnly, 0).home.desktopPaddingV)
    }

    // Held where it was, however the phone is held, and no value of its own.
    @Test
    fun movingTheTopIsNoChangeToTheBottom() {
        for ((prefs, slot) in listOf(dockOnly to null, barOverDock to BarSlot.ABOVE_DOCK)) {
            for (top in listOf(0, 13, 40)) {
                val moved = GridRoom.withTop(prefs, top)
                assertFalse(GridRoom.isSet(moved))
                assertEquals(GridRoom.reset.own(prefs), GridRoom.reset.own(moved))
                for (landscape in listOf(false, true)) {
                    assertEquals(room(prefs, slot, landscape = landscape), room(moved, slot, landscape = landscape))
                }
                // Moved again it is held still, in what the pref takes.
                assertEquals(GridRoom.bottom(prefs), GridRoom.bottom(GridRoom.withTop(moved, 48)))
                assertTrue(moved.home.desktopPaddingBottom in GridRoom.STORED)
            }
        }
    }

    @Test
    fun aHeldBottomFollowsTheBar() {
        val moved = GridRoom.withTop(barOverDock, 40)
        assertEquals(29, GridRoom.bottom(moved))
        assertEquals(12, GridRoom.bottom(moved.copy(search = dockOnly.search)))
    }

    @Test
    fun aBottomThatWasSetStaysSetAsTheTopMoves() {
        val moved = GridRoom.withTop(GridRoom.withBottom(barOverDock, 20), 40)
        assertEquals(20, moved.home.desktopPaddingBottom)
        // One that is held is set by its own slider only.
        val held = GridRoom.withTop(barOverDock, 40)
        assertEquals(3, GridRoom.withBottom(held, 3).home.desktopPaddingBottom)
        assertEquals(held, GridRoom.withBottom(held, 29))
    }

    @Test
    fun theDefaultIsStoredAsUnset() {
        for (prefs in listOf(dockOnly, barOverDock)) {
            val moved = GridRoom.withBottom(prefs, 3)
            assertEquals(prefs, GridRoom.withBottom(moved, GridRoom.bottomUnset(moved)))
            assertEquals(prefs, GridRoom.withTop(GridRoom.withTop(prefs, 40), 12))
        }
    }

    private companion object {
        const val DOCK = 80
    }
}
