package com.supernova.launcher.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.graphics.drawable.GradientDrawable

// Nebula: the wallpaper gradients, fills any surface's colour can be (the
// picker's Wallpaper gradients row, ColorSpec.gradient): each pair of the
// wallpaper's own colours, and its main colour from dark to light, made vivid
// enough to read as a gradient (WallpaperGradients.vivid), laid from the lower
// left to the upper right. Read once per wallpaper (Styles.onWallpaperChanged).
object WallpaperGradient {

    val ORIENTATION = GradientDrawable.Orientation.BL_TR

    @Volatile
    private var cached: List<IntArray>? = null

    fun clear() {
        cached = null
    }

    // Every gradient, its two ends solid; at least one.
    fun all(context: Context): List<IntArray> = cached ?: read(context).also { cached = it }

    // One of them, by its place in all (the first for a place past the end:
    // a wallpaper with fewer colours than the one it was picked on).
    fun ends(context: Context, index: Int = 0): IntArray = pick(all(context), index)

    // At the alpha of argb's (a surface's opacity).
    fun ends(context: Context, index: Int, argb: Int): IntArray = withAlpha(ends(context, index), argb)

    // As ends, once they have been read; null before.
    fun known(index: Int, argb: Int): IntArray? = cached?.let { withAlpha(pick(it, index), argb) }

    private fun pick(all: List<IntArray>, index: Int): IntArray = all.getOrElse(index) { all.first() }

    private fun withAlpha(ends: IntArray, argb: Int): IntArray =
        ends.map { (argb and ALPHA) or (it and RGB) }.toIntArray()

    private fun read(context: Context): List<IntArray> {
        val colors = runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull()
        val found = listOfNotNull(colors?.primaryColor, colors?.secondaryColor, colors?.tertiaryColor)
            .map { it.toArgb() or ALPHA }
        return WallpaperGradients.from(found.ifEmpty { listOf(FALLBACK) })
    }

    private const val ALPHA = 0xFF000000.toInt()
    private const val RGB = 0x00FFFFFF
    private const val FALLBACK = 0xFF5B6B8C.toInt()
}

// Nebula: the gradients made of a wallpaper's colours (main first), apart
// from Android for the tests: each pair, then the main colour alone, dark to
// light; each end vivid, the first darker and the second lighter.
object WallpaperGradients {

    fun from(colors: List<Int>): List<IntArray> {
        val pairs = colors.indices.flatMap { a -> (a + 1 until colors.size).map { b -> colors[a] to colors[b] } }
        return (pairs + (colors.first() to colors.first())).map { (start, end) ->
            intArrayOf(vivid(start, DARK), vivid(end, LIGHT))
        }
    }

    // A colour at the given lightness, its saturation raised to read; a
    // grey stays grey. In plain arithmetic (HSL), so it runs in the tests.
    fun vivid(color: Int, lightness: Float): Int {
        val r = (color shr RED and BYTE) / MAX
        val g = (color shr GREEN and BYTE) / MAX
        val b = (color and BYTE) / MAX
        val high = maxOf(r, g, b)
        val low = minOf(r, g, b)
        val spread = high - low
        val mid = (high + low) / 2
        val saturation = if (spread == 0f) 0f else spread / (1 - kotlin.math.abs(2 * mid - 1))
        val hue = when {
            spread == 0f -> 0f
            high == r -> ((g - b) / spread).mod(HUE_SIXTHS)
            high == g -> (b - r) / spread + GREEN_SIXTH
            else -> (r - g) / spread + BLUE_SIXTH
        } * HUE_STEP
        val s = if (saturation > GREY) saturation.coerceAtLeast(MIN_SATURATION).coerceAtMost(1f) else 0f
        return hsl(hue, s, lightness)
    }

    private fun hsl(hue: Float, saturation: Float, lightness: Float): Int {
        val chroma = (1 - kotlin.math.abs(2 * lightness - 1)) * saturation
        val x = chroma * (1 - kotlin.math.abs((hue / HUE_STEP).mod(2f) - 1))
        // Round the colour wheel a sixth at a time, red to magenta.
        val sixths = listOf(
            Triple(chroma, x, 0f), Triple(x, chroma, 0f), Triple(0f, chroma, x),
            Triple(0f, x, chroma), Triple(x, 0f, chroma), Triple(chroma, 0f, x)
        )
        val (r, g, b) = sixths.getOrElse((hue / HUE_STEP).toInt()) { sixths.last() }
        val m = lightness - chroma / 2
        fun channel(v: Float) = ((v + m) * MAX).toInt().coerceIn(0, BYTE)
        return OPAQUE or (channel(r) shl RED) or (channel(g) shl GREEN) or channel(b)
    }

    private const val RED = 16
    private const val GREEN = 8
    private const val BYTE = 0xFF
    private const val MAX = 255f
    private const val HUE_STEP = 60f
    private const val HUE_SIXTHS = 6f
    private const val GREEN_SIXTH = 2f
    private const val BLUE_SIXTH = 4f
    private const val OPAQUE = 0xFF000000.toInt()
    private const val GREY = 0.06f
    private const val MIN_SATURATION = 0.6f
    const val DARK = 0.32f
    const val LIGHT = 0.68f
}

// Nebula: which surfaces are filled with a wallpaper gradient, and which one,
// as the stored style config says (Styles.resolve reads it through follow),
// for the drawables to read without the prefs.
object SurfaceGradients {

    @Volatile
    private var on: Map<SurfaceId, Int> = emptyMap()
    private var readFrom: String? = null
    private var read: StyleConfig = StyleConfig.EMPTY

    // A stored style config, decoded, and its gradient surfaces noted; the
    // wallpaper's gradients read for them too (WallpaperGradient.known).
    @Synchronized
    fun follow(context: Context, storedConfig: String): StyleConfig {
        WallpaperGradient.all(context)
        if (storedConfig != readFrom) {
            read = StyleConfig.decode(storedConfig)
            on = SurfaceId.entries.mapNotNull { id ->
                read.effective(id).surface.takeIf { it.gradient }?.let { id to it.gradientIndex }
            }.toMap()
            readFrom = storedConfig
        }
        return read
    }

    fun has(surface: SurfaceId): Boolean = surface in on

    // The surface's gradient at argb's alpha, or null for a plain colour.
    fun ends(surface: SurfaceId, argb: Int): IntArray? = on[surface]?.let { WallpaperGradient.known(it, argb) }

    // A surface's shape filled with its colour: argb, or its gradient at
    // argb's alpha. Every surface sets its colour through here (or through a
    // BackdropDrawable, which does this itself).
    fun fill(drawable: GradientDrawable?, surface: SurfaceId, argb: Int) {
        drawable ?: return
        val ends = ends(surface, argb)
        if (ends != null) {
            drawable.orientation = WallpaperGradient.ORIENTATION
            drawable.colors = ends
        } else {
            drawable.setColor(argb)
        }
    }
}
