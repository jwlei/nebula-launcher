package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// Which page the paged drawer shows once its pages were cut again.
class DrawerPageCutTest {

    // As DrawerPagerAdapter has them: 200 copies, the first page at the 100th.
    private fun looped(pages: Int) = DrawerPageCut(pages, first = pages * 100)
    private fun plain(pages: Int) = DrawerPageCut(pages, first = 0)

    @Test
    fun loopedPagesStayOnTheirPageAsTheirCountChanges() {
        assertEquals(300, looped(3).positionAfter(looped(4), 400), "the first of 4 is the first of 3")
        assertEquals(501, looped(5).positionAfter(looped(4), 401))
        // A swipe back from the first page went to the copy before it.
        assertEquals(302, looped(3).positionAfter(looped(4), 398))
    }

    @Test
    fun aPageThatIsGoneGivesWayToTheLast() {
        assertEquals(302, looped(3).positionAfter(looped(4), 403))
        assertEquals(1, plain(2).positionAfter(plain(4), 3))
        assertEquals(0, plain(1).positionAfter(looped(4), 402))
    }

    @Test
    fun theSamePagesLeaveThePagerWhereItIs() {
        assertEquals(407, looped(4).positionAfter(looped(4), 407))
        assertEquals(2, plain(4).positionAfter(plain(4), 2))
    }

    @Test
    fun theLoopTurnedOnOrOffKeepsThePage() {
        assertEquals(402, looped(4).positionAfter(plain(4), 2))
        assertEquals(2, plain(4).positionAfter(looped(4), 402))
    }

    @Test
    fun firstPagesStartInsideTheLoop() {
        assertEquals(400, looped(4).positionAfter(plain(0), 0))
        assertEquals(400, looped(4).positionAfter(looped(4), 0))
        assertEquals(0, plain(4).positionAfter(plain(0), 0))
    }
}
