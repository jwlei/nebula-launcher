package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.HexColor

// Nebula: the prefs what the accent's sheet shows would give, for the
// Settings window at its top (SolidColorPick.windowPrefs).
internal fun accentShown(now: LauncherPrefs, shown: SolidColorPick.Shown?): LauncherPrefs = when {
    shown == null -> now
    shown.preset != null -> now.copy(accentColor = AccentColor.fromName(shown.preset))
    shown.following -> now.copy(accentColor = AccentColor.SYSTEM)
    else -> now.copy(
        accentColor = AccentColor.CUSTOM,
        accentCustom = HexColor.format(shown.color, withAlpha = false)
    )
}
