package com.supernova.launcher.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import kotlin.math.ceil
import com.supernova.launcher.data.GlassPainter
import com.supernova.launcher.data.PaneGlass
import com.supernova.launcher.ui.backdrop.Pointed
import com.supernova.launcher.ui.backdrop.PointedDrawable

// A pane as the Glass settings make it (PaneGlass), in a rounded rect: the
// search bars as glass pills, and the open folder's window with its own
// corners. Painted once per size into a bitmap, so a frame only draws that.
class GlassPillDrawable(
    val pane: PaneGlass,
    val radius: Float,
    // Each corner's radius in px, [TL, TR, BR, BL] as SurfaceShapes takes
    // them; null rounds all four by radius.
    private val radii: FloatArray? = null,
    // The rim's width in px; null scales it with the pill's height, as an
    // icon's. A folder window is far taller than a bar, and its rim was
    // five times as thick.
    private val edgePx: Float? = null
) : Drawable(), Pointed {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var cache: Bitmap? = null
    private var cachedFor: PointedDrawable.Arrow? = null

    // Nebula: Show arrow on a glass folder card (FolderArrow): the pane and
    // its arrow are one piece of glass, the arrow outside the bounds, on
    // the top edge or the bottom.
    override var arrow: PointedDrawable.Arrow? = null
        set(value) {
            if (field == value) return
            field = value
            invalidateSelf()
        }

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        if (bounds.isEmpty) return
        val at = arrow?.takeIf { it.heightPx > 0f }
        // The room the arrow takes over the pane, and under it.
        val over = if (at?.up == true) ceil(at.heightPx).toInt() else 0
        val under = if (at?.up == false) ceil(at.heightPx).toInt() else 0
        val height = bounds.height() + over + under
        val bitmap = cache?.takeIf { it.width == bounds.width() && it.height == height && cachedFor == at }
            ?: render(bounds.width(), bounds.height(), over, under, at).also {
                cache?.recycle()
                cache = it
                cachedFor = at
            }
        canvas.drawBitmap(bitmap, bounds.left.toFloat(), (bounds.top - over).toFloat(), paint)
    }

    private fun render(width: Int, height: Int, over: Int, under: Int, at: PointedDrawable.Arrow?): Bitmap {
        val bitmap = createBitmap(width, height + over + under)
        val canvas = Canvas(bitmap)
        val half = minOf(width, height) / 2f
        val path = Path().apply {
            val rect = RectF(0f, over.toFloat(), width.toFloat(), (over + height).toFloat())
            val corners = radii
            if (corners == null) {
                val corner = radius.coerceAtMost(half)
                addRoundRect(rect, corner, corner, Path.Direction.CW)
            } else {
                val r = FloatArray(CORNERS * 2) { corners[it / 2].coerceAtMost(half) }
                addRoundRect(rect, r, Path.Direction.CW)
            }
            if (at != null) op(Path().also { PointedDrawable.pointer(it, rect, at) }, Path.Op.UNION)
        }
        painter.pane.draw(canvas, path, pane, edgePx ?: (minOf(width, height) * PANE_EDGE_FRACTION))
        return bitmap
    }

    // The pill's outline, for the ripple and the view's clip. Uneven corners
    // take the smallest, which stays inside the pane.
    override fun getOutline(outline: Outline) {
        val corner = radii?.min() ?: radius
        outline.setRoundRect(bounds, corner.coerceAtMost(minOf(bounds.width(), bounds.height()) / 2f))
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        invalidateSelf()
    }

    override fun setAlpha(alpha: Int) {
        if (paint.alpha == alpha) return
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun getAlpha(): Int = paint.alpha

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        // Stateless apart from its grain tile, which every pill can share.
        val painter = GlassPainter()
        const val CORNERS = 4
        // A pane given no rim width: about an icon's.
        const val PANE_EDGE_FRACTION = 0.022f
    }
}
