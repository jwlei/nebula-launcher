package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import androidx.core.graphics.withTranslation
import androidx.recyclerview.widget.RecyclerView

// Nebula: a small arrow at each edge of a Folder widget's icons that has more
// of them past it (FolderWidgetSettings.scrollHint). Laid over the list, not
// drawn in it: the list fades out whatever it draws at those edges.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class FolderWidgetHint(context: Context, private val list: RecyclerView) : View(context) {

    private val unit = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = STROKE_DP * unit
    }

    // Pointing down, its middle at 0, 0.
    private val arrow = Path().apply {
        moveTo(-HALF_WIDTH_DP * unit, -HALF_HEIGHT_DP * unit)
        lineTo(0f, HALF_HEIGHT_DP * unit)
        lineTo(HALF_WIDTH_DP * unit, -HALF_HEIGHT_DP * unit)
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        // The list's own way of saying it scrolled: its scroll listeners are
        // cleared with each new layout (FolderWidgetScroll.lay).
        list.setOnScrollChangeListener { _, _, _, _, _ -> invalidate() }
        list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> invalidate() }
    }

    fun wear(text: Int) {
        paint.color = text
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val edge = EDGE_DP * unit
        val x = width / 2f
        val y = height / 2f
        if (list.canScrollVertically(1)) point(canvas, x, height - edge, DOWN)
        if (list.canScrollVertically(-1)) point(canvas, x, edge, UP)
        if (list.canScrollHorizontally(1)) point(canvas, width - edge, y, RIGHT)
        if (list.canScrollHorizontally(-1)) point(canvas, edge, y, LEFT)
    }

    private fun point(canvas: Canvas, x: Float, y: Float, degrees: Float) {
        canvas.withTranslation(x, y) {
            rotate(degrees)
            drawPath(arrow, paint)
        }
    }

    private companion object {
        const val STROKE_DP = 1.75f
        const val HALF_WIDTH_DP = 5f
        const val HALF_HEIGHT_DP = 2.5f
        // From the edge to the arrow's middle: inside the fade.
        const val EDGE_DP = 6f
        const val DOWN = 0f
        const val LEFT = 90f
        const val UP = 180f
        const val RIGHT = 270f
    }
}
