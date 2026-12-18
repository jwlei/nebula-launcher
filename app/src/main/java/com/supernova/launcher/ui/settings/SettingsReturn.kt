package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.core.content.edit

// Nebula (decision of 18 December): Settings opens on its first page, but
// opened again within five minutes of being left it is still on the page
// that was open. Settings lives on in a task of its own, so without this it
// came back on whatever page was left, however long ago (a Backup page days
// later). The time it was left is kept on this device beside the open folds
// (OffSwitch.UI_STATE_PREFS), so it also holds after Android ended the app.
class SettingsReturn(private val context: Context, private val store: String) {

    // Left since it last showed: only then does an opening count as a new
    // visit. A link that reaches Settings while it shows leaves it be.
    private var wasLeft = false

    // From onStop. A recreate (a turn of the phone, a new theme) passes here
    // too, a moment before it is made again, so it keeps its page.
    fun left() {
        wasLeft = true
        context.getSharedPreferences(store, Context.MODE_PRIVATE)
            .edit { putLong(KEY_LEFT_AT, System.currentTimeMillis()) }
    }

    // From onResume.
    fun shown() {
        wasLeft = false
    }

    // Opened again from outside (onNewIntent): to the first page?
    fun startsOver(): Boolean = wasLeft && !restoredPage()

    // Made again with its saved page (a recreate, or Android bringing back
    // the task it ended): keep that page?
    fun restoredPage(): Boolean = restores(leftAt(), System.currentTimeMillis())

    private fun leftAt(): Long? = context.getSharedPreferences(store, Context.MODE_PRIVATE)
        .takeIf { it.contains(KEY_LEFT_AT) }?.getLong(KEY_LEFT_AT, 0L)

    companion object {
        const val WITHIN_MS = 5 * 60 * 1000L
        private const val KEY_LEFT_AT = "settings_left_at"

        // Back to the page left only within WITHIN_MS of leaving it. Never
        // left, or a clock now before the time it was left (set back, or a
        // new phone's): the first page.
        fun restores(leftAt: Long?, now: Long): Boolean =
            leftAt != null && now >= leftAt && now - leftAt < WITHIN_MS
    }
}
