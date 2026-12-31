package com.jwlei.nebula.ui.backdrop

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import com.jwlei.nebula.R
import com.jwlei.nebula.SettingsActivity
import com.jwlei.nebula.ui.PermissionPrompts
import com.jwlei.nebula.ui.dialogColors
import com.jwlei.nebula.ui.outlinedDialog
import com.jwlei.nebula.ui.showTracked

// Nebula: before Android's first question about capturing the screen for
// blur (ScreenCapture): what is taken, and that the accessibility service
// can do it unasked, with a way to that setting. Shown once,
// whatever the answer; then go at once.
internal object ScreenCaptureNote {

    fun explain(activity: Activity, onDeclined: () -> Unit, go: () -> Unit) {
        val asked = activity.getSharedPreferences(PermissionPrompts.ASKED_PREFS, Context.MODE_PRIVATE)
        if (asked.getBoolean(SCREEN_CAPTURE, false)) return go()
        asked.edit { putBoolean(SCREEN_CAPTURE, true) }
        outlinedDialog(activity.dialogColors())
            .setTitle(R.string.screen_capture_title)
            .setMessage(R.string.screen_capture_message)
            .setPositiveButton(R.string.continue_label) { _, _ -> go() }
            .setNeutralButton(R.string.capture_method) { _, _ ->
                onDeclined()
                openCaptureMethod(activity)
            }
            .setNegativeButton(R.string.not_now) { _, _ -> onDeclined() }
            .setOnCancelListener { onDeclined() }
            .showTracked()
    }

    private fun openCaptureMethod(activity: Activity) = activity.startActivity(
        Intent(activity, SettingsActivity::class.java)
            .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.settings_section_home)
            .putExtra(SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, R.string.capture_method)
    )

    private const val SCREEN_CAPTURE = "screen_capture"
}
