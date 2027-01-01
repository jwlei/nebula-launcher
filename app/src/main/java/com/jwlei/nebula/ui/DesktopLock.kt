package com.jwlei.nebula.ui

import android.content.Context
import android.view.View
import android.widget.Toast
import com.google.android.material.snackbar.Snackbar
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref

// Lock home: nothing on the home screen is added, moved, removed or
// re-paged, by drag or by tap. Every path that would change it asks here
// first, so a refusal always says why rather than doing nothing.
object DesktopLock {

    // Unlocked from edit mode's padlock or LockPad's, and Nebula
    // not left since (#539).
    private val relock = Relock()

    // True, with the padlock that unlocks (LockPad), when the layout is locked.
    // then: what was refused, which it goes on to once held (#64); null for a
    // drag, whose finger is gone by then. from: what asked, in a sheet's own
    // window, which the padlock then comes up over.
    fun refused(
        context: Context, viewModel: LauncherViewModel, from: View? = null, then: (() -> Unit)? = null
    ): Boolean {
        val prefs = viewModel.state.value.prefs
        if (!prefs.home.desktopLocked) return false
        val said = if (OneLock.on(prefs)) R.string.both_locked else R.string.desktop_locked_toast
        LockPad(said, prefs.home.desktopAutoRelock) { relocks ->
            unlockFor(context, viewModel, relocks, then)
        }.show(context, prefs, from)
        return true
    }

    // A menu row's action. Long-press menu items decides what a menu has, and
    // a locked row brings up the padlock when it is tapped; with Show locked
    // actions on Hidden it is left out while locked.
    fun guarded(
        context: Context, viewModel: LauncherViewModel, from: View? = null, action: () -> Unit
    ): LockableAction {
        val prefs = viewModel.state.value.prefs
        val locked = prefs.home.desktopLocked
        return LockableAction(hidden = locked && prefs.menu.lockedLook == LockedLook.HIDDEN, locked) {
            if (!refused(context, viewModel, from, action)) action()
        }
    }

    // With something to go on to, that shows the lock is off, and a message
    // would lie over its Undo.
    private fun unlockFor(context: Context, viewModel: LauncherViewModel, relocks: Boolean, then: (() -> Unit)?) {
        unlock(viewModel, relocks)
        if (then != null) return viewModel.onceUnlocked({ it.home.desktopLocked }, then)
        val both = OneLock.on(viewModel.state.value.prefs)
        val said = when {
            both && relocks -> R.string.both_unlocked_until_launch
            both -> R.string.both_unlocked
            relocks -> R.string.desktop_unlocked_until_launch
            else -> R.string.desktop_unlocked_toast
        }
        PillToast.makeText(context, said, Toast.LENGTH_SHORT).show()
    }

    // Off for a change made now, and Nebula not left since.
    fun isOpenForNow(prefs: LauncherPrefs): Boolean = relock.pending && !prefs.home.desktopLocked

    // Unlocks for a change made now. relocks: whether it locks again as Nebula
    // is left; null for what Relock automatically says by then.
    fun unlock(viewModel: LauncherViewModel, relocks: Boolean? = null) =
        OneLock.put(viewModel, home = true, locked = false) { unlocked(relocks) }

    // Written whatever the state says: right after an unlock it says locked still.
    fun relockIfPending(viewModel: LauncherViewModel) {
        if (relock.due(viewModel.state.value.prefs.home.desktopAutoRelock)) viewModel.set(Pref.desktopLocked, true)
    }

    // Lock home set by hand, in Settings or in edit mode: that is the
    // layout's state from now on, with nothing pending to undo it.
    fun setByHand(viewModel: LauncherViewModel, locked: Boolean) =
        OneLock.put(viewModel, home = true, locked) { setByHand() }

    // This lock alone (OneLock).
    internal fun put(viewModel: LauncherViewModel, locked: Boolean, how: Relock.() -> Unit) {
        relock.how()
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
