package com.jwlei.nebula.ui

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
}
