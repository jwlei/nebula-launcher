package com.supernova.launcher.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.ColorUtils

// Nebula: the wallpaper gradient, a fill any surface's colour can be (the
// picker's first wallpaper swatch, ColorSpec.gradient): the wallpaper's own
// main colour at the lower left to its second at the upper right, as the
// Clock's text is painted. Read once per wallpaper (Styles.onWallpaperChanged).
object WallpaperGradient {

    val ORIENTATION = GradientDrawable.Orientation.BL_TR

    @Volatile
    private var cached: IntArray? = null

    fun clear() {
        cached = null
    }

    // The two ends, solid.
    fun ends(context: Context): IntArray = cached ?: read(context).also { cached = it }

    // The two ends at the alpha of argb's (a surface's opacity).
    fun ends(context: Context, argb: Int): IntArray = withAlpha(ends(context), argb)

    // As ends, once they have been read; null before.
    fun known(argb: Int): IntArray? = cached?.let { withAlpha(it, argb) }

    private fun withAlpha(ends: IntArray, argb: Int): IntArray =
        ends.map { (argb and ALPHA) or (it and RGB) }.toIntArray()

    private fun read(context: Context): IntArray {
        val colors = runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull()
        val first = colors?.primaryColor?.toArgb() ?: FALLBACK
        val second = (colors?.secondaryColor ?: colors?.tertiaryColor)?.toArgb() ?: lighter(first)
        return intArrayOf(first or ALPHA, second or ALPHA)
    }

    // A wallpaper of one colour: that colour, lighter, for the far end.
    private fun lighter(color: Int): Int {
        val hsl = FloatArray(HSL_SIZE).also { ColorUtils.colorToHSL(color, it) }
        hsl[LIGHTNESS] = (hsl[LIGHTNESS] + LIGHTER).coerceAtMost(1f)
        return ColorUtils.HSLToColor(hsl)
    }

    private const val ALPHA = 0xFF000000.toInt()
    private const val RGB = 0x00FFFFFF
    private const val FALLBACK = 0xFF5B6B8C.toInt()
    private const val HSL_SIZE = 3
    private const val LIGHTNESS = 2
    private const val LIGHTER = 0.25f
}

// Nebula: which surfaces are filled with the wallpaper gradient, as the last
// resolve of the styles found (Styles.resolve), for their drawables
// (BackdropDrawable.setColor) to read without the prefs.
object SurfaceGradients {

    @Volatile
    private var on: Set<SurfaceId> = emptySet()
    private var readFrom: String? = null
    private var read: StyleConfig = StyleConfig.EMPTY

    // A stored style config, decoded, and its gradient surfaces noted; the
    // wallpaper's ends read for them too (WallpaperGradient.known).
    @Synchronized
    fun follow(context: Context, storedConfig: String): StyleConfig {
        WallpaperGradient.ends(context)
        if (storedConfig != readFrom) {
            read = StyleConfig.decode(storedConfig)
            on = SurfaceId.entries.filter { read.effective(it).surface.gradient }.toSet()
            readFrom = storedConfig
        }
        return read
    }

    fun has(surface: SurfaceId): Boolean = surface in on
}
