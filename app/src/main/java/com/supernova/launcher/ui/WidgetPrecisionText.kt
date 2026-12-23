package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.WidgetUnits

// Nebula: how Widget precision ("Widgets snap to") reads, in Settings and in a widget's own
// Layout section: each level as the step a widget snaps to, named by its
// width ("¼ of a cell"). The step down is matched to the cells' shape
// (WidgetUnits.steps) and goes unnamed: it is about as long.
object WidgetPrecisionText {

    // The setting's values, Same as icons first.
    val LEVELS: List<Int> = listOf(WidgetUnits.SAME_AS_ICONS) + WidgetUnits.LEVELS.filter { it > 1 }

    // "whole cells" or "¼ of a cell"; Same as icons as the step icons take.
    fun step(context: Context, prefs: LauncherPrefs, level: Int): String {
        val perCell = WidgetUnits.steps(level, prefs.subgrid, 1f, 1f).x
        return if (perCell <= 1) {
            context.getString(R.string.widget_precision_whole_cells)
        } else {
            context.getString(R.string.widget_precision_of_a_cell, WidgetUnits.fraction(perCell))
        }
    }

    // An option in the picker: "Same as icons (whole cells)", "¼ of a cell".
    fun name(context: Context, prefs: LauncherPrefs, level: Int): String =
        if (level == WidgetUnits.SAME_AS_ICONS) {
            context.getString(R.string.widget_precision_same_as_icons, step(context, prefs, level))
        } else {
            step(context, prefs, level)
        }

    // The row's line, and the Widgets link's: what the level in force does.
    fun summary(context: Context, prefs: LauncherPrefs): String {
        val level = prefs.widgetPrecision
        val text = if (level == WidgetUnits.SAME_AS_ICONS) {
            R.string.widget_precision_summary_icons
        } else {
            R.string.widget_precision_summary
        }
        return context.getString(text, step(context, prefs, level))
    }
}
