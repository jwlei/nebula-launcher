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
    init {
        overlay.editLockedPadlock.setOnLongClickListener { padlock ->
            if (!isOpen()) return@setOnLongClickListener false
            DesktopLock.unlock(viewModel)
            onUnlocked()
            padlock.announceForAccessibility(padlock.context.getString(R.string.desktop_unlocked_toast))
            true
        }
        overlay.editLockedRelock.setOnClickListener { if (isOpen()) openRelockSetting() }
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
        overlay.editLockedRelock.text = relockLine(viewModel.state.value.prefs.home.desktopAutoRelock)
    }

    // Lock home's Relock automatically, on its page of the settings.
    private fun openRelockSetting() {
        leave()
        val context = overlay.root.context
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.settings_section_home)
                .putExtra(SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, R.string.desktop_auto_relock)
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
