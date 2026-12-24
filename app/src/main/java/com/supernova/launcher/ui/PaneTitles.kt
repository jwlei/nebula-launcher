package com.supernova.launcher.ui

import android.view.View

// Nebula: names the launcher's panes for TalkBack: the drawer, search, the
// feed, a folder's window and edit mode. Android has TalkBack say the name
// each time the view, or its window, comes on screen, and tells it as the pane
// goes. Callers name a pane while it is hidden, so the name is said as it
// opens rather than whenever it was set.
object PaneTitles {
    fun name(pane: View, title: CharSequence) {
        // The same name set again would be said again.
        if (pane.accessibilityPaneTitle?.toString() != title.toString()) pane.accessibilityPaneTitle = title
    }
}
