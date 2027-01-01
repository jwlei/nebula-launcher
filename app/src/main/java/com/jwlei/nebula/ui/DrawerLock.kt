package com.jwlei.nebula.ui

import android.app.Activity
import android.content.Context
import android.view.View
import android.widget.Toast
import com.google.android.material.snackbar.Snackbar
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs

// Nebula: Lock drawer (DrawerExtras.locked), the drawer's DesktopLock:
// nothing done in the drawer moves its apps, folders, tabs or dock. A menu
// keeps the rows that would (#54, #55): they, and what is reached another way,
// ask here first, and say why with a way to unlock. Settings' own pages still
// arrange the drawer.
internal object DrawerLock {

    // Unlocked from the drawer, and Nebula not left since (#42).
    private val relock = Relock()

    fun on(prefs: LauncherPrefs): Boolean = DrawerExtras.of(prefs).locked

    // True, with the message, when the drawer is locked. window, then: as DesktopLock's.
    fun refused(
        context: Context, viewModel: LauncherViewModel, window: View? = null, then: (() -> Unit)? = null
    ): Boolean {
        val locked = on(viewModel.state.value.prefs)
        if (locked) tell(context, viewModel, window, then)
        return locked
    }

    // A menu row's action, as DesktopLock's.
    fun guarded(
        context: Context, viewModel: LauncherViewModel, window: () -> View? = { null }, action: () -> Unit
    ): LockableAction {
        val prefs = viewModel.state.value.prefs
        return LockableAction(hidden = on(prefs) && !prefs.menu.popupLockedRows) {
            if (!refused(context, viewModel, window(), action)) action()
        }
    }

    private fun tell(context: Context, viewModel: LauncherViewModel, window: View?, then: (() -> Unit)?) {
        val host = window ?: (context as? Activity)?.findViewById<View>(android.R.id.content)
        if (host == null) {
            PillToast.makeText(context, R.string.drawer_locked_toast, Toast.LENGTH_SHORT).show()
            return
        }
        val bar = PillBar.make(host, R.string.drawer_locked_toast, Snackbar.LENGTH_LONG)
            .setAction(R.string.desktop_unlock) { unlock(context, viewModel, then) }
        // Above the drawer, as the undo bar.
        bar.view.elevation = context.dp(OVER_DRAWER_ELEVATION_DP).toFloat()
        bar.show()
    }

    // The drawer's own menus' row, unless left out in Long-press menu items:
    // says what a tap will do, and does it.
    fun addRow(menu: NebulaPopupMenu, context: Context, viewModel: LauncherViewModel) {
        if (PopupExtraRow.DRAWER_LOCK !in PopupMenus.of(viewModel.state.value.prefs).drawer) return
        if (on(viewModel.state.value.prefs)) {
            menu.addRow(context.getString(R.string.unlock_drawer), R.drawable.ic_lock_open) {
                unlock(context, viewModel)
            }
        } else {
            menu.addRow(context.getString(R.string.lock_drawer), R.drawable.ic_padlock) {
                setByHand(viewModel, locked = true)
                PillToast.makeText(context, R.string.drawer_locked_toast, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // For a change made now: its Relock automatically, when on, locks it again.
    // then: as DesktopLock's.
    private fun unlock(context: Context, viewModel: LauncherViewModel, then: (() -> Unit)? = null) {
        val relocks = DrawerExtras.of(viewModel.state.value.prefs).relock
        viewModel.editDrawerExtras { copy(locked = false) }
        relock.unlocked()
        if (then != null) return viewModel.onceUnlocked(::on, then)
        val said = if (relocks) R.string.drawer_unlocked_until_launch else R.string.unlock_drawer_done
        PillToast.makeText(context, said, Toast.LENGTH_SHORT).show()
    }

    fun relockIfPending(viewModel: LauncherViewModel) {
        val relocks = DrawerExtras.of(viewModel.state.value.prefs).relock
        if (relock.due(relocks)) viewModel.editDrawerExtras { copy(locked = true) }
    }

    // Set in Settings, or locked from the drawer: nothing pending undoes it.
    fun setByHand(viewModel: LauncherViewModel, locked: Boolean) {
        relock.setByHand()
        viewModel.editDrawerExtras { copy(locked = locked) }
    }

    internal fun dropPending() = relock.setByHand()

    private const val OVER_DRAWER_ELEVATION_DP = 18
}
