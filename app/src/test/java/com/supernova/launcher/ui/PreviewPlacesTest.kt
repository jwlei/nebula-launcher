package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// The row's pages as Desktop previews lays them out: the first and last are
// narrower, with one arrow each.
class PreviewPlacesTest {

    private val gap = 10
    private val lefts = listOf(0, 90, 200, 310)
    private val rights = listOf(80, 190, 300, 390)

    private fun places(from: Int) = PreviewPlaces(lefts, rights, from, gap)

    private fun offsets(from: Int, to: Int) = lefts.indices.map { places(from).offset(it, to) }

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
        val mirrored = PreviewPlaces(rights.map { 390 - it }, lefts.map { 390 - it }, 0, gap)
        assertEquals(listOf(-310, 90, 90, 90), lefts.indices.map { mirrored.offset(it, 3) })
        assertEquals(3, mirrored.nearest(0f))
        assertEquals(0, mirrored.nearest(310f))
    }
}
