package com.supernova.launcher.ui

import android.view.View
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// The Undo bar, one at a time. A removal made while the bar is up takes that
// bar over (its text, its Undo and a fresh full time) rather than replacing
// it (#570). A replaced bar is gone for a few frames before the next one
// shows: Material takes it down, then adds, lays out and fades in the new
// one. Animations cover that gap; with them off the bar flashes instead.
class UndoBar {

    // One removal's part: `onUndo` puts it back; `onEnd` runs once its bar is
    // gone or the next removal has taken the bar over. `last` is false when a
    // later removal's bar follows on.
    class Entry(val onUndo: () -> Unit, val onEnd: (event: Int, last: Boolean) -> Unit)

    private class Showing(val bar: Snackbar, val host: View, val elevation: Float, var entry: Entry) {
        // Undo was pressed: the bar is on its way out, not one to take over.
        var undone = false

        // Nebula: its entry went on to a bar in another window (moveTo): the
        // end of this one ends nothing.
        var moved = false

        // Nebula: what it says and for how long, for the bar it moves to.
        var said: Pair<CharSequence, Int> = "" to 0

        val waits: Boolean get() = !undone && bar.isShownOrQueued

        fun canTakeOver(host: View): Boolean = host === this.host && waits
    }

    private var showing: Showing? = null

    // A removal's Undo is waiting.
    val isUp: Boolean get() = showing != null

    // `setup` places the bar (anchor, elevation); it runs again on a bar
    // taken over, from the bar's own resting state.
    fun show(host: View, text: CharSequence, duration: Int, entry: Entry, setup: (Snackbar) -> Unit = {}) {
        val current = showing?.takeIf { it.canTakeOver(host) }
        if (current != null) {
            val previous = current.entry
            current.entry = entry
            previous.onEnd(BaseTransientBottomBar.BaseCallback.DISMISS_EVENT_CONSECUTIVE, false)
            current.bar.setText(text).setDuration(duration)
            current.said = text to duration
            current.bar.anchorView = null
            current.bar.view.elevation = current.elevation
            setup(current.bar)
            // Already showing: this only starts its time again.
            current.bar.show()
            return
        }
        val bar = PillBar.make(host, text, duration)
        val next = Showing(bar, host, bar.view.elevation, entry)
        next.said = text to duration
        bar.setAction(R.string.undo) {
            next.undone = true
            next.entry.onUndo()
        }
        bar.addCallback(object : Snackbar.Callback() {
            override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                val last = showing === next
                if (last) showing = null
                if (!next.moved) next.entry.onEnd(event, last)
            }
        })
        setup(bar)
        showing = next
        bar.show()
    }

    // Nebula: the window the bar shows in closes (an open folder's), and the
    // bar with it: what it would undo waits on in a bar in `host`, for the
    // whole of its time, as that bar is new there. Not a bar that is in
    // `host` already, one whose Undo was pressed, or with `host` gone too.
    fun moveTo(host: View, setup: (Snackbar) -> Unit = {}) {
        val current = showing?.takeIf { it.waits && it.host !== host && host.isAttachedToWindow } ?: return
        current.moved = true
        val (text, duration) = current.said
        show(host, text, duration, current.entry, setup)
    }

    // Nebula: the bar that says what was just done, with an Undo: after a
    // removal, a hide, a move, a reset. One length for all of them, long
    // enough to read the line and reach Undo, and the same rule for removals.
    companion object {

        // The setting's summary names it (undo_offer_summary).
        const val DURATION_MS = 4000

        // Above the drawer (12dp), the edit sheet (14dp) and the search window
        // (16dp); below the drop targets (20dp).
        const val OVER_OVERLAYS_DP = 18f

        // Whether a removal (a home item, a widget, a feed card) says so with
        // Undo: the "Show Undo after removing" setting.
        fun afterRemove(prefs: LauncherPrefs): Boolean = prefs.undoRemove

        // A bar of its own, for a change that is done once made: nothing waits
        // for it to end, so it takes no other over (show).
        // anchor: what the bar stands over while that shows (the dock, a sheet's
        // buttons). elevationPx: raised over the window it was opened from (the
        // drawer, the search window), which it drew under at its own.
        fun make(
            host: View,
            text: CharSequence,
            anchor: View? = null,
            elevationPx: Float? = null,
            onUndo: () -> Unit
        ): Snackbar = PillBar.make(host, text, DURATION_MS)
            .setAction(R.string.undo) { onUndo() }
            .apply {
                if (anchor != null && anchor.isShown) anchorView = anchor
                elevationPx?.let { view.elevation = it }
            }
    }
}

// Nebula: the view a bar is made from, for a menu opened on `view` in a window
// whose root is `root`, taken while `view` was in it. A redraw can have given
// that item a new view since (a badge arriving redraws an open folder), and a
// bar can't be made from a view that left its window: Snackbar throws. Null
// when the window is gone too, and the bar then shows on the home screen.
fun barHost(view: View, root: View): View? =
    view.takeIf { it.isAttachedToWindow } ?: root.takeIf { it.isAttachedToWindow }
