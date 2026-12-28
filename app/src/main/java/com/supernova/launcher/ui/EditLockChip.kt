package com.supernova.launcher.ui

import android.widget.TextView
import androidx.core.widget.TextViewCompat
import com.supernova.launcher.R

// Nebula: edit mode's Lock layout action, with no trip to Settings > Home
// screen > Advanced. Locked, it shows a closed padlock in the accent and a tap
// gives the "locked" message; unlocking stays the panel's long-press (#539).
object EditLockChip {

    fun lock(chip: TextView, viewModel: LauncherViewModel) {
        // Locked by hand, as the Settings switch does: nothing pending
        // unlocks or relocks it behind the person's back.
        DesktopLock.setByHand(viewModel, locked = true)
        chip.announceForAccessibility(chip.context.getString(R.string.desktop_locked_toast))
    }

    // color: the accent where locked, else as the bar's other actions. Its
    // name is the bar's to show (EditBarView).
    fun show(chip: TextView, locked: Boolean, color: Int) {
        chip.setTextColor(color)
        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(
            0, if (locked) R.drawable.ic_padlock else R.drawable.ic_lock_open, 0, 0
        )
        TextViewCompat.setCompoundDrawableTintList(chip, android.content.res.ColorStateList.valueOf(color))
    }
}
