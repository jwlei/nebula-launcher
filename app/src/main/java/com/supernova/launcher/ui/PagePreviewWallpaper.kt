package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Size
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.core.graphics.withClip
import androidx.core.view.children
import com.supernova.launcher.data.Pref
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropStore
import com.supernova.launcher.ui.backdrop.BlurLadder.BlurSize
import kotlin.math.roundToInt

// Nebula: the wallpaper in Desktop previews: sharp inside each page's
// picture, blurred and darkened round them. It is the picture Backdrop
// keeps, when that shows the wallpaper and the screen as they are now. With
// none, each page is an opening in the shade, through which the wallpaper
// itself shows (PreviewHome blurs it where Android can).
internal class PreviewWallpaper(private val window: View) {

    private class Pictures(val sharp: Bitmap, val soft: Bitmap)

    private var pictures: Pictures? = null
    private var closed = false

    // Asked for, and there is none.
    var missing = false
        private set

    // The window's part of the sharp picture: all of it but in split screen.
    private val part = Rect()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val opening = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    private val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = OPENING_DIM }

    // Read and blurred once, off the main thread; then hears whether there is one.
    fun load(then: (found: Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            land(null, Size(0, 0), then)
            return
        }
        val context = window.context.applicationContext
        val kept = Backdrop.raw
        val screen = screenSize()
        val soft = BlurSize(SOFT_SHRINK, softRadius(window.resources.displayMetrics.density))
        BackdropStore.worker.execute {
            val made = runLogged("read the wallpaper for the previews") {
                (kept ?: BackdropStore.read(context))?.takeIf { it.shows(context, screen) }?.image?.let {
                    Pictures(it.copy(Bitmap.Config.ARGB_8888, true), BackdropStore.blurred(it, soft))
                }
            }.getOrNull()
            Handler(Looper.getMainLooper()).post { land(made, screen, then) }
        }
    }

    private fun land(made: Pictures?, screen: Size, then: (Boolean) -> Unit) {
        if (closed) {
            made?.recycle()
            return
        }
        if (made != null) wearHome(made.sharp, screen)
        pictures = made
        missing = made == null
        then(made != null)
    }

    // The home screen's own colour (its root's background) lies on the
    // wallpaper of every page.
    private fun wearHome(image: Bitmap, screen: Size) {
        val at = IntArray(2).also(window::getLocationOnScreen)
        val across = image.width / screen.width.toFloat()
        val down = image.height / screen.height.toFloat()
        part.set(
            (at[0] * across).roundToInt(), (at[1] * down).roundToInt(),
            ((at[0] + window.width) * across).roundToInt(), ((at[1] + window.height) * down).roundToInt()
        )
        val canvas = Canvas(image)
        canvas.scale(across, down)
        canvas.translate(at[0].toFloat(), at[1].toFloat())
        runLogged("draw the home color on a preview") { window.background?.draw(canvas) }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun screenSize(): Size =
        window.context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            .let { Size(it.width(), it.height()) }

    // Under a page, over all of place, whose shape is outline.
    fun drawPage(canvas: Canvas, place: RectF, outline: Path) {
        val sharp = pictures?.sharp
        if (sharp == null) {
            // Not while it is still being read: the picture may come.
            if (missing) canvas.drawPath(outline, opening)
            canvas.drawPath(outline, dim)
            return
        }
        canvas.withClip(outline) { drawBitmap(sharp, part, place, paint) }
    }

    // Behind everything. Its own screen's part matters little this blurred.
    fun drawBehind(canvas: Canvas, place: RectF) {
        pictures?.let { canvas.drawBitmap(it.soft, null, place, paint) }
    }

    // Once nothing draws it any more.
    fun close() {
        closed = true
        pictures?.recycle()
        pictures = null
    }

    private fun Pictures.recycle() {
        sharp.recycle()
        soft.recycle()
    }

    companion object {
        private const val SOFT_SHRINK = 4
        private const val SOFT_DP = 26
        private const val OPENING_DIM = 0x26000000

        // SOFT_DP on the screen, in the pixels of a capture shrunk once more.
        fun softRadius(density: Float): Int =
            (SOFT_DP * density / (Backdrop.CAPTURE_SCALE * SOFT_SHRINK)).roundToInt().coerceAtLeast(1)

        // Taken of this wallpaper, and of the screen as it is turned now.
        private fun BackdropStore.Saved.shows(context: Context, screen: Size): Boolean {
            val fits = screenWidth == screen.width && screenHeight == screen.height
            return fits && isOf(wallpaperId, BackdropStore.wallpaperId(context))
        }

        // Where the phone won't say, it is taken to be.
        fun isOf(taken: Int, now: Int): Boolean =
            taken == BackdropStore.NO_ID || now == BackdropStore.NO_ID || taken == now
    }
}

// What lies over the home screen: the blurred wallpaper and a shade on it.
@SuppressLint("ViewConstructor")
internal class PreviewScrim(context: Context, private val wallpaper: PreviewWallpaper) : FrameLayout(context) {

    private val all = RectF()

    init {
        setWillNotDraw(false)
    }

    // No picture of the wallpaper: the pages cut openings in the shade, for
    // which it needs a layer of its own.
    fun openToWallpaper() {
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    override fun onDraw(canvas: Canvas) {
        all.set(0f, 0f, width.toFloat(), height.toFloat())
        wallpaper.drawBehind(canvas, all)
        canvas.drawColor(SHADE)
    }

    private companion object {
        // Leaves a good quarter of the wallpaper's light.
        val SHADE = Color.argb(0xB8, 0x05, 0x04, 0x09)
    }
}

// The home screen behind the previews while the wallpaper itself shows
// through them: its icons and dock make way, and the window blurs the
// wallpaper where Android can. Only for that; else the scrim hides it all.
internal class PreviewHome(private val container: ViewGroup, private val blur: WindowBlur.Source) {

    private var away: List<View> = emptyList()

    // Everything that lies under the previews.
    fun makeWay(under: Float, progress: Float) {
        away = container.children.filter { it.elevation < under }.toList()
        blur.setStrength(Pref.BG_BLUR_MAX)
        follow(progress)
    }

    // 0: as it was, 1: gone.
    fun follow(progress: Float) {
        if (away.isEmpty()) return
        blur.setProgress(progress)
        away.forEach { setShare(it, 1f - progress) }
    }

    fun comeBack() {
        follow(0f)
        away = emptyList()
    }

    // Beside a view's alpha, which the home screen sets for reasons of its
    // own. Android 9 has the method too, only hidden, as androidx's own
    // transitions call it there.
    @SuppressLint("NewApi")
    private fun setShare(view: View, share: Float) {
        try {
            view.transitionAlpha = share
        } catch (ignored: NoSuchMethodError) {
            // It stays in sight, under the shade.
        }
    }
}
