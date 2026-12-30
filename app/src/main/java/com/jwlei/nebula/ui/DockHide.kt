package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.IconGesture
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.gestureTarget
import com.jwlei.nebula.data.opensFolderOn
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.gesture.HomeButtonAction

// Nebula: the home screen's dock hidden by Show or hide the dock
// (GestureAction.TOGGLE_DOCK). Kept in memory only, and one for the app, as
// Settings has a say in it too: its Show dock brings back a dock hidden this
// way, where it was on all along and did nothing.
internal object DockHide {
    @Volatile
    var hidden = false
        private set

    fun toggle() {
        hidden = !hidden
    }

    // Show dock was set, on or off: the dock is as that says.
    fun setByHand() {
        hidden = false
    }

    // Whether what hides the dock goes with it: an icon in the dock, or one in
    // a folder there. The same swipe can't bring the dock back then.
    // `items` are the home screen's, the folders among them.
    fun hidesItself(item: LauncherItem, items: List<LauncherItem>): Boolean =
        item.container == ContainerType.DOCK ||
            items.any { it.id == item.folderId && it.container == ContainerType.DOCK }

    // Whether something still in reach shows a hidden dock again: a home
    // screen gesture, the Home button, or an icon outside the dock.
    fun hasWayBack(prefs: LauncherPrefs, items: List<LauncherItem>): Boolean =
        GestureDefaults.decode(prefs.gestures.gestureBindings).values.any { it.action == GestureAction.TOGGLE_DOCK } ||
            HomeButtonAction.effective(prefs.gestures.homeButtonAction).action == GestureAction.TOGGLE_DOCK ||
            items.any { togglesDock(it) && !hidesItself(it, items) }

    // By a tap on it or by a gesture of its own.
    private fun togglesDock(item: LauncherItem): Boolean =
        isToggle(item.intentUri) ||
            IconGesture.entries.any { !item.opensFolderOn(it) && isToggle(item.gestureTarget(it)) }

    private fun isToggle(target: String?): Boolean =
        ActionShortcut.decode(target)?.action == GestureAction.TOGGLE_DOCK
}
