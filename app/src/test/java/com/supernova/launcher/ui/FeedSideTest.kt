package com.supernova.launcher.ui

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class FeedSideTest {

    @Test
    fun theFeedComesFromTheLeftUnlessRightToLeft() {
        assertEquals(1f, FeedSide.sign(rtl = false))
        assertEquals(-1f, FeedSide.sign(rtl = true))
    }

    @Test
    fun theEdgeGutterIsOnTheFeedsSide() {
        assertTrue(FeedSide.inEdge(x = 10f, width = 1000, gutterPx = 50, rtl = false))
        assertFalse(FeedSide.inEdge(x = 990f, width = 1000, gutterPx = 50, rtl = false))
        assertTrue(FeedSide.inEdge(x = 990f, width = 1000, gutterPx = 50, rtl = true))
        assertFalse(FeedSide.inEdge(x = 10f, width = 1000, gutterPx = 50, rtl = true))
    }

    @Test
    fun theGutterIncludesItsInnerEdge() {
        assertTrue(FeedSide.inEdge(x = 50f, width = 1000, gutterPx = 50, rtl = false))
        assertTrue(FeedSide.inEdge(x = 950f, width = 1000, gutterPx = 50, rtl = true))
    }
}
