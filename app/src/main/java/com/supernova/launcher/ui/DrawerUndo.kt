package com.supernova.launcher.ui

import android.view.View
import com.google.android.material.snackbar.BaseTransientBottomBar

// Nebula: the drawer's Undo, on Supernova's UndoBar: a drag that starts a
// custom order, an app moved to another tab, an icon or widget off the
// drawer's dock. One bar for all of them, which the next change takes over.
// Apart from the home screen's own bar, whose end clears the pages a removal
// left empty.
class DrawerUndo(private val root: View) {

    private val bar = UndoBar()

    // onGone: the bar went, or another change took it over, without Undo:
    // what was kept for it can go. Raised over the drawer, which it drew
    // under at its own elevation.
    fun offer(text: CharSequence, onGone: () -> Unit = {}, onUndo: () -> Unit) {
        val entry = UndoBar.Entry(onUndo) { event, _ ->
            if (event != BaseTransientBottomBar.BaseCallback.DISMISS_EVENT_ACTION) onGone()
        }
        bar.show(root, text, UndoBar.DURATION_MS, entry) { it.view.elevation = root.dp(UndoBar.OVER_OVERLAYS_DP) }
    }
}
