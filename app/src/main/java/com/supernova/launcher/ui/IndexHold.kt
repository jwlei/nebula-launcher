package com.supernova.launcher.ui

import android.app.Activity
import android.content.Context
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import com.supernova.launcher.R

// Nebula: a hold of the app drawer button in Search by index (IndexSearchPanel),
// which shows the hidden and private apps under their letters and puts them
// away again (IndexReveal has what it leads to). The private ones show past
// the phone's lock, until the panel closes or the home screen goes away.
class IndexHold(
    private val context: Context,
    private val host: IndexSearchPanel.Host,
    private val isShowing: () -> Boolean,
    private val refresh: () -> Unit
) {

    private var lockedShown = false

    // The button on screen, null while it has nothing to hold for.
    private var held: View? = null

    val reveal: IndexReveal get() = IndexReveal(host.hiddenShown, lockedShown)

    // Nothing to hold for without hidden or private apps.
    fun attach(button: View) {
        val prefs = host.prefs()
        val holdable = IndexReveal.holdable(prefs)
        held = button.takeIf { holdable.any }
        if (!holdable.any) return
        button.setOnLongClickListener {
            toggle()
            true
        }
        // What TalkBack says a hold does.
        val label = when {
            !reveal.afterHold(prefs).any -> R.string.index_reveal_away
            holdable.hidden -> R.string.show_hidden_apps
            else -> R.string.locked_apps
        }
        ViewCompat.replaceAccessibilityAction(
            button, AccessibilityActionCompat.ACTION_LONG_CLICK, context.getString(label), null
        )
    }

    // Whether a press there, in a view the panel is in, is on the button: a
    // home screen piece has a hold of its own (IndexPiece).
    fun takes(parent: ViewGroup, x: Float, y: Float): Boolean {
        val button = held?.takeIf { it.isAttachedToWindow } ?: return false
        val bounds = Rect(0, 0, button.width, button.height)
        parent.offsetDescendantRectToMyCoords(button, bounds)
        return bounds.contains(x.toInt(), y.toInt())
    }

    // The hidden apps at once, the private ones after the phone's lock; or
    // away with whatever a hold showed. It says which: an open letter may
    // look the same either way.
    private fun toggle() {
        val next = reveal.afterHold(host.prefs())
        if (!next.any) {
            putAway()
            say(R.string.index_reveal_away)
            return
        }
        showHidden(next.hidden)
        refresh()
        if (next.hidden) say(R.string.index_reveal_hidden)
        if (next.locked) askForLocked(next.hidden)
    }

    private fun askForLocked(withHidden: Boolean) {
        val activity = context as? Activity ?: return
        AppLock.authenticate(activity) {
            if (!isShowing()) return@authenticate
            lockedShown = true
            // Android 9 and 10 ask on a screen of their own, which puts the
            // hidden ones away meanwhile.
            showHidden(withHidden)
            refresh()
            say(R.string.index_reveal_locked)
        }
    }

    private fun showHidden(show: Boolean) {
        if (show != host.hiddenShown) host.toggleHidden()
    }

    private fun say(text: Int) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    // Back to the usual apps; false when only they showed.
    fun putAway(): Boolean {
        if (!reveal.any) return false
        lockedShown = false
        showHidden(false)
        refresh()
        return true
    }

    // The panel closed. The hidden ones are its host's to put away.
    fun reset() {
        lockedShown = false
    }

    // The home screen went away: the private apps need the lock again.
    fun relock() {
        AppLock.relock()
        if (!lockedShown) return
        lockedShown = false
        refresh()
    }
}
