package com.jwlei.nebula.ui

import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.TouchRoomMath.Box
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// How tall a search bar is, and that what stands by it follows its edges. At
// density 1 a dp is a pixel.
class SearchBarHeightTest {

    private val heights = listOf(SearchBarHeight.MIN_DP, 56, SearchBarHeight.MAX_DP)

    private fun layout(
        height: Int?,
        slot: BarSlot,
        landscape: Boolean = false,
        gap: Int? = null,
        beside: Boolean = false
    ): BottomChrome.Result {
        fun spec(barHeight: Int) = BottomChrome.Spec(
            density = 1f, landscape = landscape, navInset = 48, dockEnabled = slot != BarSlot.BOTTOM,
            dockOverlay = false, dockBehindNav = false, dockFullBleed = false, dockHeight = DOCK, dockIconInset = 6,
            dockBare = false, slot = slot, arrowWanted = false, arrowHeight = 0, indicatorOn = false,
            pagePadding = 12, sideBySide = beside, barGap = gap, barHeight = barHeight
        )
        return BottomChrome.layout(spec(SearchBarHeight.dp(height, TEXT)))
    }

    private fun BottomChrome.Result.all() = listOf(dockBottom, barBottom, arrowBottom, indicatorBottom, pagerBottom)

    // The numbers of the 56dp bar in its 90dp band, written out.
    @Test
    fun unsetEveryPlaceIsAsItWas() {
        assertEquals(listOf(144, 65), layout(null, BarSlot.BELOW_DOCK).run { listOf(dockBottom, barBottom) })
        assertEquals(listOf(58, 161, 234), layout(null, BarSlot.ABOVE_DOCK).run {
            listOf(dockBottom, barBottom, pagerBottom)
        })
        assertEquals(listOf(65, 138), layout(null, BarSlot.BOTTOM).run { listOf(barBottom, pagerBottom) })
        assertEquals(listOf(118, 56), layout(null, BarSlot.BELOW_DOCK, landscape = true).run {
            listOf(dockBottom, barBottom)
        })
        assertEquals(listOf(58, 70), layout(null, BarSlot.ABOVE_DOCK, landscape = true, beside = true).run {
            listOf(dockBottom, barBottom)
        })
        val top = BottomChrome.topBar(1f, 30, heightDp = SearchBarHeight.dp(null, TEXT))
        assertEquals(listOf(36, 98), listOf(top.barTop, top.pagerTop))
        for (slot in BarSlot.entries) for (landscape in listOf(false, true)) {
            assertEquals(layout(56, slot, landscape).all(), layout(null, slot, landscape).all())
        }
    }

    // Over the dock the bar's foot stays and the grid gives or takes the room.
    @Test
    fun aboveTheDockTheGapIsTheSameAtEveryHeight() {
        for (gap in listOf(null, 0, 23, 48)) for (height in heights) {
            val usual = layout(56, BarSlot.ABOVE_DOCK, gap = gap)
            val now = layout(height, BarSlot.ABOVE_DOCK, gap = gap)
            assertEquals(usual.barBottom, now.barBottom)
            assertEquals(usual.dockBottom, now.dockBottom)
            assertEquals(usual.pagerBottom + height - 56, now.pagerBottom)
        }
    }

    // Under it the dock moves, with 23 between the two.
    @Test
    fun belowTheDockTheDockFollowsTheBarsTop() {
        for (height in heights) {
            val now = layout(height, BarSlot.BELOW_DOCK)
            assertEquals(48 + 17, now.barBottom)
            assertEquals(23, now.dockBottom - (now.barBottom + height))
        }
    }

    @Test
    fun atTheTopTheGridFollowsTheBarsFoot() {
        for (gap in listOf(0, 6, 48)) for (height in heights) {
            val top = BottomChrome.topBar(1f, 30, gap, height)
            assertEquals(30 + gap, top.barTop)
            assertEquals(top.barTop + height + 6, top.pagerTop)
        }
    }

    @Test
    fun besideTheDockItIsCentredOnItsRow() {
        for (height in heights) {
            val now = layout(height, BarSlot.ABOVE_DOCK, landscape = true, beside = true)
            assertEquals(now.dockBottom + DOCK / 2, now.barBottom + height / 2)
        }
    }

    @Test
    fun theUsualHeightIsStoredAsUnset() {
        assertNull(SearchBarHeight.stored(56))
        assertEquals(40, SearchBarHeight.stored(40))
        val set = SearchBarConfig(DesktopSearchBarConfig(height = 44), DrawerSearchBarConfig(height = 70))
        assertEquals(set, SearchBarConfig.decode(set.encode()))
        assertEquals("", SearchBarConfig().encode())
    }

    @Test
    fun aStoredHeightIsHeldToWhatHoldsTheBar() {
        assertEquals(32, SearchBarHeight.leastDp(TEXT))
        assertEquals(32, SearchBarHeight.dp(3, TEXT))
        assertEquals(72, SearchBarHeight.dp(500, TEXT))
        // Text at twice its size needs more; never more than the usual height.
        assertEquals(47, SearchBarHeight.dp(40, 2 * TEXT))
        assertEquals(56, SearchBarHeight.leastDp(5 * TEXT))
    }

    @Test
    fun aFullCornerIsAPillAtEveryHeight() {
        for (height in heights) {
            assertEquals(height / 2f, SearchBarHeight.corner(DesktopSearchBarConfig(), height))
            assertEquals(height / 2f, SearchBarHeight.corner(DrawerSearchBarConfig(radius = null), height))
            assertEquals(12f, SearchBarHeight.corner(DesktopSearchBarConfig(radius = 12), height))
        }
        assertEquals(20f, SearchBarHeight.corner(DesktopSearchBarConfig(radius = 24), 40))
    }

    // A thin bar answers over 48dp, its buttons in their own columns first.
    @Test
    fun aThinBarIsTouchedOverAndUnderIt() {
        val screen = Box(0, 0, 400, 800)
        val areas = TouchRoomMath.bar(Box(16, 100, 384, 140), listOf(Box(320, 0, 360, 40)), screen, 48)
        assertEquals(listOf(Box(336, 96, 376, 144), Box(16, 96, 384, 144)), areas)
        assertTrue(TouchRoomMath.bar(Box(16, 100, 384, 156), emptyList(), screen, 48).isEmpty())
        // Not past the edge of what holds it.
        assertEquals(Box(0, 0, 400, 44), TouchRoomMath.bar(Box(0, 0, 400, 40), emptyList(), screen, 48).single())
    }

    private companion object {
        const val DOCK = 80
        const val TEXT = 16f
    }
}
