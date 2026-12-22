package com.supernova.launcher.ui

import android.widget.TextView
import androidx.core.widget.TextViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref

// Nebula: edit mode's Lock layout action, so the home screen locks from a
// long-press on it with no trip to Settings > Home screen > Advanced. Locked,
// it says so with a closed padlock in the accent, and a tap gives the
// "locked" message; unlocking stays the panel's long-press (#539).
object EditLockChip {

    fun lock(chip: TextView, viewModel: LauncherViewModel) {
        // Locked by hand, as the Settings switch does: nothing pending
        // unlocks or relocks it behind the person's back.
        DesktopLock.forgetPendingRelock()
        viewModel.set(Pref.desktopLocked, true)
        chip.announceForAccessibility(chip.context.getString(R.string.desktop_locked_toast))
    }

    // color: the accent where locked, else as the bar's other actions.
    fun show(chip: TextView, locked: Boolean, color: Int) {
        chip.setText(if (locked) R.string.edit_layout_locked else R.string.desktop_locked)
        chip.setTextColor(color)
        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(
            0, if (locked) R.drawable.ic_padlock else R.drawable.ic_lock_open, 0, 0
        )
        TextViewCompat.setCompoundDrawableTintList(chip, android.content.res.ColorStateList.valueOf(color))
    }
}
