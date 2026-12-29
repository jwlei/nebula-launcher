package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.ui.BottomChrome
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.HomeEnds
import com.jwlei.nebula.ui.settings.Measure

// Nebula: a rectangle of a preview that a measure lights, in the preview's px.
// One with no height (or width) is a stretch of 0: it is drawn as a line.
internal data class Band(val left: Float, val top: Float, val right: Float, val bottom: Float)

// From one edge to the next along the screen's height, in px from the end of
// the screen it is counted from. Never backwards: what overlaps is 0 long.
internal data class Stretch(val from: Int, val to: Int) {
    val length: Int get() = to - from

    companion object {
        fun of(from: Int, to: Int) = Stretch(from, maxOf(from, to))
    }
}

// What a measure is shown on.
internal sealed interface MeasureScene {
    // The preview's own picture has the stretch: these are its edges there.
    class Picture(val bands: List<Band>) : MeasureScene

    // The picture has not: the end of the home screen that has it is drawn
    // over it, from the numbers the home screen lays itself out with.
    class Foot(val foot: MeasureBands.Foot, val stretch: Stretch) : MeasureScene
    class Head(val head: HomeEnds.Head, val stretch: Stretch) : MeasureScene
}

// Nebula: where each Measure's stretch lies, from the home screen's own
// layout numbers (BottomChrome, HomeEnds) and nothing else, apart from any
// view so it can be tested.
internal object MeasureBands {

    // The bottom of the home screen, each a height over the window's bottom
    // edge in px: the navigation bar's top, the dock and a search bar by it
    // (null: none there), how high the dock is seen to reach (its icons with
    // no background) and where the grid's last row ends.
    class Foot(val nav: Int, val dock: Stretch?, val dockSeenTop: Int, val bar: Stretch?, val grid: Int)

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
        )
    }

    // From the top of what the grid ends on, the dock or the bar, to the grid.
    // On nothing it ends on the navigation bar.
    fun gridBottom(foot: Foot): Stretch {
        val under = maxOf(foot.dock?.to ?: foot.nav, foot.bar?.to ?: foot.nav)
        return Stretch.of(under, foot.grid)
    }

    // Between the dock and the bar, from the upper edge of the lower one;
    // null without both.
    fun dockToBar(foot: Foot): Stretch? {
        val dock = foot.dock
        val bar = foot.bar
        return when {
            dock == null || bar == null -> null
            bar.from > dock.from -> Stretch.of(foot.dockSeenTop, bar.from)
            else -> Stretch.of(bar.to, dock.from)
        }
    }

    // From the navigation bar up to the lower of the dock and the bar; null
    // with neither. One that runs behind the navigation bar is 0 from it.
    fun bottomEdge(foot: Foot): Stretch? {
        val lowest = listOfNotNull(foot.dock?.from, foot.bar?.from).minOrNull() ?: return null
        return Stretch.of(foot.nav, lowest)
    }

    // From the status bar, or the bar under it, down to the grid.
    fun gridTop(head: HomeEnds.Head): Stretch = Stretch.of(head.bar?.second ?: head.status, head.grid)

    // From the status bar down to the bar; null with no bar at the top.
    fun barTop(head: HomeEnds.Head): Stretch? = head.bar?.let { Stretch.of(head.status, it.first) }

    // The end of the screen that has measure, with its stretch; null where
    // the screen as set has no such stretch, or it is not at an end (the sides).
    fun scene(measure: Measure, foot: () -> Foot, head: () -> HomeEnds.Head): MeasureScene? =
        if (measure in AT_FOOT) atFoot(measure, foot()) else atHead(measure, head())

    private fun atFoot(measure: Measure, foot: Foot): MeasureScene? = when (measure) {
        Measure.GRID_BOTTOM -> gridBottom(foot)
        Measure.DOCK_TO_BAR -> dockToBar(foot)
        else -> bottomEdge(foot)
    }?.let { MeasureScene.Foot(foot, it) }

    private fun atHead(measure: Measure, head: HomeEnds.Head): MeasureScene? = when (measure) {
        Measure.GRID_TOP -> gridTop(head)
        Measure.BAR_TOP -> barTop(head)
        else -> null
    }?.let { MeasureScene.Head(head, it) }

    private val AT_FOOT = setOf(Measure.GRID_BOTTOM, Measure.DOCK_TO_BAR, Measure.BOTTOM_EDGE)
}

// Nebula: an end of the screen in a card tall px high: reach px of it from
// that end, at its real size, or smaller where the card is shorter.
internal class EndFit(reach: Int, private val tall: Int, private val fromBottom: Boolean) {
    val scale: Float = if (reach <= tall || reach <= 0) 1f else tall.toFloat() / reach

    // Where in the card a height (or depth) of the screen is.
    fun y(at: Int): Float = if (fromBottom) tall - at * scale else at * scale

    // The stretch across a card so wide.
    fun band(stretch: Stretch, width: Int): Band {
        val a = y(stretch.from)
        val b = y(stretch.to)
        return Band(0f, minOf(a, b), width.toFloat(), maxOf(a, b))
    }

    companion object {
        // All the end has, and more px of the grid.
        fun of(foot: MeasureBands.Foot, more: Int, tall: Int): EndFit =
            EndFit(maxOf(foot.grid, foot.dock?.to ?: 0, foot.bar?.to ?: 0, foot.nav) + more, tall, true)

        fun of(head: HomeEnds.Head, more: Int, tall: Int): EndFit =
            EndFit(maxOf(head.grid, head.bar?.second ?: 0) + more, tall, false)
    }
}

// Nebula: bands on a preview's own picture, and where a band's number goes.
internal object BandPlace {

    // The room at both sides of what lies from left to right, inset wide.
    fun sides(left: Float, right: Float, inset: Float, top: Float, bottom: Float): List<Band> = listOf(
        Band(left, top, left + inset, bottom),
        Band(right - inset, top, right, bottom)
    )

    // From an upper edge down to a lower one, across what is so wide.
    fun across(width: Float, upper: Float, lower: Float): Band = Band(0f, upper, width, maxOf(upper, lower))

    // Where the number's plate goes by a band across the card: in the band
    // where that is tall enough, else over it, or under it at the card's top.
    fun plateTop(band: Band, plate: Float, gap: Float): Float {
        val height = band.bottom - band.top
        return when {
            height >= plate + 2 * gap -> band.top + (height - plate) / 2
            band.top - gap - plate >= 0f -> band.top - gap - plate
            else -> band.bottom + gap
        }
    }
}
