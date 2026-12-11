package com.supernova.launcher.ui

import android.view.View
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref

// Nebula: edit mode's Lock layout chip, so the home screen locks from a
// long-press on it with no trip to Settings > Home screen > Advanced. Shown
// only while the layout is unlocked: locked, upstream's padlock panel in the
// sheet takes over, and unlocking stays its long-press (#539).
object EditLockChip {

    fun lock(chip: View, viewModel: LauncherViewModel) {
        // Locked by hand, as the Settings switch does: nothing pending
        // unlocks or relocks it behind the person's back.
        DesktopLock.forgetPendingRelock()
        viewModel.set(Pref.desktopLocked, true)
        show(chip, locked = true)
        chip.announceForAccessibility(chip.context.getString(R.string.desktop_locked_toast))
    }

    fun show(chip: View, locked: Boolean) {
        chip.isVisible = !locked
    }
}
