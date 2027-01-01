package com.jwlei.nebula.ui

import android.app.Activity
import android.content.Context
import android.view.View
import android.widget.Toast
import com.google.android.material.snackbar.Snackbar
import com.jwlei.nebula.R
import com.jwlei.nebula.data.Pref
import java.lang.ref.WeakReference

// Lock home: nothing on the home screen is added, moved, removed or
// re-paged, by drag or by tap. Every path that would change it asks here
// first, so a refusal always says why rather than doing nothing.
object DesktopLock {

    // Unlocked from edit mode's padlock or the "locked" message, and Nebula
    // not left since (#539).
    private val relock = Relock()

    // The "locked" message up now. Asked again while it is up, it stays and
    // starts its time again rather than giving way to a new one, which
    // flashes with animations off (#570).
    private var lockedBar: WeakReference<Snackbar>? = null

    // True, with the "locked" message, when the layout is locked. window: a
    // view in the window the message shows in, an open folder's say, which
    // covers the activity's (null). then: what was refused, which the message's
    // Unlock goes on to do (#64); null for a drag, whose finger is gone by then.
    fun refused(
        context: Context, viewModel: LauncherViewModel, window: View? = null, then: (() -> Unit)? = null
    ): Boolean {
        if (!viewModel.state.value.prefs.home.desktopLocked) return false
        tellLocked(context, viewModel, window, then)
        return true
    }

    // A menu row's action. Long-press menu items decides what a menu has, and
    // a locked row says why it can't when it is tapped; with Show locked
    // actions off it is left out while locked. window: asked for then, as the row's card may
    // have a new view by that time.
    fun guarded(
        context: Context, viewModel: LauncherViewModel, window: () -> View? = { null }, action: () -> Unit
    ): LockableAction {
        val prefs = viewModel.state.value.prefs
        return LockableAction(hidden = prefs.home.desktopLocked && !prefs.menu.popupLockedRows) {
            if (!refused(context, viewModel, window(), action)) action()
        }
    }

    // The message carries an Unlock button (#403), so unlocking for one
    // change doesn't mean a trip to Settings > Home screen > Advanced.
    fun tellLocked(
        context: Context, viewModel: LauncherViewModel, window: View? = null, then: (() -> Unit)? = null
    ) {
        val host = window ?: (context as? Activity)?.findViewById<View>(android.R.id.content)
        if (host == null) {
            PillToast.makeText(context, R.string.desktop_locked_toast, Toast.LENGTH_SHORT).show()
            return
        }
        val shown = lockedBar?.get()
        if (shown != null && shown.isShownOrQueued && shown.view.parent === host) {
            // Its Unlock is for what was refused last.
            shown.setAction(R.string.desktop_unlock) { unlockFor(context, viewModel, then) }
            shown.show()
            return
        }
        val bar = PillBar.make(host, R.string.desktop_locked_toast, Snackbar.LENGTH_LONG)
            .setAction(R.string.desktop_unlock) { unlockFor(context, viewModel, then) }
            .overOverlays(host)
        lockedBar = WeakReference(bar)
        bar.show()
    }

    // With something to go on to, that shows the lock is off, and a message
    // would lie over its Undo.
    private fun unlockFor(context: Context, viewModel: LauncherViewModel, then: (() -> Unit)?) {
        val relocks = unlock(viewModel)
        if (then != null) return viewModel.onceUnlocked({ it.home.desktopLocked }, then)
        val said = if (relocks) R.string.desktop_unlocked_until_launch else R.string.desktop_unlocked_toast
        PillToast.makeText(context, said, Toast.LENGTH_SHORT).show()
    }

    // Unlocks for a change made now; true when Relock automatically will
    // lock it again.
    fun unlock(viewModel: LauncherViewModel): Boolean {
        viewModel.set(Pref.desktopLocked, false)
        relock.unlocked()
        return viewModel.state.value.prefs.home.desktopAutoRelock
    }

    // Written whatever the state says: right after an unlock it says locked still.
    fun relockIfPending(viewModel: LauncherViewModel) {
        if (relock.due(viewModel.state.value.prefs.home.desktopAutoRelock)) viewModel.set(Pref.desktopLocked, true)
    }

    // Lock home set by hand, in Settings or in edit mode: that is the
    // layout's state from now on, with nothing pending to undo it.
    fun setByHand(viewModel: LauncherViewModel, locked: Boolean) {
        relock.setByHand()
        viewModel.set(Pref.desktopLocked, locked)
    }

    internal fun dropPending() = relock.setByHand()

    internal fun Snackbar.overOverlays(host: View): Snackbar = apply {
        view.elevation = host.resources.displayMetrics.density * OVER_OVERLAYS_ELEVATION_DP
        // In Desktop previews and in edit mode, above their bars rather than on them.
        listOf(R.id.desktop_previews_bar, R.id.editPageRow)
            .firstNotNullOfOrNull { id -> host.findViewById<View>(id)?.takeIf { it.isShown } }
            ?.let { anchorView = it }
    }

    // Above the dock, the drawer and the folder windows, as the undo bar.
    private const val OVER_OVERLAYS_ELEVATION_DP = 18f
}
