package com.supernova.launcher.ui.backdrop

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.edit
import androidx.core.graphics.scale
import com.supernova.launcher.runLogged
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.roundToInt

// Nebula: the wallpaper's picture on disk, so a restart needn't take it
// again (and blink): the small capture as a PNG in the app's own files, and
// beside it the size of the screen it covers and the wallpaper it shows.
object BackdropStore {

    class Saved(
        val image: Bitmap,
        val screenWidth: Int,
        val screenHeight: Int,
        val wallpaperId: Int = NO_ID
    )

    // v2: pictures from before held the launcher and the bars now and then,
    // so they are taken again rather than read.
    private const val FILE = "nebula_backdrop_v2.png"
    private const val OLD_FILE = "nebula_backdrop.png"
    private const val STORE = "nebula_backdrop"
    private const val KEY_WIDTH = "width"
    private const val KEY_HEIGHT = "height"
    private const val KEY_WALLPAPER = "wallpaper"
    private const val QUALITY = 100
    private const val MAX_BLUR_SCALE = 4
    // The blur's radius, in the shrunk image's pixels, a shrink aims for:
    // smaller, and a stretched pixel shows as a block.
    private const val PIXELS_PER_STEP = 3f
    private const val MAX_RADIUS_DP = com.supernova.launcher.data.Pref.BG_BLUR_MAX_DP
    // Strengths are tenths of a percent (BlurTenths).
    private const val FULL = com.supernova.launcher.data.Pref.BG_BLUR_MAX

    const val NO_ID = -1

    // The system wallpaper's id, which changes each time one is set; NO_ID
    // where the phone won't give it.
    fun wallpaperId(context: Context): Int = runCatching {
        WallpaperManager.getInstance(context).getWallpaperId(WallpaperManager.FLAG_SYSTEM)
    }.getOrDefault(NO_ID)

    // Saving and the screenshot's shrinking, off the main thread.
    val worker = Executors.newSingleThreadExecutor()

    fun read(context: Context): Saved? {
        File(context.filesDir, OLD_FILE).takeIf { it.exists() }?.delete()
        val file = File(context.filesDir, FILE).takeIf { it.exists() }
        val image = file?.let { runLogged("read the backdrop") { BitmapFactory.decodeFile(it.path) }.getOrNull() }
        val store = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
        return image?.let {
            Saved(
                it, store.getInt(KEY_WIDTH, 0), store.getInt(KEY_HEIGHT, 0),
                store.getInt(KEY_WALLPAPER, NO_ID)
            )
        }
    }

    // The blur a strength (0 to Pref.BG_BLUR_MAX) asks for: how far the
    // capture is shrunk, and the radius in the shrunk image's pixels. Many
    // strengths come out the same, and share one blurred picture (Backdrop's
    // cache is keyed by this, so a slider's sweep blurs a few dozen times,
    // not once per step).
    data class BlurSize(val shrink: Int, val radius: Int) {
        // The radius in the capture's pixels, to find the nearest one kept.
        val reach: Int get() = shrink * radius
    }

    // Shrunk further first for a wide blur, which needs no detail and costs
    // less small; a light blur keeps the capture's size, or its pixels would
    // show as blocks. Full strength is a blur MAX_RADIUS_DP wide.
    fun size(strength: Int, density: Float): BlurSize {
        val radiusPx = density * MAX_RADIUS_DP * strength.coerceIn(0, FULL) / FULL / Backdrop.CAPTURE_SCALE
        val shrink = blurScale(radiusPx)
        return BlurSize(shrink, (radiusPx / shrink).roundToInt().coerceAtLeast(1))
    }

    // The blurs the surfaces are set to in prefs, for the worker to make
    // ahead of a new picture so the surfaces don't blink as it lands.
    fun sizes(prefs: com.supernova.launcher.data.LauncherPrefs, density: Float): Set<BlurSize> =
        BackdropStrength.surfaces.map { BackdropStrength.of(prefs, it) }
            .filter { it > 0 }
            .mapTo(mutableSetOf()) { size(it, density) }

    // On the worker: source blurred to each of sizes.
    fun blurAll(source: Bitmap, sizes: Set<BlurSize>): Map<BlurSize, Bitmap> =
        sizes.associateWith { blurred(source, it) }

    // source (the capture) blurred to size. Off the main thread: Backdrop
    // runs it on worker.
    fun blurred(source: Bitmap, size: BlurSize): Bitmap {
        val width = (source.width / size.shrink).coerceAtLeast(1)
        val height = (source.height / size.shrink).coerceAtLeast(1)
        val small = if (size.shrink == 1) source else source.scale(width, height)
        val pixels = IntArray(width * height).also { small.getPixels(it, 0, width, 0, 0, width, height) }
        if (small !== source) small.recycle()
        return Bitmap.createBitmap(BoxBlur.blur(pixels, width, size.radius), width, height, Bitmap.Config.ARGB_8888)
    }

    // How much to shrink the capture for a blur radiusPx wide (in the
    // capture's pixels): 1 for a light one, up to MAX_BLUR_SCALE.
    fun blurScale(radiusPx: Float): Int = (radiusPx / PIXELS_PER_STEP).toInt().coerceIn(1, MAX_BLUR_SCALE)

    // A screenshot, out of graphics memory, its bars painted over with the wallpaper next to them, and
    // halved down to 1/CAPTURE_SCALE: halving step by step keeps it smooth.
    fun shrink(shot: Bitmap, bars: BarFill.Bars, wallpaperId: Int): Saved {
        val soft = shot.copy(Bitmap.Config.ARGB_8888, true)
        shot.recycle()
        val width = soft.width
        val height = soft.height
        val pixels = IntArray(width * height).also { soft.getPixels(it, 0, width, 0, 0, width, height) }
        BarFill.fill(pixels, width, bars)
        soft.setPixels(pixels, 0, width, 0, 0, width, height)
        var small = soft
        var scale = 1
        while (scale < Backdrop.CAPTURE_SCALE) {
            val half = small.scale((small.width / 2).coerceAtLeast(1), (small.height / 2).coerceAtLeast(1))
            small.recycle()
            small = half
            scale *= 2
        }
        return Saved(small, width, height, wallpaperId)
    }

    fun write(context: Context, saved: Saved) {
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit {
            putInt(KEY_WIDTH, saved.screenWidth)
            putInt(KEY_HEIGHT, saved.screenHeight)
            putInt(KEY_WALLPAPER, saved.wallpaperId)
        }
        val file = File(context.filesDir, FILE)
        worker.execute {
            runLogged("keep the backdrop") {
                file.outputStream().use { saved.image.compress(Bitmap.CompressFormat.PNG, QUALITY, it) }
            }
        }
    }
}
