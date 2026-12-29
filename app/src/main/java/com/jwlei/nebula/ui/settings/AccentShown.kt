package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.AccentColor
import com.jwlei.nebula.ui.theme.ColorPresets
import com.jwlei.nebula.ui.theme.HexColor

// Nebula: the accent sheet's pick, custom the colour for AccentColor.CUSTOM.
// Over a preset it takes the preset's accents off its surfaces
// (ColorPresets.accentPicked), so the accent is one colour throughout, not
// in the dialogs alone.
internal fun pickAccent(viewModel: LauncherViewModel, accent: AccentColor, custom: Int? = null) {
    val writes = listOfNotNull(
        custom?.let { PrefWrite(Pref.accentCustom, HexColor.format(it, withAlpha = false)) },
        PrefWrite(Pref.accentColor, accent)
    )
    viewModel.setAll(writes + ColorPresets.accentPicked(viewModel.state.value.prefs))
}

// The accent sheet's Revert: the accent as it was, and the preset's accents
// a pick gave up.
internal fun revertAccent(viewModel: LauncherViewModel, before: LauncherPrefs) {
    viewModel.setAll(
        listOf(
            PrefWrite(Pref.accentCustom, before.colors.accentCustom),
            PrefWrite(Pref.accentColor, before.colors.accentColor),
            PrefWrite(Pref.styleConfig, before.colors.styleConfig)
        )
    )
}

// Nebula: the prefs what the accent's sheet shows would give, for the
// Settings window at its top (SolidColorPick.windowPrefs).
internal fun accentShown(now: LauncherPrefs, shown: SolidColorPick.Shown?): LauncherPrefs = when {
    shown == null -> now
    shown.preset != null -> now.withColors { copy(accentColor = AccentColor.fromName(shown.preset)) }
    shown.following -> now.withColors { copy(accentColor = AccentColor.SYSTEM) }
    else -> now.withColors {
        copy(accentColor = AccentColor.CUSTOM, accentCustom = HexColor.format(shown.color, withAlpha = false))
    }
}
