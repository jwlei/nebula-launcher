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
import kotlin.test.assertNull

// The stretch a spacing bar marks in its preview has the home screen's own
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

    private fun head(prefs: LauncherPrefs) = HomeEnds.head(prefs, 1f, STATUS, 56)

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
        val room = MeasureBands.gridTop(head(prefs(SearchBarPlacement.NONE, top = 20)))
        assertEquals(STATUS, room.from)
        assertEquals(20, room.length)
    }

    @Test
    fun overTheGridAtNoRoomItIsALineUnderTheStatusBar() {
        val room = MeasureBands.gridTop(head(prefs(SearchBarPlacement.NONE, top = 0)))
        assertEquals(Stretch(STATUS, STATUS), room)
    }

    @Test
    fun overTheGridItRunsFromABarAtTheTop() {
        val top = BottomChrome.topBar(1f, STATUS, 10, 56)
        val room = MeasureBands.gridTop(head(prefs(SearchBarPlacement.TOP, top = 20, topGap = 10)))
        assertEquals(top.pagerTop, room.from)
        assertEquals(20, room.length)
    }

    @Test
    fun aBarAtTheTopIsItsGapFromTheStatusBar() {
        val gap = MeasureBands.barTop(head(prefs(SearchBarPlacement.TOP, topGap = 10)))!!
        assertEquals(STATUS, gap.from)
        assertEquals(10, gap.length)
        val none = MeasureBands.barTop(head(prefs(SearchBarPlacement.TOP, topGap = 0)))!!
        assertEquals(0, none.length)
        assertNull(MeasureBands.barTop(head(prefs(SearchBarPlacement.DOCK_ABOVE))))
    }

    // What stands over the foot is read from the prefs as the home screen
    // reads it: the room under the grid is the one set.
    @Test
    fun fromThePrefsThePageHasTheRoomSetUnderItsGrid() {
        val page = HomeEnds.page(GridRoom.withBottom(prefs(SearchBarPlacement.DOCK_ABOVE), 30), 1f)
        assertEquals(30, page.padding)
        assertEquals(true, page.roomSet)
        assertEquals(false, HomeEnds.page(prefs(SearchBarPlacement.DOCK_ABOVE), 1f).roomSet)
    }

    @Test
    fun eachMeasureIsAtTheEndThatHasIt() {
        assertNull(HomeEnd.of(Measure.GRID_SIDES))
        assertEquals(HomeEnd.HEAD, HomeEnd.of(Measure.GRID_TOP))
        assertEquals(HomeEnd.HEAD, HomeEnd.of(Measure.BAR_TOP))
        assertEquals(HomeEnd.FOOT, HomeEnd.of(Measure.GRID_BOTTOM))
        assertEquals(HomeEnd.FOOT, HomeEnd.of(Measure.DOCK_TO_BAR))
        assertEquals(HomeEnd.FOOT, HomeEnd.of(Measure.BOTTOM_EDGE))
    }

    @Test
    fun anEndHasOnlyItsOwnMeasures() {
        val ends = foot(spec(slot = BarSlot.ABOVE_DOCK, barGap = 14))
        val top = head(prefs(SearchBarPlacement.TOP, topGap = 10))
        assertEquals(MeasureBands.dockToBar(ends), MeasureBands.atFoot(Measure.DOCK_TO_BAR, ends))
        assertEquals(MeasureBands.gridBottom(ends), MeasureBands.atFoot(Measure.GRID_BOTTOM, ends))
        assertEquals(MeasureBands.bottomEdge(ends), MeasureBands.atFoot(Measure.BOTTOM_EDGE, ends))
        assertNull(MeasureBands.atFoot(Measure.GRID_TOP, ends))
        assertEquals(MeasureBands.gridTop(top), MeasureBands.atHead(Measure.GRID_TOP, top))
        assertEquals(MeasureBands.barTop(top), MeasureBands.atHead(Measure.BAR_TOP, top))
        assertNull(MeasureBands.atHead(Measure.GRID_BOTTOM, top))
    }

    // A preview lays the dock out as if it had no height and stacks the bar
    // on the view: the same numbers at the dock's real height are the picture.
    @Test
    fun theGapOverTheDockIsTheSameAtAnyDockHeight() {
        fun gap(dockHeight: Int): Stretch {
            val at = BottomChrome.Spec(
                density = 1f, landscape = false, navInset = NAV, dockEnabled = true, dockOverlay = false,
                dockBehindNav = false, dockFullBleed = false, dockHeight = dockHeight, dockIconInset = ICON_INSET,
                dockBare = false, slot = BarSlot.ABOVE_DOCK, arrowWanted = false, arrowHeight = 0,
                indicatorOn = false, pagePadding = 12, barGap = 14, pageRoomSet = true
            )
            return MeasureBands.dockToBar(MeasureBands.foot(at, BottomChrome.layout(at)))!!
        }
        assertEquals(14, gap(0).length)
        assertEquals(gap(0).from + DOCK, gap(DOCK).from)
        assertEquals(gap(0).to + DOCK, gap(DOCK).to)
    }

    @Test
    fun atTheSidesTheBandsAreTheRowsOwnRoom() {
        assertEquals(Band(8f, 24f, 312f, 30f), BandPlace.across(8f, 312f, upper = 24f, lower = 30f))
        assertEquals(Band(0f, 24f, 320f, 24f), BandPlace.across(0f, 320f, upper = 24f, lower = 20f))
        val (start, end) = BandPlace.sides(left = 0f, right = 300f, inset = 24f, top = 10f, bottom = 90f)
        assertEquals(Band(0f, 10f, 24f, 90f), start)
        assertEquals(Band(276f, 10f, 300f, 90f), end)
        val none = BandPlace.sides(0f, 300f, 0f, 10f, 90f)
        assertEquals(0f, none[0].right - none[0].left)
        assertEquals(300f, none[1].left)
    }

    @Test
    fun aCardTallEnoughShowsAnEndAtItsRealSize() {
        val foot = EndFit.of(HomeEnd.FOOT, Box(320, 200), Box(320, 300))
        assertEquals(1f, foot.scale)
        assertEquals(0, foot.left)
        assertEquals(100, foot.top)
        val head = EndFit.of(HomeEnd.HEAD, Box(320, 200), Box(320, 300))
        assertEquals(0, head.top)
    }

    @Test
    fun aShorterCardShowsItAllSmallerInItsMiddle() {
        val foot = EndFit.of(HomeEnd.FOOT, Box(320, 400), Box(320, 200))
        assertEquals(0.5f, foot.scale)
        assertEquals(80, foot.left)
        assertEquals(0, foot.top)
        val head = EndFit.of(HomeEnd.HEAD, Box(320, 400), Box(320, 200))
        assertEquals(0, head.top)
        assertEquals(80, head.left)
    }

    // The picture is as large at a bar's one end as at its other.
    @Test
    fun anEndHoldsItsSizeAsItsStretchMoves() {
        val short = EndFit.of(HomeEnd.FOOT, Box(320, 200), Box(320, 200), grows = 40)
        val long = EndFit.of(HomeEnd.FOOT, Box(320, 240), Box(320, 200), grows = 0)
        assertEquals(short.scale, long.scale)
        assertEquals(0, long.top)
    }

    @Test
    fun whatMayBeCutLeavesTheRestLargerWithTheFootStillOnTheCardsBottom() {
        val foot = EndFit.of(HomeEnd.FOOT, Box(320, 230), Box(320, 200), cut = 30)
        assertEquals(1f, foot.scale)
        assertEquals(-30, foot.top)
        assertEquals(0, EndFit.of(HomeEnd.HEAD, Box(320, 230), Box(320, 200), cut = 30).top)
    }

    @Test
    fun aStretchIsShownByItsTwoEdges() {
        val across = Band(60f, 30f, 260f, 40f)
        assertEquals(listOf(Band(60f, 30f, 260f, 30f), Band(60f, 40f, 260f, 40f)), edges(listOf(across)))
        val sides = BandPlace.sides(left = 0f, right = 300f, inset = 24f, top = 10f, bottom = 90f)
        assertEquals(listOf(0f, 24f, 276f, 300f), edges(sides).map { it.left })
        assertEquals(listOf(0f, 24f, 276f, 300f), edges(sides).map { it.right })
        assertEquals(emptyList(), edges(emptyList()))
    }

    private fun edges(lit: List<Band>) = BandPlace.lines(lit, close = 5f).map { it.edge }

    @Test
    fun aStretchOfNothingIsOneLine() =
        assertEquals(1, edges(listOf(Band(60f, 30f, 260f, 30f))).size)

    // An edge with a border to see gets no line, and with one at both there
    // is nothing to draw.
    @Test
    fun anEdgeThatIsSeenGetsNoLine() {
        val across = Band(60f, 30f, 260f, 40f)
        assertEquals(listOf(40f), edges(listOf(across.copy(near = false))).map { it.top })
        assertEquals(listOf(30f), edges(listOf(across.copy(far = false))).map { it.top })
        assertEquals(emptyList(), edges(listOf(across.copy(near = false, far = false))))
        assertEquals(emptyList(), edges(listOf(across.copy(bottom = 30f, near = false))))
    }

    @Test
    fun linesThatWouldTouchAreDrawnAtDifferentEnds() {
        val near = BandPlace.lines(listOf(Band(60f, 30f, 260f, 34f)), close = 5f)
        assertEquals(listOf(true to false, false to true), near.map { it.atStart to it.atEnd })
        val apart = BandPlace.lines(listOf(Band(60f, 30f, 260f, 35f)), close = 5f)
        assertEquals(listOf(true to true, true to true), apart.map { it.atStart to it.atEnd })
    }

    // A dock and a bar with backgrounds have borders at both ends of the gap
    // between them; a dock without one, or a see-through navigation bar, none.
    @Test
    fun theBordersAreThoseThatShow() {
        val foot = foot(spec(BarSlot.ABOVE_DOCK, barGap = 10))
        val gap = MeasureBands.dockToBar(foot)!!
        fun seen(dock: Boolean, nav: Boolean = false) =
            SeenEdges(dock = dock, bar = true, nav = nav, status = false).atFoot(foot)
        assertEquals(
            listOf(true, true), listOf(gap.from, gap.to).map { SeenEdges.isOn(it, seen(dock = true)) }
        )
        assertEquals(
            listOf(false, true), listOf(gap.from, gap.to).map { SeenEdges.isOn(it, seen(dock = false)) }
        )
        assertEquals(false, SeenEdges.isOn(NAV, seen(dock = true)))
        assertEquals(true, SeenEdges.isOn(NAV, seen(dock = true, nav = true)))
    }

    @Test
    fun theDotsFadeInFromTheEndsAndStayInTheCard() {
        val card = Band(2f, 2f, 98f, 48f)
        val line = EdgeLine(Band(10f, 20f, 90f, 20f))
        val across = BandPlace.dots(line, step = 10f, card = card)
        assertEquals(
            listOf(Dot(10f, 20f, 1f), Dot(90f, 20f, 1f), Dot(20f, 20f, 0.5f), Dot(80f, 20f, 0.5f)), across
        )
        val start = BandPlace.dots(line.copy(atEnd = false), step = 10f, card = card)
        assertEquals(listOf(10f, 20f), start.map { it.x })
        val down = BandPlace.dots(EdgeLine(Band(0f, 0f, 0f, 60f)), step = 23f, card = card)
        assertEquals(listOf(Dot(2f, 2f, 1f), Dot(2f, 48f, 1f)), down)
    }

    private companion object {
        const val NAV = 48
        const val STATUS = 24
        const val DOCK = 80
        const val ICON_INSET = 6
    }
}
