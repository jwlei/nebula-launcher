package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

// The two distances under Space below grid: between the dock and a search bar
// stacked with it, whichever is on top, and from the lower of them down to the
// navigation bar. Set, each is drawn as the number its row shows; unset,
// nothing stands anywhere else than it did. On a screen held sideways a set one
// shrinks as the grid's padding does.
class ChromeGapsTest {

    private fun prefs(place: SearchBarPlacement, bare: Boolean = false, dock: Boolean = true) = LauncherPrefs(
        dock = DockPrefs(dockEnabled = dock, dockBgStyle = if (bare) DockBgStyle.NONE else DockBgStyle.ROUNDED),
        search = SearchPrefs(
            searchBarConfig = SearchBarConfig(desktop = DesktopSearchBarConfig(placement = place.name)).encode()
        )
    )

    private fun LauncherPrefs.bar() = SearchBarConfig.decode(search.searchBarConfig).desktop

    private fun LauncherPrefs.withBar(change: (DesktopSearchBarConfig) -> DesktopSearchBarConfig): LauncherPrefs {
        val config = SearchBarConfig.decode(search.searchBarConfig)
        return copy(search = search.copy(searchBarConfig = config.copy(desktop = change(config.desktop)).encode()))
    }

    private fun LauncherPrefs.withGap(dp: Int) = withBar { SearchBarGap.withDock(it, this, dp) }

    private fun LauncherPrefs.withFoot(dp: Int) = withBar { SearchBarFoot.with(it, dp) }

    private fun frame(prefs: LauncherPrefs) = DockFrame.of(prefs, 1f, edgeToEdge = false, behindNav = false)

    // The home screen's own sum (LauncherActivity.applyDockChrome), a dp a pixel.
    private fun chrome(prefs: LauncherPrefs, landscape: Boolean = false): BottomChrome.Result {
        val frame = frame(prefs)
        return BottomChrome.layout(
            BottomChrome.Spec(
                density = 1f, landscape = landscape, navInset = NAV, dockEnabled = prefs.dock.dockEnabled,
                dockOverlay = false, dockBehindNav = false, dockFullBleed = false,
                dockMargin = SurfaceSpacing.dockBottomMargin(prefs), dockHeight = DOCK,
                dockIconInset = frame.padTop + ICON_ROOM, dockBare = prefs.dock.dockBgStyle == DockBgStyle.NONE,
                slot = SearchBarFoot.slot(prefs), arrowWanted = false, arrowHeight = 0, indicatorOn = false,
                pagePadding = 12, dockLift = frame.lift,
                barGap = SearchBarGap.dockPx(prefs.bar(), 1f),
                barGapUnder = SearchBarGap.dockPx(prefs.bar(), 1f, under = true),
                dockIconFoot = frame.padBottom + ICON_ROOM,
                barFoot = SearchBarFoot.px(prefs.bar(), 1f)
            )
        )
    }

    // From the bar to what is seen of the dock: its background's edge, or
    // with none its nearest icons.
    private fun between(prefs: LauncherPrefs, landscape: Boolean = false): Int {
        val chrome = chrome(prefs, landscape)
        val bare = prefs.dock.dockBgStyle == DockBgStyle.NONE
        val frame = frame(prefs)
        return if (SearchBarFoot.slot(prefs) == BarSlot.ABOVE_DOCK) {
            chrome.barBottom - (chrome.dockBottom + DOCK) + if (bare) frame.padTop + ICON_ROOM else 0
        } else {
            chrome.dockBottom - (chrome.barBottom + BAR) + if (bare) frame.padBottom + ICON_ROOM else 0
        }
    }

    private val stacked = listOf(SearchBarPlacement.DOCK_ABOVE, SearchBarPlacement.PERSISTENT)
        .flatMap { place -> listOf(prefs(place), prefs(place, bare = true)) }

