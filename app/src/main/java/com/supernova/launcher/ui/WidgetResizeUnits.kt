package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.WidgetUnits

// The steps a widget's resize frame counts in per cell, across and down: its
// precision (its own or Widget precision's), never coarser than the steps it
// already sits on. A widget left on half cells after the setting went back
// to whole cells still resizes in halves: a frame in whole cells was rounded
// off the widget, half a cell into its neighbour, and found no room to grow
// (#536).
object WidgetResizeUnits {
    fun of(item: LauncherItem, prefs: LauncherPrefs, cellWidth: Float, cellHeight: Float): WidgetUnits.Steps =
        WidgetUnits.forWidget(item, prefs, cellWidth, cellHeight)
}
