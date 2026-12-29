package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.WidgetUnits

// The steps a widget's resize frame counts in per cell, across and down: its
// precision (its own or Grid precision's), never coarser than the steps it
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
    // least: the smallest it may be, in cells; 0 for one step.
    data class Frame(val units: WidgetUnits.Steps, val snaps: WidgetUnits.Steps = units, val least: Int = 0) {
        // Steps of `units` an edge moves at a snap.
        val strideX: Int get() = (units.x / snaps.x).coerceAtLeast(1)
        val strideY: Int get() = (units.y / snaps.y).coerceAtLeast(1)
    }

    // An icon or a folder snaps to Grid precision's steps too, and is never
    // less than a cell (#19). It counts in steps that hold where it stands as
    // well, half a cell in or on a finer step from before: its edges move by
    // whole snaps from there.
    private fun icon(item: LauncherItem, snaps: WidgetUnits.Steps): Frame {
        val own = if (WidgetUnits.fine(item)) WidgetUnits.of(item) else WidgetUnits.HALVES
        return Frame(WidgetUnits.Steps(common(own.x, snaps.x), common(own.y, snaps.y)), snaps, least = 1)
    }

    // The fewest steps per cell that both counts fall on.
    private fun common(a: Int, b: Int): Int = a / gcd(a, b) * b

    private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

    fun frame(item: LauncherItem, prefs: LauncherPrefs, cellWidth: Float, cellHeight: Float): Frame {
        if (item.itemType != ItemType.WIDGET) {
            return icon(
                item, WidgetUnits.steps(prefs.widgets.widgetPrecision, prefs.home.subgrid, cellWidth, cellHeight)
            )
        }
        val units = of(item, prefs, cellWidth, cellHeight)
        val drag = WidgetDrag.steps(item, prefs, cellWidth, cellHeight)
        fun axis(units: Int, drag: Int) = if (units % drag == 0) drag else units
        return Frame(units, WidgetUnits.Steps(axis(units.x, drag.x), axis(units.y, drag.y)))
    }

    // The least span a drag can take one of `span` steps to, shrinking it by
    // whole strides: one snap, plus whatever part of one it had over (a
    // finely placed widget's, which its edges keep). One step at a stride of one.
    // floor: the fewest steps it may span, an icon's cell.
    fun leastSpan(span: Int, stride: Int, floor: Int = 0): Int = when {
        floor > 0 -> span - (span - floor).coerceAtLeast(0) / stride * stride
        span <= stride -> span
        else -> stride + span % stride
    }
}
