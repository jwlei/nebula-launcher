package com.supernova.launcher.ui.backdrop

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi
import androidx.core.graphics.withClip
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a surface's shape and colour, as the GradientDrawable it replaces,
// with its part of the blurred wallpaper (Backdrop) drawn under the colour,
// clipped to the shape. It stays a GradientDrawable, so the code that
// recolours a surface in place (background as? GradientDrawable) still does.
// Drawn only while blur is on for the surface and its colour lets some
// wallpaper through: an opaque colour hides it, and a clear one (a
// wireframe bar, a card without its plate) has nothing to blur behind,
// except the home screen's, whose clear colour is the blurred wallpaper
// itself (clearToo). unblurred: the picture as taken, even at strength 0
// (the Style sheet's stage, which shows the wallpaper a sample stands on).
class BackdropDrawable(
    private val surface: SurfaceId,
    private val clearToo: Boolean = false,
    private val unblurred: Boolean = false
) : GradientDrawable() {

    // A strength (0-100) to draw at instead of the surface's pref: the
    // settings previews, which show a slider's value before it is saved.
    var strength: Int? = null
        set(value) {
            if (field == value) return
            field = value
            invalidateSelf()
        }

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val clip = Path()
    private val area = RectF()
    private val screen = RectF()
    private val at = IntArray(2)
    private val corner = FloatArray(2)
    private val toScreen = Matrix()
    private val fromScreen = Matrix()

    override fun draw(canvas: Canvas) {
        val view = callback as? View
        if (view != null) Backdrop.track(view)
        val blur = strength ?: BackdropStrength.of(Backdrop.prefs, surface)
        val image = view?.takeIf { (blur > 0 || unblurred) && seeThrough() }?.let { Backdrop.image(it.context, blur) }
        if (view != null && image != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            drawBackdrop(canvas, view, image)
        }
        super.draw(canvas)
    }

    private fun seeThrough(): Boolean {
        val alpha = (color?.defaultColor ?: 0) ushr ALPHA_SHIFT
        return alpha < OPAQUE && (clearToo || alpha > 0)
    }

    // The whole screen's image, drawn where the screen is from this view:
    // through the view's own transform to the screen (its place, and any
    // scale on the way, as a preview shrunk to fit has), turned round.
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun drawBackdrop(canvas: Canvas, view: View, image: Bitmap) {
        toScreen.reset()
        view.transformMatrixToGlobal(toScreen)
        // Wherever that ends, the view's corner is where the screen has it.
        corner[0] = 0f
        corner[1] = 0f
        toScreen.mapPoints(corner)
        view.getLocationOnScreen(at)
        toScreen.postTranslate(at[0] - corner[0], at[1] - corner[1])
        if (!toScreen.invert(fromScreen)) return
        screen.set(0f, 0f, Backdrop.screenWidth.toFloat(), Backdrop.screenHeight.toFloat())
        area.set(bounds)
        clip.rewind()
        clip.addRoundRect(area, cornerRadii ?: FloatArray(CORNERS) { cornerRadius }, Path.Direction.CW)
        paint.alpha = alpha
        canvas.withClip(clip) {
            concat(fromScreen)
            drawBitmap(image, null, screen, paint)
        }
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
