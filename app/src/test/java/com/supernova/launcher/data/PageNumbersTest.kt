package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

// The page in view keeps its place when Desktop previews move or remove one.
class PageNumbersTest {

    private fun moved(from: Int, to: Int) = (0..3).map { PageNumbers.afterMove(it, from, to) }

    private fun without(removed: Int) = (0..3).map { PageNumbers.afterRemoval(it, removed) }

    @Test
    fun aMoveTakesThePagesBetweenAlong() {
        assertEquals(listOf(1, 0, 2, 3), moved(from = 0, to = 1))
        assertEquals(listOf(3, 0, 1, 2), moved(from = 0, to = 3))
        assertEquals(listOf(1, 2, 0, 3), moved(from = 2, to = 0))
        assertEquals(listOf(0, 1, 2, 3), moved(from = 2, to = 2))
    }

    @Test
    fun pagesTakenAwayMoveThoseAfterThemDown() {
        assertEquals(listOf(0, 1, 1, 2, 2, 3), (0..5).map { PageNumbers.without(it, gone = listOf(1, 3)) })
    }

    @Test
    fun aPageRemovedBeforeTheOneInViewMovesItDown() {
        assertEquals(1, without(removed = 0)[2])
        assertEquals(2, without(removed = 1)[3])
    }

    @Test
    fun aPageRemovedAfterTheOneInViewLeavesIt() {
        assertEquals(0, without(removed = 1)[0])
        assertEquals(2, without(removed = 3)[2])
    }

    @Test
    fun thePageInViewRemovedLandsOnTheOneBefore() {
        assertEquals(1, without(removed = 2)[2])
        assertEquals(0, without(removed = 0)[0])
    }
}
