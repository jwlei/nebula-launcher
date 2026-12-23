package com.supernova.launcher.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.view.View
import android.view.WindowManager
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropAge
import com.supernova.launcher.ui.backdrop.BackdropStore

// Nebula: the wallpaper as edit mode draws it, small in every page and
// blurred and dark round them, from the picture Nebula keeps for its blur
// (Backdrop). With no picture of the wallpaper there is now, the pages are
// left clear, so the real one shows in them at its own size, and what is
// round them is only darkened. Nothing here takes a picture or blurs: the
// blur is made once, on Backdrop's worker, and kept there.
internal class EditWallpaper(private val host: View) {

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val at = IntArray(2)
    private val whole = RectF()

    // The picture last looked at, and whether it is of today's wallpaper:
    // asked once for each, since it asks the system.
    private var judged: BackdropStore.Saved? = null
    private var current = false

    // Edit mode opens: the wallpaper may have changed since.
    fun refresh() {
        judged = null
        if (Backdrop.supported()) Backdrop.track(host)
    }

    // The picture for this draw; null for none. One still being read from
    // disk comes with a redraw of host.
    private fun saved(): BackdropStore.Saved? {
        if (!Backdrop.supported()) return null
        val kept = Backdrop.raw
        if (kept == null) Backdrop.picture(host.context, BLUR)
        if (kept != null && kept !== judged) {
            judged = kept
            current = !BackdropAge.outdated(host.context)
            place(kept)
        }
        return kept?.takeIf { current }
    }

    // Over the whole canvas, which is in the window's px: open (0 to 1) is
    // how much of it shows.
    fun drawAround(canvas: Canvas, open: Float) {
        val saved = saved()
        if (saved != null) {
            paint.alpha = (open * OPAQUE).toInt()
            val blurred = Backdrop.picture(host.context, BLUR)
            draw(canvas, blurred?.under ?: saved.image)
            blurred?.over?.let {
                paint.alpha = (open * blurred.share * OPAQUE).toInt()
                draw(canvas, it)
            }
        }
        val dim = if (saved != null) DIM_BLURRED else DIM_PLAIN
        canvas.drawColor((dim * open * OPAQUE).toInt() shl ALPHA_SHIFT)
    }

    // As it is, in the window's px; false when there is no picture.
    fun drawPage(canvas: Canvas): Boolean {
        val saved = saved() ?: return false
        paint.alpha = OPAQUE
        draw(canvas, saved.image)
        return true
    }

    private fun draw(canvas: Canvas, image: Bitmap) = canvas.drawBitmap(image, null, whole, paint)

    // Where the wallpaper lies in the window. A picture taken with the screen
    // the other way round, or on a foldable's other screen, fills this one
    // from its middle, as a wallpaper does.
    private fun place(saved: BackdropStore.Saved) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val screen = host.context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        host.getLocationOnScreen(at)
        val wide = saved.screenWidth.coerceAtLeast(1)
        val tall = saved.screenHeight.coerceAtLeast(1)
        val scale = maxOf(screen.width() / wide.toFloat(), screen.height() / tall.toFloat())
        val left = (screen.width() - wide * scale) / 2 - at[0]
        val top = (screen.height() - tall * scale) / 2 - at[1]
        whole.set(left, top, left + wide * scale, top + tall * scale)
    }

    private companion object {
        const val BLUR = Pref.BG_BLUR_MAX
        const val OPAQUE = 0xFF
        const val ALPHA_SHIFT = 24
        const val DIM_BLURRED = 0.56f

        // No blur sets the page off here, so it is darker.
        const val DIM_PLAIN = 0.66f
    }
}
