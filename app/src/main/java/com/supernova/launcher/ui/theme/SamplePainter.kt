package com.supernova.launcher.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withClip
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.SampleWallpaper

// Nebula: what a small picture of the launcher is drawn with (a preset's,
// PresetSampleView; one surface's, SurfaceSampleView): the wallpaper, on it
// plates blurred, tinted and outlined as the surfaces are, and lines for
// their text. The user's wallpaper where there is a picture of it, else the
// sample (SampleWallpaper).
internal class SamplePainter(private val view: View) {

    // fill: its colour, where it is not the surface's own (the home bar's
    // opacity); radiusDp: set with the area where it depends on its size.
    class Plate(
        val resolved: ResolvedSurface,
        val blur: Int,
        var radiusDp: Float,
        val fill: Int = resolved.surface
    ) {
        val area = RectF()
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val whole = RectF()
    private val shape = Path()
    private val from = Rect()
    private val box = RectF()
    private val edges = SampleEdges(view.resources.displayMetrics.density, LINE_SHARE)

    init {
        view.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        Backdrop.saved(view.context)
        // Redrawn as each blur is made.
        Backdrop.track(view)
    }

    // The whole view, its corners round, on the wallpaper blurred by blur.
    fun screen(canvas: Canvas, blur: Int, contents: Canvas.() -> Unit) {
        whole.set(0f, 0f, view.width.toFloat(), view.height.toFloat())
        round(whole, RADIUS)
        canvas.withClip(shape) {
            wallpaper(this, blur)
            contents()
        }
    }

    // Nebula: with its border as the surface draws it (SampleEdges): along
    // the sides it is set to, or faded out into the wallpaper.
    fun plate(canvas: Canvas, plate: Plate) {
        val fill = plate.fill
        round(plate.area, plate.radiusDp)
        val outline = plate.resolved.outline
        val layer = if (outline.fades) canvas.saveLayer(null, null) else null
        val seeThrough = Color.alpha(fill) in 1 until OPAQUE
        if (plate.blur > 0 && seeThrough) canvas.withClip(shape) { wallpaper(this, plate.blur) }
        paint.color = fill
        canvas.drawPath(shape, paint)
        if (layer != null) {
            edges.fade(canvas, plate.area, dp(plate.radiusDp), outline)
            canvas.restoreToCount(layer)
        } else {
            edges.line(canvas, plate.area, dp(plate.radiusDp), outline, shape)
        }
    }

    // Text, as a line from left, its middle at y.
    fun line(canvas: Canvas, left: Float, y: Float, length: Float, color: Int) {
        val half = dp(TEXT_HEIGHT) / 2
        box.set(left, y - half, left + length, y + half)
        paint.color = ColorUtils.setAlphaComponent(color, TEXT_ALPHA)
        canvas.drawRoundRect(box, half, half, paint)
    }

    fun dot(canvas: Canvas, x: Float, y: Float, radiusDp: Float, color: Int) {
        paint.color = color
        canvas.drawCircle(x, y, dp(radiusDp), paint)
    }

    // A menu's rows, the first led by the accent.
    fun rows(canvas: Canvas, plate: Plate, count: Int = ROWS) {
        val area = plate.area
        val step = area.height() / (count + 1)
        repeat(count) { row ->
            val y = area.top + step * (row + 1)
            val ink = plate.resolved.text
            dot(canvas, area.left + dp(PAD), y, DOT, if (row == 0) plate.resolved.accent else ink)
            line(canvas, area.left + dp(PAD) * 2, y, area.width() * if (row == 1) LINE_SHORT else LINE_LONG, ink)
        }
    }

    // A search bar's magnifier and text.
    fun field(canvas: Canvas, plate: Plate) {
        val area = plate.area
        dot(canvas, area.left + area.height() / 2, area.centerY(), LENS, plate.resolved.text)
        line(canvas, area.left + area.height(), area.centerY(), area.width() * LINE_SHORT, plate.resolved.text)
    }

    fun dp(value: Float): Float = value * view.resources.displayMetrics.density

    // The middle of the picture, filling the view.
    private fun wallpaper(canvas: Canvas, blur: Int) {
        val picture = if (Backdrop.hasImage) {
            Backdrop.picture(view.context, blur)
        } else {
            SampleWallpaper.picture(view.context, blur, Backdrop.redraw)
        } ?: return
        bitmap(canvas, picture.under, 1f)
        picture.over?.let { bitmap(canvas, it, picture.share) }
    }

    private fun bitmap(canvas: Canvas, image: Bitmap, share: Float) {
        val crop = SampleWallpaper.crop(image.width, image.height, view.width, view.height)
        from.set(crop.left, crop.top, crop.right, crop.bottom)
        paint.color = Color.BLACK
        paint.alpha = (OPAQUE * share).toInt()
        canvas.drawBitmap(image, from, whole, paint)
    }

    private fun round(area: RectF, radiusDp: Float) {
        shape.rewind()
        shape.addRoundRect(area, dp(radiusDp), dp(radiusDp), Path.Direction.CW)
    }

    private companion object {
        const val OPAQUE = 255
        const val RADIUS = 12f
        const val PAD = 6f
        const val LENS = 2.5f
        const val ROWS = 3
        const val DOT = 2f
        const val LINE_LONG = 0.55f
        const val LINE_SHORT = 0.38f
        const val TEXT_HEIGHT = 2.5f
        const val TEXT_ALPHA = 0xD9
        // A border is thinner here, as all of the screen is smaller.
        const val LINE_SHARE = 0.75f
    }
}
