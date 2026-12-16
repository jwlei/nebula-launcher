package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.WidgetUnits

// Nebula: how Widget precision reads, in Settings and in a widget's own
// Layout section: a level by name, and what it comes to on the grid in use.
object WidgetPrecisionText {

    // The setting's values, Same as icons first.
    val LEVELS: List<Int> = listOf(WidgetUnits.SAME_AS_ICONS) + WidgetUnits.LEVELS.filter { it > 1 }

    fun name(context: Context, level: Int): String =
        if (level == WidgetUnits.SAME_AS_ICONS) {
            context.getString(R.string.widget_precision_same_as_icons)
        } else {
            WidgetUnits.fraction(level)
        }

    // "¼ across · ⅙ down — 20 × 36 on your 5 × 6 grid", on the cells the
    // home screen last laid out (square ones before it has).
    fun result(context: Context, prefs: LauncherPrefs, level: Int): String {
        val cell = IconFitRoom.desktopCell(prefs.gridCols, prefs.gridRows)
        val steps = WidgetUnits.steps(
            level, prefs.subgrid, cell?.first?.toFloat() ?: 1f, cell?.second?.toFloat() ?: 1f
        )
        if (!steps.fine) return context.getString(R.string.widget_precision_whole_cells)
        return context.getString(
            R.string.widget_precision_result,
            WidgetUnits.fraction(steps.x), WidgetUnits.fraction(steps.y),
            prefs.gridCols * steps.x, prefs.gridRows * steps.y, prefs.gridCols, prefs.gridRows
        )
    }
}