    @Test
    fun theGapShownIsTheGapDrawnWhicheverIsOnTop() {
        for (prefs in stacked) {
            assertEquals(SearchBarGap.dock(prefs), between(prefs))
            for (dp in listOf(0, 8, 40)) {
                val set = prefs.withGap(dp)
                assertEquals(dp, SearchBarGap.dock(set))
                assertEquals(dp, between(set))
                assertEquals(pagePaddingVPx(dp, 1f, landscape = true), between(set, landscape = true))
            }
        }
    }

    // Under the dock its icons stay put, so the gap to a background with a
    // reach of its own goes with that reach.
    @Test
    fun underADockTheUnsetGapFollowsItsBackground() {
        val under = prefs(SearchBarPlacement.PERSISTENT)
        assertEquals(23, SearchBarGap.dock(under))
        val deep = SurfaceSpacing.with(under, SurfaceId.DOCK) { it.copy(bgPaddingBottom = 20) }
        assertEquals(23 + frame(deep).lift, SearchBarGap.dock(deep))
        assertNotEquals(0, frame(deep).lift)
        assertEquals(SearchBarGap.dock(deep), between(deep))
        assertEquals(chrome(under).dockBottom + frame(deep).lift, chrome(deep).dockBottom)
    }

    @Test
    fun theSpaceBelowShownIsTheSpaceDrawn() {
        // The dock lowest: its own bottom margin, as it was.
        val dock = prefs(SearchBarPlacement.DOCK_ABOVE, bare = true)
        assertEquals(SurfaceSpacing.dockBottomMargin(dock), chrome(dock).dockBottom - NAV)
        val raised = SurfaceSpacing.with(dock, SurfaceId.DOCK) { it.copy(marginBottom = 30) }
        assertEquals(30, chrome(raised).dockBottom - NAV)
        // The bar lowest: under a dock, and with none.
        val lowest = listOf(prefs(SearchBarPlacement.PERSISTENT), prefs(SearchBarPlacement.PERSISTENT, dock = false))
        for (prefs in lowest) {
            assertEquals(17, SearchBarFoot.of(prefs.bar()))
            assertEquals(17, chrome(prefs).barBottom - NAV)
            for (dp in listOf(0, 8, 40)) {
                val set = prefs.withFoot(dp)
                assertEquals(dp, SearchBarFoot.of(set.bar()))
                assertEquals(dp, chrome(set).barBottom - NAV)
            }
        }
    }

    // A dp past the default moves nothing far when the phone is held sideways,
    // where the default is a tight one, and no slider's end takes the grid.
    @Test
    fun sidewaysTheSpaceBelowGoesOnFromWhereItWas() {
        val under = prefs(SearchBarPlacement.PERSISTENT)
        val alone = prefs(SearchBarPlacement.PERSISTENT, dock = false)
        val dock = prefs(SearchBarPlacement.DOCK_ABOVE)
        fun raised(dp: Int) = SurfaceSpacing.with(dock, SurfaceId.DOCK) { it.copy(marginBottom = dp) }
        fun foot(prefs: LauncherPrefs) =
            chrome(prefs, landscape = true).let { minOf(it.barBottom, it.dockBottom) - NAV }
        fun lone(prefs: LauncherPrefs) = chrome(prefs, landscape = true).barBottom - NAV

        assertEquals(listOf(8, 8, 21), listOf(under, under.withFoot(18), under.withFoot(48)).map(::foot))
        assertEquals(listOf(16, 16, 30), listOf(alone, alone.withFoot(18), alone.withFoot(48)).map(::lone))
        assertEquals(listOf(10, 10, 27), listOf(dock, raised(11), raised(48)).map(::foot))
        assertEquals(4, lone(alone.withFoot(4)))
        assertEquals(4, foot(raised(4)))
    }

    @Test
    fun aDockOverTheBarMovesWithIt() {
        val under = prefs(SearchBarPlacement.PERSISTENT)
        val raised = under.withFoot(40)
        assertEquals(chrome(under).dockBottom + 40 - 17, chrome(raised).dockBottom)
        assertEquals(between(under), between(raised))
        assertEquals(8, between(raised.withGap(8)))
    }

