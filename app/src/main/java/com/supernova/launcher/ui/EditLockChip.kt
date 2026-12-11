package com.supernova.launcher.ui

import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.databinding.ViewEditModeBinding

// Nebula: edit mode's Lock layout button, so locking the home screen and
// unlocking it again needs no trip to Settings > Home screen > Editing.
object EditLockChip {

    // Locks an unlocked layout and unlocks a locked one.
    fun toggle(ov: ViewEditModeBinding, viewModel: LauncherViewModel) {
        val lock = !viewModel.state.value.prefs.desktopLocked
        viewModel.set(Pref.desktopLocked, lock)
        show(ov, lock)
        ov.editChipLock.announceForAccessibility(
            ov.root.context.getString(if (lock) R.string.desktop_locked_toast else R.string.desktop_unlocked_toast)
        )
    }

    // The button shows what a tap does: a closed lock and Unlock while the
    // layout is locked, an open one and Lock layout while it isn't.
    fun show(ov: ViewEditModeBinding, locked: Boolean) {
        ov.editChipLockIcon.setImageResource(if (locked) R.drawable.glyph_lock else R.drawable.glyph_lock_open)
        ov.editChipLockLabel.setText(if (locked) R.string.desktop_unlock else R.string.desktop_locked)
    }
}
