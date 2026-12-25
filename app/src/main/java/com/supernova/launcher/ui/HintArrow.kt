package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.core.graphics.withTranslation

// Nebula: the small arrow that says there is more past an edge, in the Folder
// widget (FolderWidgetHint) and the long-press menu (MenuHintPaint). unit: the
// screen's density.
internal class HintArrow(unit: Float) {

    var color: Int = Color.WHITE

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

    // x, y: its middle. shade: 0 out of sight, 1 all there.
    fun draw(canvas: Canvas, x: Float, y: Float, degrees: Float, shade: Float = 1f) {
        paint.color = color
        paint.alpha = (Color.alpha(color) * shade).toInt()
        canvas.withTranslation(x, y) {
            rotate(degrees)
            drawPath(arrow, paint)
        }
    }

    companion object {
        const val HALF_WIDTH_DP = 5f
        const val DOWN = 0f
        const val LEFT = 90f
        const val UP = 180f
        const val RIGHT = 270f
        private const val HALF_HEIGHT_DP = 2.5f
        private const val STROKE_DP = 1.75f

        // From its middle to its tip, the stroke with it.
        const val REACH_DP = HALF_HEIGHT_DP + STROKE_DP / 2
    }
}
