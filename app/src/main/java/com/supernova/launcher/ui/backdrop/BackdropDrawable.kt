package com.supernova.launcher.ui.backdrop

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.graphics.withClip
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a surface's shape and colour, as the GradientDrawable it replaces,
// with its part of the blurred wallpaper (Backdrop) drawn under the colour,
// clipped to the shape. It stays a GradientDrawable, so the code that
// recolours a surface in place (background as? GradientDrawable) still does.
// Drawn only while blur is on for the surface and its colour lets some
// wallpaper through: an opaque colour hides it, and a clear one (a
// wireframe bar, a card without its plate) has nothing to blur behind.
class BackdropDrawable(private val surface: SurfaceId) : GradientDrawable() {

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val clip = Path()
    private val area = RectF()
    private val screen = RectF()
    private val at = IntArray(2)

    override fun draw(canvas: Canvas) {
        val view = callback as? View
        if (view != null) Backdrop.track(view)
        val image = Backdrop.image?.takeIf { Backdrop.wants(surface) && seeThrough() }
        if (view != null && image != null) drawBackdrop(canvas, view, image)
        super.draw(canvas)
    }

    private fun seeThrough(): Boolean {
        val alpha = (color?.defaultColor ?: 0) ushr ALPHA_SHIFT
        return alpha in 1 until OPAQUE
    }

    // The whole screen's image, placed so the part under this view lands on
    // it: the view's (0, 0) is its place on screen.
    private fun drawBackdrop(canvas: Canvas, view: View, image: Bitmap) {
        view.getLocationOnScreen(at)
        val left = -at[0].toFloat()
        val top = -at[1].toFloat()
        screen.set(left, top, left + Backdrop.screenWidth, top + Backdrop.screenHeight)
        area.set(bounds)
        clip.rewind()
        clip.addRoundRect(area, cornerRadii ?: FloatArray(CORNERS) { cornerRadius }, Path.Direction.CW)
        paint.alpha = alpha
        canvas.withClip(clip) { drawBitmap(image, null, screen, paint) }
    }

    companion object {
        private const val ALPHA_SHIFT = 24
        private const val OPAQUE = 0xFF
        // GradientDrawable's radii: x and y for each of the four corners.
        private const val CORNERS = 8

        // plain's shape and colour, ready to draw the backdrop under them.
        fun from(plain: GradientDrawable, surface: SurfaceId) = BackdropDrawable(surface).apply {
            shape = plain.shape
            color = plain.color
            val radii = plain.cornerRadii
            if (radii != null) cornerRadii = radii else cornerRadius = plain.cornerRadius
            alpha = plain.alpha
        }
    }
}
