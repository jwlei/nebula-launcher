package com.jwlei.nebula.ui

import android.content.Context
import android.widget.Toast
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

    // True, with the padlock, when the drawer is locked. asked, then: as DesktopLock's.
    fun refused(
        context: Context, viewModel: LauncherViewModel, asked: Asked? = null, then: (() -> Unit)? = null
    ): Boolean {
        val prefs = viewModel.state.value.prefs
        if (!on(prefs)) return false
        LockPad(R.string.drawer_locked_toast, asked, DrawerExtras.of(prefs).relock) { relocks ->
            unlock(context, viewModel, relocks, then)
        }.show(context, prefs)
        return true
    }

    // A menu row's action, as DesktopLock's.
    fun guarded(context: Context, viewModel: LauncherViewModel, action: (Asked) -> Unit): LockableAction {
        val prefs = viewModel.state.value.prefs
        return LockableAction(hidden = on(prefs) && prefs.menu.lockedLook == LockedLook.HIDDEN, on(prefs)) { asked ->
            if (!refused(context, viewModel, asked) { action(asked) }) action(asked)
        }
    }

    // Off for a change made now, and Nebula not left since.
    fun isOpenForNow(prefs: LauncherPrefs): Boolean = relock.pending && !on(prefs)

    // The drawer's own menus' row, unless left out in Long-press menu items:
    // says what a tap will do, and does it.
    fun addRow(menu: NebulaPopupMenu, context: Context, viewModel: LauncherViewModel) {
        if (PopupExtraRow.DRAWER_LOCK !in PopupMenus.of(viewModel.state.value.prefs).drawer) return
        if (on(viewModel.state.value.prefs)) {
            menu.addRow(context.getString(R.string.unlock_drawer), R.drawable.ic_lock_open) {
                unlock(context, viewModel, DrawerExtras.of(viewModel.state.value.prefs).relock)
            }
        } else {
            menu.addRow(context.getString(R.string.lock_drawer), R.drawable.ic_padlock) {
                setByHand(viewModel, locked = true)
                PillToast.makeText(context, R.string.drawer_locked_toast, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // For a change made now. relocks: it locks again as Nebula is left.
    // then: as DesktopLock's.
    private fun unlock(
        context: Context, viewModel: LauncherViewModel, relocks: Boolean, then: (() -> Unit)? = null
    ) {
        viewModel.editDrawerExtras { copy(locked = false) }
        relock.unlocked(relocks)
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
}
