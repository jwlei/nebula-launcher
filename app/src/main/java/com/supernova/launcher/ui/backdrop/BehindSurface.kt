package com.supernova.launcher.ui.backdrop

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.annotation.RequiresApi
import androidx.core.graphics.createBitmap
import com.supernova.launcher.data.Pref
import com.supernova.launcher.runLogged
import kotlin.math.roundToInt

// Nebula: the popup menu and a folder's card blur all that is behind them,
// icons, the drawer and its dim included, where the other surfaces blur only
// the wallpaper. The launcher can't read the wallpaper, but it can read its
// own windows (PixelCopy): their last frame, see-through where the wallpaper
// shows, is laid over the wallpaper's kept picture (Backdrop), and the
// surface's plate blurs the two as one, so a folder in the drawer matches the
// dimmed, tinted wallpaper round it.
//
// Taken once, as the surface opens: nothing behind it moves while it is up.
// It lands a frame or two later, while the surface is still coming in; until
// then, and wherever a window can't be read, the plate has the wallpaper alone.
object BehindSurface {

    private val main by lazy { Handler(Looper.getMainLooper()) }

    // plates: what the surface draws its blur with. anchor: what it opens
    // from, on the activity's window or on a folder's over it.
    fun blurInto(plates: List<BackdropDrawable>, anchor: View, activity: Activity?) {
        val wallpaper = Backdrop.raw
        if (activity == null || wallpaper == null || plates.none { it.showsBlur }) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val home = activity.window.decorView
        val over = anchor.rootView.takeIf { it !== home }
        if (over == null) {
            copyHome(activity) { show(plates, activity, wallpaper, listOf(it)) }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // A folder's window can only be read from Android 14 on. Without
            // it the picture would have the home screen in the folder's place.
            copyHome(activity) { below ->
                copyOver(over) { show(plates, activity, wallpaper, listOf(below, it)) }
            }
        }
    }

    // A window's frame, shrunk as the wallpaper's picture is.
    private class Frame(val image: Bitmap, val place: RectF)

    private fun frameFor(view: View): Frame {
        val at = IntArray(2).also(view::getLocationOnScreen)
        val image = createBitmap(
            (view.width / Backdrop.CAPTURE_SCALE).coerceAtLeast(1),
            (view.height / Backdrop.CAPTURE_SCALE).coerceAtLeast(1)
        )
        val left = at[0].toFloat()
        val top = at[1].toFloat()
        return Frame(image, RectF(left, top, left + view.width, top + view.height))
    }

    // Throws for a window that has drawn nothing yet; the menu opens anyway.
    private fun copyHome(activity: Activity, then: (Frame) -> Unit) {
        runLogged("read the window behind a menu") {
            val frame = frameFor(activity.window.decorView)
            PixelCopy.request(activity.window, frame.image, { if (it == PixelCopy.SUCCESS) then(frame) }, main)
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun copyOver(window: View, then: (Frame) -> Unit) {
        runLogged("read the folder behind a menu") {
            val frame = frameFor(window)
            val request = PixelCopy.Request.Builder.ofWindow(window).setDestinationBitmap(frame.image).build()
            PixelCopy.request(request, main::post) { if (it.status == PixelCopy.SUCCESS) then(frame) }
        }
    }

    // The screen as it is now, small, with the wallpaper on it as the other
    // surfaces have it, and the frames where they are.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun show(
        plates: List<BackdropDrawable>, activity: Activity, wallpaper: BackdropStore.Saved, frames: List<Frame>
    ) {
        val screen = Backdrop.screen(activity)
        val scene = createBitmap(
            (screen.width / Backdrop.CAPTURE_SCALE).coerceAtLeast(1),
            (screen.height / Backdrop.CAPTURE_SCALE).coerceAtLeast(1)
        )
        val canvas = Canvas(scene)
        canvas.scale(scene.width / screen.width.toFloat(), scene.height / screen.height.toFloat())
        val lies = FloatArray(PictureFit.EDGES)
        PictureFit.fill(wallpaper.screenWidth, wallpaper.screenHeight, screen.width, screen.height, lies)
        val place = RectF(
            lies[PictureFit.LEFT], lies[PictureFit.TOP], lies[PictureFit.RIGHT], lies[PictureFit.BOTTOM]
        )
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val behind = Backdrop.picture(activity, windowBlur(activity))
        canvas.drawBitmap(behind?.under ?: wallpaper.image, null, place, paint)
        behind?.over?.let {
            paint.alpha = (behind.share * OPAQUE).roundToInt()
            canvas.drawBitmap(it, null, place, paint)
            paint.alpha = OPAQUE
        }
        frames.forEach {
            canvas.drawBitmap(it.image, null, it.place, paint)
            // Given back now, as each menu and folder that opens makes new ones.
            it.image.recycle()
        }
        val levels = BlurLevels(scene) { plates.forEach(BackdropDrawable::invalidateSelf) }
        plates.forEach { it.scene = levels }
    }

    // How much the launcher's window has the wallpaper blurred already (the
    // open drawer's blur, WindowBlur), as a strength.
    private fun windowBlur(activity: Activity): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0
        val density = activity.resources.displayMetrics.density
        return strength(activity.window.attributes.blurBehindRadius, density)
    }

    // A radius in pixels as a blur's strength (0 to Pref.BG_BLUR_MAX).
    internal fun strength(radiusPx: Int, density: Float): Int =
        (radiusPx / (density * Pref.BG_BLUR_MAX_DP) * Pref.BG_BLUR_MAX).roundToInt().coerceIn(0, Pref.BG_BLUR_MAX)

    private const val OPAQUE = 255
}
