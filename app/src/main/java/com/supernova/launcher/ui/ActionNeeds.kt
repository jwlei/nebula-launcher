package com.supernova.launcher.ui

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.LockMethod
import com.supernova.launcher.gesture.DeviceActions
import com.supernova.launcher.gesture.GestureAction

// Nebula: what an action waits on before it does anything, said under it in
// the action picker. prefs are the home screen's (HomeScreens.onHome): a
// launcher style has a dock of its own, or none.
internal object ActionNeeds {

    // Only the accessibility service can do it, as the phone is set up now.
    fun service(action: GestureAction, prefs: LauncherPrefs): Boolean = when (action) {
        GestureAction.RECENTS, GestureAction.QUICK_SETTINGS -> true
        in DeviceActions.needAccessibility -> true
        GestureAction.LOCK_SCREEN -> prefs.lockMethod == LockMethod.ACCESSIBILITY
        else -> false
    }

    // What is missing for it, or null where nothing is.
    @StringRes
    fun missing(action: GestureAction, prefs: LauncherPrefs, serviceOn: Boolean): Int? = when {
        !serviceOn && service(action, prefs) -> R.string.gestures_need_accessibility
        action == GestureAction.OPEN_FEED && !prefs.feedEnabled -> R.string.action_feed_is_off
        action == GestureAction.TOGGLE_DOCK && !prefs.dockEnabled -> R.string.action_dock_is_off
        else -> null
    }
}
