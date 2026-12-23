package com.supernova.launcher.gesture

import com.supernova.launcher.data.LauncherPrefs

// Nebula: whether a home screen gesture that runs its action ticks (#6). One
// rule for every action: a gesture that does something ticks once, as it is
// recognised, whatever it opens. ActionRunner.runGesture asks here and is the
// only one to tick for these, so no action ticks twice. A drawer pulled in
// under the finger never gets there: the pull takes the stream and ticks
// itself (LauncherActivity.trackDrawerPull), by the same switch.
object GestureTick {

    fun ticks(gesture: Gesture, bound: GestureBinding, prefs: LauncherPrefs): Boolean = when {
        !runs(bound) -> false
        // The one gesture with a switch of its own, on the Gestures page.
        gesture == Gesture.SWIPE_DOWN && bound.action == GestureAction.EXPAND_NOTIFICATIONS -> prefs.swipeDownHaptic
        else -> prefs.drawerSwipeHaptic
    }

    // Nothing, a target that is missing, and a folder's own item, which only
    // the folder's icon can open, do nothing on the home screen.
    private fun runs(bound: GestureBinding): Boolean = when (bound.action) {
        GestureAction.NONE, GestureAction.LAUNCH_FOLDER_ITEM -> false
        else -> !bound.action.needsPayload || !bound.payload.isNullOrBlank()
    }
}
