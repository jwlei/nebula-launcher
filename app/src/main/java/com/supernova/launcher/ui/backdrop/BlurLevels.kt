package com.supernova.launcher.ui.backdrop

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import com.supernova.launcher.ui.backdrop.BlurLadder.BlurSize
import kotlin.math.abs

// Nebula: one picture (the wallpaper's capture, or the sample standing in
// for it) at the blurs of BlurLadder. Only touched on the main thread; the
// blurring runs on BackdropStore.worker, and onReady hears of each one done.
internal class BlurLevels(private val source: Bitmap, private val onReady: () -> Unit) {

    // under, and over it, at share of its opacity, over.
    class Picture(val under: Bitmap, val over: Bitmap? = null, val share: Float = 0f)

    private val kept = mutableMapOf<BlurSize, Bitmap>()
    private val pending = mutableSetOf<BlurSize>()
    private val main = Handler(Looper.getMainLooper())

    fun add(ready: Map<BlurSize, Bitmap>) = kept.putAll(ready)

    // The picture at strength, as taken at 0. Never blurs here, inside a
    // draw: a rung not made yet is asked of the worker, and meanwhile the
    // nearest one stands in (null for none, drawing the colour alone).
    fun picture(strength: Int, density: Float): Picture? {
        val mix = BlurLadder.mix(strength, density)
        BlurLadder.of(strength, density).forEach(::request)
        val under = if (mix.under == null) source else kept[mix.under]
        val over = mix.over?.let { kept[it] }
        return when {
            under != null && (mix.over == null || over != null) -> Picture(under, over, mix.share)
            else -> nearest((mix.over ?: mix.under)?.reach ?: 0)?.let { Picture(it) }
        }
    }

    // Every rung made ahead, for a slider that is about to walk them.
    fun warm(density: Float) = BlurLadder.all(density).forEach(::request)

    private fun nearest(reach: Int): Bitmap? = kept.entries.minByOrNull { abs(it.key.reach - reach) }?.value

    private fun request(size: BlurSize) {
        if (size in kept || !pending.add(size)) return
        BackdropStore.worker.execute {
            val image = runCatching { BackdropStore.blurred(source, size) }.getOrNull()
            main.post {
                pending.remove(size)
                if (image != null) {
                    kept[size] = image
                    onReady()
                }
            }
        }
    }
}
