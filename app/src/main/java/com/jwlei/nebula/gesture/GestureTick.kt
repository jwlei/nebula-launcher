package com.jwlei.nebula.gesture

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs

// Nebula: whether a gesture that runs its action ticks (#6). One rule for
// every action: a gesture that does something ticks once, as it is
// recognised, whatever it opens, by the Gestures page's switch (Vibrate on
// gestures). ActionRunner.runGesture asks here and is the only one to tick
// for the home screen's, so no action ticks twice. A drawer pulled in under
// the finger never gets there: the pull takes the stream and ticks itself
// (LauncherActivity.trackDrawerPull), by the drawer swipe's switch.
object GestureTick {

    fun ticks(gesture: Gesture, bound: GestureBinding, prefs: LauncherPrefs): Boolean = when {
        !runs(bound) -> false
        // The two that ticked before the others did, each by the switch that
        // stands with it: the App drawer page's, and the one under Swipe down.
        gesture == Gesture.SWIPE_UP && bound.action == GestureAction.OPEN_DRAWER -> prefs.drawer.drawerSwipeHaptic
        gesture == Gesture.SWIPE_DOWN &&
        bound.action == GestureAction.EXPAND_NOTIFICATIONS -> prefs.gestures.swipeDownHaptic
        else -> onGestures(prefs)
    }

    // Vibrate on gestures: every other home screen gesture, an icon's own
    // swipes and double tap (LauncherActivity.iconGestureTick), and a swipe
    // on an app in the List style (modes/RowSwiper).
    fun onGestures(prefs: LauncherPrefs): Boolean = DrawerExtras.of(prefs).gestureHaptic

    // Nothing, a target that is missing, and what only an icon can open (a
    // folder's own item, the folder, its menu) do nothing on the home screen.
    private fun runs(bound: GestureBinding): Boolean = when (bound.action) {
        GestureAction.NONE, GestureAction.LAUNCH_FOLDER_ITEM, GestureAction.OPEN_FOLDER,
        GestureAction.OPEN_MENU -> false
        else -> !bound.action.needsPayload || !bound.payload.isNullOrBlank()
    }
}
