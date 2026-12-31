package com.jwlei.nebula.ui.settings

import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.databinding.ItemSettingLockButtonsBinding
import com.jwlei.nebula.ui.DesktopLock
import com.jwlei.nebula.ui.DrawerLock
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.PillToast

// Nebula: the two buttons at the top of Settings' main list, or of Language
// and app for who never locks (AppPrefs.lockButtonsOnTop): the home
// screen's layout locked (desktopLocked, as its long-press has it) and the
// drawer locked (DrawerExtras.locked, DrawerLock), each saying what a tap
// will do. A hold opens the lock's Relock automatically (Lock.openMenu).
// The list's first row, so they scroll away with it. Like AboutBanner it
// stands outside the cards, untitled, so search and group labels pass it
// by.
class LockButtons(
    private val viewModel: LauncherViewModel,
    // Whether this pair is the main list's, or Language and app's.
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
            binding.lockHome.setOnClickListener {
                say(item.toggleHome(), R.string.lock_home_done, R.string.unlock_home_done)
            }
            binding.lockDrawer.setOnClickListener {
                say(item.toggleDrawer(), R.string.lock_drawer_order_summary, R.string.unlock_drawer_done)
            }
            Lock.entries.forEach { lock ->
                val menu = SettingItem.Hold(R.string.desktop_auto_relock) { openMenu(item, lock) }
                HoldRow.bind(buttonOf(lock), menu, onHeld = {})
            }
            show(binding.lockHome, prefs.home.desktopLocked, R.string.unlock_home, R.string.lock_home)
            show(binding.lockDrawer, DrawerExtras.of(prefs).locked, R.string.unlock_drawer, R.string.lock_drawer)
        }

        fun openMenu(item: LockButtons, lock: Lock) = lock.openMenu(buttonOf(lock), item.viewModel)

        private fun buttonOf(lock: Lock): TextView = when (lock) {
            Lock.HOME -> binding.lockHome
            Lock.DRAWER -> binding.lockDrawer
        }

        private fun say(locked: Boolean, lock: Int, unlock: Int) {
            val context = binding.root.context
            val hint = LockHoldHint.due(context, locked)
            val done = context.getString(if (locked) lock else unlock)
            val text = if (hint) context.getString(R.string.lock_done_hold, done) else done
            said?.cancel()
            said = PillToast.makeText(context, text, if (hint) Toast.LENGTH_LONG else Toast.LENGTH_SHORT)
                .also { it.show() }
        }

        private fun show(button: TextView, locked: Boolean, unlock: Int, lock: Int) {
            button.setText(if (locked) unlock else lock)
            button.setCompoundDrawablesRelativeWithIntrinsicBounds(
                if (locked) R.drawable.ic_menu_lock else R.drawable.ic_lock_open, 0, 0, 0
            )
        }
    }

    companion object {
        // The page they are on, by its title.
        @StringRes
        fun pageIn(prefs: LauncherPrefs): Int =
            if (prefs.app.lockButtonsOnTop) PageTrail.ROOT else R.string.launcher_settings

        // Which of the two pages has them.
        fun place(viewModel: LauncherViewModel): SettingItem = Toggle(
            R.string.lock_buttons_on_top,
            get = { it.app.lockButtonsOnTop },
            set = { viewModel.set(Pref.lockButtonsOnTop, it) },
            subtitle = R.string.lock_buttons_on_top_summary
        )
    }
}
