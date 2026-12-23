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
import com.supernova.launcher.ui.backdrop.RoundCorners

// Nebula: a border along some sides of a surface only (BorderSides), drawn
// over it as the view's foreground: a stroke can't leave sides out. It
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
    private val radii = FloatArray(RoundCorners.COUNT)
    private val inner = FloatArray(RoundCorners.COUNT)

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty || widthPx <= 0f) return
        val half = widthPx / 2
        rect.set(b.left + half, b.top + half, b.right - half, b.bottom - half)
        val shape = shapeOf()
        round(shape, half)
        path.rewind()
        path.addRoundRect(rect, inner, Path.Direction.CW)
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
        strokeSides(canvas, up, down)
    }

    // radii: the background's corners as it draws them. inner: the line's
    // own, half its width inside them (RoundCorners.inside).
    private fun round(shape: GradientDrawable?, half: Float) {
        RoundCorners.grow(shape?.radiiOrNull(), shape?.cornerRadius ?: 0f, 0f, radii)
        RoundCorners.fit(radii, bounds.width().toFloat(), bounds.height().toFloat())
        RoundCorners.inside(radii, half, inner)
    }

    // Each side's band reaches as far in as the background's corners curve,
    // and out to an arrow's tip (up, down).
    private fun strokeSides(canvas: Canvas, up: Float, down: Float) {
        val b = bounds
        val sides = outline.sides
        val l = b.left.toFloat()
        val t = b.top.toFloat()
        val r = b.right.toFloat()
        val bt = b.bottom.toFloat()
        if (sides.top) {
            stroke(canvas, l, t - up, r, t + maxOf(radii[RoundCorners.TL_Y], radii[RoundCorners.TR_Y], widthPx))
        }
        if (sides.bottom) {
            stroke(canvas, l, bt - maxOf(radii[RoundCorners.BR_Y], radii[RoundCorners.BL_Y], widthPx), r, bt + down)
        }
        if (sides.left) {
            stroke(canvas, l, t, l + maxOf(radii[RoundCorners.TL_X], radii[RoundCorners.BL_X], widthPx), bt)
        }
        if (sides.right) {
            stroke(canvas, r - maxOf(radii[RoundCorners.TR_X], radii[RoundCorners.BR_X], widthPx), t, r, bt)
        }
    }

    private fun stroke(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        band.set(left, top, right, bottom)
        canvas.withClip(band) { drawPath(path, paint) }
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
