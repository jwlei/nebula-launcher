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

        assertEquals(SEARCH, trail.back()?.page)
        assertEquals(PageTrail.ROOT, trail.back()?.page)
    }

    @Test
    fun theSamePageReturnsToWhicheverOneOpenedIt() {
        trail.leave(PageTrail.ROOT, HOME)
        trail.leave(HOME, SEARCH_BAR)

        assertEquals(HOME, trail.back()?.page)
    }

    @Test
    fun aPageOpenedFromOutsideClimbsALevelAtATime() {
        trail.leave(PageTrail.ROOT, SEARCH)
        trail.enter(SEARCH_BAR, mapOf(SEARCH_BAR to HOME)::get)

        assertEquals(HOME, trail.back()?.page)
        assertEquals(PageTrail.ROOT, trail.back()?.page)
        assertNull(trail.back())
    }

    // The Theme tab: Back goes to Settings, not out, nor to the page before.
    @Test
    fun aPageWithNoneAboveItReturnsToTheMainList() {
        trail.leave(PageTrail.ROOT, SEARCH)
        trail.enter(HOME) { null }

        assertEquals(PageTrail.ROOT, trail.back()?.page)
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

        assertEquals(SEARCH, restored.back()?.page)
        assertEquals(PageTrail.ROOT, restored.back()?.page)
        assertNull(restored.back())
    }

    // A search result, or a row of Changed settings (nothing typed).
    @Test
    fun aPageFoundBySearchingReturnsToTheSearch() {
        trail.leave(PageTrail.ROOT, HOME, PageTrail.Search("dock", setOf(SEARCH)))
        trail.leave(HOME, SEARCH_BAR, PageTrail.Search(""))

        assertEquals(PageTrail.Step(HOME, PageTrail.Search("")), trail.back())
        assertEquals(PageTrail.Step(PageTrail.ROOT, PageTrail.Search("dock", setOf(SEARCH))), trail.back())
    }

    @Test
    fun aResultOnThePageItWasSearchedFromIsAStep() {
        trail.leave(SEARCH, SEARCH, PageTrail.Search("bar"))

        assertEquals(1, trail.size)
        assertEquals("bar", trail.back()?.search?.query)
    }

    @Test
    fun theSearchesOutliveARecreateWhateverWasTyped() {
        val searches = listOf(
            PageTrail.Search("4:3 / 16:9, wide", setOf(HOME, -1)), PageTrail.Search(""), PageTrail.Search("/"), null
        )
        searches.forEachIndexed { page, search -> trail.leave(page, page + 1, search) }
        val restored = PageTrail().apply { restore(trail.save()) }

        assertEquals(searches.reversed(), searches.map { restored.back()?.search })
        assertNull(restored.back())
    }

    private companion object {
        const val SEARCH = 1
        const val HOME = 2
        const val SEARCH_BAR = 3
    }
}
