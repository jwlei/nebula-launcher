package com.supernova.launcher.ui

import android.graphics.Bitmap

// Nebula: the mean colour of a picture (the blur's copy of the wallpaper),
// for WallpaperStatusIcons when the system gives no colours of its own.
// Kept for the last picture asked about: every label bind can ask.
object PictureColor {

    @Volatile
    private var last: Pair<Bitmap, Int>? = null

    fun mean(image: Bitmap): Int {
        last?.takeIf { it.first === image }?.let { return it.second }
        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        return mean(pixels).also { last = image to it }
    }

    // Every STEP-th pixel's channels averaged; opaque black for none.
    fun mean(pixels: IntArray): Int {
        var red = 0L
        var green = 0L
        var blue = 0L
        var count = 0
        for (index in pixels.indices step STEP) {
            val pixel = pixels[index]
            red += pixel shr RED_SHIFT and CHANNEL
            green += pixel shr GREEN_SHIFT and CHANNEL
            blue += pixel and CHANNEL
            count++
        }
        if (count == 0) return OPAQUE
        return OPAQUE or ((red / count).toInt() shl RED_SHIFT) or ((green / count).toInt() shl GREEN_SHIFT) or
            (blue / count).toInt()
    }

    private const val STEP = 7
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val CHANNEL = 0xFF
    private const val OPAQUE = -0x1000000
}
