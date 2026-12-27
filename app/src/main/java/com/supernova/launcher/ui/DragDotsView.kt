package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.util.AttributeSet
import androidx.core.graphics.withSave
import com.supernova.launcher.data.WidgetUnits
import com.supernova.launcher.data.WorkspaceGeometry
import kotlin.math.hypot
import kotlin.math.roundToInt

// Nebula: the page's grid, under its items: a dot on every corner of its
// cells, strongest by the finger and faint far from it (GridShape.strength),
// and at full strength on the corners of the cells the item will take. Faint
// lines mark the steps the item moves in. All of it goes on past the page to
// the screen's edges (GridLayout.screen), which it can as nothing from the
// page up to the root cuts what it holds; the dock lies over the pages, and
// so over the grid. The dots are drawn again as the finger moves; the lines
// are only worked out again when the grid changes.
class DragDotsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : DragGridView(context, attrs) {

    private val dot = GridDot(density)
    private val step = stroke(STEP_DP)
    private val stepCasing = stroke(STEP_CASING_DP)

    // Set by whoever shows the grid.
    internal var ink: GridInk = GridInk.LIGHT
        set(value) {
            if (value != field) invalidate()
            field = value
        }

    // Whether the frame on the landing has no lines in it.
    var clearLanding = false
        set(value) {
            if (value != field) invalidate()
            field = value
        }

    private var layout: GridLayout? = null
    private var fingerX = 0
    private var fingerY = 0
    private var landing: WorkspaceGeometry.CellRect? = null

    // Each line's two ends (GridLayout.stepLines), and the parts of a cell
    // they stand for; 0 for no lines.
    private var lines = FloatArray(0)
    private var linesX = 0
    private var linesY = 0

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

    // steps: the parts of a cell its lines mark, null for no lines.
    fun show(layout: GridLayout, steps: WidgetUnits.Steps?, fadeMs: Long) {
        val acrossLines = steps?.let { GridShape.lines(it.x, layout.cellWidth, density) } ?: 0
        val downLines = steps?.let { GridShape.lines(it.y, layout.cellHeight, density) } ?: 0
        if (layout != this.layout || acrossLines != linesX || downLines != linesY) {
            this.layout = layout
            linesX = acrossLines
            linesY = downLines
            lines = if (steps == null) FloatArray(0) else layout.stepLines(linesX, linesY)
            invalidate()
        }
        appear(fadeMs)
    }

    override fun onDraw(canvas: Canvas) {
        val grid = layout ?: return
        if (lines.isNotEmpty()) drawLines(canvas, grid)
        dot.ink = ink
        val reach = GridShape.REACH_DIAGONALS * hypot(grid.cellWidth, grid.cellHeight)
        for (row in grid.dotRows) {
            for (col in grid.dotCols) {
                val x = grid.x(col.toFloat())
                val y = grid.y(row.toFloat())
                val lit = landing?.let { GridShape.isCorner(it, col, row) } ?: false
                dot.draw(canvas, x, y, GridShape.strength(hypot(x - fingerX, y - fingerY), reach, lit))
            }
        }
    }

    private fun drawLines(canvas: Canvas, grid: GridLayout) {
        stepCasing.color = ink.casing(STEP_CASING_ALPHA)
        step.color = ink.mark(STEP_ALPHA)
        canvas.withSave {
            landing?.takeIf { clearLanding }?.let {
                clipOutRect(
                    grid.x(it.left) + grid.inset, grid.y(it.top) + grid.inset,
                    grid.x(it.right) - grid.inset, grid.y(it.bottom) - grid.inset
                )
            }
            drawLines(lines, stepCasing)
            drawLines(lines, step)
        }
    }

    private companion object {
        const val STEP_DP = 0.75f
        const val STEP_CASING_DP = 1.75f
        const val STEP_CASING_ALPHA = 20 // 0.08
        const val STEP_ALPHA = 41 // 0.16
    }
}
