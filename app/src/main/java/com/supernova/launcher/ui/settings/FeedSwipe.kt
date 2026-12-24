package com.supernova.launcher.ui.settings

import android.content.Context
import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.gesture.Gesture

// Nebula: while the feed is on, a swipe from the first page towards it opens
// it (FeedController's pull, from the side FeedSide gives), so that swipe's
// own action never fires: right, or left where the feed comes in from the
// right. Its row on the Gestures page says so, greyed (SettingItem.blockedWhen).
// So do both while Loop home pages turns the page with every such swipe.
internal object FeedSwipe {

    // The reason for [gesture]'s row, the side read from [context]; pages,
    // how many home pages there are now.
    fun reason(context: Context, gesture: Gesture, pages: () -> Int): (LauncherPrefs) -> Int? {
        val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        return { prefs -> looping(prefs, pages()) ?: blocked(gesture, rtl, prefs) }
    }

    // Round and round, the pages have no end to swipe past; one page alone
    // doesn't loop (LauncherActivity.workspaceCanScroll).
    fun looping(prefs: LauncherPrefs, pages: Int): Int? =
        R.string.gesture_left_right_looping.takeIf { prefs.infiniteScroll && pages > 1 }

    // Whether a swipe past the first page opens the feed, as its tip says
    // (GestureHints).
    fun opensFeed(prefs: LauncherPrefs, pages: Int): Boolean = prefs.feedEnabled && looping(prefs, pages) == null

    fun taken(rtl: Boolean): Gesture = if (rtl) Gesture.SWIPE_LEFT else Gesture.SWIPE_RIGHT

    // Why [gesture]'s row does nothing, or null while it can fire.
    fun blocked(gesture: Gesture, rtl: Boolean, prefs: LauncherPrefs): Int? =
        R.string.needs_feed_off_swipe.takeIf { prefs.feedEnabled && gesture == taken(rtl) }
}
