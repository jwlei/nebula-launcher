package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.DrawerBarRoom.Room
import com.jwlei.nebula.ui.settings.SearchBarPrefs
import com.jwlei.nebula.ui.settings.SearchBarRooms
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// The room round the drawer's search bar: the row's padding, at either end.
class DrawerBarRoomTest {

    private val unset = DrawerSearchBarConfig()
    private val ends = listOf(false, true)

    // activity_launcher.xml's own numbers, and the 84dp row they made.
    @Test
    fun unsetBothEndsAreAsTheyWere() {
        for (atBottom in ends) {
            assertEquals(Room(side = 16, top = 16, bottom = 12), DrawerBarRoom.of(unset, atBottom))
            for (buttons in ends) assertEquals(84, DrawerBarRoom.of(unset, atBottom).rowHeight(56, buttons))
        }
        assertEquals(84, DrawerBarRoom.of(unset, atBottom = true, lifted = true).rowHeight(56, buttons = true))
    }

    // Only the outer side moves: what is on the other keeps its gap.
    @Test
    fun aDistanceMovesTheOuterSideAlone() {
        val both = unset.copy(topGap = 30, bottomGap = 40)
        assertEquals(Room(16, 30, 12), DrawerBarRoom.of(both, atBottom = false))
        assertEquals(Room(16, 16, 40), DrawerBarRoom.of(both, atBottom = true))
        assertEquals(Room(16, 16, 12), DrawerBarRoom.of(both, atBottom = true, lifted = true))
    }

    @Test
    fun outOfRangeIsHeldToTheSliders() {
        val low = unset.copy(topGap = -5, bottomGap = -5, sideMargin = -5)
        val high = unset.copy(topGap = 500, bottomGap = 500, sideMargin = 500)
        assertEquals(Room(0, 0, 12), DrawerBarRoom.of(low, atBottom = false))
        assertEquals(Room(0, 16, 0), DrawerBarRoom.of(low, atBottom = true))
        assertEquals(Room(480, 48, 12), DrawerBarRoom.of(high, atBottom = false))
        assertEquals(Room(480, 16, 48), DrawerBarRoom.of(high, atBottom = true))
    }

    @Test
    fun theHeightAndTheRoomGoTheirOwnWay() {
        for (atBottom in ends) for (height in listOf(null, 40, 72)) {
            val bar = unset.copy(topGap = 8, bottomGap = 8, height = height)
            assertEquals(DrawerBarRoom.of(bar.copy(height = null), atBottom), DrawerBarRoom.of(bar, atBottom))
        }
        // The buttons beside a thin bar keep the row as tall as they are.
        val room = DrawerBarRoom.of(unset, atBottom = false)
        assertEquals(68, room.rowHeight(40, buttons = false))
        assertEquals(76, room.rowHeight(40, buttons = true))
    }

    // The preview's height: the row and what it can still grow by.
    @Test
    fun theRowAndItsSpareRoomComeToTheSame() {
        for (atBottom in ends) for (buttons in ends) {
            val totals = listOf(0, 16, 48).flatMap { gap ->
                listOf(40, 56, 72).map { height ->
                    val bar = unset.copy(topGap = gap, bottomGap = gap)
                    DrawerBarRoom.of(bar, atBottom).rowHeight(height, buttons) +
                        DrawerBarRoom.spare(bar, atBottom, height, buttons)
                }
            }
            assertEquals(1, totals.distinct().size)
        }
    }

    // Back at its default a slider stores nothing.
    @Test
    fun theDefaultsAreNotStored() {
        val moved = unset.copy(topGap = 1, bottomGap = 2, sideMargin = 3)
        val back = DrawerBarRoom.withSide(DrawerBarRoom.withBottom(DrawerBarRoom.withTop(moved, 16), 12), 16)
        assertEquals(unset, back)
        assertEquals(12, DrawerBarRoom.withTop(unset, 12).topGap)
        assertEquals(16, DrawerBarRoom.withBottom(unset, 16).bottomGap)
    }

    // Each distance's row shows only where the bar is, and with the bar.
    @Test
    fun eachDistanceShowsAtItsEnd() {
        fun at(place: DrawerBarPlacement) =
            SearchBarPrefs.withDrawerBar(LauncherPrefs()) { it.placedAt(place) }
        val placements = listOf(DrawerBarPlacement.TOP, DrawerBarPlacement.BOTTOM)
        for (place in placements) for (row in placements) {
            val hidden = SearchBarRooms.drawerGapHidden(at(place), row)
            if (place == row) assertNull(hidden) else assertNotNull(hidden)
        }
        val off = at(DrawerBarPlacement.TOP).withDrawer {
            copy(drawerSearchShow = DrawerSearchShow.entries.first { !it.field })
        }
        assertNotNull(SearchBarRooms.drawerGapHidden(off, DrawerBarPlacement.TOP))
    }
}
