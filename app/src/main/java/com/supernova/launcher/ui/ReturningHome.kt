package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer
import kotlin.math.abs

// Nebula: what the home screen's icons do as it comes back into view from an
// app or the lock screen (Settings > Animations > Returning home). HomeArrival
// plays them.
@kotlinx.serialization.Serializable(with = ReturningHome.Names::class)
enum class ReturningHome {
    NONE,

    // Every icon comes down into its place, the middle of the screen first.
    ICONS_SETTLE,

    // The dock, then the rows from the bottom one up.
    ROWS_RISE;

    object Names : SettingEnumSerializer<ReturningHome>("ReturningHome", entries, NONE)

    companion object {
        fun of(prefs: LauncherPrefs): ReturningHome = DrawerExtras.of(prefs).returningHome

        // The one that plays on this return.
        fun played(prefs: LauncherPrefs, justUnlocked: Boolean): ReturningHome =
            of(prefs).takeIf { justUnlocked || !DrawerExtras.of(prefs).returningOnlyUnlocked } ?: NONE
    }
}

// When each icon starts and how it stands, in ms at normal speed and in
// progress on Motion.OUT (0 before it starts, 1 in its place).
internal object SettleTimes {
    const val ICON_MS = 180f
    const val LATEST_MS = 90f
    private const val FROM_SCALE = 1.12f

    // away: how far the icon's middle is from the screen's; reach: from there
    // to the screen's corner. The outermost icons stand short of the corner.
    private const val OUTERMOST = 0.92f

    fun lateMs(away: Float, reach: Float): Float =
        if (reach <= 0f) 0f else LATEST_MS * (away / (reach * OUTERMOST)).coerceIn(0f, 1f)

    fun scale(progress: Float): Float = FROM_SCALE + (1f - FROM_SCALE) * progress
}

internal object RiseTimes {
    const val DOCK_MS = 120f
    const val ROW_MS = 180f
    const val RISE_DP = 20f

    // The bottom row starts a frame after the dock.
    const val FIRST_MS = 10f
    private const val GAP_MS = 25f

    // A tall grid's rows follow closer, so the top one never waits longer.
    private const val LATEST_MS = 200f

    // row: 0 for the bottom one.
    fun lateMs(row: Int, rows: Int): Float =
        FIRST_MS + row * if (rows > 1) minOf(GAP_MS, LATEST_MS / (rows - 1)) else 0f

    // The row of each, 0 for the bottom one, by where its foot is on the
    // screen. Feet within `same` of each other are one row's.
    fun rowsOf(feet: List<Int>, same: Int): List<Int> {
        val rows = mutableListOf<Int>()
        feet.sortedDescending().forEach { foot -> if (rows.none { abs(it - foot) <= same }) rows += foot }
        return feet.map { foot -> rows.indexOfFirst { abs(it - foot) <= same } }
    }
}
