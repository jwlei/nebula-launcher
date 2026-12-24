package com.supernova.launcher.ui.theme

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.withClip
import com.supernova.launcher.ui.backdrop.BorderLine
import com.supernova.launcher.ui.backdrop.PointedDrawable

// Nebula: a border along the sides of a surface it is set to (BorderSides),
// drawn over it as the view's foreground: a stroke can't leave sides out, and
// all round it comes away from the corners (BorderLine). It
// follows the shape of the background it outlines, read as it draws, so a
// radius that changes (a settings preview) is followed at once. The line is
// inside the background's edge, its outer side on it all the way round.
class SideOutlineDrawable(
    private val shapeOf: () -> GradientDrawable?,
    private val outline: SurfaceBorder.Outline,
    private val widthPx: Float
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = widthPx
        color = outline.color
    }
    private val path = Path()
    private val rect = RectF()
    private val band = RectF()
    private val line = BorderLine()

    // Whether it draws this line already, so it can stay: a view given a new
    // foreground asks for a layout.
    fun draws(outline: SurfaceBorder.Outline, widthPx: Float): Boolean =
        outline == this.outline && widthPx == this.widthPx

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty || widthPx <= 0f) return
        val shape = shapeOf()
        line.lay(shape?.radiiOrNull(), shape?.cornerRadius ?: 0f, widthPx, b.width().toFloat(), b.height().toFloat())
        val half = line.inset
        rect.set(b.left + half, b.top + half, b.right - half, b.bottom - half)
        path.rewind()
        path.addRoundRect(rect, line.corners, Path.Direction.CW)
        // Nebula: a plate with an arrow on an edge (PointedDrawable, an open
        // folder's card): the line follows the arrow round, in the band of
        // the side it stands on, which reaches out to its tip.
        val plate = shape as? PointedDrawable
        // Inside the edge, as the plate's own stroke is: along the shape
        // drawn half the line's width in.
        val pointed = plate?.pointedShape(half)
        val up = plate?.arrow?.takeIf { pointed != null }?.let { if (it.up) it.heightPx else 0f } ?: 0f
        val down = plate?.arrow?.takeIf { pointed != null }?.let { if (it.up) 0f else it.heightPx } ?: 0f
        if (pointed != null) path.set(pointed)
        val cuts = line.cuts(outline.sides, up, down)
        if (cuts.isEmpty()) canvas.drawPath(path, paint)
        cuts.forEach {
            band.set(b.left + it.left, b.top + it.top, b.left + it.right, b.top + it.bottom)
            canvas.withClip(band) { drawPath(path, paint) }
        }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
