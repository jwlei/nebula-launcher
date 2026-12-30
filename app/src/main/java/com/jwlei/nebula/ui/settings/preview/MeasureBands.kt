package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.ui.BottomChrome
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.HomeEnds
import com.jwlei.nebula.ui.settings.Measure

// Nebula: a rectangle of a preview that a measure marks, in the preview's px.
// One with no height (or width) is a stretch of 0. near and far: whether its
// upper (or left) and its lower (or right) edge need a line to be seen, which
// one on a border there is to see doesn't.
internal data class Band(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val near: Boolean = true,
    val far: Boolean = true
)

// An edge to be drawn, and at which of its ends.
internal data class EdgeLine(val edge: Band, val atStart: Boolean = true, val atEnd: Boolean = true)

// A dot of one: where, and how much of it shows, 0 to 1.
internal data class Dot(val x: Float, val y: Float, val shown: Float)

// From one edge to the next along the screen's height, in px from the end of
// the screen it is counted from. Never backwards: what overlaps is 0 long.
internal data class Stretch(val from: Int, val to: Int) {
    val length: Int get() = to - from

    companion object {
        fun of(from: Int, to: Int) = Stretch(from, maxOf(from, to))
    }
}

// Nebula: where each Measure's stretch lies, from the layout numbers a
// preview's picture of the home screen was laid out with (BottomChrome,
// HomeEnds) and nothing else, apart from any view so it can be tested.
internal object MeasureBands {

    // The bottom of the home screen, each a height over the window's bottom
    // edge in px: the navigation bar's top, the dock and a search bar by it
    // (null: none there), how high the dock is seen to reach (its icons with
    // no background) and where the grid's last row ends. seenBottom and
    // floor are the dock's lower edge as a bar under it and as its distance
    // from the navigation bar count it, and gridRoom is the room under the
    // grid as its row reads it.
    class Foot(val nav: Int, val dock: Stretch?, val dockSeenTop: Int, val bar: Stretch?, val grid: Int) {
        var dockSeenBottom: Int = dock?.from ?: 0
        var dockFloor: Int = dock?.from ?: 0
        var gridRoom: Int = 0
    }

    fun foot(s: BottomChrome.Spec, r: BottomChrome.Result): Foot {
        val dock = if (s.dockEnabled) Stretch(r.dockBottom, r.dockBottom + s.dockHeight) else null
        val barShown = s.slot != null && s.slot != BarSlot.TOP
        val bar = if (barShown) Stretch(r.barBottom, r.barBottom + (s.barHeight * s.density).toInt()) else null
        return Foot(
            nav = s.navInset,
            dock = dock,
            dockSeenTop = (dock?.to ?: 0) - if (s.dockBare) s.dockIconInset else 0,
            bar = bar,
            grid = r.pagerBottom + s.pagePadding
        ).also {
            val from = dock?.from ?: 0
            // With no background the gap to a bar under it is from its icons.
            it.dockSeenBottom = from + if (s.dockBare) s.dockIconFoot else 0
            // Its margin is to the background's edge, which the lift that
            // keeps the icons in place moves the dock itself away from.
            it.dockFloor = from - if (s.dockBehindNav || s.slot == BarSlot.BELOW_DOCK) 0 else s.dockLift
            it.gridRoom = s.pagePadding + band(s, dock, bar)
        }
    }

    // Unset, the room under the grid over a bar has the bar's band in it
    // (GridRoom.bottomUnset).
    private fun band(s: BottomChrome.Spec, dock: Stretch?, bar: Stretch?): Int {
        val barOnTop = bar != null && !s.dockOverlay && bar.to >= (dock?.to ?: 0)
        if (s.pageRoomSet || s.landscape || !barOnTop) return 0
        return ((BottomChrome.BAR_BAND_DP - BottomChrome.SEARCH_BAR_HEIGHT_DP) / 2 * s.density).toInt()
    }

    // The room under the grid's last row, as long as its row reads: what the
    // page indicator or the swipe arrow keep under it besides is left out.
    fun gridBottom(foot: Foot): Stretch = Stretch(foot.grid - foot.gridRoom, foot.grid)

    // Between the dock and the bar, from the upper edge of the lower one;
    // null without both.
    fun dockToBar(foot: Foot): Stretch? {
        val dock = foot.dock
        val bar = foot.bar
        return when {
            dock == null || bar == null -> null
            bar.from > dock.from -> Stretch.of(foot.dockSeenTop, bar.from)
            else -> Stretch.of(bar.to, foot.dockSeenBottom)
        }
    }

