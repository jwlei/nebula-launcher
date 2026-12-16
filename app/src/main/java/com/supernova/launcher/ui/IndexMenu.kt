package com.supernova.launcher.ui

import android.app.Activity
import android.content.Context
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import com.supernova.launcher.R

// Nebula: the menu of the app drawer button in Search by index
// (IndexSearchPanel), held: it shows the hidden and the private apps under
// their letters, and puts them away again (IndexReveal). The private ones
// show past the phone's lock, until the panel closes or the home screen goes
// away.
class IndexMenu(
    private val context: Context,
    private val host: IndexSearchPanel.Host,
    private val isShowing: () -> Boolean,
    private val refresh: () -> Unit
) {

    private var lockedShown = false
    private var button: View? = null

    val reveal: IndexReveal get() = IndexReveal(host.hiddenShown, lockedShown)

    fun attach(button: View) {
        this.button = button
        button.setOnLongClickListener {
            host.showMenu(it, ::addRows)
            true
        }
    }

    // Whether a press there, in a view the panel is in, is on the button: a
    // home screen piece has a hold of its own (IndexPiece).
    fun takes(parent: ViewGroup, x: Float, y: Float): Boolean {
        val button = button?.takeIf { it.isAttachedToWindow } ?: return false
        val bounds = Rect(0, 0, button.width, button.height)
        parent.offsetDescendantRectToMyCoords(button, bounds)
        return bounds.contains(x.toInt(), y.toInt())
    }

    // Each says what it will do, as the drawer's All tab menu does.
    private fun addRows(menu: SupernovaPopupMenu) {
        val offered = IndexReveal.offered(host.prefs())
        val shown = reveal
        if (offered.hidden) {
            menu.addRow(
                context.getString(if (shown.hidden) R.string.hide_hidden_apps else R.string.show_hidden_apps),
                if (shown.hidden) R.drawable.ic_menu_hide else R.drawable.ic_menu_show
            ) { show(shown.copy(hidden = !shown.hidden)) }
        }
        if (offered.locked) {
            menu.addRow(
                context.getString(if (shown.locked) R.string.index_hide_private else R.string.index_show_private),
                R.drawable.ic_menu_lock
            ) { if (shown.locked) show(shown.copy(locked = false)) else unlock(shown) }
        }
    }

    private fun show(next: IndexReveal) {
        lockedShown = next.locked
        if (next.hidden != host.hiddenShown) host.toggleHidden()
        refresh()
    }

    // Android 9 and 10 ask on a screen of their own, which puts the hidden
    // apps away meanwhile: they come back with the private ones.
    private fun unlock(shown: IndexReveal) {
        val activity = context as? Activity ?: return
        AppLock.authenticate(activity) {
            if (isShowing()) show(shown.copy(locked = true))
        }
    }

    // Back to the usual apps; false when only they showed.
    fun putAway(): Boolean {
        if (!reveal.any) return false
        show(IndexReveal())
        return true
    }

    // The panel closed. The hidden ones are its host's to put away.
    fun reset() {
        if (lockedShown) button?.post { AppLock.closed() }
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
