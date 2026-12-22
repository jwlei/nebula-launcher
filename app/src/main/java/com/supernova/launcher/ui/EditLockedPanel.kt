package com.supernova.launcher.ui

import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.databinding.ViewEditModeBinding

// Edit mode with the layout locked (#539): over the bar of actions, a padlock
// that a long-press unlocks the layout with, and Relock automatically, which
// says whether it locks again after the next app launch or screen off.
class EditLockedPanel(
    private val overlay: ViewEditModeBinding,
    private val viewModel: LauncherViewModel,
    isOpen: () -> Boolean,
    onUnlocked: () -> Unit
) {
    init {
        overlay.editLockedPadlock.setOnLongClickListener { padlock ->
            if (!isOpen()) return@setOnLongClickListener false
            DesktopLock.unlock(viewModel)
            onUnlocked()
            padlock.announceForAccessibility(padlock.context.getString(R.string.desktop_unlocked_toast))
            true
        }
        overlay.editLockedRelock.setOnCheckedChangeListener { _, on ->
            if (on != viewModel.state.value.prefs.desktopAutoRelock) viewModel.set(Pref.desktopAutoRelock, on)
            showRelockSummary(on)
        }
    }

    fun show(locked: Boolean, accent: Int) {
        overlay.editLockedPanel.isVisible = locked
        if (!locked) return
        val ink = PressScale.contrast(accent)
        overlay.editLockedPadlock.setColorFilter(ink)
        overlay.editLockedPadlock.background = LayerDrawable(
            arrayOf(
                GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(accent)
                },
                PressScale.ripple(ink, overlay.root.dp(ROUND_DP))
            )
        )
        val relock = viewModel.state.value.prefs.desktopAutoRelock
        overlay.editLockedRelock.isChecked = relock
        showRelockSummary(relock)
    }

    private fun showRelockSummary(on: Boolean) {
        overlay.editLockedRelockSummary.setText(
            if (on) R.string.desktop_auto_relock_on else R.string.desktop_auto_relock_stays
        )
    }

    private companion object {
        const val ROUND_DP = 30f
    }
}
