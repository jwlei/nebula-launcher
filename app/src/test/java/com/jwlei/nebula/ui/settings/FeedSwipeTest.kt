package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.FeedPrefs
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.gesture.Gesture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The swipe the feed opens with runs its action on the open feed, and its row
// says so; the other swipe, and both with the feed off, stay as they are.
class FeedSwipeTest {

    private val on = LauncherPrefs(feed = FeedPrefs(feedEnabled = true))
    private val off = LauncherPrefs(feed = FeedPrefs(feedEnabled = false))

    @Test
    fun theSwipeThatOpensTheFeedRunsItsActionOnTheOpenFeed() {
        assertTrue(FeedSwipe.pastFeed(Gesture.SWIPE_RIGHT, rtl = false, on, pages = 2))
        assertFalse(FeedSwipe.pastFeed(Gesture.SWIPE_LEFT, rtl = false, on, pages = 2))
    }

    @Test
    fun aFeedOnTheRightTakesTheSwipeLeft() {
        assertTrue(FeedSwipe.pastFeed(Gesture.SWIPE_LEFT, rtl = true, on, pages = 2))
        assertFalse(FeedSwipe.pastFeed(Gesture.SWIPE_RIGHT, rtl = true, on, pages = 2))
    }

    @Test
    fun withTheFeedOffOrPagesThatLoopNothingIsSaidOfTheFeed() {
        assertFalse(FeedSwipe.pastFeed(Gesture.SWIPE_RIGHT, rtl = false, off, pages = 2))
        assertFalse(
            FeedSwipe.pastFeed(Gesture.SWIPE_RIGHT, rtl = false, on.withHome { copy(infiniteScroll = true) }, pages = 2)
        )
    }

    // Loop home pages takes both, but one page alone doesn't loop.
    @Test
    fun loopingPagesTakeTheSwipesFromTwoPagesUp() {
        val looping = LauncherPrefs(home = HomePrefs(infiniteScroll = true))

        assertEquals(R.string.gesture_left_right_looping, FeedSwipe.looping(looping, pages = 2))
        assertNull(FeedSwipe.looping(looping, pages = 1))
        assertNull(FeedSwipe.looping(LauncherPrefs(home = HomePrefs(infiniteScroll = false)), pages = 2))
    }

    // Else the feed's tip tells of a swipe that lands on the last page.
    @Test
    fun aSwipePastTheFirstPageOpensTheFeedOnlyWhereThePagesEnd() {
        assertTrue(FeedSwipe.opensFeed(on, pages = 2))
        assertFalse(FeedSwipe.opensFeed(off, pages = 2))
        assertFalse(FeedSwipe.opensFeed(on.withHome { copy(infiniteScroll = true) }, pages = 2))
        assertTrue(FeedSwipe.opensFeed(on.withHome { copy(infiniteScroll = true) }, pages = 1))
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
