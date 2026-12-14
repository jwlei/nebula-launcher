package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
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

    // A dock that runs to the bottom edge squares its bottom corners; a
    // pill keeps them round, all the way round.
    fun squareBottom(prefs: LauncherPrefs, toBottomEdge: Boolean): Boolean = toBottomEdge && !prefs.dockBgPill

    // The dock's padding in px for a stored dp value that may be below 0:
    // the background's own room (roomPx) shrinks first, and no further
    // than none.
    fun paddingPx(paddingDp: Int, roomPx: Int, density: Float): Int =
        ((paddingDp * density).toInt() + roomPx).coerceAtLeast(0)
}
