package com.jwlei.nebula.ui

import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockRows
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LockMethod
import com.jwlei.nebula.gesture.DeviceActions
import com.jwlei.nebula.gesture.GestureAction

// Nebula: what an action waits on before it does anything, said under it in
// the action picker. prefs are the home screen's (HomeScreens.onHome): a
// launcher style has a dock of its own, or none.
internal object ActionNeeds {

    // Only the accessibility service can do it, as the phone is set up now.
    fun service(action: GestureAction, prefs: LauncherPrefs): Boolean = when (action) {
        GestureAction.RECENTS, GestureAction.QUICK_SETTINGS -> true
        in DeviceActions.needAccessibility -> true
        GestureAction.LOCK_SCREEN -> prefs.gestures.lockMethod == LockMethod.ACCESSIBILITY
        else -> false
    }

    @StringRes
    fun missing(action: GestureAction, prefs: LauncherPrefs, serviceOn: Boolean): Int? = when {
        !serviceOn && service(action, prefs) -> R.string.gestures_need_accessibility
        action == GestureAction.OPEN_FEED && !prefs.feed.feedEnabled -> R.string.action_feed_is_off
        action in DOCK && !prefs.dock.dockEnabled -> R.string.action_dock_is_off
        action == GestureAction.EXPAND_DOCK && !prefs.dock.dockExpandable -> R.string.action_dock_no_expand
        action == GestureAction.EXPAND_DOCK && !DockRows.expandable(prefs) -> R.string.dock_expandable_all_rows
        else -> null
    }

    private val DOCK = setOf(GestureAction.TOGGLE_DOCK, GestureAction.EXPAND_DOCK)
}
