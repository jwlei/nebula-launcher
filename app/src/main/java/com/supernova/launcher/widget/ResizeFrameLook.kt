package com.supernova.launcher.widget

import android.graphics.Canvas
import android.graphics.Paint

// Nebula: how a widget's resize frame is drawn, one look on the home screen
// (WidgetResizeFrame) and on a feed card (ui/FeedWidgetResize): a white
// outline over a dark edge, and white handles each over a dark disc, so the
// frame shows on a light wallpaper, a white widget or anything between.
// Where the handles go is each frame's own.
class ResizeFrameLook(density: Float) {

    val handleRadius = HANDLE_RADIUS_DP * density
    val corner = CORNER_DP * density

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = OUTLINE_DP * density
        color = OUTLINE_COLOR
    }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = outlinePaint.strokeWidth + 2f * EDGE_DP * density
        color = EDGE_COLOR
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = HANDLE_COLOR }
    private val handleEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EDGE_COLOR }
    private val handleEdgeRadius = handleRadius + EDGE_DP * density

    // How far inside its bounds the outline runs, so its dark edge is not
    // cut off by them.
    val inset: Float = edgePaint.strokeWidth / 2f

    fun drawOutline(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        canvas.drawRoundRect(left, top, right, bottom, corner, corner, edgePaint)
        canvas.drawRoundRect(left, top, right, bottom, corner, corner, outlinePaint)
    }

    // A handle's dark edge, then the handle over it.
    fun drawHandle(canvas: Canvas, x: Float, y: Float) {
        canvas.drawCircle(x, y, handleEdgeRadius, handleEdgePaint)
        canvas.drawCircle(x, y, handleRadius, handlePaint)
    }

    private companion object {
        const val HANDLE_RADIUS_DP = 9.5f
        const val OUTLINE_DP = 2f
        // How far the dark edge shows past the white, each side.
        const val EDGE_DP = 1f
        const val CORNER_DP = 8f
        const val OUTLINE_COLOR = 0xCCFFFFFF.toInt()
        const val HANDLE_COLOR = 0xFFFFFFFF.toInt()
        const val EDGE_COLOR = 0x66000000
    }
}
