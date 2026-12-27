package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.util.AttributeSet
import com.supernova.launcher.data.CellMap
import com.supernova.launcher.data.WidgetUnits
import com.supernova.launcher.data.WorkspaceGeometry
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Nebula: the page's grid, under its items: a dot on every corner of its
// cells, strongest by the finger and faint far from it (GridShape.strength),
// and at full strength on the corners of the cells the item will take. For an
// item that moves in parts of a cell, faint lines in the free cells mark its
// steps. The dots are drawn again as the finger moves; the lines are only
// worked out again when a cell is taken or freed or the grid changes.
class DragDotsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : DragGridView(context, attrs) {

    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val step = stroke(STEP_DP)
    private val stepCasing = stroke(STEP_CASING_DP)

    // Set by whoever shows the grid.
    internal var ink: GridInk = GridInk.LIGHT
        set(value) {
            if (value != field) invalidate()
            field = value
        }

    private var layout: GridLayout? = null
    private var fingerX = 0
    private var fingerY = 0
    private var landing: WorkspaceGeometry.CellRect? = null

    // The lines, each its two ends, and what they were worked out from. The
    // cells are this page's own copy: the drag fills its map again for the
    // next page while this one is still fading out.
    private var lines = FloatArray(0)
    private var linesX = 1
    private var linesY = 1
    private var taken = BooleanArray(0)

    private fun stroke(widthDp: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = widthDp * density
    }

    // finger: where it is, in this view's pixels. landing: the cells the item
    // will take, null for none.
    fun aim(finger: PointF, landing: WorkspaceGeometry.CellRect?) {
        val (x, y) = finger.x.roundToInt() to finger.y.roundToInt()
        if (x == fingerX && y == fingerY && landing == this.landing) return
        fingerX = x
        fingerY = y
        this.landing = landing
        invalidate()
    }

    fun show(layout: GridLayout, cells: CellMap, steps: WidgetUnits.Steps, fadeMs: Long) {
        val acrossLines = GridShape.lines(steps.x, layout.cellWidth, density)
        val downLines = GridShape.lines(steps.y, layout.cellHeight, density)
        val sameGrid = layout == this.layout && acrossLines == linesX && downLines == linesY
        this.layout = layout
        linesX = acrossLines
        linesY = downLines
        if (copy(cells) || !sameGrid) {
            lines = linesOf(layout)
            invalidate()
        }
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

    private fun linesOf(grid: GridLayout): FloatArray {
        val out = FloatArray(taken.count { !it } * (linesX - 1 + linesY - 1) * ENDS)
        var at = 0
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            out[at++] = x1
            out[at++] = y1
            out[at++] = x2
            out[at++] = y2
        }
        for (i in taken.indices) {
            if (taken[i]) continue
            val (col, row) = i % grid.cols to i / grid.cols
            val left = grid.x(col.toFloat()) + grid.inset
            val top = grid.y(row.toFloat()) + grid.inset
            val right = grid.x(col + 1f) - grid.inset
            val bottom = grid.y(row + 1f) - grid.inset
            for (part in 1 until linesX) {
                val x = grid.x(col + part / linesX.toFloat())
                val short = cornerCut(minOf(x - left, right - x), grid.radius)
                line(x, top + short, x, bottom - short)
            }
            for (part in 1 until linesY) {
                val y = grid.y(row + part / linesY.toFloat())
                val short = cornerCut(minOf(y - top, bottom - y), grid.radius)
                line(left + short, y, right - short, y)
            }
        }
        return out
    }

    // How much shorter a line `from` its cell's side is at each end: the lines
    // of a cell keep clear of the dots on its corners.
    private fun cornerCut(from: Float, radius: Float): Float {
        if (from >= radius) return 0f
        val over = radius - from.coerceAtLeast(0f)
        return radius - sqrt(radius * radius - over * over)
    }

    override fun onDraw(canvas: Canvas) {
        val grid = layout ?: return
        if (lines.isNotEmpty()) {
            stepCasing.color = ink.casing(STEP_CASING_ALPHA)
            step.color = ink.mark(STEP_ALPHA)
            canvas.drawLines(lines, stepCasing)
            canvas.drawLines(lines, step)
        }
        val reach = GridShape.REACH_DIAGONALS * hypot(grid.cellWidth, grid.cellHeight)
        for (row in 0..grid.rows) {
            for (col in 0..grid.cols) {
                val x = grid.x(col.toFloat())
                val y = grid.y(row.toFloat())
                val lit = landing?.let { GridShape.isCorner(it, col, row) } ?: false
                drawDot(canvas, x, y, GridShape.strength(hypot(x - fingerX, y - fingerY), reach, lit))
            }
        }
    }

    private fun drawDot(canvas: Canvas, x: Float, y: Float, strength: Float) {
        val radius = GridShape.dotSizeDp(strength) / 2f * density
        dot.color = ink.casing((strength * CASING_ALPHA).roundToInt())
        canvas.drawCircle(x, y, radius + CASING_DP * density, dot)
        dot.color = ink.mark((strength * OPAQUE).roundToInt())
        canvas.drawCircle(x, y, radius, dot)
    }

    private companion object {
        // The numbers of a line in Canvas.drawLines.
        const val ENDS = 4

        const val OPAQUE = 255f

        // Round a dot, past it on each side: it is what shows where the
        // wallpaper is as light, or as dark, as the dot.
        const val CASING_DP = 1f
        const val CASING_ALPHA = 204f // 0.80

        const val STEP_DP = 0.75f
        const val STEP_CASING_DP = 1.75f
        const val STEP_CASING_ALPHA = 20 // 0.08
        const val STEP_ALPHA = 41 // 0.16
    }
}
