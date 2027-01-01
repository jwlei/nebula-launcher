package com.jwlei.nebula.ui

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.SpannableStringBuilder
import android.text.style.UnderlineSpan
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.SettingsActivity
import com.jwlei.nebula.databinding.ViewEditModeBinding
import com.jwlei.nebula.ui.settings.Lock

// Edit mode with the layout locked (#539): over the bar of actions, a padlock
// that a long-press unlocks the layout with, and a line that says whether it
// locks again by itself. Nebula: the line leads to the setting for that.
class EditLockedPanel(
    private val overlay: ViewEditModeBinding,
    private val viewModel: LauncherViewModel,
    isOpen: () -> Boolean,
    onUnlocked: () -> Unit,
    // Closes edit mode.
    private val leave: () -> Unit
) {
    private val hold = PadlockHold(
        overlay.editLockedPadlock, { Animations.enabled(viewModel.state.value.prefs) }
    ) {
        if (isOpen()) {
            DesktopLock.unlock(viewModel)
            onUnlocked()
            overlay.root.announceForAccessibility(overlay.root.context.getString(R.string.desktop_unlocked_toast))
        }
    }

    init {
        overlay.editLockedRelock.setOnClickListener { if (isOpen()) openRelockSetting() }
    }

    fun show(locked: Boolean, accent: Int) {
        overlay.editLockedPanel.isVisible = locked
        if (!locked) return
        val ink = PressScale.contrast(accent)
        hold.reset()
        hold.ink(ink)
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
        overlay.editLockedRelock.text = relockLine(viewModel.state.value.prefs.home.desktopAutoRelock)
    }

    // Lock home's Relock automatically, in the menu of its button in Settings.
    private fun openRelockSetting() {
        leave()
        val context = overlay.root.context
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_RELOCK, Lock.HOME.name)
        )
    }

    // The whole line takes the tap; Change is underlined to say so.
    private fun relockLine(relocks: Boolean): CharSequence {
        val context = overlay.root.context
        val said = if (relocks) R.string.desktop_auto_relock_on else R.string.desktop_auto_relock_stays
        return SpannableStringBuilder(context.getString(said)).append(" · ")
            .append(context.getString(R.string.group_folder_icon_change), UnderlineSpan(), 0)
    }

    private companion object {
        const val ROUND_DP = 30f
    }
}
