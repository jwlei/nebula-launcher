package com.supernova.launcher.ui.settings

import android.content.Context
import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.gesture.Gesture

// Nebula: while the feed is on, a swipe from the first page towards it opens
// it (FeedController's pull, from the side FeedSide gives): right, or left
// where the feed comes in from the right. That swipe's own action then runs with
// a further one on the open feed (FeedRightSwipe), and its row on the Gestures
// page says so. While Loop home pages turns the page with every sideways swipe
// neither has an action, and both rows are greyed (SettingItem.blockedWhen).
internal object FeedSwipe {

    // The line under [gesture]'s action on its row, the side read from
    // [context]; pages, how many home pages there are now.
    fun note(context: Context, gesture: Gesture, pages: () -> Int): (LauncherPrefs) -> CharSequence? {
        val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        return { prefs ->
            if (pastFeed(gesture, rtl, prefs, pages())) context.getString(R.string.gesture_past_open_feed) else null
        }
    }

    // Round and round, the pages have no end to swipe past; one page alone
    // doesn't loop (LauncherActivity.workspaceCanScroll).
    fun looping(prefs: LauncherPrefs, pages: Int): Int? =
        R.string.gesture_left_right_looping.takeIf { prefs.infiniteScroll && pages > 1 }

    // Whether a swipe past the first page opens the feed, as its tip says
    // (GestureHints).
    fun opensFeed(prefs: LauncherPrefs, pages: Int): Boolean = prefs.feedEnabled && looping(prefs, pages) == null

    fun taken(rtl: Boolean): Gesture = if (rtl) Gesture.SWIPE_LEFT else Gesture.SWIPE_RIGHT

    // Whether [gesture]'s action runs on the open feed, not on the first page.
    fun pastFeed(gesture: Gesture, rtl: Boolean, prefs: LauncherPrefs, pages: Int): Boolean =
        opensFeed(prefs, pages) && gesture == taken(rtl)
}
