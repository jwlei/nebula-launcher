package com.supernova.launcher.ui

import android.content.Context
import android.widget.Toast
import androidx.core.content.edit
import com.supernova.launcher.R
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding

// Nebula: what the home screen can do that nothing on it shows: a swipe.
// Each is told once, as a short tip, on a later return to the home screen.
enum class GestureHint(val gesture: Gesture?) {
    DRAWER(Gesture.SWIPE_UP),
    NOTIFICATIONS(Gesture.SWIPE_DOWN),
    FEED(null)
}

// When a tip is due: none in the first few returns home (onboarding has
// just shown the home screen), then one at most every few returns, each
// tip once, and never one for a gesture already used.
object GestureHints {

    const val FIRST_AT = 3
    const val EVERY = 4

    // The tips that fit how the home screen is set up now. feedOn: a swipe
    // past the first page opens the feed (FeedSwipe.opensFeed).
    fun offered(bindings: Map<Gesture, GestureBinding>, feedOn: Boolean): List<GestureHint> = listOfNotNull(
        GestureHint.DRAWER.takeIf { bindings[Gesture.SWIPE_UP]?.action == GestureAction.OPEN_DRAWER },
        GestureHint.NOTIFICATIONS.takeIf {
            bindings[Gesture.SWIPE_DOWN]?.action == GestureAction.EXPAND_NOTIFICATIONS
        },
        GestureHint.FEED.takeIf { feedOn }
    )

    // visits: returns home counted so far, this one included.
    fun due(visits: Int, seen: Set<String>, offered: List<GestureHint>): GestureHint? =
        if (visits < FIRST_AT || (visits - FIRST_AT) % EVERY != 0) {
            null
        } else {
            offered.firstOrNull { it.name !in seen }
        }

    fun madeNeedless(gesture: Gesture): GestureHint? = GestureHint.entries.firstOrNull { it.gesture == gesture }
}

// The tips told, and the returns home counted, kept on this device only.
class GestureHintStore(private val context: Context) {

    private val store = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private var seen: Set<String> = store.getStringSet(SEEN, null).orEmpty().toSet()

    // The home screen shown again, with nothing over it: a tip when one is due.
    fun onHomeShown(offered: List<GestureHint>) {
        if (seen.size >= GestureHint.entries.size) return
        val visits = store.getInt(VISITS, 0) + 1
        val hint = GestureHints.due(visits, seen, offered)
        store.edit { putInt(VISITS, visits) }
        hint?.let {
            remember(it)
            Toast.makeText(context, textOf(it), Toast.LENGTH_LONG).show()
        }
    }

    // A gesture used: its tip has nothing left to tell.
    fun used(gesture: Gesture) {
        GestureHints.madeNeedless(gesture)?.takeIf { it.name !in seen }?.let(::remember)
    }

    // The feed found, by whatever way it opened: its tip too.
    fun feedOpened() {
        if (GestureHint.FEED.name !in seen) remember(GestureHint.FEED)
    }

    private fun remember(hint: GestureHint) {
        seen = seen + hint.name
        store.edit { putStringSet(SEEN, seen) }
    }

    private fun textOf(hint: GestureHint): Int = when (hint) {
        GestureHint.DRAWER -> R.string.hint_swipe_up_drawer
        GestureHint.NOTIFICATIONS -> R.string.hint_swipe_down_notifications
        GestureHint.FEED -> R.string.hint_feed
    }

    companion object {
        // Every one-time tip's (OverlapHint).
        internal const val FILE = "nebula_hints"
        private const val SEEN = "seen"
        private const val VISITS = "visits"
    }
}
