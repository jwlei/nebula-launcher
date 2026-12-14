package com.supernova.launcher.ui.theme

import android.annotation.SuppressLint
import android.content.Context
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
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.backdrop.SampleWallpaper

// Nebula: a preset on a small screen, as the settings it writes would draw
// it: the app drawer over the wallpaper, with its search bar, a menu and
// icons on it. On the picture of the user's wallpaper where there is one,
// else the sample (SampleWallpaper), blurred as the surfaces are.
@SuppressLint("ViewConstructor") // Only ever made here, never from a layout.
internal class PresetSampleView(
    context: Context,
    prefs: LauncherPrefs,
    preset: ColorPreset
) : View(context) {

    private class Plate(val resolved: ResolvedSurface, val blur: Int, radiusDp: Float) {
        val radius = radiusDp
        val area = RectF()
    }

    private val worn = LauncherPreferences.applied(prefs, ColorPresets.writes(prefs, preset))
    private val icons = PresetSampleIcons(GlassPrefs.icons(worn))
    private val panel = plate(SurfaceId.DRAWER, PANEL_RADIUS)
    private val bar = plate(SurfaceId.DRAWER_SEARCH_BAR, BAR_HEIGHT / 2)
    private val menu = plate(SurfaceId.POPUP, MENU_RADIUS)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val whole = RectF()
    private val shape = Path()
    private val from = Rect()
    private val box = RectF()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        Backdrop.saved(context)
        // Redrawn as each blur is made.
        Backdrop.track(this)
    }

    private fun plate(id: SurfaceId, radius: Float) =
        Plate(Styles.resolve(context, worn).of(id), BackdropStrength.of(worn, id), radius)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        whole.set(0f, 0f, w.toFloat(), h.toFloat())
        val edge = dp(EDGE)
        panel.area.set(edge, h * PANEL_TOP, w - edge, h - edge)
        val inner = edge + dp(PAD)
        bar.area.set(inner, panel.area.top + dp(PAD), w - inner, panel.area.top + dp(PAD + BAR_HEIGHT))
        val top = bar.area.bottom + dp(PAD)
        menu.area.set(w * MENU_LEFT, top, w - inner, top + dp(MENU_HEIGHT))
    }

    override fun onDraw(canvas: Canvas) {
        round(whole, RADIUS)
        canvas.withClip(shape) {
            drawWallpaper(this, BackdropStrength.of(worn, SurfaceId.HOME))
            draw(this, panel)
            draw(this, bar)
            icons.draw(this, panel.area, ::dp) { left, y, length -> line(this, left, y, length, panel.resolved.text) }
            draw(this, menu)
            contents(this)
        }
    }

    private fun draw(canvas: Canvas, plate: Plate) {
        val fill = plate.resolved.surface
        round(plate.area, plate.radius)
        val seeThrough = Color.alpha(fill) in 1 until OPAQUE
        if (plate.blur > 0 && seeThrough) canvas.withClip(shape) { drawWallpaper(this, plate.blur) }
        paint.color = fill
        canvas.drawPath(shape, paint)
        val outline = plate.resolved.outline
        if (outline.widthDp <= 0 || outline.fades) return
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(outline.widthDp * LINE_SHARE)
        paint.color = outline.color
        canvas.drawPath(shape, paint)
        paint.style = Paint.Style.FILL
    }

    // The middle of the picture, filling the view.
    private fun drawWallpaper(canvas: Canvas, blur: Int) {
        val picture = if (Backdrop.hasImage) {
            Backdrop.picture(context, blur)
        } else {
            SampleWallpaper.picture(context, blur, Backdrop.redraw)
        } ?: return
        bitmap(canvas, picture.under, 1f)
        picture.over?.let { bitmap(canvas, it, picture.share) }
    }

    private fun bitmap(canvas: Canvas, image: Bitmap, share: Float) {
        val crop = SampleWallpaper.crop(image.width, image.height, width, height)
        from.set(crop.left, crop.top, crop.right, crop.bottom)
        paint.color = Color.BLACK
        paint.alpha = (OPAQUE * share).toInt()
        canvas.drawBitmap(image, from, whole, paint)
    }

    // The bar's magnifier and text, and the menu's three rows, the first led
    // by the accent.
    private fun contents(canvas: Canvas) {
        val field = bar.area
        paint.color = bar.resolved.text
        canvas.drawCircle(field.left + field.height() / 2, field.centerY(), dp(LENS), paint)
        line(canvas, field.left + field.height(), field.centerY(), field.width() * LINE_SHORT, bar.resolved.text)
        val area = menu.area
        val step = area.height() / (ROWS + 1)
        repeat(ROWS) { row ->
            val y = area.top + step * (row + 1)
            paint.color = if (row == 0) menu.resolved.accent else menu.resolved.text
            canvas.drawCircle(area.left + dp(PAD), y, dp(DOT), paint)
            val length = area.width() * if (row == 1) LINE_SHORT else LINE_LONG
            line(canvas, area.left + dp(PAD) * 2, y, length, menu.resolved.text)
        }
    }

    private fun line(canvas: Canvas, left: Float, y: Float, length: Float, color: Int) {
        val half = dp(TEXT_HEIGHT) / 2
        box.set(left, y - half, left + length, y + half)
        paint.color = ColorUtils.setAlphaComponent(color, TEXT_ALPHA)
        canvas.drawRoundRect(box, half, half, paint)
    }

    private fun round(area: RectF, radiusDp: Float) {
        shape.rewind()
        shape.addRoundRect(area, dp(radiusDp), dp(radiusDp), Path.Direction.CW)
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    private companion object {
        const val OPAQUE = 255
        const val RADIUS = 12f
        const val EDGE = 6f
        const val PAD = 6f
        // The wallpaper shows alone over the panel.
        const val PANEL_TOP = 0.2f
        const val PANEL_RADIUS = 10f
        const val BAR_HEIGHT = 14f
        const val LENS = 2.5f
        const val MENU_LEFT = 0.34f
        const val MENU_HEIGHT = 38f
        const val MENU_RADIUS = 7f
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
