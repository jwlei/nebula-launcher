package com.supernova.launcher.ui

import androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_DRAGGING
import androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_IDLE
import androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_SETTLING
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EdgeSwipeTest {
    private val swipe = EdgeSwipe()

    @Test
    fun aDragThatMovesNothingIsSaidOnceAsItEnds() {
        repeat(2) {
            assertFalse(swipe.endedAt(SCROLL_STATE_DRAGGING))
            swipe.scrolled(0)
            assertTrue(swipe.endedAt(SCROLL_STATE_IDLE))
        }
    }

    @Test
    fun aFlingPastTheEdgeCountsToo() {
        swipe.endedAt(SCROLL_STATE_DRAGGING)
        assertFalse(swipe.endedAt(SCROLL_STATE_SETTLING))
        assertTrue(swipe.endedAt(SCROLL_STATE_IDLE))
    }

    @Test
    fun aPageTurnOrADragLetBackIsNone() {
        swipe.endedAt(SCROLL_STATE_DRAGGING)
        swipe.scrolled(40)
        swipe.endedAt(SCROLL_STATE_SETTLING)
        swipe.scrolled(-40)
        assertFalse(swipe.endedAt(SCROLL_STATE_IDLE))
    }

    @Test
    fun aPageCaughtWhileItSettlesIsNone() {
        swipe.endedAt(SCROLL_STATE_DRAGGING)
        swipe.scrolled(40)
        swipe.endedAt(SCROLL_STATE_SETTLING)
        swipe.endedAt(SCROLL_STATE_DRAGGING)
        assertFalse(swipe.endedAt(SCROLL_STATE_IDLE))
    }

    @Test
    fun aScrollActionIsNoSwipe() {
        swipe.endedAt(SCROLL_STATE_SETTLING)
        assertFalse(swipe.endedAt(SCROLL_STATE_IDLE))
    }

    @Test
    fun aScrollAtRestDoesNotHideTheNextSwipe() {
        // Without animations the snap comes after the list is at rest.
        swipe.scrolled(300)
        swipe.endedAt(SCROLL_STATE_DRAGGING)
        assertTrue(swipe.endedAt(SCROLL_STATE_IDLE))
    }

    @Test
    fun onlyAnEndPageOfSeveralIsRepeatedAndOnlyToAScreenReader() {
        assertTrue(EdgeSwipe.repeats(0, 3, exploring = true))
        assertTrue(EdgeSwipe.repeats(2, 3, exploring = true))
        assertFalse(EdgeSwipe.repeats(1, 3, exploring = true))
        assertFalse(EdgeSwipe.repeats(0, 1, exploring = true))
        assertFalse(EdgeSwipe.repeats(0, 0, exploring = true))
        assertFalse(EdgeSwipe.repeats(2, 3, exploring = false))
    }
}
