package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.data.DeviceProfile
import com.supernova.launcher.data.LauncherPrefs
import kotlin.math.roundToInt

// Nebula: the drawer's column count, worked out in one place for the drawer
// (DrawerController), its search window's app tiles and their settings
// previews, so a preview shows the columns the drawer will have.
// Landscape has a grid of its own, as the reference does (#472): a
// landscape count set there is used as it is. Left at Auto, the portrait
// count stands in for it, scaled: taken literally in landscape it stretches
// four columns over a window twice as wide, so it keeps the cell the size it
// has in portrait. With no count set at all, both orientations derive from
// the available width.
object DrawerColumns {

    // Narrowest a drawer cell is allowed to get when the column count is
    // derived from the width rather than set, and the ceiling on the count
    // landscape scaling may reach.
    const val MIN_CELL_DP = 72f
    const val WIDE_CELL_DP = 96f
    const val MAX_COLUMNS = 12
    const val MIN_AUTO_COLUMNS = 3

    // The room the columns share: widthPx, the grid's width without the
    // drawer's padding; portraitWidthPx, the window's in portrait, for a
    // set count standing in for landscape; wide, a tablet's wider cell.
    data class Window(
        val widthPx: Int,
        val portraitWidthPx: Int,
        val density: Float,
        val wide: Boolean,
        val landscape: Boolean
    ) {
        companion object {
            // The whole screen, as a settings preview has it: the drawer's
            // sheet runs edge to edge in portrait.
            fun screen(context: Context): Window {
                val metrics = context.resources.displayMetrics
                val landscape = context.resources.configuration.orientation ==
                    android.content.res.Configuration.ORIENTATION_LANDSCAPE
                return Window(
                    metrics.widthPixels, minOf(metrics.widthPixels, metrics.heightPixels),
                    metrics.density, DeviceProfile.isWide(context), landscape
                )
            }
        }
    }

    // The drawer's own icon size, or the desktop's when it follows that.
    // This is the size asked for: the grid is laid out against it.
    fun iconScale(prefs: LauncherPrefs): Float =
        if (prefs.drawerMatchDesktop) prefs.iconScale else prefs.drawerIconScale

    fun count(prefs: LauncherPrefs, window: Window): Int {
        if (window.landscape && prefs.drawerColumnsLand > 0) return prefs.drawerColumnsLand
        // The automatic cell grows with the icon it has to hold, and starts
        // wider on a tablet: ten 48dp icons across a 10" screen is a contact
        // sheet, not a drawer.
        val baseCellDp = if (window.wide) WIDE_CELL_DP else MIN_CELL_DP
        val minCellPx = (window.density * baseCellDp * iconScale(prefs).coerceAtLeast(1f)).toInt().coerceAtLeast(1)
        val set = prefs.drawerColumns
        return when {
            set <= 0 -> (window.widthPx / minCellPx).coerceAtLeast(MIN_AUTO_COLUMNS)
            !window.landscape -> set
            else -> {
                val cell = (window.portraitWidthPx.coerceAtLeast(1).toFloat() / set).coerceAtLeast(1f)
                // Never below the columns asked for, even past MAX_COLUMNS.
                (window.widthPx / cell).roundToInt().coerceIn(set, maxOf(set, MAX_COLUMNS))
            }
        }
    }
}
