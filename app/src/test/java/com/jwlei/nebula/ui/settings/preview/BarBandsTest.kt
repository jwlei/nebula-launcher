package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.ui.settings.Measure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The marks of a bar's Width and Height and of the drawer's spacing stand at
// the edges the slider moves.
class BarBandsTest {

    private val bar = Band(10f, 20f, 90f, 40f)

    @Test
    fun widthIsMarkedAtItsSidesAndHeightAtItsEnds() {
        assertEquals(
            listOf(Band(10f, 20f, 10f, 40f), Band(90f, 20f, 90f, 40f)), BarBands.bar(Measure.BAR_WIDTH, bar)
        )
        assertEquals(listOf(bar), BarBands.bar(Measure.BAR_HEIGHT, bar))
        assertNull(BarBands.bar(Measure.GRID_TOP, bar))
        assertEquals(emptyList(), BarBands.bar(Measure.BAR_WIDTH, bar, seen = true))
    }

    // The apps' room is next to them, the tab bar's on its far side.
    @Test
    fun theDrawersRoomIsNextToItsAppsAndOutsideItsTabs() {
        val around = BarBands.Drawer(
            apps = Band(10f, 50f, 90f, 150f), tabs = Band(0f, 30f, 100f, 44f), tabsBelow = false,
            room = BarBands.Room(side = 10f, over = 6f, under = 8f, outside = 4f)
        )
        assertEquals(
            listOf(Band(0f, 50f, 10f, 150f), Band(90f, 50f, 100f, 150f)),
            BarBands.drawer(Measure.DRAWER_SIDES, around)
        )
        assertEquals(listOf(Band(10f, 44f, 90f, 50f)), BarBands.drawer(Measure.DRAWER_TOP, around))
        assertEquals(listOf(Band(10f, 26f, 90f, 30f)), BarBands.drawer(Measure.DRAWER_TABS, around))
        assertEquals(listOf(Band(10f, 150f, 90f, 158f)), BarBands.drawer(Measure.DRAWER_BOTTOM, around))
    }

    @Test
    fun theDrawersBarIsMeasuredFromItsEndOfTheScreen() {
        val row = Band(0f, 0f, 100f, 60f)
        assertEquals(listOf(Band(0f, 0f, 100f, 20f)), BarBands.drawerBar(row, bar, atTop = true))
        assertEquals(listOf(Band(0f, 40f, 100f, 60f)), BarBands.drawerBar(row, bar, atTop = false))
    }
}
