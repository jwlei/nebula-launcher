package com.supernova.launcher.ui

import android.view.View
import com.google.android.material.snackbar.Snackbar
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// Nebula: the bar that says what was just done, with an Undo: after a
// removal, a hide, a move, a reset. One length for all of them, long enough
// to read the line and reach Undo, and the same rule for removals.
object UndoBar {

    const val DURATION_MS = 4000

    // Whether a removal (a home item, a widget, a feed card) says so with
    // Undo: the "Undo bar after removing" setting. Without the bar it is
    // simply gone.
    fun afterRemove(prefs: LauncherPrefs): Boolean = prefs.undoRemove

    // anchor: what the bar stands over while that shows (the dock, a sheet's
    // buttons). elevationPx: raised over the window it was opened from (the
    // drawer, the search window), which it drew under at its own.
    fun make(
        host: View,
        text: CharSequence,
        anchor: View? = null,
        elevationPx: Float? = null,
        onUndo: () -> Unit
    ): Snackbar = Snackbar.make(host, text, DURATION_MS)
        .setAction(R.string.undo) { onUndo() }
        .apply {
            if (anchor != null && anchor.isShown) anchorView = anchor
            elevationPx?.let { view.elevation = it }
        }
}
