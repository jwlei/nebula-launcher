package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// The row's pages as Desktop previews lays them out: the first and last are
// narrower, with one arrow each. Then the grid's, all alike.
class PreviewPlacesTest {

    private val gap = 10
    private val lefts = listOf(0, 90, 200, 310)
    private val rights = listOf(80, 190, 300, 390)

    private fun places(from: Int) =
        PreviewPlaces(lefts.zip(rights) { left, right -> PreviewBox(left, 0, right, 100) }, from, gap)

    private fun PreviewPlaces.nearest(left: Float) = nearest(left, 0f)

    // Three columns of 100 by 200, touching: 0 1 2 / 3 4 5 / 6.
    private val cells = List(7) { PreviewBox(it % 3 * 100, it / 3 * 200, it % 3 * 100 + 100, it / 3 * 200 + 200) }

    private fun grid(from: Int) = PreviewPlaces(cells, from, 0)

    private fun offsets(from: Int, to: Int) = lefts.indices.map { places(from).offset(it, to) }
        .onEach { assertEquals(0, it.y) }.map { it.x }

    @Test
    fun aPageNotDraggedStaysInItsPlace() {
        assertEquals(1, places(1).nearest(90f))
        assertEquals(listOf(0, 0, 0, 0), offsets(1, 1))
    }

    @Test
    fun aPageTakesAPlaceOnceItIsNearerThanItsOwn() {
        // From 90, the next place starts at 200.
        assertEquals(1, places(1).nearest(144f))
        assertEquals(2, places(1).nearest(146f))
        // And the first at 0.
        assertEquals(1, places(1).nearest(46f))
        assertEquals(0, places(1).nearest(44f))
    }

    @Test
    fun pastTheEndsItIsTheFirstOrLastPlace() {
        assertEquals(0, places(2).nearest(-500f))
        assertEquals(3, places(0).nearest(5_000f))
    }

    @Test
    fun thePagesPassedCloseUpByTheHeldPagesWidth() {
        // The narrow first page goes last: the others move up by 80 and the
        // gap, and it ends where the last one did.
        assertEquals(listOf(310, -90, -90, -90), offsets(0, 3))
        assertEquals(listOf(0, 90, 90, -220), offsets(3, 1))
    }

    @Test
    fun thePagesKeepTheirGapsWhereverOneLands() {
        for (from in lefts.indices) for (to in lefts.indices) {
            val moved = offsets(from, to)
            val edges = lefts.indices.map { lefts[it] + moved[it] to rights[it] + moved[it] }.sortedBy { it.first }
            edges.zipWithNext { a, b -> assertEquals("$from to $to", gap, b.first - a.second) }
            assertEquals("$from to $to", to, places(from).nearest((lefts[from] + moved[from]).toFloat()))
        }
    }

    @Test
    fun aRightToLeftRowMovesTheOtherWay() {
        val mirrored = PreviewPlaces(
            lefts.zip(rights) { left, right -> PreviewBox(390 - right, 0, 390 - left, 100) }, 0, gap
        )
        assertEquals(listOf(-310, 90, 90, 90), lefts.indices.map { mirrored.offset(it, 3).x })
        assertEquals(3, mirrored.nearest(0f))
        assertEquals(0, mirrored.nearest(310f))
    }

    // However far below or above the row the finger goes.
    @Test
    fun theRowTakesNoNoticeOfUpAndDown() {
        assertEquals(1, places(1).nearest(144f, 900f))
        assertEquals(2, places(1).nearest(146f, 900f))
    }

    @Test
    fun inTheGridAPageLandsWhereItIsHeld() {
        assertEquals(4, grid(0).nearest(110f, 190f))
        assertEquals(1, grid(0).nearest(110f, 90f))
        assertEquals(6, grid(0).nearest(10f, 500f))
        // Past the last page, its place is still the nearest.
        assertEquals(6, grid(4).nearest(20f, 5_000f))
        assertEquals(4, grid(4).nearest(100f, 200f))
    }

    @Test
    fun inTheGridTheOthersCloseUpInReadingOrder() {
        for (from in cells.indices) for (to in cells.indices) {
            val order = cells.indices.toMutableList().apply { add(to, removeAt(from)) }
            order.forEachIndexed { place, page ->
                val moved = grid(from).offset(page, to)
                val stands = cells[page].left + moved.x to cells[page].top + moved.y
                assertEquals("$from to $to, page $page", cells[place].left to cells[place].top, stands)
            }
        }
    }
}
