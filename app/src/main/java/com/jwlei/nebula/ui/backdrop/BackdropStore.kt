package com.jwlei.nebula.ui.backdrop

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.edit
import androidx.core.graphics.scale
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.ui.backdrop.BlurLadder.BlurSize
import java.io.File
import java.util.concurrent.Executors

// Nebula: the wallpaper's picture on disk, so a restart needn't take it
// again (and blink): the small capture as a PNG in the app's own files, and
// beside it the size of the screen it covers and the wallpaper it shows.
object BackdropStore {

    class Saved(
        val image: Bitmap,
        val screenWidth: Int,
        val screenHeight: Int,
        val wallpaperId: Int = NO_ID,
        // How its bars were painted over (BAR_FILL), 0 before that was kept.
        val barFill: Int = BAR_FILL
    )

    // v2: pictures from before held the launcher and the bars now and then,
    // so they are taken again rather than read.
    private const val FILE = "nebula_backdrop_v2.png"
    private const val OLD_FILE = "nebula_backdrop.png"
    private const val STORE = "nebula_backdrop"
    private const val KEY_WIDTH = "width"
    private const val KEY_HEIGHT = "height"
    private const val KEY_WALLPAPER = "wallpaper"
    private const val KEY_BAR_FILL = "bar_fill"
    private const val KEY_PROMPTED = "prompted"

    // Raised when BarFill paints differently: a picture from before is used
    // until the home screen has taken a new one (BackdropAge.due).
    const val BAR_FILL = 3
    private const val QUALITY = 100

    const val NO_ID = -1

    // The system wallpaper's id, which changes each time one is set; NO_ID
    // where the phone won't give it.
    fun wallpaperId(context: Context): Int = runCatching {
        WallpaperManager.getInstance(context).getWallpaperId(WallpaperManager.FLAG_SYSTEM)
    }.getOrDefault(NO_ID)

    // The wallpaper Android last asked about capturing the screen for, whatever
    // the answer: it is asked about by itself once (PictureAge.step).
    fun promptedFor(context: Context): Int =
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).getInt(KEY_PROMPTED, NO_ID)

    fun prompted(context: Context) =
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit { putInt(KEY_PROMPTED, wallpaperId(context)) }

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
                store.getInt(KEY_WALLPAPER, NO_ID), store.getInt(KEY_BAR_FILL, 0)
            )
        }
    }

    // The blurs the surfaces are set to in prefs, for the worker to make
    // ahead of a new picture so the surfaces don't blink as it lands.
    fun sizes(prefs: com.jwlei.nebula.data.LauncherPrefs, density: Float): Set<BlurSize> =
        BackdropStrength.surfaces.map { BackdropStrength.picture(prefs, it) }
            .filter { it > 0 }
            .flatMapTo(mutableSetOf()) { BlurLadder.of(it, density) }

    // On the worker: source blurred to each of sizes.
    fun blurAll(source: Bitmap, sizes: Set<BlurSize>): Map<BlurSize, Bitmap> =
        sizes.associateWith { blurred(source, it) }

    // source is the capture. Off the main thread: Backdrop runs it on worker.
    fun blurred(source: Bitmap, size: BlurSize): Bitmap {
        val width = (source.width / size.shrink).coerceAtLeast(1)
        val height = (source.height / size.shrink).coerceAtLeast(1)
        val small = if (size.shrink == 1) source else source.scale(width, height)
        val pixels = IntArray(width * height).also { small.getPixels(it, 0, width, 0, 0, width, height) }
        if (small !== source) small.recycle()
        return Bitmap.createBitmap(BoxBlur.blur(pixels, width, size.radius), width, height, Bitmap.Config.ARGB_8888)
    }

    // A screenshot, out of graphics memory, halved down to 1/CAPTURE_SCALE
    // (halving step by step keeps it smooth) and what its bars draw on the
    // wallpaper taken off. Null for one that isn't of the wallpaper alone: the
    // hidden home screen's marks are not all on it (ScreenMark).
    internal fun shrink(shot: Bitmap, bars: BarFill.Bars, wallpaperId: Int, mark: ScreenMark): Saved? {
        val soft = shot.copy(Bitmap.Config.ARGB_8888, true)
        shot.recycle()
        if (!mark.takeOff(soft)) {
            soft.recycle()
            return null
        }
        val width = soft.width
        val height = soft.height
        var small = soft
        var scale = 1
        while (scale < Backdrop.CAPTURE_SCALE) {
            val half = small.scale((small.width / 2).coerceAtLeast(1), (small.height / 2).coerceAtLeast(1))
            small.recycle()
            small = half
            scale *= 2
        }
        val pixels = IntArray(small.width * small.height)
        small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
        BarFill.fill(pixels, small.width, bars.shrunk(Backdrop.CAPTURE_SCALE))
        val bare = Bitmap.createBitmap(pixels, small.width, small.height, Bitmap.Config.ARGB_8888)
        small.recycle()
        return Saved(bare, width, height, wallpaperId)
    }

    fun write(context: Context, saved: Saved) {
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit {
            putInt(KEY_WIDTH, saved.screenWidth)
            putInt(KEY_HEIGHT, saved.screenHeight)
            putInt(KEY_WALLPAPER, saved.wallpaperId)
            putInt(KEY_BAR_FILL, saved.barFill)
        }
        val file = File(context.filesDir, FILE)
        worker.execute {
            runLogged("keep the backdrop") {
                file.outputStream().use { saved.image.compress(Bitmap.CompressFormat.PNG, QUALITY, it) }
            }
        }
    }
}
