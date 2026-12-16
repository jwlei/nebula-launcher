package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: the dock's background as a pill, its ends fully round
// (LauncherPrefs.dockBgPill) until a radius of its own is set. A radius past half the dock's height is held
// to half by the shape that draws it, so the pill is one radius that
// always reaches.
object DockPill {

    private const val RADIUS_DP = 999

    // The pill's radius bar ends here, at fully round: about half the
    // height of a dock with one row.
    const val FULL_DP = 40

    // The pill's own radius as its bar has it.
    fun ownRadiusDp(prefs: LauncherPrefs): Int =
        (SurfaceSpacing.of(prefs, SurfaceId.DOCK).pillRadius ?: FULL_DP).coerceIn(0, FULL_DP)

    fun withRadius(prefs: LauncherPrefs, dp: Int): LauncherPrefs =
        SurfaceSpacing.with(prefs, SurfaceId.DOCK) { it.copy(pillRadius = dp.takeIf { dp < FULL_DP }) }

    // The rounded dock's corner radius in dp: the pill's, else the setting's.
    fun radiusDp(prefs: LauncherPrefs): Int =
        if (prefs.dockBgPill) ownRadiusDp(prefs).takeIf { it < FULL_DP } ?: RADIUS_DP else prefs.dockBgRadius

    // Nebula (H1): the dock's one Corner radius, 0 to FULL_DP, which is the
    // pill. Read from what was kept before it was one bar: a square dock
    // is 0, a pill its own radius (FULL_DP while it has none), else the
    // background radius. A pill with a radius of its own keeps its round
    // bottom until the bar moves.
    fun cornerDp(prefs: LauncherPrefs): Int = when {
        prefs.dockBgStyle == DockBgStyle.SQUARE -> 0
        prefs.dockBgPill -> ownRadiusDp(prefs)
        else -> prefs.dockBgRadius.coerceIn(0, FULL_DP - 1)
    }

    // The bar moved: Full is the pill, anything less a rounded dock at that
    // radius, with no pill radius kept.
    fun cornerWrites(prefs: LauncherPrefs, dp: Int): List<PrefWrite<*>> {
        val pill = dp >= FULL_DP
        val writes = mutableListOf<PrefWrite<*>>(
            PrefWrite(Pref.dockBgPill, pill),
            PrefWrite(Pref.dockBgStyle, DockBgStyle.ROUNDED),
            PrefWrite(Pref.styleConfig, withRadius(prefs, FULL_DP).styleConfig)
        )
        if (!pill) writes += PrefWrite(Pref.dockBgRadius, dp)
        return writes
    }

    // A dock that runs to the bottom edge squares its bottom corners; a
    // pill keeps them round, all the way round.
    fun squareBottom(prefs: LauncherPrefs, toBottomEdge: Boolean): Boolean = toBottomEdge && !prefs.dockBgPill

    // The dock's padding in px for a stored dp value that may be below 0:
    // the background's own room (roomPx) shrinks first, and no further
    // than none.
    fun paddingPx(paddingDp: Int, roomPx: Int, density: Float): Int =
        ((paddingDp * density).toInt() + roomPx).coerceAtLeast(0)
}
