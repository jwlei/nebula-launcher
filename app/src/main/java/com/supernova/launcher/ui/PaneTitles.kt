package com.supernova.launcher.ui

import android.view.View

// Nebula: names the launcher's panes for TalkBack: the drawer, search, the
// feed, a folder's window and edit mode. Opening one used to say nothing. A
// named pane needs nothing more: each time the view, or the window holding
// it, comes on screen Android has TalkBack say the name, and tells it as the
// pane goes. Callers name a pane while it is hidden, so the name is said as
// it opens rather than whenever it was set.
object PaneTitles {
    fun name(pane: View, title: CharSequence) {
        // The same name set again would be said again.
        if (pane.accessibilityPaneTitle?.toString() != title.toString()) pane.accessibilityPaneTitle = title
    }
}
