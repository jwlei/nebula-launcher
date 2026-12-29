package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The home search bar's distance from the dock or the top, and that a bar
// nobody has moved stands where it always did.
class SearchBarGapTest {

    private enum class Dock { BACKED, BARE, OVERLAY }

    private val unset = DesktopSearchBarConfig()

    private fun prefs(bare: Boolean, padding: Int = 0, bar: DesktopSearchBarConfig = unset) = LauncherPrefs(
        dock = DockPrefs(dockBgStyle = if (bare) DockBgStyle.NONE else DockBgStyle.ROUNDED, dockPaddingV = padding),
        search = SearchPrefs(searchBarConfig = SearchBarConfig(desktop = bar).encode())
    )

    private fun layout(
        gap: Int?,
        landscape: Boolean = false,
        slot: BarSlot = BarSlot.ABOVE_DOCK,
        iconInset: Int = 6,
        dock: Dock = Dock.BACKED
    ) = BottomChrome.layout(
        BottomChrome.Spec(
            density = 1f, landscape = landscape, navInset = 48, dockEnabled = true, dockOverlay = dock == Dock.OVERLAY,
            dockBehindNav = false, dockFullBleed = false, dockHeight = DOCK, dockIconInset = iconInset,
            dockBare = dock == Dock.BARE, slot = slot, arrowWanted = false, arrowHeight = 0, indicatorOn = false,
            pagePadding = 12, barGap = gap
        )
    )

    private fun BottomChrome.Result.gap() = barBottom - (dockBottom + DOCK)

    @Test
    fun unsetIsTheGapEachPlaceHad() {
        assertEquals(6, SearchBarGap.top(unset))
        assertNull(SearchBarGap.dockPx(unset, density = 2.625f))
        for (dock in Dock.entries) assertEquals(23, layout(gap = null, dock = dock).gap())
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
        for (prefs in listOf(prefs(bare = false), prefs(bare = true), prefs(bare = true, padding = 48))) {
            val moved = SearchBarGap.withDock(unset, prefs, 0)
            assertEquals(0, moved.dockGap)
            assertEquals(unset, SearchBarGap.withDock(moved, prefs, SearchBarGap.dockUnset(prefs)))
        }
        assertEquals(unset, SearchBarGap.withTop(SearchBarGap.withTop(unset, 0), SearchBarGap.TOP_DP))
    }

    @Test
    fun eachPlaceKeepsItsOwn() {
        val both = SearchBarGap.withTop(SearchBarGap.withDock(unset, prefs(bare = true), 0), 40)
        assertEquals(0, SearchBarGap.dock(prefs(bare = true, bar = both)))
        assertEquals(40, SearchBarGap.top(both))
        val read = SearchBarConfig.decode(SearchBarConfig(desktop = both).encode()).desktop
        assertEquals(both, read)
    }

    @Test
    fun aStoredGapOutOfRangeIsHeldToIt() {
        assertEquals(77, SearchBarGap.dock(prefs(bare = true, bar = unset.copy(dockGap = 500))))
        assertEquals(0, SearchBarGap.dock(prefs(bare = false, bar = unset.copy(dockGap = -3))))
        assertEquals(0, SearchBarGap.top(unset.copy(topGap = -3)))
        assertEquals(154, SearchBarGap.dockPx(unset.copy(dockGap = 500), density = 2f))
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
    fun overAnOverlayDockTheGridStays() = assertEquals(
        layout(gap = null, dock = Dock.OVERLAY).pagerBottom, layout(gap = 48, dock = Dock.OVERLAY).pagerBottom
    )

    @Test
    fun theSliderReachesWhereTheBarBegan() {
        assertEquals(48, SearchBarGap.dockMax(prefs(bare = false, padding = 48)))
        assertEquals(48, SearchBarGap.dockMax(prefs(bare = true)))
        assertEquals(77, SearchBarGap.dockMax(prefs(bare = true, padding = 48)))
    }

    // With no background its icons are what is seen of the dock.
    @Test
    fun atZeroTheBarTouchesABareDocksIcons() {
        for (inset in listOf(6, 6 + 20, 6 + 48)) {
            val none = layout(gap = 0, iconInset = inset, dock = Dock.BARE)
            assertEquals(none.dockBottom + DOCK - inset, none.barBottom)
            // The grid still clears the bar, and so the dock under it.
            assertEquals(none.barBottom + 56 + 17, none.pagerBottom)
            assertEquals(none.barBottom + 48, layout(gap = 48, iconInset = inset, dock = Dock.BARE).barBottom)
        }
    }

    // The row reads where the bar is, so its first step moves it by one.
    @Test
    fun unsetTheRowReadsTheDistanceThereIs() {
        assertEquals(23, SearchBarGap.dock(prefs(bare = false)))
        assertEquals(23, SearchBarGap.dock(prefs(bare = false, padding = 20)))
        assertEquals(29, SearchBarGap.dock(prefs(bare = true)))
        assertEquals(49, SearchBarGap.dock(prefs(bare = true, padding = 20)))
        assertEquals(77, SearchBarGap.dock(prefs(bare = true, padding = 48)))
        // The dock's own padding goes no lower than none there.
        assertEquals(29, SearchBarGap.dock(prefs(bare = true, padding = -16)))
        for (padding in listOf(0, 20, 48)) {
            val shown = SearchBarGap.dock(prefs(bare = true, padding = padding))
            val now = layout(gap = null, iconInset = 6 + padding, dock = Dock.BARE)
            assertEquals(now.barBottom, layout(gap = shown, iconInset = 6 + padding, dock = Dock.BARE).barBottom)
        }
    }

    @Test
    fun aStoredDistanceStaysAsTheDocksPaddingChanges() {
        val far = SearchBarGap.withDock(unset, prefs(bare = true, padding = 48), 60)
        assertEquals(60, SearchBarGap.dock(prefs(bare = true, padding = 48, bar = far)))
        assertEquals(60, SearchBarGap.dock(prefs(bare = true, padding = 0, bar = far)))
    }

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
