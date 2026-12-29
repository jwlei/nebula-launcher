package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SearchPrefs
import com.jwlei.nebula.ui.BottomChrome
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.GridRoom
import com.jwlei.nebula.ui.HomeEnds
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.settings.Measure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

// The band a spacing bar lights in its preview has the home screen's own
// edges: each measure runs from one thing the layout places to the next.
class MeasureBandsTest {

    // The dock as the home screen has it.
    private data class Dock(
        val on: Boolean = true,
        val overlay: Boolean = false,
        val behindNav: Boolean = false,
        val bare: Boolean = false,
        val margin: Int? = null
    )

    // What a home screen has besides, each as the layout's Spec names it.
    private class More(
        val arrowWanted: Boolean = false,
        val indicatorOn: Boolean = false,
        val pageRoomSet: Boolean = true,
        val dockLift: Int = 0,
        val dockIconFoot: Int = 0,
        val barGapUnder: Int? = null
    )

    private fun spec(
        slot: BarSlot? = null,
        dock: Dock = Dock(),
        barGap: Int? = null,
        pagePadding: Int = 12,
        more: More = More()
    ) =
        BottomChrome.Spec(
            density = 1f, landscape = false, navInset = NAV, dockEnabled = dock.on, dockOverlay = dock.overlay,
            dockBehindNav = dock.behindNav, dockFullBleed = false, dockMargin = dock.margin, dockHeight = DOCK,
            dockIconInset = ICON_INSET, dockBare = dock.bare, slot = slot,
            arrowWanted = more.arrowWanted, arrowHeight = 0, indicatorOn = more.indicatorOn,
            pagePadding = pagePadding, barGap = barGap, pageRoomSet = more.pageRoomSet, dockLift = more.dockLift,
            dockIconFoot = more.dockIconFoot, barGapUnder = more.barGapUnder
        )

    private fun foot(spec: BottomChrome.Spec) = MeasureBands.foot(spec, BottomChrome.layout(spec))

    @Test
    fun underTheGridItRunsFromTheDocksTopToTheLastRow() {
        val spec = spec(pagePadding = 20)
        val chrome = BottomChrome.layout(spec)
        val room = MeasureBands.gridBottom(foot(spec))
        assertEquals(chrome.dockBottom + DOCK, room.from)
        assertEquals(chrome.pagerBottom + 20, room.to)
        assertEquals(20, room.length)
    }

    @Test
    fun underTheGridItRunsFromABarOverTheDock() {
        val spec = spec(slot = BarSlot.ABOVE_DOCK, pagePadding = 20)
        val chrome = BottomChrome.layout(spec)
        val room = MeasureBands.gridBottom(foot(spec))
        assertEquals(chrome.barBottom + BottomChrome.SEARCH_BAR_HEIGHT_DP, room.from)
        assertEquals(20, room.length)
    }

    @Test
    fun underTheGridAtNoRoomItIsALineOnTheDock() {
        val room = MeasureBands.gridBottom(foot(spec(pagePadding = 0)))
        assertEquals(0, room.length)
    }

    @Test
    fun underAGridThatRunsBehindAnOverlayDockItIsItsRoomOverTheNavigationBar() {
        val room = MeasureBands.gridBottom(foot(spec(dock = Dock(overlay = true))))
        assertEquals(NAV, room.from)
        assertEquals(12, room.length)
    }

    // The arrow's strip and the room the page indicator keeps are not the
    // row's: the band is as long as the number on it.
    @Test
    fun underTheGridItIsAsLongAsItsNumberWhateverElseIsKeptThere() {
        val arrow = spec(pagePadding = 12, more = More(arrowWanted = true))
        val dots = spec(pagePadding = 0, more = More(indicatorOn = true))
        assertEquals(12, MeasureBands.gridBottom(foot(arrow)).length)
        assertEquals(0, MeasureBands.gridBottom(foot(dots)).length)
        val unsetOverBar = spec(slot = BarSlot.ABOVE_DOCK, more = More(pageRoomSet = false))
        assertEquals(12 + 17, MeasureBands.gridBottom(foot(unsetOverBar)).length)
        assertEquals(foot(unsetOverBar).bar!!.to, MeasureBands.gridBottom(foot(unsetOverBar)).from)
    }

    @Test
    fun underABareDockTheGapToABarIsFromItsIcons() {
        fun bare(gap: Int) =
            spec(BarSlot.BELOW_DOCK, Dock(bare = true), more = More(dockIconFoot = 6, barGapUnder = gap))
        assertEquals(10, MeasureBands.dockToBar(foot(bare(10)))!!.length)
        assertEquals(0, MeasureBands.dockToBar(foot(bare(0)))!!.length)
    }

    @Test
    fun underADockTheLiftOfItsBackgroundIsNotInItsMargin() {
        val lifted = spec(dock = Dock(margin = 10), more = More(dockLift = 12))
        assertEquals(10, MeasureBands.bottomEdge(foot(lifted))!!.length)
    }

