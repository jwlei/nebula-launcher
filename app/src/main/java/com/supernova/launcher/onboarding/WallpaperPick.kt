package com.supernova.launcher.onboarding

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.AccentColor

// Nebula: whether the colour step shows Wallpaper as picked: no accent seeds
// the palette and none is picked by hand (Theme > Accent color). With one
// picked by hand no tile is, or the step would seem to have taken it away.
internal object WallpaperPick {

    fun chosen(prefs: LauncherPrefs, accents: Map<AccentColor, Int>): Boolean =
        OnboardingChoices.colourOf(prefs, accents) == null && prefs.accentColor != AccentColor.CUSTOM
}
