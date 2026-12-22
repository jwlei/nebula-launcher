package com.supernova.launcher.ui.settings

import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.databinding.ItemSettingLockButtonsBinding
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the two buttons at the top of Settings' main list: the home
// screen's layout locked (desktopLocked, as its long-press has it) and the
// drawer's order locked (DrawerExtras.locked), each saying what a tap will
// do, and once tapped, in a few words, what it did. The list's first row,
// so they scroll away with it rather than stay pinned under the search.
// Like AboutBanner it stands outside the cards, with no title of its own,
// so search and group labels pass it by.
class LockButtons(private val viewModel: LauncherViewModel) : SettingItem() {
    override val title: Int = 0
    override val visibleIf: (LauncherPrefs) -> Boolean = { true }

    // Each answers with the text that says what is now locked or unlocked.
    fun toggleHome(): Int {
        val lock = !viewModel.state.value.prefs.desktopLocked
        viewModel.set(Pref.desktopLocked, lock)
        return if (lock) R.string.lock_home_done else R.string.unlock_home_done
    }

    fun toggleDrawer(): Int {
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        val lock = !extras.locked
        viewModel.set(Pref.drawerExtras, extras.copy(locked = lock).encode())
        return if (lock) R.string.lock_drawer_order_summary else R.string.unlock_drawer_done
    }

    class Holder(private val binding: ItemSettingLockButtonsBinding) : RecyclerView.ViewHolder(binding.root) {

        // The last tap's message: taken down for the next one, so taps in a
        // row don't leave their messages waiting in line.
        private var said: Toast? = null

        fun bind(item: LockButtons, prefs: LauncherPrefs) {
            binding.lockHome.setOnClickListener { say(item.toggleHome()) }
            binding.lockDrawer.setOnClickListener { say(item.toggleDrawer()) }
            show(binding.lockHome, prefs.desktopLocked, R.string.unlock_home, R.string.lock_home)
            show(binding.lockDrawer, DrawerExtras.of(prefs).locked, R.string.unlock_drawer, R.string.lock_drawer)
        }

        private fun say(text: Int) {
            said?.cancel()
            said = Toast.makeText(binding.root.context, text, Toast.LENGTH_SHORT).also { it.show() }
        }

        private fun show(button: TextView, locked: Boolean, unlock: Int, lock: Int) {
            button.setText(if (locked) unlock else lock)
            button.setCompoundDrawablesRelativeWithIntrinsicBounds(
                if (locked) R.drawable.ic_menu_lock else R.drawable.ic_lock_open, 0, 0, 0
            )
        }
    }
}
