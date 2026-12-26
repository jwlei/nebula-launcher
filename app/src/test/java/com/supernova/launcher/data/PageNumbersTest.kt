package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

// The page in view keeps its place when Desktop previews move or remove one.
class PageNumbersTest {

    private fun moved(from: Int, to: Int) = (0..3).map { PageNumbers.afterMove(it, from, to) }

    private fun removed(page: Int) = (0..3).map { PageNumbers.afterRemoval(it, page) }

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

    // Those after it move down and those before it stay. In view itself, it
    // gives way to the one before it, the first page to the one after.
    @Test
    fun aPageRemovedMovesThoseAfterItDown() {
        assertEquals("the first", listOf(0, 0, 1, 2), removed(0))
        assertEquals("the second", listOf(0, 0, 1, 2), removed(1))
        assertEquals("the third", listOf(0, 1, 1, 2), removed(2))
        assertEquals("the last", listOf(0, 1, 2, 2), removed(3))
    }
}
