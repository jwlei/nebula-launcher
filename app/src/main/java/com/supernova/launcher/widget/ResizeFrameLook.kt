package com.supernova.launcher.widget

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.supernova.launcher.ui.GridInk
import com.supernova.launcher.ui.GuideLines
import com.supernova.launcher.ui.LandingHints

// Nebula: how a widget's resize frame is drawn, one look on the home screen
// (WidgetResizeFrame) and on a feed card (ui/FeedWidgetResize): an
// outline over an edge of the other lightness, and handles each over such a
// disc, so the frame shows on any wallpaper or widget: white on dark, or on
// the home screen as its labels are (GridInk).
// Where the handles go is each frame's own.
class ResizeFrameLook(private val density: Float) {

    val handleRadius = HANDLE_RADIUS_DP * density
    val corner = CORNER_DP * density

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = OUTLINE_DP * density
    }
    private val evenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val evenAt = RectF()
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = outlinePaint.strokeWidth + 2f * EDGE_DP * density
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val handleEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val handleEdgeRadius = handleRadius + EDGE_DP * density

    internal var ink = GridInk.LIGHT
        set(value) {
            field = value
            wear(value)
        }

    init {
        wear(ink)
    }

    private fun wear(ink: GridInk) {
        outlinePaint.color = ink.mark(OUTLINE_ALPHA)
        edgePaint.color = ink.casing(EDGE_ALPHA)
        handlePaint.color = ink.mark
        handleEdgePaint.color = ink.casing(EDGE_ALPHA)
        evenPaint.color = ink.even
    }

    // How far inside its bounds the outline runs, so its edge is not
    // cut off by them.
    val inset: Float = edgePaint.strokeWidth / 2f

    fun drawOutline(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        canvas.drawRoundRect(left, top, right, bottom, corner, corner, edgePaint)
        canvas.drawRoundRect(left, top, right, bottom, corner, corner, outlinePaint)
    }

    // The outline from `inset` to right and bottom, green where `hints` has
    // even room beside it.
    fun drawEven(canvas: Canvas, right: Float, bottom: Float, hints: LandingHints, widerDp: Float) {
        evenAt.set(inset, inset, right, bottom)
        evenPaint.strokeWidth = outlinePaint.strokeWidth + widerDp * density
        GuideLines.drawEvenSides(canvas, evenAt, corner, hints, evenPaint)
    }

    fun drawHandle(canvas: Canvas, x: Float, y: Float) {
        canvas.drawCircle(x, y, handleEdgeRadius, handleEdgePaint)
        canvas.drawCircle(x, y, handleRadius, handlePaint)
    }

    private companion object {
        const val HANDLE_RADIUS_DP = 9.5f
        const val OUTLINE_DP = 2f
        // How far the edge shows past the outline, each side.
        const val EDGE_DP = 1f
        const val CORNER_DP = 8f
        const val OUTLINE_ALPHA = 204 // 0.80
        const val EDGE_ALPHA = 140 // 0.55
    }
}
