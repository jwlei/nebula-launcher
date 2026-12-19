package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.WidgetUnits
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Nebula: where a placed widget dragged over a page lands along one axis,
// in cells (WorkspaceDrops.widgetDropRect). Pure, for tests.
object WidgetDrag {

    // The steps a drag moves a widget in: WidgetUnits.forWidget's, less
    // Fine positioning's own (WidgetUnits.FINE). A finely placed widget
    // moves by its precision's steps from where it is (Axis), which keeps
    // its offset, rather than a 24th of a cell at a time.
    fun steps(item: LauncherItem, prefs: LauncherPrefs, cellWidth: Float, cellHeight: Float): WidgetUnits.Steps {
        val set = WidgetUnits.steps(item.widgetPrecision ?: prefs.widgetPrecision, prefs.subgrid, cellWidth, cellHeight)
        val own = WidgetUnits.of(item)
        fun axis(set: Int, own: Int) = if (own in WidgetUnits.LEVELS) max(set, own) else set
        return WidgetUnits.Steps(axis(set.x, own.x), axis(set.y, own.y))
    }

    // origin: where the widget starts now; size: its span; count: the
    // cells along the axis; units: the steps per cell it moves in.
    class Axis(private val origin: Float, private val size: Float, private val count: Int, private val units: Int) {

        // The start for a picture whose start is at `raw`: by whole steps
        // from the origin, which keeps a finely placed widget's offset (Fine
        // positioning). On the grid, or no further past its edge than the
        // origin is.
        fun start(raw: Float): Float {
            val least = min(0f, origin)
            val most = max((count - size).coerceAtLeast(0f), origin)
            val stepped = origin + ((raw - origin) * units).roundToInt() / units.toFloat()
            return stepped.coerceIn(least, max(least, most))
        }
    }
}
