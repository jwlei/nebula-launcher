package com.jwlei.nebula.ui

import android.content.Context
import android.view.View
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

    // True, with the padlock, when the drawer is locked. then: as DesktopLock's.
    fun refused(
        context: Context, viewModel: LauncherViewModel, from: View? = null, then: (() -> Unit)? = null
    ): Boolean {
        val prefs = viewModel.state.value.prefs
        if (!on(prefs)) return false
        val said = if (OneLock.on(prefs)) R.string.both_locked else R.string.drawer_locked_toast
        LockPad(said, DrawerExtras.of(prefs).relock) { relocks ->
            unlock(context, viewModel, relocks, then)
        }.show(context, prefs, from)
        return true
    }

    // A menu row's action, as DesktopLock's.
    fun guarded(
        context: Context, viewModel: LauncherViewModel, from: View? = null, action: () -> Unit
    ): LockableAction {
        val prefs = viewModel.state.value.prefs
        return LockableAction(hidden = on(prefs) && prefs.menu.lockedLook == LockedLook.HIDDEN, on(prefs)) {
            if (!refused(context, viewModel, from, action)) action()
        }
    }

    // Off for a change made now, and Nebula not left since.
    fun isOpenForNow(prefs: LauncherPrefs): Boolean = relock.pending && !on(prefs)

    // The drawer's own menus' row, unless left out in Long-press menu items:
    // says what a tap will do, and does it.
    fun addRow(menu: NebulaPopupMenu, context: Context, viewModel: LauncherViewModel) {
        if (PopupExtraRow.DRAWER_LOCK !in PopupMenus.of(viewModel.state.value.prefs).drawer) return
        val both = OneLock.on(viewModel.state.value.prefs)
        if (on(viewModel.state.value.prefs)) {
            val unlock = if (both) R.string.unlock_both else R.string.unlock_drawer
            menu.addRow(context.getString(unlock), R.drawable.ic_lock_open) {
                unlock(context, viewModel, DrawerExtras.of(viewModel.state.value.prefs).relock)
            }
        } else {
            val lock = if (both) R.string.lock_both else R.string.lock_drawer
            menu.addRow(context.getString(lock), R.drawable.ic_padlock) {
                setByHand(viewModel, locked = true)
                val said = if (both) R.string.both_locked else R.string.drawer_locked_toast
                PillToast.makeText(context, said, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // For a change made now. relocks: it locks again as Nebula is left.
    // then: as DesktopLock's.
    private fun unlock(
        context: Context, viewModel: LauncherViewModel, relocks: Boolean, then: (() -> Unit)? = null
    ) {
        OneLock.put(viewModel, home = false, locked = false) { unlocked(relocks) }
        if (then != null) return viewModel.onceUnlocked(::on, then)
        val both = OneLock.on(viewModel.state.value.prefs)
        val said = when {
            both && relocks -> R.string.both_unlocked_until_launch
            both -> R.string.both_unlocked
            relocks -> R.string.drawer_unlocked_until_launch
            else -> R.string.unlock_drawer_done
        }
        PillToast.makeText(context, said, Toast.LENGTH_SHORT).show()
    }

    fun relockIfPending(viewModel: LauncherViewModel) {
        val relocks = DrawerExtras.of(viewModel.state.value.prefs).relock
        if (relock.due(relocks)) viewModel.editDrawerExtras { copy(locked = true) }
    }

    // Set in Settings, or locked from the drawer: nothing pending undoes it.
    fun setByHand(viewModel: LauncherViewModel, locked: Boolean) =
        OneLock.put(viewModel, home = false, locked) { setByHand() }

    // This lock alone (OneLock).
    fun put(viewModel: LauncherViewModel, locked: Boolean, how: Relock.() -> Unit) {
        relock.how()
        viewModel.editDrawerExtras { copy(locked = locked) }
    }

    internal fun dropPending() = relock.setByHand()
}
