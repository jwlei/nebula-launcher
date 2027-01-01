package com.jwlei.nebula.ui.settings

import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.databinding.ItemSettingLockButtonsBinding
import com.jwlei.nebula.ui.DesktopLock
import com.jwlei.nebula.ui.DrawerLock
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.OneLock
import com.jwlei.nebula.ui.PillToast

// Nebula: the two buttons at the top of Settings' main list, or of App
// settings for who never locks (AppPrefs.lockButtonsOnTop): the home
// screen's layout locked (desktopLocked, as its long-press has it) and the
// drawer locked (DrawerExtras.locked, DrawerLock), each saying what a tap
// will do; a single one while they are one lock (OneLock). A hold opens the
// lock's Relock automatically (Lock.openMenu), as the line under them says, and
// its padlock has the relock sign while that is on.
// The list's first row, so they scroll away with it. Like AboutBanner it
// stands outside the cards, untitled, so search and group labels pass it
// by.
class LockButtons(
    private val viewModel: LauncherViewModel,
    // Whether this pair is the main list's, or General settings'.
    private val onMainList: Boolean
) : SettingItem() {
    override val title: Int = 0
    override val visibleIf: (LauncherPrefs) -> Boolean = { it.app.lockButtonsOnTop == onMainList }

    // Each answers with whether it is locked now.
    private fun toggleHome(): Boolean {
        val lock = !viewModel.state.value.prefs.home.desktopLocked
        DesktopLock.setByHand(viewModel, lock)
        return lock
    }

    private fun toggleDrawer(): Boolean {
        val lock = !DrawerExtras.of(viewModel.state.value.prefs).locked
        DrawerLock.setByHand(viewModel, lock)
        return lock
    }

    class Holder(private val binding: ItemSettingLockButtonsBinding) : RecyclerView.ViewHolder(binding.root) {

        // The last tap's message: taken down for the next one, so taps in a
        // row don't leave their messages waiting in line.
        private var said: Toast? = null

        fun bind(item: LockButtons, prefs: LauncherPrefs) {
            val one = OneLock.on(prefs)
            binding.lockHome.setOnClickListener {
                if (one) {
                    say(item.toggleHome(), R.string.both_locked, R.string.both_unlocked)
                } else {
                    say(item.toggleHome(), R.string.lock_home_done, R.string.unlock_home_done)
                }
            }
            binding.lockDrawer.setOnClickListener {
                say(item.toggleDrawer(), R.string.lock_drawer_order_summary, R.string.unlock_drawer_done)
            }
            Lock.entries.forEach { lock ->
                val menu = SettingItem.Hold(R.string.desktop_auto_relock) { openMenu(item, lock) }
                HoldRow.bind(buttonOf(lock), menu, onHeld = {})
            }
            binding.lockDrawer.isVisible = !one
            val home = if (prefs.home.desktopLocked) R.string.unlock_home else R.string.lock_home
            val both = if (prefs.home.desktopLocked) R.string.unlock_both else R.string.lock_both
            val drawer = if (DrawerExtras.of(prefs).locked) R.string.unlock_drawer else R.string.lock_drawer
            show(binding.lockHome, if (one) both else home, prefs.home.desktopLocked, Lock.HOME.relocks(prefs))
            show(binding.lockDrawer, drawer, DrawerExtras.of(prefs).locked, Lock.DRAWER.relocks(prefs))
        }

        // The drawer's is gone while they are one.
        fun openMenu(item: LockButtons, lock: Lock) =
            lock.openMenu(buttonOf(lock).takeIf { it.isVisible } ?: binding.lockHome, item.viewModel)

        private fun buttonOf(lock: Lock): TextView = when (lock) {
            Lock.HOME -> binding.lockHome
            Lock.DRAWER -> binding.lockDrawer
        }

        private fun say(locked: Boolean, lock: Int, unlock: Int) {
            val context = binding.root.context
            said?.cancel()
            said = PillToast.makeText(context, if (locked) lock else unlock, Toast.LENGTH_SHORT).also { it.show() }
        }

        private fun show(button: TextView, name: Int, locked: Boolean, relocks: Boolean) {
            button.setText(name)
            button.setCompoundDrawablesRelativeWithIntrinsicBounds(
                LockSign.of(button, locked, relocks), null, null, null
            )
            val state = button.context.getString(if (relocks) R.string.mode_on else R.string.mode_off)
            ViewCompat.setStateDescription(
                button, "${button.context.getString(R.string.desktop_auto_relock)}: $state"
            )
        }
    }

    companion object {
        // The page they are on, by its title.
        @StringRes
        fun pageIn(prefs: LauncherPrefs): Int =
            if (prefs.app.lockButtonsOnTop) PageTrail.ROOT else R.string.launcher_settings

        // Which of the two pages has them. Stored the other way round, as it
        // was asked first.
        fun place(viewModel: LauncherViewModel): SettingItem = Toggle(
            R.string.lock_buttons_hide,
            get = { !it.app.lockButtonsOnTop },
            set = { viewModel.set(Pref.lockButtonsOnTop, !it) },
            subtitle = R.string.lock_buttons_hide_summary
        )
    }
}
