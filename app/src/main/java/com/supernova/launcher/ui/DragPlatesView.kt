package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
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

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(FILL_ALPHA, WHITE, WHITE, WHITE) }
    private val casing = stroke(CASING_DP, Color.argb(CASING_ALPHA, 0, 0, 0))
    private val edge = stroke(EDGE_DP, Color.argb(EDGE_ALPHA, WHITE, WHITE, WHITE))
    private val step = stroke(STEP_DP, Color.argb(STEP_ALPHA, WHITE, WHITE, WHITE))

    private var layout: GridLayout? = null
    private var linesX = 1
    private var linesY = 1

    // This page's own copy: the drag fills its map again for the next page
    // while this one is still fading out.
    private var taken = BooleanArray(0)

    private fun stroke(widthDp: Float, tint: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = widthDp * density
        color = tint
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
            canvas.drawLine(x, top + short, x, bottom - short, step)
        }
        for (i in 1 until linesY) {
            val y = grid.y(row + i / linesY.toFloat())
            val short = cornerCut(minOf(y - top, bottom - y), radius)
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
        const val WHITE = 255
        const val FILL_ALPHA = 31 // 0.12
        const val EDGE_DP = 1f
        const val EDGE_ALPHA = 115 // 0.45
        // Black under the white, wider: it keeps it legible on a pale
        // wallpaper.
        const val CASING_DP = 3f
        const val CASING_ALPHA = 36 // 0.14
        const val STEP_DP = 0.75f
        const val STEP_ALPHA = 36 // 0.14
    }
}
