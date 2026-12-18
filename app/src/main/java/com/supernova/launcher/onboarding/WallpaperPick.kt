package com.supernova.launcher.onboarding

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.AccentColor

// Nebula: whether the colour step shows Wallpaper as picked: no accent seeds
// the palette and the accent is not one picked by hand (Theme > Accent
// color). It was shown as picked, and named, for a hand-picked accent too,
// as if the step had taken that colour away. Then no tile is picked.
internal object WallpaperPick {

    fun chosen(prefs: LauncherPrefs, accents: Map<AccentColor, Int>): Boolean =
        OnboardingChoices.colourOf(prefs, accents) == null && prefs.accentColor != AccentColor.CUSTOM
}