    @Test
    fun withNothingAtTheBottomTheGridEndsOnTheNavigationBar() {
        val room = MeasureBands.gridBottom(foot(spec(dock = Dock(on = false), pagePadding = 16)))
        assertEquals(NAV, room.from)
        assertEquals(16, room.length)
    }

    @Test
    fun betweenTheDockAndABarOverItItIsTheBarsGap() {
        val spec = spec(slot = BarSlot.ABOVE_DOCK, barGap = 14)
        val chrome = BottomChrome.layout(spec)
        val gap = MeasureBands.dockToBar(foot(spec))!!
        assertEquals(chrome.dockBottom + DOCK, gap.from)
        assertEquals(chrome.barBottom, gap.to)
        assertEquals(14, gap.length)
    }

    @Test
    fun overABareDockTheGapIsFromItsIcons() {
        val spec = spec(slot = BarSlot.ABOVE_DOCK, dock = Dock(bare = true), barGap = 14)
        val chrome = BottomChrome.layout(spec)
        val gap = MeasureBands.dockToBar(foot(spec))!!
        assertEquals(chrome.dockBottom + DOCK - ICON_INSET, gap.from)
        assertEquals(14, gap.length)
    }

    @Test
    fun betweenTheDockAndABarUnderItItRunsFromTheBarsTopToTheDocksBottom() {
        val spec = spec(slot = BarSlot.BELOW_DOCK)
        val chrome = BottomChrome.layout(spec)
        val gap = MeasureBands.dockToBar(foot(spec))!!
        assertEquals(chrome.barBottom + BottomChrome.SEARCH_BAR_HEIGHT_DP, gap.from)
        assertEquals(chrome.dockBottom, gap.to)
    }

    @Test
    fun aBarRightOnTheDockIsAGapOfNone() {
        val gap = MeasureBands.dockToBar(foot(spec(slot = BarSlot.ABOVE_DOCK, barGap = 0)))!!
        assertEquals(0, gap.length)
    }

    @Test
    fun withoutBothThereIsNoGapBetweenThem() {
        assertNull(MeasureBands.dockToBar(foot(spec())))
        assertNull(MeasureBands.dockToBar(foot(spec(slot = BarSlot.TOP))))
        assertNull(MeasureBands.dockToBar(foot(spec(slot = BarSlot.BOTTOM, dock = Dock(on = false)))))
    }

    @Test
    fun atTheBottomItRunsFromTheNavigationBarToTheDock() {
        val spec = spec(dock = Dock(margin = 18))
        val edge = MeasureBands.bottomEdge(foot(spec))!!
        assertEquals(NAV, edge.from)
        assertEquals(BottomChrome.layout(spec).dockBottom, edge.to)
        assertEquals(18, edge.length)
    }

    @Test
    fun atTheBottomItRunsToABarUnderTheDock() {
        val spec = spec(slot = BarSlot.BELOW_DOCK)
        val edge = MeasureBands.bottomEdge(foot(spec))!!
        assertEquals(BottomChrome.layout(spec).barBottom, edge.to)
    }

    @Test
    fun aDockOnTheNavigationBarOrBehindItIsNoneFromIt() {
        assertEquals(0, MeasureBands.bottomEdge(foot(spec(dock = Dock(margin = 0))))!!.length)
        val behind = MeasureBands.bottomEdge(foot(spec(dock = Dock(behindNav = true))))!!
        assertEquals(NAV, behind.from)
        assertEquals(0, behind.length)
    }

    @Test
    fun withNothingAtTheBottomThereIsNoBottomEdge() {
        assertNull(MeasureBands.bottomEdge(foot(spec(dock = Dock(on = false)))))
    }

    private val seen =
        HomeEnds.Seen(density = 1f, navInset = NAV, statusInset = STATUS, dockHeight = DOCK, barHeightDp = 56)

    private fun prefs(place: SearchBarPlacement, top: Int = 12, topGap: Int? = null) = LauncherPrefs(
        home = HomePrefs(desktopPaddingV = top),
        dock = DockPrefs(dockEnabled = true),
        search = SearchPrefs(
            searchBarConfig = SearchBarConfig(
                desktop = DesktopSearchBarConfig(placement = place.name, topGap = topGap)
            ).encode()
        )
    )

    @Test
    fun overTheGridItRunsFromTheStatusBar() {
        val room = MeasureBands.gridTop(HomeEnds.head(prefs(SearchBarPlacement.NONE, top = 20), seen))
        assertEquals(STATUS, room.from)
        assertEquals(20, room.length)
    }

    @Test
    fun overTheGridAtNoRoomItIsALineUnderTheStatusBar() {
        val room = MeasureBands.gridTop(HomeEnds.head(prefs(SearchBarPlacement.NONE, top = 0), seen))
        assertEquals(Stretch(STATUS, STATUS), room)
    }

