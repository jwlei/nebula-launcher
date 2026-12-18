package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.gesture.Gesture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// The swipe row the feed opens with says why it does nothing while the feed
// is on; the other swipe, and both with the feed off, stay as they are.
class FeedSwipeTest {

    private val on = LauncherPrefs(feedEnabled = true)
    private val off = LauncherPrefs(feedEnabled = false)

    @Test
    fun theFeedTakesSwipeRightFromTheLeft() {
        assertEquals(R.string.needs_feed_off_swipe, FeedSwipe.blocked(Gesture.SWIPE_RIGHT, rtl = false, on))
        assertNull(FeedSwipe.blocked(Gesture.SWIPE_LEFT, rtl = false, on))
    }

    @Test
    fun theFeedTakesSwipeLeftFromTheRight() {
        assertEquals(R.string.needs_feed_off_swipe, FeedSwipe.blocked(Gesture.SWIPE_LEFT, rtl = true, on))
        assertNull(FeedSwipe.blocked(Gesture.SWIPE_RIGHT, rtl = true, on))
    }

    @Test
    fun withTheFeedOffBothSwipesWork() {
        assertNull(FeedSwipe.blocked(Gesture.SWIPE_RIGHT, rtl = false, off))
        assertNull(FeedSwipe.blocked(Gesture.SWIPE_LEFT, rtl = true, off))
    }
}
