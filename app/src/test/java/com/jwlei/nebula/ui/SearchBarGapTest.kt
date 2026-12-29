package com.jwlei.nebula.ui

import com.jwlei.nebula.ui.BottomChrome.BarSlot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The home search bar's distance from the dock or the top, and that a bar
// nobody has moved stands where it always did.
class SearchBarGapTest {

    private val unset = DesktopSearchBarConfig()

    private fun layout(
        gap: Int?,
        landscape: Boolean = false,
        slot: BarSlot = BarSlot.ABOVE_DOCK,
        iconInset: Int = 6,
        overlay: Boolean = false
    ) = BottomChrome.layout(
        BottomChrome.Spec(
            density = 1f, landscape = landscape, navInset = 48, dockEnabled = true, dockOverlay = overlay,
            dockBehindNav = false, dockFullBleed = false, dockHeight = DOCK, dockIconInset = iconInset,
            dockBare = false, slot = slot, arrowWanted = false, arrowHeight = 0, indicatorOn = false,
            pagePadding = 12, barGap = gap
        )
    )

    private fun BottomChrome.Result.gap() = barBottom - (dockBottom + DOCK)

    @Test
    fun unsetIsTheGapEachPlaceHad() {
        assertEquals(23, SearchBarGap.dock(unset))
        assertEquals(6, SearchBarGap.top(unset))
        assertNull(SearchBarGap.dockPx(unset, density = 2.625f))
        assertEquals(23, layout(gap = null).gap())
        assertEquals(4, layout(gap = null, landscape = true).gap())
        assertEquals(
            BottomChrome.topBar(2.625f, 80).barTop,
            BottomChrome.topBar(2.625f, 80, SearchBarGap.top(unset)).barTop
        )
        assertEquals(80 + (6 * 2.625f).toInt(), BottomChrome.topBar(2.625f, 80).barTop)
    }

    // Also what a reset writes: the landscape gap comes back with it.
    @Test
    fun theDefaultIsStoredAsUnset() {
        assertEquals(unset, SearchBarGap.withDock(SearchBarGap.withDock(unset, 0), SearchBarGap.DOCK_DP))
        assertEquals(unset, SearchBarGap.withTop(SearchBarGap.withTop(unset, 0), SearchBarGap.TOP_DP))
    }

    @Test
    fun eachPlaceKeepsItsOwn() {
        val both = SearchBarGap.withTop(SearchBarGap.withDock(unset, 0), 40)
        assertEquals(0, SearchBarGap.dock(both))
        assertEquals(40, SearchBarGap.top(both))
        val read = SearchBarConfig.decode(SearchBarConfig(desktop = both).encode()).desktop
        assertEquals(both, read)
    }

    @Test
    fun aStoredGapOutOfRangeIsHeldToIt() {
        assertEquals(48, SearchBarGap.dock(unset.copy(dockGap = 500)))
        assertEquals(0, SearchBarGap.top(unset.copy(topGap = -3)))
        assertEquals(96, SearchBarGap.dockPx(unset.copy(dockGap = 500), density = 2f))
    }

    @Test
    fun atZeroTheBarTouchesTheDockAndTheGridComesDownWithIt() {
        val now = layout(gap = null)
        val none = layout(gap = 0)
        assertEquals(0, none.gap())
        assertEquals(now.dockBottom, none.dockBottom)
        assertEquals(now.pagerBottom - 23, none.pagerBottom)
    }

    @Test
    fun atTheLargestTheGridMakesRoom() {
        val now = layout(gap = null)
        val far = layout(gap = SearchBarGap.MAX_DP)
        assertEquals(48, far.gap())
        assertEquals(now.pagerBottom + 25, far.pagerBottom)
    }

    // A background drawn in under its icons (its padding below 0) leaves them
    // standing over its edge.
    @Test
    fun theBarNeverCoversIconsThatStandOverTheDocksEdge() {
        assertEquals(10, layout(gap = 0, iconInset = -10).gap())
        assertEquals(20, layout(gap = 20, iconInset = -10).gap())
    }

    @Test
    fun theOtherPlacesTakeNoGap() {
        for (slot in listOf(BarSlot.BELOW_DOCK, BarSlot.TOP)) {
            assertEquals(layout(gap = null, slot = slot).all(), layout(gap = 0, slot = slot).all())
        }
    }

    // An overlay dock reserves nothing, whatever the bar's distance.
    @Test
    fun overAnOverlayDockTheGridStays() =
        assertEquals(layout(gap = null, overlay = true).pagerBottom, layout(gap = 48, overlay = true).pagerBottom)

    @Test
    fun aTopBarsGapMovesTheGridUnderIt() {
        val touching = BottomChrome.topBar(1f, statusInset = 30, gapDp = 0)
        assertEquals(30, touching.barTop)
        assertEquals(30 + 56 + 6, touching.pagerTop)
        assertEquals(30 + 48 + 56 + 6, BottomChrome.topBar(1f, statusInset = 30, gapDp = 48).pagerTop)
    }

    private fun BottomChrome.Result.all() = listOf(dockBottom, barBottom, pagerBottom, indicatorBottom)

    private companion object {
        const val DOCK = 80
    }
}
