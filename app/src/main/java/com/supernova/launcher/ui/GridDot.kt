package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.roundToInt

// Nebula: one dot of the drag grid, over its casing: on the corners of the
// cells (DragDotsView), and where a guide ends (GuideLines).
internal class GridDot(private val density: Float) {

    // Set before drawing.
    var ink: GridInk = GridInk.LIGHT

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // strength: see GridShape. part: how much of a fade in has passed.
    fun draw(canvas: Canvas, x: Float, y: Float, strength: Float, part: Float = 1f) {
        val radius = GridShape.dotSizeDp(strength) / 2f * density
        paint.color = ink.casing((strength * part * CASING_ALPHA).roundToInt())
        canvas.drawCircle(x, y, radius + CASING_DP * density, paint)
        paint.color = ink.mark((strength * part * OPAQUE).roundToInt())
        canvas.drawCircle(x, y, radius, paint)
    }

    private companion object {
        const val OPAQUE = 255f

        // Round a dot, past it on each side: it is what shows where the
        // wallpaper is as light, or as dark, as the dot.
        const val CASING_DP = 1.25f
        const val CASING_ALPHA = 204f // 0.80
    }
}
