package com.supernova.launcher.ui.settings

import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the two buttons at the top of Settings, under the search: the
// home screen's layout locked (desktopLocked, as its long-press has it) and
// the drawer's order locked (DrawerExtras.locked), each saying what a tap
// will do.
class RootLocks(
    private val home: TextView,
    private val drawer: TextView,
    private val viewModel: LauncherViewModel
) {
    init {
        home.setOnClickListener {
            viewModel.set(Pref.desktopLocked, !viewModel.state.value.prefs.desktopLocked)
        }
        drawer.setOnClickListener {
            val extras = DrawerExtras.of(viewModel.state.value.prefs)
            viewModel.set(Pref.drawerExtras, extras.copy(locked = !extras.locked).encode())
        }
    }

    fun render(prefs: LauncherPrefs) {
        show(home, prefs.desktopLocked, R.string.unlock_home, R.string.lock_home)
        show(drawer, DrawerExtras.of(prefs).locked, R.string.unlock_drawer, R.string.lock_drawer)
    }

    private fun show(button: TextView, locked: Boolean, unlock: Int, lock: Int) {
        button.setText(if (locked) unlock else lock)
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(
            if (locked) R.drawable.ic_menu_lock else R.drawable.ic_lock_open, 0, 0, 0
        )
    }
}
