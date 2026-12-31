package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: the corners of the dock's background, which are two settings. Its
// Corner radius, 0 to FULL_DP, which is fully round; and Round bottom corners
// (LauncherPrefs.dock.dockBgPill), whether its bottom corners take that radius too
// where the dock runs to the bottom edge. Without, they are square there, or
// the screen's own (DockShape); a dock off the edge is as round all the way
// round either way. The radius is kept where it was before the two were set
// apart: with round bottom corners as the pill's own (none for Full), without
// as LauncherPrefs.dock.dockBgRadius.
object DockPill {

    private const val RADIUS_DP = 999

    // The radius bar ends here, at fully round: about half the height of a
    // dock with one row.
    const val FULL_DP = 40

    // The pill's own radius as its bar has it.
    fun ownRadiusDp(prefs: LauncherPrefs): Int =
        (SurfaceSpacing.of(prefs, SurfaceId.DOCK).pillRadius ?: FULL_DP).coerceIn(0, FULL_DP)

    fun withRadius(prefs: LauncherPrefs, dp: Int): LauncherPrefs =
        SurfaceSpacing.with(prefs, SurfaceId.DOCK) { it.copy(pillRadius = dp.takeIf { dp < FULL_DP }) }

    // The rounded dock's corner radius in dp. Full is past any dock's height,
    // which the shape that draws it holds to half of it: a pill, with one row
    // or three. Over a bottom that doesn't take the radius (squareBottom) it
    // stops at FULL_DP, the pill's corner on one row: half the height all
    // round would be an arch there.
    fun radiusDp(prefs: LauncherPrefs, squareBottom: Boolean = false): Int {
        val dp = if (prefs.dock.dockBgPill) ownRadiusDp(prefs) else prefs.dock.dockBgRadius.coerceIn(0, FULL_DP)
        return if (dp >= FULL_DP && !squareBottom) RADIUS_DP else dp
    }

    // Nebula (H1): the dock's one Corner radius, 0 to FULL_DP. Read from
    // what was kept before it was one bar: a square dock is 0, a pill its
    // own radius (FULL_DP while it has none), else the background radius.
    fun cornerDp(prefs: LauncherPrefs): Int = when {
        prefs.dock.dockBgStyle == DockBgStyle.SQUARE -> 0
        prefs.dock.dockBgPill -> ownRadiusDp(prefs)
        else -> prefs.dock.dockBgRadius.coerceIn(0, FULL_DP)
    }

    // The bar moved: a rounded dock at that radius, its bottom corners as
    // they were set. The bar used to set those too (Full was the pill, round
    // all the way, anything less square at the bottom edge), so one step
    // down from Full squared them.
    fun cornerWrites(prefs: LauncherPrefs, dp: Int): List<PrefWrite<*>> = writes(prefs, dp, prefs.dock.dockBgPill)

    // Round bottom corners set: the radius the bar shows goes with it, to
    // where the other kind keeps its own.
    fun bottomWrites(prefs: LauncherPrefs, round: Boolean): List<PrefWrite<*>> = writes(prefs, cornerDp(prefs), round)

    // A rounded dock at this radius, with round bottom corners or without.
    // The kind not set keeps no radius of its own (the pill's), or its last
    // (the background radius).
    fun writes(prefs: LauncherPrefs, dp: Int, roundBottom: Boolean): List<PrefWrite<*>> {
        val writes = mutableListOf<PrefWrite<*>>(
            PrefWrite(Pref.dockBgPill, roundBottom),
            PrefWrite(Pref.dockBgStyle, DockBgStyle.ROUNDED),
            PrefWrite(Pref.styleConfig, withRadius(prefs, if (roundBottom) dp else FULL_DP).colors.styleConfig)
        )
        if (!roundBottom) writes += PrefWrite(Pref.dockBgRadius, dp)
        return writes
    }

    // A dock that runs to the bottom edge squares its bottom corners, unless
    // they are set round.
    fun squareBottom(prefs: LauncherPrefs, toBottomEdge: Boolean): Boolean = toBottomEdge && !prefs.dock.dockBgPill

    // paddingDp may be below 0: the background's own room (roomPx) shrinks
    // first, and no further than none.
    fun paddingPx(paddingDp: Int, roomPx: Int, density: Float): Int =
        ((paddingDp * density).toInt() + roomPx).coerceAtLeast(0)
}
