package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.gesture.Gesture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    // Loop home pages takes both, but one page alone doesn't loop.
    @Test
    fun loopingPagesTakeTheSwipesFromTwoPagesUp() {
        val looping = LauncherPrefs(infiniteScroll = true)

        assertEquals(R.string.gesture_left_right_looping, FeedSwipe.looping(looping, pages = 2))
        assertNull(FeedSwipe.looping(looping, pages = 1))
        assertNull(FeedSwipe.looping(LauncherPrefs(infiniteScroll = false), pages = 2))
    }

    // Else the feed's tip tells of a swipe that lands on the last page.
    @Test
    fun aSwipePastTheFirstPageOpensTheFeedOnlyWhereThePagesEnd() {
        assertTrue(FeedSwipe.opensFeed(on, pages = 2))
        assertFalse(FeedSwipe.opensFeed(off, pages = 2))
        assertFalse(FeedSwipe.opensFeed(on.copy(infiniteScroll = true), pages = 2))
        assertTrue(FeedSwipe.opensFeed(on.copy(infiniteScroll = true), pages = 1))
    }

    // The Gestures page's names say where the swipe works; an icon's don't.
    @Test
    fun onlyThePagesOwnRowsNameTheLastAndTheFirstPage() {
        assertEquals(R.string.gesture_swipe_left_last_page, GestureTitles.of(Gesture.SWIPE_LEFT))
        assertEquals(R.string.gesture_swipe_right_first_page, GestureTitles.of(Gesture.SWIPE_RIGHT))
        assertEquals(R.string.gesture_swipe_left, EnumLabels.of(Gesture.SWIPE_LEFT))
        assertEquals(R.string.gesture_double_tap, GestureTitles.of(Gesture.DOUBLE_TAP))
    }
}
