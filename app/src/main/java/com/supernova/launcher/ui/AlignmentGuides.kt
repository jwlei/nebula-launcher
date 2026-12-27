package com.supernova.launcher.ui

import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.isLargeIcon
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// Nebula: the thin lines that show what a widget, or an icon larger than a
// cell, lines up with as it is moved or resized (DropFrameView): the edges and
// centres of the other items on the page, and the page's middle. Few at a
// time, or everything on a grid would light up. In pixels; pure, for tests.
object AlignmentGuides {

    // How near two lines are and still one, on screen.
    const val TOLERANCE_DP = 0.5f

    enum class Edge { LEFT, TOP, RIGHT, BOTTOM }

    // What of the item is lined up.
    sealed interface Rule {
        // Nothing: a plain icon or folder follows the grid, as do the ones
        // beside it.
        data object None : Rule

        // All of it, as it is moved: one line for each item and way, the best
        // two each way, each to the near end of the nearest item it meets.
        data object Moved : Rule

        // The edges being dragged: a line for each, to the far end of the
        // furthest item.
        data class Resized(val edges: Set<Edge>) : Rule
    }

    // The rule for moving `item`; null is one that isn't on the page yet.
    fun moving(item: LauncherItem?): Rule =
        if (item != null && (item.itemType == ItemType.WIDGET || item.isLargeIcon)) Rule.Moved else Rule.None

    // While moved: at once down the page, and as many across it.
    private const val MOST = 2

    data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float)

    // The page's cells, and how near counts as in line. evenAcross and
    // evenDown: its middle is marked that way already (EvenRoom), so nothing
    // more is drawn there.
    data class Page(
        val box: Box,
        val tolerance: Float,
        val evenAcross: Boolean = false,
        val evenDown: Boolean = false
    )

    // vertical: down the page at x `at`, `from` one y `to` another; else
    // across it at y `at`. centre: it runs through a centre. wholePage: it is
    // the page's middle, and runs from edge to edge.
    data class Guide(
        val vertical: Boolean,
        val at: Float,
        val from: Float,
        val to: Float,
        val centre: Boolean,
        val wholePage: Boolean = false
    )

    // An item seen along one axis: the lines it has there, and the stretch
    // it takes along them.
    private class Lines(val start: Float, val end: Float, val from: Float, val to: Float) {
        val middle = (start + end) / 2f
    }

    // Best first.
    private enum class Kind { CENTRES, EDGES, EDGE_TO_CENTRE }

    // One of the moved item's lines on one of another's. gap: how far apart
    // the two are along it. wholePage: the other is the page.
    private class Meeting(
        val at: Float,
        val kind: Kind,
        val other: Lines,
        val gap: Float,
        val wholePage: Boolean = false
    )

    fun of(item: Box, others: List<Box>, page: Page, rule: Rule): List<Guide> = when (rule) {
        Rule.None -> emptyList()
        Rule.Moved -> ofMoved(item, others, page)
        is Rule.Resized -> rule.edges.mapNotNull { ofEdge(item, it, others, page) }
    }

    private fun ofEdge(item: Box, edge: Edge, others: List<Box>, page: Page): Guide? {
        val vertical = edge == Edge.LEFT || edge == Edge.RIGHT
        val own = if (vertical) across(item) else down(item)
        val at = if (edge == Edge.LEFT || edge == Edge.TOP) own.start else own.end
        fun near(line: Float) = abs(line - at) <= page.tolerance
        val lines = others.map { if (vertical) across(it) else down(it) }
        val edges = lines.filter { near(it.start) || near(it.end) }
        val pageLines = if (vertical) across(page.box) else down(page.box)
        val centres = (lines + pageLines).filter { near(it.middle) }
        val met = edges + centres
        if (met.isEmpty()) return null
        return Guide(
            vertical, at, min(own.from, met.minOf { it.from }), max(own.to, met.maxOf { it.to }),
            centre = edges.isEmpty(), wholePage = pageLines in centres
        )
    }

    private fun ofMoved(moved: Box, others: List<Box>, page: Page): List<Guide> {
        val vertical = along(across(moved), others.map(::across), across(page.box), page.tolerance, page.evenAcross)
        val level = along(down(moved), others.map(::down), down(page.box), page.tolerance, page.evenDown)
        return vertical.map { it.guide(vertical = true) } + level.map { it.guide(vertical = false) }
    }

    private fun across(box: Box) = Lines(box.left, box.right, box.top, box.bottom)

    private fun down(box: Box) = Lines(box.top, box.bottom, box.left, box.right)

    private class Line(val at: Float, val meetings: List<Meeting>, val moved: Lines) {
        val kind: Kind = meetings.minOf { it.kind }
        val gap: Float = meetings.minOf { it.gap }

        // From the moved item to the near end of the nearest item it meets on
        // each side; the page's middle all the way.
        fun guide(vertical: Boolean): Guide {
            val centre = kind != Kind.EDGES
            meetings.firstOrNull { it.wholePage }
                ?.let { return Guide(vertical, at, it.other.from, it.other.to, centre, wholePage = true) }
            val before = meetings.filter { it.other.from < moved.from }
                .minByOrNull { max(0f, moved.from - it.other.to) }
            val after = meetings.filter { it.other.to > moved.to }
                .minByOrNull { max(0f, it.other.from - moved.to) }
            return Guide(
                vertical, at, min(moved.from, before?.other?.to ?: moved.from),
                max(moved.to, after?.other?.from ?: moved.to), centre
            )
        }
    }

    private fun along(
        moved: Lines,
        others: List<Lines>,
        page: Lines,
        tolerance: Float,
        middleMarked: Boolean
    ): List<Line> {
        val met = others.mapNotNull { meeting(moved, it, tolerance) } +
            listOfNotNull(pageMiddle(moved, page, tolerance))
        return met.groupBy { it.at }
            .filterKeys { !middleMarked || it != moved.middle }
            .map { (at, meetings) -> Line(at, meetings, moved) }
            .sortedWith(compareBy({ it.kind }, { it.gap }))
            .take(MOST)
    }

    // The one line that says how `moved` stands to `other`. As wide as each
    // other and in line, both edges meet and so do the centres: the centre
    // says it alone.
    private fun meeting(moved: Lines, other: Lines, tolerance: Float): Meeting? {
        fun near(a: Float, b: Float) = abs(a - b) <= tolerance
        fun onEdge(at: Float) = near(at, other.start) || near(at, other.end)
        val gap = max(0f, max(other.from - moved.to, moved.from - other.to))
        val (at, kind) = when {
            near(moved.middle, other.middle) -> moved.middle to Kind.CENTRES
            onEdge(moved.start) -> moved.start to Kind.EDGES
            onEdge(moved.end) -> moved.end to Kind.EDGES
            onEdge(moved.middle) -> moved.middle to Kind.EDGE_TO_CENTRE
            near(moved.start, other.middle) -> moved.start to Kind.EDGE_TO_CENTRE
            near(moved.end, other.middle) -> moved.end to Kind.EDGE_TO_CENTRE
            else -> return null
        }
        return Meeting(at, kind, other, gap)
    }

    // The page has one line, its middle, which runs its whole length.
    private fun pageMiddle(moved: Lines, page: Lines, tolerance: Float): Meeting? {
        val at = listOf(moved.middle, moved.start, moved.end).firstOrNull { abs(it - page.middle) <= tolerance }
        return at?.let {
            Meeting(it, if (it == moved.middle) Kind.CENTRES else Kind.EDGE_TO_CENTRE, page, 0f, wholePage = true)
        }
    }
}
