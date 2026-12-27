package com.supernova.launcher.ui

import com.supernova.launcher.data.ItemType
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

    // Nebula: what a resize frame counts in (`units`, as `of`) and the steps
    // per cell an edge snaps to (`snaps`), which `units` divides into whole
    // numbers of. The same but on a widget placed with Fine positioning:
    // there it snaps to its precision's steps, as a drag (WidgetDrag.steps),
    // so an edge moves a precision step at a time from where it is and the
    // offset stays, rather than a 600th of a cell.
    data class Frame(val units: WidgetUnits.Steps, val snaps: WidgetUnits.Steps = units) {
        // Steps of `units` an edge moves at a snap.
        val strideX: Int get() = (units.x / snaps.x).coerceAtLeast(1)
        val strideY: Int get() = (units.y / snaps.y).coerceAtLeast(1)
    }

    // An icon or a folder is whole cells wide and tall, from half a cell in
    // where Subgrid positioning has put it.
    private val ICON = Frame(WidgetUnits.Steps(2, 2), WidgetUnits.Steps(1, 1))

    fun frame(item: LauncherItem, prefs: LauncherPrefs, cellWidth: Float, cellHeight: Float): Frame {
        if (item.itemType != ItemType.WIDGET) return ICON
        val units = of(item, prefs, cellWidth, cellHeight)
        val drag = WidgetDrag.steps(item, prefs, cellWidth, cellHeight)
        fun axis(units: Int, drag: Int) = if (units % drag == 0) drag else units
        return Frame(units, WidgetUnits.Steps(axis(units.x, drag.x), axis(units.y, drag.y)))
    }

    // The least span a drag can take one of `span` steps to, shrinking it by
    // whole strides: one snap, plus whatever part of one it had over (a
    // finely placed widget's, which its edges keep). One step at a stride of one.
    fun leastSpan(span: Int, stride: Int): Int = if (span <= stride) span else stride + span % stride
}
