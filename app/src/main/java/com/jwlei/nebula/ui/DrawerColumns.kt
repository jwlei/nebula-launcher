package com.jwlei.nebula.ui

import android.content.Context
import com.jwlei.nebula.data.DeviceProfile
import com.jwlei.nebula.data.GridLimits
import com.jwlei.nebula.data.LauncherPrefs
import kotlin.math.roundToInt

// Nebula: the drawer's column count, worked out in one place for the drawer
// (DrawerController), its search window's app tiles and their settings
// previews. Landscape has a count of its own (#472), used as it is. Left at
// Auto, the portrait count stands in for it, scaled so a cell keeps its
// portrait size: taken literally, four columns stretch over a window twice as
// wide. With no count set at all, both derive from the available width.
object DrawerColumns {

    // Narrowest a drawer cell is allowed to get when the column count is
    // derived from the width rather than set, and the ceiling on the count
    // landscape scaling may reach.
    const val MIN_CELL_DP = 72f
    const val WIDE_CELL_DP = 96f
    const val MAX_COLUMNS = GridLimits.DRAWER_COLUMNS_BIG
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

    // The most that landscape scales to: a wide screen has room for more.
    fun most(wide: Boolean): Int = if (wide) GridLimits.DRAWER_COLUMNS_WIDE else MAX_COLUMNS

    // The icon size asked for: the grid is laid out against it.
    fun iconScale(prefs: LauncherPrefs): Float =
        if (prefs.drawer.drawerMatchDesktop) prefs.icons.iconScale else prefs.drawer.drawerIconScale

    fun count(prefs: LauncherPrefs, window: Window): Int {
        if (window.landscape && prefs.drawer.drawerColumnsLand > 0) return prefs.drawer.drawerColumnsLand
        // The automatic cell grows with the icon it has to hold, and starts
        // wider on a tablet: ten 48dp icons across a 10" screen is a contact
        // sheet, not a drawer.
        val baseCellDp = if (window.wide) WIDE_CELL_DP else MIN_CELL_DP
        val minCellPx = (window.density * baseCellDp * iconScale(prefs).coerceAtLeast(1f)).toInt().coerceAtLeast(1)
        val set = prefs.drawer.drawerColumns
        return when {
            set <= 0 -> (window.widthPx / minCellPx).coerceAtLeast(MIN_AUTO_COLUMNS)
            !window.landscape -> set
            else -> {
                val cell = (window.portraitWidthPx.coerceAtLeast(1).toFloat() / set).coerceAtLeast(1f)
                // Never below the columns asked for, even past the most.
                (window.widthPx / cell).roundToInt().coerceIn(set, maxOf(set, most(window.wide)))
            }
        }
    }
}
