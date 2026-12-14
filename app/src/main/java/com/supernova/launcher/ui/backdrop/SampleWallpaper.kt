package com.supernova.launcher.ui.backdrop

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.core.graphics.createBitmap
import com.supernova.launcher.R
import kotlin.math.roundToInt

// Nebula: the bundled wallpaper a preview stands on while no capture of the
// real one is kept (Backdrop.sample). Read as a capture would be: cropped to
// the screen's shape from its middle, at 1/CAPTURE_SCALE of the screen.
internal object SampleWallpaper {

    private var saved: BackdropStore.Saved? = null
    private var levels: BlurLevels? = null

    // The sample as a capture, read once.
    fun saved(context: Context): BackdropStore.Saved = saved ?: read(context).also { saved = it }

    // The sample blurred at strength, as a capture is: as it is until its
    // first blur is made, which onReady hears of.
    fun picture(context: Context, strength: Int, onReady: () -> Unit): BlurLevels.Picture {
        val source = saved(context).image
        val density = context.resources.displayMetrics.density
        // Only previews draw the sample, and a blur slider is a tap away.
        val made = levels ?: BlurLevels(source, onReady).also {
            it.warm(density)
            levels = it
        }
        return made.picture(strength, density) ?: BlurLevels.Picture(source)
    }

    private fun read(context: Context): BackdropStore.Saved {
        val metrics = context.resources.displayMetrics
        val screenWidth = metrics.widthPixels
        val screenHeight = metrics.heightPixels
        val source = BitmapFactory.decodeResource(context.resources, R.drawable.preview_wallpaper)
        val width = (screenWidth / Backdrop.CAPTURE_SCALE).coerceAtLeast(1)
        val height = (screenHeight / Backdrop.CAPTURE_SCALE).coerceAtLeast(1)
        val image = createBitmap(width, height)
        val from = crop(source.width, source.height, width, height).let { Rect(it.left, it.top, it.right, it.bottom) }
        Canvas(image).drawBitmap(source, from, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
        source.recycle()
        return BackdropStore.Saved(image, screenWidth, screenHeight, BackdropStore.NO_ID)
    }

    // The middle of a sourceWidth by sourceHeight picture in width:height's
    // shape, as a wallpaper set to fill the screen shows it.
    data class Crop(val left: Int, val top: Int, val right: Int, val bottom: Int)

    fun crop(sourceWidth: Int, sourceHeight: Int, width: Int, height: Int): Crop {
        val scale = maxOf(width / sourceWidth.toFloat(), height / sourceHeight.toFloat())
        val cropWidth = (width / scale).roundToInt().coerceAtMost(sourceWidth)
        val cropHeight = (height / scale).roundToInt().coerceAtMost(sourceHeight)
        val left = (sourceWidth - cropWidth) / 2
        val top = (sourceHeight - cropHeight) / 2
        return Crop(left, top, left + cropWidth, top + cropHeight)
    }
}