    // Each arrangement has its own: the bar's is not the dock's margin, and
    // neither is the gap between them.
    @Test
    fun eachDistanceKeepsItsOwn() {
        val under = prefs(SearchBarPlacement.PERSISTENT, bare = true)
        val set = under.withFoot(40).withGap(8)
        assertEquals(SurfaceSpacing.dockBottomMargin(under), SurfaceSpacing.dockBottomMargin(set))
        assertEquals(40, set.bar().bottomGap)
        assertEquals(8, set.bar().dockGapUnder)
        assertNull(set.bar().dockGap)
        assertNull(set.bar().topGap)
        // With the bar over the dock the dock is the lowest, on its margin.
        val over = set.withBar { it.copy(placement = SearchBarPlacement.DOCK_ABOVE.name) }
        assertEquals(SurfaceSpacing.dockBottomMargin(over), chrome(over).dockBottom - NAV)
        // And the gap picked under the dock is not brought over it.
        assertEquals(SearchBarGap.dock(over), between(over))
        assertEquals(chrome(over.withBar { it.copy(dockGapUnder = null) }).barBottom, chrome(over).barBottom)
    }

    @Test
    fun theDefaultIsStoredAsUnset() {
        for (prefs in stacked) {
            assertEquals(prefs, prefs.withGap(3).let { it.withGap(SearchBarGap.dockUnset(it)) })
            assertEquals(prefs, prefs.withFoot(3).withFoot(SearchBarFoot.UNSET_DP))
        }
        assertEquals(48, SearchBarFoot.of(DesktopSearchBarConfig(bottomGap = 500)))
        assertEquals(0, SearchBarFoot.of(DesktopSearchBarConfig(bottomGap = -3)))
    }

    // What BottomChrome.layout gave before the bar had these two of its own,
    // upright and on its side.
    @Test
    fun unsetNothingMoves() {
        val under = chrome(prefs(SearchBarPlacement.PERSISTENT, bare = true))
        assertEquals(NAV + 17, under.barBottom)
        assertEquals(NAV + 90 + 6, under.dockBottom)
        assertEquals(under.dockBottom + DOCK, under.pagerBottom)
        val side = chrome(prefs(SearchBarPlacement.PERSISTENT, bare = true), landscape = true)
        assertEquals(NAV + 8, side.barBottom)
        assertEquals(NAV + 8 + BAR + 6, side.dockBottom)
        val alone = prefs(SearchBarPlacement.PERSISTENT, dock = false)
        assertEquals(NAV + 17, chrome(alone).barBottom)
        assertEquals(NAV + 16, chrome(alone, landscape = true).barBottom)
        val over = chrome(prefs(SearchBarPlacement.DOCK_ABOVE, bare = true))
        assertEquals(NAV + 10, over.dockBottom)
        assertEquals(over.dockBottom + DOCK + 23, over.barBottom)
    }

    @Test
    fun whereTheBarStands() {
        assertEquals(BarSlot.BELOW_DOCK, SearchBarFoot.slot(prefs(SearchBarPlacement.PERSISTENT)))
        assertEquals(true, SearchBarFoot.isLowest(prefs(SearchBarPlacement.PERSISTENT)))
        assertEquals(true, SearchBarFoot.isLowest(prefs(SearchBarPlacement.PERSISTENT, dock = false)))
        assertEquals(false, SearchBarFoot.isLowest(prefs(SearchBarPlacement.DOCK_ABOVE)))
        assertEquals(false, SearchBarFoot.isLowest(prefs(SearchBarPlacement.TOP)))
    }

    private companion object {
        const val NAV = 48
        const val DOCK = 80
        const val BAR = BottomChrome.SEARCH_BAR_HEIGHT_DP
        // A dock icon's own room over and under it: its slot's 2 and its item's 4.
        const val ICON_ROOM = 6
    }
}
