package com.supernova.launcher.ui.backdrop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.edit
import androidx.core.graphics.scale
import com.supernova.launcher.runLogged
import java.io.File
import java.util.concurrent.Executors

// Nebula: the wallpaper's picture on disk, so a restart needn't take it
// again (and blink): the small capture as a PNG in the app's own files, and
// the size of the screen it covers beside it.
object BackdropStore {

    class Saved(val image: Bitmap, val screenWidth: Int, val screenHeight: Int)

    private const val FILE = "nebula_backdrop.png"
    private const val STORE = "nebula_backdrop"
    private const val KEY_WIDTH = "width"
    private const val KEY_HEIGHT = "height"
    private const val QUALITY = 100

    // Saving and the screenshot's shrinking, off the main thread.
    val worker = Executors.newSingleThreadExecutor()

    fun read(context: Context): Saved? {
        val file = File(context.filesDir, FILE).takeIf { it.exists() }
        val image = file?.let { runLogged("read the backdrop") { BitmapFactory.decodeFile(it.path) }.getOrNull() }
        val store = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
        return image?.let { Saved(it, store.getInt(KEY_WIDTH, 0), store.getInt(KEY_HEIGHT, 0)) }
    }

    // A screenshot, out of graphics memory and down to 1/CAPTURE_SCALE.
    fun shrink(shot: Bitmap): Saved {
        val soft = shot.copy(Bitmap.Config.ARGB_8888, false)
        shot.recycle()
        val scale = Backdrop.CAPTURE_SCALE
        val small = soft.scale(soft.width / scale, soft.height / scale)
        return Saved(small, soft.width, soft.height).also { soft.recycle() }
    }

    fun write(context: Context, saved: Saved) {
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit {
            putInt(KEY_WIDTH, saved.screenWidth)
            putInt(KEY_HEIGHT, saved.screenHeight)
        }
        val file = File(context.filesDir, FILE)
        worker.execute {
            runLogged("keep the backdrop") {
                file.outputStream().use { saved.image.compress(Bitmap.CompressFormat.PNG, QUALITY, it) }
            }
        }
    }
}
