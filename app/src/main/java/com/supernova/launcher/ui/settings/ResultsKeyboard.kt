package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.core.content.edit

// Nebula: whether the keyboard stays up while the results of a search in
// Settings are scrolled, as it does in the drawer's and the home screen's
// search (#270). Kept with Settings' own state, as Fold previews on scroll.
internal object ResultsKeyboard {
    private const val KEY = "results_keep_keyboard"

    fun stays(context: Context): Boolean =
        context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)

    fun setStays(context: Context, on: Boolean) =
        context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY, on) }
}
