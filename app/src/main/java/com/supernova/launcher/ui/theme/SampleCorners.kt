package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.DockPill

// Nebula: the home bar's and the dock's corners on a smaller sample of them
// (a preset's card, the Theme page's samples), scaled from the real ones so
// a sample is as round, for its height, as what it stands for.
internal object SampleCorners {

    // About how tall the real dock is.
    const val REAL_DOCK_DP = 80f

    // The home bar's radius (0 to MAX_RADIUS, a pill: half the real bar's
    // height) on a bar heightDp tall.
    fun barDp(radius: Int, heightDp: Float): Float =
        heightDp / 2 * radius.coerceIn(0, DesktopSearchBarConfig.MAX_RADIUS) / DesktopSearchBarConfig.MAX_RADIUS

    // The dock's radius as LauncherActivity rounds it (DockPill) on a dock
    // heightDp tall, never past a pill.
    fun dockDp(prefs: LauncherPrefs, heightDp: Float): Float = when (prefs.dockBgStyle) {
        DockBgStyle.SQUARE -> 0f
        else -> minOf(DockPill.radiusDp(prefs) * heightDp / REAL_DOCK_DP, heightDp / 2)
    }
}