    // From the navigation bar up to the lower of the dock and the bar; null
    // with neither. One that runs behind the navigation bar is 0 from it.
    fun bottomEdge(foot: Foot): Stretch? {
        val lowest = listOfNotNull(foot.dock?.let { foot.dockFloor }, foot.bar?.from).minOrNull() ?: return null
        return Stretch.of(foot.nav, lowest)
    }

    // From the status bar, or the bar under it, down to the grid.
    fun gridTop(head: HomeEnds.Head): Stretch = Stretch.of(head.gridFrom, head.grid)

    // From the status bar down to the bar; null with no bar at the top.
    fun barTop(head: HomeEnds.Head): Stretch? = head.bar?.let { Stretch.of(head.status, it.first) }

    // The measure's stretch at the foot; null where the screen as set has
    // none, or the measure is not there.
    fun atFoot(measure: Measure, foot: Foot): Stretch? = when (measure) {
        Measure.GRID_BOTTOM -> gridBottom(foot)
        Measure.DOCK_TO_BAR -> dockToBar(foot)
        Measure.BOTTOM_EDGE -> bottomEdge(foot)
        else -> null
    }

    // And at the top.
    fun atHead(measure: Measure, head: HomeEnds.Head): Stretch? = when (measure) {
        Measure.GRID_TOP -> gridTop(head)
        Measure.BAR_TOP -> barTop(head)
        else -> null
    }
}

// Nebula: bands on a preview's own picture, and the dotted lines that show them.
internal object BandPlace {

    // The room at both sides of what lies from left to right, inset wide.
    fun sides(left: Float, right: Float, inset: Float, top: Float, bottom: Float): List<Band> = listOf(
        Band(left, top, left + inset, bottom),
        Band(right - inset, top, right, bottom)
    )

    // From an upper edge down to a lower one, across what lies from left to
    // right.
    fun across(left: Float, right: Float, upper: Float, lower: Float): Band =
        Band(left, upper, right, maxOf(upper, lower))

    // The edges a stretch is shown by, each a band of no width or height: the
    // left and right one of the two sides, the upper and lower one of a band
    // across. One for a stretch of 0, whose edges are the same, and none
    // where there is a border to see. Two closer than close would run into
    // each other: the first is then drawn at its start alone and the second
    // at its end.
    fun lines(lit: List<Band>, close: Float): List<EdgeLine> = lit.flatMap { band ->
        val across = lit.size != 2
        val near = if (across) band.copy(bottom = band.top) else band.copy(right = band.left)
        val far = if (across) band.copy(top = band.bottom) else band.copy(left = band.right)
        val length = if (across) band.bottom - band.top else band.right - band.left
        when {
            length == 0f -> listOfNotNull(EdgeLine(near).takeIf { band.near && band.far })
            band.near && band.far && length < close ->
                listOf(EdgeLine(near, atEnd = false), EdgeLine(far, atStart = false))
            else -> listOfNotNull(EdgeLine(near).takeIf { band.near }, EdgeLine(far).takeIf { band.far })
        }
    }

    // The dots along an edge, a step apart, in from its ends and fainter the
    // further in, so its middle is open; none outside the card.
    fun dots(line: EdgeLine, step: Float, card: Band): List<Dot> {
        val edge = line.edge
        val left = edge.left.within(card.left, card.right)
        val right = edge.right.within(card.left, card.right)
        val top = edge.top.within(card.top, card.bottom)
        val bottom = edge.bottom.within(card.top, card.bottom)
        val length = maxOf(right - left, bottom - top)
        val piece = length * END_SHARE
        val wide = right - left >= bottom - top
        return List((piece / step).toInt() + 1) { it * step }.flatMap { inward ->
            val shown = if (piece > 0f) 1f - inward / piece else 1f
            fun at(along: Float) = if (wide) Dot(left + along, top, shown) else Dot(left, top + along, shown)
            listOfNotNull(at(inward).takeIf { line.atStart }, at(length - inward).takeIf { line.atEnd })
        }.filter { it.shown > 0f }.distinct()
    }

    // How much of an edge is drawn in from each of its ends.
    private const val END_SHARE = 0.25f

    private fun Float.within(from: Float, to: Float): Float = coerceIn(from, maxOf(from, to))
}
