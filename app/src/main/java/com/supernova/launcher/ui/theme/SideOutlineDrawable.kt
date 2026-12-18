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
import com.supernova.launcher.ui.backdrop.PointedDrawable

// Nebula: a border along some sides of a surface only (BorderSides), drawn
// over it as the view's foreground: a stroke can't leave sides out. It
// follows the shape of the background it outlines, read as it draws, so a
// radius that changes (a settings preview) is followed at once.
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

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty || widthPx <= 0f) return
        val half = widthPx / 2
        rect.set(b.left + half, b.top + half, b.right - half, b.bottom - half)
        val radii = radii(rect)
        path.rewind()
        path.addRoundRect(rect, radii, Path.Direction.CW)
        val sides = outline.sides
        // Nebula: a plate with an arrow on an edge (PointedDrawable, an open
        // folder's card): the line follows the arrow round, in the band of
        // the side it stands on, which reaches out to its tip.
        val plate = shapeOf() as? PointedDrawable
        // Inside the edge, as the plate's own stroke is: along the shape
        // drawn half the line's width in.
        val pointed = plate?.pointedShape(half)
        val up = plate?.arrow?.takeIf { pointed != null }?.let { if (it.up) it.heightPx else 0f } ?: 0f
        val down = plate?.arrow?.takeIf { pointed != null }?.let { if (it.up) 0f else it.heightPx } ?: 0f
        if (pointed != null) path.set(pointed)
        // Each side's band reaches as far in as its corners curve (radii
        // are x, y for top-left, top-right, bottom-right, bottom-left).
        val l = b.left.toFloat()
        val t = b.top.toFloat()
        val r = b.right.toFloat()
        val bt = b.bottom.toFloat()
        if (sides.top) stroke(canvas, l, t - up, r, t + maxOf(radii[TL_Y], radii[TR_Y], widthPx))
        if (sides.bottom) stroke(canvas, l, bt - maxOf(radii[BR_Y], radii[BL_Y], widthPx), r, bt + down)
        if (sides.left) stroke(canvas, l, t, l + maxOf(radii[TL_X], radii[BL_X], widthPx), bt)
        if (sides.right) stroke(canvas, r - maxOf(radii[TR_X], radii[BR_X], widthPx), t, r, bt)
    }

    private fun stroke(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        band.set(left, top, right, bottom)
        canvas.withClip(band) { drawPath(path, paint) }
    }

    // The background's corner radii, held to half the box as it draws them.
    private fun radii(box: RectF): FloatArray {
        val shape = shapeOf()
        val max = minOf(box.width(), box.height()) / 2
        val own = shape?.radiiOrNull() ?: FloatArray(CORNERS) { shape?.cornerRadius ?: 0f }
        return FloatArray(CORNERS) { minOf(own.getOrElse(it) { 0f }, max) }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val CORNERS = 8
        const val TL_X = 0
        const val TL_Y = 1
        const val TR_X = 2
        const val TR_Y = 3
        const val BR_X = 4
        const val BR_Y = 5
        const val BL_X = 6
        const val BL_Y = 7
    }
}
