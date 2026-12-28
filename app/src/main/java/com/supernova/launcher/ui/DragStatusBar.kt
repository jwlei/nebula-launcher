package com.supernova.launcher.ui

import androidx.core.view.WindowInsetsCompat

// Nebula: the status bar taken off the screen while an icon is dragged in the
// drawer, for the Home screen plate in its place (HomeDropMark). The room it
// had is kept until it is back, so nothing is laid out anew under the drag.
class DragStatusBar {

    var hidden = false
        private set
    private var keeping = false

    // visible: whether the bar shows now; one hidden already is left alone.
    fun hide(visible: Boolean) {
        if (!visible) return
        hidden = true
        keeping = true
    }

    fun show() {
        hidden = false
    }

    // The launcher hides the bar for its own reasons: its room goes too.
    fun letGo() {
        keeping = false
    }

    // Whether insets with the bar shown or not are to keep its room. Asked
    // for each set that comes: the first with the bar back ends it.
    fun keepsRoom(visible: Boolean): Boolean {
        if (visible && !hidden) keeping = false
        return keeping
    }

    // The insets to lay out with.
    fun insets(now: WindowInsetsCompat): WindowInsetsCompat {
        val bar = WindowInsetsCompat.Type.statusBars()
        if (!keepsRoom(now.isVisible(bar))) return now
        return WindowInsetsCompat.Builder(now).setInsets(bar, now.getInsetsIgnoringVisibility(bar)).build()
    }
}
