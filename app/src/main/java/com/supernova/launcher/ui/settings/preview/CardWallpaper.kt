package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Shader
import androidx.core.graphics.transform
import com.supernova.launcher.ui.HomeWallpaperColors
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropStore
import com.supernova.launcher.ui.backdrop.SampleWallpaper

// Nebula: the wallpaper as a fill for a small picture of the home screen: the
// one Nebula keeps for blur (Backdrop) while it is of today's wallpaper, else
// the colours Android gives for it. Never the bundled sample, which would pass
// for the user's own.
internal object CardWallpaper {

    // Null where neither can be had.
    fun shader(context: Context, width: Int, height: Int): Shader? {
        val picture = Backdrop.saved(context)?.takeIf { isTodays(it.wallpaperId, BackdropStore.wallpaperId(context)) }
        return if (picture != null) filling(picture.image, width, height) else colors(context, height)
    }

    // One whose number the phone won't tell counts as today's.
    internal fun isTodays(kept: Int, now: Int): Boolean =
        kept == now || kept == BackdropStore.NO_ID || now == BackdropStore.NO_ID

    private fun filling(image: Bitmap, width: Int, height: Int): Shader {
        val crop = SampleWallpaper.crop(image.width, image.height, width, height)
        val scale = width / (crop.right - crop.left).coerceAtLeast(1).toFloat()
        return android.graphics.BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            transform {
                setTranslate(-crop.left.toFloat(), -crop.top.toFloat())
                postScale(scale, scale)
            }
        }
    }

    private fun colors(context: Context, height: Int): Shader? = HomeWallpaperColors.read(context)?.let { colors ->
        val top = colors.primaryColor.toArgb()
        val bottom = colors.secondaryColor?.toArgb() ?: top
        LinearGradient(0f, 0f, 0f, height.toFloat(), top, bottom, Shader.TileMode.CLAMP)
    }
}
