package com.supernova.launcher.ui.backdrop

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable

// Nebula: a line all round a BackdropDrawable, in place of GradientDrawable's
// stroke, which leaves the edge at a round corner (BorderLine).
internal class EdgeLine {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()
    private val line = BorderLine()

    var widthPx = 0
    var color = 0

    // radii: shape's own, as set; null while it has one radius.
    fun draw(canvas: Canvas, shape: GradientDrawable, radii: FloatArray?) {
        val bounds = shape.bounds
        if (widthPx <= 0 || bounds.isEmpty) return
        line.lay(radii, shape.cornerRadius, widthPx.toFloat(), bounds.width().toFloat(), bounds.height().toFloat())
        path.rewind()
        path.addRoundRect(
            bounds.left + line.inset, bounds.top + line.inset, bounds.right - line.inset, bounds.bottom - line.inset,
            line.corners, Path.Direction.CW
        )
        paint.strokeWidth = widthPx.toFloat()
        paint.color = color
        paint.alpha = Color.alpha(color) * shape.alpha / OPAQUE
        paint.colorFilter = shape.colorFilter
        canvas.drawPath(path, paint)
    }

    private companion object {
        const val OPAQUE = 255
    }
}
