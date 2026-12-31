package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.onboarding.HomeStands
import com.jwlei.nebula.ui.settings.Measure
import kotlin.test.Test
import kotlin.test.assertEquals

// The marks on the home screen in small stand where the slider's distance is.
class HomeBandsTest {

    private val rooms = HomeBands.Rooms(under = 8, dockToBar = 12)

    // A bar over the dock, which the grid is over.
    private val low = HomeStands(
        width = 100, status = 10, nav = 290, gridFrom = 10, grid = 20 to 200, sides = 5,
        bar = 210 to 230, dock = 242 to 280
    )
    private val top = low.copy(bar = 14 to 34, gridFrom = 36, grid = 44 to 230)

    private fun of(measure: Measure, at: HomeStands, dock: Boolean = false, bar: Boolean = false) =
        HomeBands.of(measure, at, rooms, seenDock = dock, seenBar = bar)

    private fun across(from: Int, to: Int) = Band(0f, from.toFloat(), 100f, to.toFloat())

    @Test
    fun eachDistanceIsWhereItIsOnTheScreen() {
        assertEquals(listOf(Band(0f, 20f, 5f, 200f), Band(95f, 20f, 100f, 200f)), of(Measure.GRID_SIDES, low))
        assertEquals(listOf(across(10, 20)), of(Measure.GRID_TOP, low))
        assertEquals(listOf(across(200, 208)), of(Measure.GRID_BOTTOM, low))
        assertEquals(listOf(across(230, 242)), of(Measure.DOCK_TO_BAR, low))
        assertEquals(listOf(across(280, 290)), of(Measure.BOTTOM_EDGE, low))
        assertEquals(listOf(across(10, 14)), of(Measure.BAR_TOP, top))
    }

    @Test
    fun theDistanceFromTheDockIsOnTheBarsSideOfIt() {
        val under = low.copy(dock = 210 to 248, bar = 260 to 280)
        assertEquals(listOf(across(248, 260)), of(Measure.DOCK_TO_BAR, under))
    }

    @Test
    fun noMarkWhereTheScreenHasNoSuchDistance() {
        assertEquals(emptyList(), of(Measure.DOCK_TO_BAR, low.copy(dock = null)))
        assertEquals(emptyList(), of(Measure.BOTTOM_EDGE, low.copy(dock = null, bar = null)))
        assertEquals(emptyList(), of(Measure.DRAWER_TOP, low))
    }

    // As on a page's preview: an edge that shows by itself has no line.
    @Test
    fun anEdgeThatIsSeenNeedsNoLine() {
        assertEquals(listOf(across(230, 242).copy(far = false)), of(Measure.DOCK_TO_BAR, low, dock = true))
        assertEquals(listOf(across(10, 14).copy(far = false)), of(Measure.BAR_TOP, top, bar = true))
    }
}
