package com.jwlei.nebula.ui

import android.view.View
import androidx.annotation.StringRes
import com.google.android.material.snackbar.BaseTransientBottomBar

// Nebula: the drawer's Undo, on Supernova's UndoBar: one bar for all its
// changes, which the next change takes over. Apart from the home screen's own
// bar, whose end clears the pages a removal left empty.
class DrawerUndo(private val root: View) {

    private val bar = UndoBar()

    // onGone: the bar went, or another change took it over, without Undo:
    // what was kept for it can go. onUndone: it went by Undo, and there is room
    // for another (ask). Raised over the drawer, which it drew under at its own
    // elevation.
    fun offer(text: CharSequence, onGone: () -> Unit = {}, onUndone: () -> Unit = {}, onUndo: () -> Unit) {
        val entry = UndoBar.Entry(onUndo) { event, _ ->
            if (event == BaseTransientBottomBar.BaseCallback.DISMISS_EVENT_ACTION) onUndone() else onGone()
        }
        bar.show(root, text, UndoBar.DURATION_MS, entry) { it.view.elevation = root.dp(UndoBar.OVER_OVERLAYS_DP) }
    }

    // A question that can be left alone, in the Undo bar's place.
    fun ask(@StringRes text: Int, @StringRes action: Int, onYes: () -> Unit) {
        PillBar.make(root, text, UndoBar.DURATION_MS)
            .setAction(action) { onYes() }
            .apply { view.elevation = root.dp(UndoBar.OVER_OVERLAYS_DP) }
            .show()
    }
}
