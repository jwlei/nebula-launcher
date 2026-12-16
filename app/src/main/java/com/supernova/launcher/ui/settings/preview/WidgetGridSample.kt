package com.supernova.launcher.ui.settings.preview

import com.supernova.launcher.data.WidgetUnits
import kotlin.math.roundToInt

// Nebula: where the Widgets page's preview puts its sample widget, in cells:
// the same wish on every grid, snapped to the precision's steps as a drag
// would snap it. Whole cells pull it onto the lines; finer steps let it sit
// between them, so changing the setting visibly moves it.
object WidgetGridSample {

    // Rows of the home grid the preview shows.
    const val ROWS = 3

    private const val WISH_LEFT = 0.4f
    private const val WISH_TOP = 0.4f
    private const val WISH_WIDTH_SHARE = 0.62f
    private const val WISH_HEIGHT = 1.55f

    data class Span(val left: Float, val top: Float, val width: Float, val height: Float)

    fun place(cols: Int, steps: WidgetUnits.Steps): Span {
        val x = steps.x.coerceAtLeast(1)
        val y = steps.y.coerceAtLeast(1)
        val width = snap(cols * WISH_WIDTH_SHARE, x).coerceIn(1f / x, cols.toFloat())
        val height = snap(WISH_HEIGHT, y).coerceIn(1f / y, ROWS.toFloat())
        val left = snap(WISH_LEFT, x).coerceAtMost(cols - width)
        val top = snap(WISH_TOP, y).coerceAtMost(ROWS - height)
        return Span(left, top, width, height)
    }

    // `cells` on the nearest of `perCell` steps.
    internal fun snap(cells: Float, perCell: Int): Float = (cells * perCell).roundToInt().toFloat() / perCell
}
