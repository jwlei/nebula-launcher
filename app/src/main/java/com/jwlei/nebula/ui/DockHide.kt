package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.LauncherItem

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
}