    @Test
    fun overTheGridItRunsFromABarAtTheTop() {
        val top = BottomChrome.topBar(1f, STATUS, 10, 56)
        val room = MeasureBands.gridTop(HomeEnds.head(prefs(SearchBarPlacement.TOP, top = 20, topGap = 10), seen))
        assertEquals(top.pagerTop, room.from)
        assertEquals(20, room.length)
    }

    @Test
    fun aBarAtTheTopIsItsGapFromTheStatusBar() {
        val gap = MeasureBands.barTop(HomeEnds.head(prefs(SearchBarPlacement.TOP, topGap = 10), seen))!!
        assertEquals(STATUS, gap.from)
        assertEquals(10, gap.length)
        val none = MeasureBands.barTop(HomeEnds.head(prefs(SearchBarPlacement.TOP, topGap = 0), seen))!!
        assertEquals(0, none.length)
        assertNull(MeasureBands.barTop(HomeEnds.head(prefs(SearchBarPlacement.DOCK_ABOVE), seen)))
    }

    // The prefs' own layout: the room under the grid is what GridRoom says.
    @Test
    fun fromThePrefsTheRoomUnderTheGridIsTheOneSet() {
        val prefs = GridRoom.withBottom(prefs(SearchBarPlacement.DOCK_ABOVE), 30)
        val spec = HomeEnds.spec(prefs, seen)
        assertEquals(30, MeasureBands.gridBottom(MeasureBands.foot(spec, BottomChrome.layout(spec))).length)
    }

    @Test
    fun eachMeasureIsShownOnTheEndThatHasIt() {
        val ends = foot(spec(slot = BarSlot.ABOVE_DOCK))
        val head = HomeEnds.head(prefs(SearchBarPlacement.TOP), seen)
        fun scene(measure: Measure) = MeasureBands.scene(measure, { ends }, { head })
        assertNull(scene(Measure.GRID_SIDES))
        assertIs<MeasureScene.Head>(scene(Measure.GRID_TOP))
        assertIs<MeasureScene.Head>(scene(Measure.BAR_TOP))
        assertIs<MeasureScene.Foot>(scene(Measure.GRID_BOTTOM))
        assertIs<MeasureScene.Foot>(scene(Measure.DOCK_TO_BAR))
        assertIs<MeasureScene.Foot>(scene(Measure.BOTTOM_EDGE))
    }

    @Test
    fun atTheSidesTheBandsAreTheRowsOwnRoom() {
        val (start, end) = BandPlace.sides(left = 0f, right = 300f, inset = 24f, top = 10f, bottom = 90f)
        assertEquals(Band(0f, 10f, 24f, 90f), start)
        assertEquals(Band(276f, 10f, 300f, 90f), end)
        val none = BandPlace.sides(0f, 300f, 0f, 10f, 90f)
        assertEquals(0f, none[0].right - none[0].left)
        assertEquals(300f, none[1].left)
    }

    @Test
    fun aCardTallEnoughShowsAnEndAtItsRealSize() {
        val fromBottom = EndFit(reach = 200, tall = 300, fromBottom = true)
        assertEquals(1f, fromBottom.scale)
        assertEquals(Band(0f, 240f, 320f, 250f), fromBottom.band(Stretch(50, 60), 320))
        val fromTop = EndFit(reach = 200, tall = 300, fromBottom = false)
        assertEquals(Band(0f, 50f, 320f, 60f), fromTop.band(Stretch(50, 60), 320))
    }

    @Test
    fun aShorterCardShowsItAllSmaller() {
        val fit = EndFit(reach = 400, tall = 200, fromBottom = true)
        assertEquals(0.5f, fit.scale)
        assertEquals(0f, fit.y(400))
        assertEquals(Band(0f, 170f, 320f, 175f), fit.band(Stretch(50, 60), 320))
    }

    @Test
    fun anEndIsDrawnAsFarAsItsGridAndALittleMore() {
        val ends = foot(spec(pagePadding = 20))
        assertEquals(1f, EndFit.of(ends, more = 28, tall = ends.grid + 28).scale)
        assertEquals(0.5f, EndFit.of(ends, more = 28, tall = (ends.grid + 28) / 2).scale)
    }

    @Test
    fun theNumberIsInATallBandElseOverItOrUnderItAtTheTop() {
        assertEquals(40f, BandPlace.plateTop(Band(0f, 30f, 100f, 70f), plate = 20f, gap = 4f))
        assertEquals(26f, BandPlace.plateTop(Band(0f, 50f, 100f, 50f), plate = 20f, gap = 4f))
        assertEquals(16f, BandPlace.plateTop(Band(0f, 10f, 100f, 12f), plate = 20f, gap = 4f))
    }

    private companion object {
        const val NAV = 48
        const val STATUS = 24
        const val DOCK = 80
        const val ICON_INSET = 6
    }
}
