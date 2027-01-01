package com.jwlei.nebula.ui

import android.content.Intent
import android.text.SpannableStringBuilder
import android.text.style.UnderlineSpan
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.SettingsActivity
import com.jwlei.nebula.databinding.ViewEditModeBinding
import com.jwlei.nebula.ui.settings.Lock

// Edit mode with the layout locked (#539): over the bar of actions, a padlock
// that a long-press unlocks the layout with. Nebula: the words beside it lead to
// the setting for whether it locks again by itself.
class EditLockedPanel(
    private val overlay: ViewEditModeBinding,
    private val viewModel: LauncherViewModel,
    isOpen: () -> Boolean,
    onUnlocked: () -> Unit,
    // Closes edit mode.
    private val leave: () -> Unit
) {
    // Whether it has a place among the controls: not while it fades out.
    var stands = false
        private set

    init {
        val padlock = overlay.editLockedPadlock
        padlock.speed = { Animations.factor(viewModel.state.value.prefs) }
        padlock.onOpened = {
            if (isOpen()) {
                DesktopLock.unlock(viewModel)
                onUnlocked()
                padlock.announceForAccessibility(padlock.context.getString(R.string.desktop_unlocked_toast))
            } else {
                padlock.reset()
            }
        }
        overlay.editLockedHint.text = hint()
        overlay.editLockedWords.setOnClickListener { if (isOpen()) openRelockSetting() }
        // Change alone doesn't say what it changes: a screen reader is told.
        ViewCompat.replaceAccessibilityAction(
            overlay.editLockedWords,
            AccessibilityActionCompat.ACTION_CLICK,
            padlock.context.getString(R.string.desktop_auto_relock),
            null
        )
    }

    fun show(locked: Boolean, accent: Int) {
        val panel = overlay.editLockedPanel
        val stood = stands
        stands = locked
        if (!locked) {
            // The padlock is seen open as it goes.
            val fadeMs = if (stood) Animations.duration(viewModel.state.value.prefs, Motion.SHORT_MS) else 0L
            return panel.fade(0f, fadeMs) { panel.isVisible = stands }
        }
        if (!stood) {
            overlay.editLockedPadlock.reset()
            panel.fade(1f, 0L)
            panel.isVisible = true
        }
        overlay.editLockedPadlock.wear(plate = accent, ink = PressScale.contrast(accent))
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

    // Title and hint take the tap together; Change is underlined to say so.
    private fun hint(): CharSequence {
        val context = overlay.root.context
        return SpannableStringBuilder(context.getString(R.string.lock_pad_hold)).append(" · ")
            .append(context.getString(R.string.group_folder_icon_change), UnderlineSpan(), 0)
    }
}
