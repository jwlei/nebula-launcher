package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.AccentColor

// Nebula: whether the colour step shows Wallpaper as picked: no accent seeds
// the palette and none is picked by hand (Theme > Accent color). With one
// picked by hand no tile is, or the step would seem to have taken it away.
internal object WallpaperPick {

    fun chosen(prefs: LauncherPrefs, accents: Map<AccentColor, Int>): Boolean =
        OnboardingChoices.colourOf(prefs, accents) == null && prefs.colors.accentColor != AccentColor.CUSTOM
}
