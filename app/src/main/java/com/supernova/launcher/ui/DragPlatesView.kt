package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import com.supernova.launcher.data.CellMap
import com.supernova.launcher.data.WidgetUnits
import kotlin.math.sqrt

// Nebula: the free cells of a page, each a soft plate under the page's items;
// a taken one shows nothing. Steady while the finger moves: drawn again only
// when a cell is taken or freed or the grid changes. For an item that moves
// in parts of a cell, faint lines on the plates mark its steps.
class DragPlatesView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : DragGridView(context, attrs) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val casing = stroke(CASING_DP)
    private val edge = stroke(EDGE_DP)
    private val step = stroke(STEP_DP)
    private val stepCasing = stroke(STEP_CASING_DP)

    // Set by whoever shows the grid.
    internal var ink: GridInk? = null
        set(value) {
            if (value == null || value == field) return
            field = value
            fill.color = value.mark(FILL_ALPHA)
            casing.color = value.casing(CASING_ALPHA)
            edge.color = value.mark(EDGE_ALPHA)
            step.color = value.mark(STEP_ALPHA)
            stepCasing.color = value.casing(STEP_CASING_ALPHA)
            invalidate()
        }

    private var layout: GridLayout? = null
    private var linesX = 1
    private var linesY = 1

    // This page's own copy: the drag fills its map again for the next page
    // while this one is still fading out.
    private var taken = BooleanArray(0)

    private fun stroke(widthDp: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = widthDp * density
    }

    fun show(layout: GridLayout, cells: CellMap, steps: WidgetUnits.Steps, fadeMs: Long) {
        val acrossLines = PlateShape.lines(steps.x, layout.cellWidth, density)
        val downLines = PlateShape.lines(steps.y, layout.cellHeight, density)
        val sameGrid = layout == this.layout && acrossLines == linesX && downLines == linesY
        this.layout = layout
        linesX = acrossLines
        linesY = downLines
        if (copy(cells) || !sameGrid) invalidate()
        appear(fadeMs)
    }

    // Whether any cell changed.
    private fun copy(cells: CellMap): Boolean {
        val count = cells.cols * cells.rows
        var changed = taken.size != count
        if (changed) taken = BooleanArray(count)
        for (i in 0 until count) {
            val now = cells.isTaken(i % cells.cols, i / cells.cols)
            if (taken[i] != now) changed = true
            taken[i] = now
        }
        return changed
    }

    override fun onDraw(canvas: Canvas) {
        val grid = layout ?: return
        for (row in 0 until grid.rows) {
            for (col in 0 until grid.cols) {
                if (!taken[row * grid.cols + col]) drawPlate(canvas, grid, col, row)
            }
        }
    }

    private fun drawPlate(canvas: Canvas, grid: GridLayout, col: Int, row: Int) {
        val inset = grid.inset
        val radius = grid.radius
        val left = grid.x(col.toFloat()) + inset
        val top = grid.y(row.toFloat()) + inset
        val right = grid.x(col + 1f) - inset
        val bottom = grid.y(row + 1f) - inset
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, fill)
        for (i in 1 until linesX) {
            val x = grid.x(col + i / linesX.toFloat())
            val short = cornerCut(minOf(x - left, right - x), radius)
            canvas.drawLine(x, top + short, x, bottom - short, stepCasing)
            canvas.drawLine(x, top + short, x, bottom - short, step)
        }
        for (i in 1 until linesY) {
            val y = grid.y(row + i / linesY.toFloat())
            val short = cornerCut(minOf(y - top, bottom - y), radius)
            canvas.drawLine(left + short, y, right - short, y, stepCasing)
            canvas.drawLine(left + short, y, right - short, y, step)
        }
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, casing)
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, edge)
    }

    // How much a rounded corner takes off a line `from` its side.
    private fun cornerCut(from: Float, radius: Float): Float {
        if (from >= radius) return 0f
        val over = radius - from.coerceAtLeast(0f)
        return radius - sqrt(radius * radius - over * over)
    }

    private companion object {
        const val FILL_ALPHA = 31 // 0.12
        const val EDGE_DP = 1f
        const val EDGE_ALPHA = 140 // 0.55
        // The other way round under the edge, wider: it is what shows where
        // the wallpaper is as light, or as dark, as the edge.
        const val CASING_DP = 3f
        const val CASING_ALPHA = 115 // 0.45
        const val STEP_DP = 0.75f
        const val STEP_CASING_DP = 1.75f
        const val STEP_CASING_ALPHA = 20 // 0.08
        const val STEP_ALPHA = 41 // 0.16
    }
}
