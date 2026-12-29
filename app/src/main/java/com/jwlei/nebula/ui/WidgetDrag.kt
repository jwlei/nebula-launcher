package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.WidgetUnits
import com.jwlei.nebula.data.isLargeIcon
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Nebula: where a placed widget dragged over a page lands along one axis,
// in cells (WorkspaceDrops.widgetDropRect). Pure, for tests.
object WidgetDrag {

    // Nebula: how near the page's middle, on screen, a let-go widget is
    // pulled onto it (Axis.start): only on a grid finer than whole cells,
    // and only where it can be placed (a 600th of a cell, WidgetUnits.FINE).
    const val SNAP_DP = 8f
    private const val ON_STEP = 0.02f

    // The steps a drag moves a widget in: WidgetUnits.forWidget's, less
    // Fine positioning's own (WidgetUnits.FINE). A finely placed widget
    // moves by its precision's steps from where it is (Axis), which keeps
    // its offset, rather than a 600th of a cell at a time.
    fun steps(item: LauncherItem, prefs: LauncherPrefs, cellWidth: Float, cellHeight: Float): WidgetUnits.Steps {
        val set = WidgetUnits.steps(
            item.widgetPrecision ?: prefs.widgets.widgetPrecision, prefs.home.subgrid, cellWidth, cellHeight
        )
        val own = WidgetUnits.of(item)
        fun axis(set: Int, own: Int) = if (own in WidgetUnits.LEVELS) max(set, own) else set
        return WidgetUnits.Steps(axis(set.x, own.x), axis(set.y, own.y))
    }

    // The steps an item moved on a page can land on, which the drag grid's
    // lines mark. item: null for one that is new to it. A new widget
    // (`newWidget`) is put on whole cells, whatever the settings; an icon or
    // folder of one cell on whole ones, or with Icons between cells on their
    // halves too.
    fun landingSteps(
        item: LauncherItem?,
        newWidget: Boolean,
        prefs: LauncherPrefs,
        cellWidth: Float,
        cellHeight: Float
    ): WidgetUnits.Steps = when {
        newWidget -> WidgetUnits.WHOLES
        item != null && (item.itemType == ItemType.WIDGET || item.isLargeIcon) ->
            steps(item, prefs, cellWidth, cellHeight)
        else -> WidgetUnits.steps(WidgetUnits.SAME_AS_ICONS, prefs.home.subgrid, cellWidth, cellHeight)
    }

    // origin: where the widget starts now; size: its span; count: the
    // cells along the axis; units: the steps per cell it moves in.
    class Axis(private val origin: Float, private val size: Float, private val count: Int, private val units: Int) {

        // The start for a picture whose start is at `raw`: by whole steps
        // from the origin, which keeps a finely placed widget's offset (Fine
        // positioning), or the page's middle when `raw` is within
        // `snapCells` of it. On the grid, or no further past its edge than
        // the origin is.
        fun start(raw: Float, snapCells: Float = 0f): Float {
            val least = min(0f, origin)
            val most = max((count - size).coerceAtLeast(0f), origin)
            val stepped = origin + ((raw - origin) * units).roundToInt() / units.toFloat()
            return (middle(raw, snapCells) ?: stepped).coerceIn(least, max(least, most))
        }

        // The start that leaves as much room after the widget as before it
        // (EvenRoom), when `raw` is that near and both edges can lie there.
        private fun middle(raw: Float, snapCells: Float): Float? {
            if (units <= 1) return null
            val middle = (count - size) / 2f
            fun placeable(at: Float) = abs(at * WidgetUnits.FINE - (at * WidgetUnits.FINE).roundToInt()) < ON_STEP
            return middle.takeIf { abs(raw - it) <= snapCells && placeable(it) && placeable(it + size) }
        }
    }
}
