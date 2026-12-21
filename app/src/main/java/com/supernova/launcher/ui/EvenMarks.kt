package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.ColorUtils

// Nebula: the hint that a widget moved on a fine grid is evenly placed
// (EvenRoom): while the room either side of it is the same, a thin line in
// the accent runs down (or across) the page's middle, and each of the two
// gaps carries a short measure with two ticks across it, a draughtsman's
// "these are equal". Drawn over the page's items, only while it holds.
internal class EvenMarks(private val density: Float) {

    private val guide = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = GUIDE_DP * density }
    private val measure = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = MEASURE_DP * density
        strokeCap = Paint.Cap.ROUND
    }

    // The theme's accent (AccentTheme), set by whoever shows the grid.
    var color: Int = 0
        set(value) {
            field = value
            guide.color = ColorUtils.setAlphaComponent(value, GUIDE_ALPHA)
            measure.color = value
        }

    // `item` on `grid`, both in the view's pixels. across and down: whether
    // that axis moves on a grid finer than whole cells, where the hint is.
    fun draw(canvas: Canvas, grid: RectF, item: RectF, across: Boolean, down: Boolean) {
        val tolerance = EvenRoom.TOLERANCE_DP * density
        if (across && EvenRoom.even(grid.left, grid.right, item.left, item.right, tolerance)) {
            canvas.drawLine(grid.centerX(), grid.top, grid.centerX(), grid.bottom, guide)
            gap(canvas, grid.left, item.left, item.centerY(), true)
            gap(canvas, item.right, grid.right, item.centerY(), true)
        }
        if (down && EvenRoom.even(grid.top, grid.bottom, item.top, item.bottom, tolerance)) {
            canvas.drawLine(grid.left, grid.centerY(), grid.right, grid.centerY(), guide)
            gap(canvas, grid.top, item.top, item.centerX(), false)
            gap(canvas, item.bottom, grid.bottom, item.centerX(), false)
        }
    }

    // A gap's measure from `from` to `to` along the axis, at `at` across it:
    // none where the gap is too small to hold one.
    private fun gap(canvas: Canvas, from: Float, to: Float, at: Float, horizontal: Boolean) {
        val inset = INSET_DP * density
        if (to - from < inset * 2 + MIN_DP * density) return
        val tick = TICK_DP * density
        val apart = TICK_APART_DP * density / 2f
        val middle = (from + to) / 2f
        if (horizontal) {
            canvas.drawLine(from + inset, at, to - inset, at, measure)
            canvas.drawLine(middle - apart, at - tick, middle - apart, at + tick, measure)
            canvas.drawLine(middle + apart, at - tick, middle + apart, at + tick, measure)
        } else {
            canvas.drawLine(at, from + inset, at, to - inset, measure)
            canvas.drawLine(at - tick, middle - apart, at + tick, middle - apart, measure)
            canvas.drawLine(at - tick, middle + apart, at + tick, middle + apart, measure)
        }
    }

    private companion object {
        const val GUIDE_DP = 1f
        const val GUIDE_ALPHA = 0x99
        const val MEASURE_DP = 1.5f
        // The measure stops this short of the gap's ends, and needs this
        // much more room to be drawn at all.
        const val INSET_DP = 4f
        const val MIN_DP = 8f
        // Each tick reaches this far either side of the measure, this far
        // from the other.
        const val TICK_DP = 4f
        const val TICK_APART_DP = 4f
    }
}
