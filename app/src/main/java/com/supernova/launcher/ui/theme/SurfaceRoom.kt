package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs

// Nebula: a surface's room as drawn, in dp, on the rows every surface page
// has (SurfaceTemplate): each side its own once set there (StyleConfig.spacing),
// else what the surface had before it could be set there (unset), else 0.
// The surface keeps each to what its rows offer.
data class SurfaceRoom(
    val marginTop: Int = 0,
    val marginBottom: Int = 0,
    val marginSide: Int = 0,
    val paddingTop: Int = 0,
    val paddingBottom: Int = 0,
    val paddingSide: Int = 0
) {
    companion object {
        fun of(prefs: LauncherPrefs, surface: SurfaceId, unset: Spacing): SurfaceRoom {
            val set = SurfaceSpacing.of(prefs, surface)
            return SurfaceRoom(
                marginTop = set.marginTop ?: unset.marginTop ?: 0,
                marginBottom = set.marginBottom ?: unset.marginBottom ?: 0,
                marginSide = set.marginSide ?: unset.marginSide ?: 0,
                paddingTop = set.paddingTop ?: unset.paddingTop ?: 0,
                paddingBottom = set.paddingBottom ?: unset.paddingBottom ?: 0,
                paddingSide = set.paddingSide ?: unset.paddingSide ?: 0
            )
        }
    }
}
