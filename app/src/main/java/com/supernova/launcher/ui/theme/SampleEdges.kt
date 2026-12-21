package com.supernova.launcher.ui.theme

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import com.supernova.launcher.ui.backdrop.EdgeFade
import kotlin.math.roundToInt

// Nebula: a small picture's plate border (SamplePainter), drawn by the
// launcher's own means: a line along the sides it is set to
// (SideOutlineDrawable), or the plate faded out at its edges (EdgeFade),
// share as wide, as all of the picture is smaller.
internal class SampleEdges(private val density: Float, private val share: Float) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    // A line round shape, or along the sides set; nothing for none.
    fun line(canvas: Canvas, area: RectF, radius: Float, outline: SurfaceBorder.Outline, shape: Path) {
        if (outline.widthDp <= 0 || outline.fades) return
        val width = outline.widthDp * share * density
        if (outline.sides == BorderSides.ALL) {
            paint.strokeWidth = width
            paint.color = outline.color
            canvas.drawPath(shape, paint)
            return
        }
        val plate = GradientDrawable().apply { cornerRadius = radius }
        SideOutlineDrawable({ plate }, outline, width).apply {
            setBounds(area.left.roundToInt(), area.top.roundToInt(), area.right.roundToInt(), area.bottom.roundToInt())
        }.draw(canvas)
    }

    // The plate just drawn, in a layer of its own, faded out at its edges.
    fun fade(canvas: Canvas, area: RectF, radius: Float, outline: SurfaceBorder.Outline) {
        EdgeFade(SurfaceBorder.fadeDp(outline.widthDp) * share * density, outline.sides).erase(canvas, area, radius)
    }
}
