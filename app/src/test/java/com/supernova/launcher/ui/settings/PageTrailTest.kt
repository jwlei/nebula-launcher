package com.supernova.launcher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageTrailTest {

    private val trail = PageTrail()

    @Test
    fun backReturnsTheWayThePagesWereOpened() {
        trail.leave(PageTrail.ROOT, SEARCH)
        trail.leave(SEARCH, SEARCH_BAR)

        assertEquals(SEARCH, trail.back())
        assertEquals(PageTrail.ROOT, trail.back())
    }

    @Test
    fun theSamePageReturnsToWhicheverOneOpenedIt() {
        trail.leave(PageTrail.ROOT, HOME)
        trail.leave(HOME, SEARCH_BAR)

        assertEquals(HOME, trail.back())
    }

    @Test
    fun aPageOpenedFromOutsideClimbsALevelAtATime() {
        trail.leave(PageTrail.ROOT, SEARCH)
        trail.enter(SEARCH_BAR, mapOf(SEARCH_BAR to HOME)::get)

        assertEquals(HOME, trail.back())
        assertEquals(PageTrail.ROOT, trail.back())
        assertNull(trail.back())
    }

    // The Theme tab: Back goes to Settings, not out, nor to the page before.
    @Test
    fun aPageWithNoneAboveItReturnsToTheMainList() {
        trail.leave(PageTrail.ROOT, SEARCH)
        trail.enter(HOME) { null }

        assertEquals(PageTrail.ROOT, trail.back())
        assertNull(trail.back())
    }

    @Test
    fun aRowOfTheSamePageIsNoStep() {
        trail.leave(SEARCH, SEARCH)

        assertTrue(trail.isEmpty)
    }

    @Test
    fun theTrailOutlivesARecreate() {
        trail.leave(PageTrail.ROOT, SEARCH)
        trail.leave(SEARCH, SEARCH_BAR)
        val restored = PageTrail().apply { restore(trail.save()) }

        assertEquals(SEARCH, restored.back())
        assertEquals(PageTrail.ROOT, restored.back())
        assertNull(restored.back())
    }

    private companion object {
        const val SEARCH = 1
        const val HOME = 2
        const val SEARCH_BAR = 3
    }
}
