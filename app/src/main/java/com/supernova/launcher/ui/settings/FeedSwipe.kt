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
internal object FeedSwipe {

    // The reason for [gesture]'s row, the side read from [context].
    fun reason(context: Context, gesture: Gesture): (LauncherPrefs) -> Int? {
        val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        return { prefs -> blocked(gesture, rtl, prefs) }
    }

    fun taken(rtl: Boolean): Gesture = if (rtl) Gesture.SWIPE_LEFT else Gesture.SWIPE_RIGHT

    // Why [gesture]'s row does nothing, or null while it can fire.
    fun blocked(gesture: Gesture, rtl: Boolean, prefs: LauncherPrefs): Int? =
        R.string.needs_feed_off_swipe.takeIf { prefs.feedEnabled && gesture == taken(rtl) }
}
