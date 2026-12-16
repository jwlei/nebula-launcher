package com.supernova.launcher.ui.settings

import android.widget.TextView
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
// do. The list's first row, so they scroll away with it rather than stay
// pinned under the search. Like AboutBanner it stands outside the cards,
// with no title of its own, so search and group labels pass it by.
class LockButtons(private val viewModel: LauncherViewModel) : SettingItem() {
    override val title: Int = 0
    override val visibleIf: (LauncherPrefs) -> Boolean = { true }

    fun toggleHome() = viewModel.set(Pref.desktopLocked, !viewModel.state.value.prefs.desktopLocked)

    fun toggleDrawer() {
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        viewModel.set(Pref.drawerExtras, extras.copy(locked = !extras.locked).encode())
    }

    class Holder(private val binding: ItemSettingLockButtonsBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: LockButtons, prefs: LauncherPrefs) {
            binding.lockHome.setOnClickListener { item.toggleHome() }
            binding.lockDrawer.setOnClickListener { item.toggleDrawer() }
            show(binding.lockHome, prefs.desktopLocked, R.string.unlock_home, R.string.lock_home)
            show(binding.lockDrawer, DrawerExtras.of(prefs).locked, R.string.unlock_drawer, R.string.lock_drawer)
        }

        private fun show(button: TextView, locked: Boolean, unlock: Int, lock: Int) {
            button.setText(if (locked) unlock else lock)
            button.setCompoundDrawablesRelativeWithIntrinsicBounds(
                if (locked) R.drawable.ic_menu_lock else R.drawable.ic_lock_open, 0, 0, 0
            )
        }
    }
}
