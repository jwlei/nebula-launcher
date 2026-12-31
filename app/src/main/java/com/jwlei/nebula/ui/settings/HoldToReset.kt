package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.LauncherViewModel

// Nebula: Hold to reset a setting, off until turned on: a hold on a row of
// Settings puts that row back to its default at once, with Undo
// (SettingsResets.resetHeld). In the search's results too, and in Changed
// settings, where a hold otherwise opens a menu with Reset.
internal object HoldToReset {

    fun row(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.hold_to_reset,
        get = { it.app.holdToReset },
        set = { viewModel.set(Pref.holdToReset, it) },
        subtitle = R.string.hold_to_reset_summary
    ).searchableBy(R.string.hold_to_reset_keywords)

    // The row a hold on this one puts back, or null where it puts back none:
    // it is off, or the row stores nothing (a link to a page).
    fun target(held: SettingItem, prefs: LauncherPrefs): SettingItem? =
        (held.standsFor ?: held).takeIf { prefs.app.holdToReset && it.reset != null }
}
