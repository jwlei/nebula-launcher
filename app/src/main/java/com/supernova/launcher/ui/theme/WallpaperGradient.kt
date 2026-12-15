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

    // The middle lightness the brightness slider sets, in percent, and its
    // ends; the two ends of a gradient lie SPREAD either side of it.
    const val LIGHT_DEFAULT = 50
    const val LIGHT_MIN = 20
    const val LIGHT_MAX = 80

    @Volatile
    private var cached: List<Pair<Int, Int>>? = null

    fun clear() {
        cached = null
    }

    // How many there are: at least one.
    fun count(context: Context): Int = pairs(context).size

    // One, by its place (the first for a place past the end: a wallpaper
    // with fewer colours than the one it was picked on), its two ends solid,
    // at a brightness.
    fun ends(context: Context, pick: GradientPick): IntArray = WallpaperGradients.ends(pairs(context), pick)

    // At the alpha of argb's (a surface's opacity).
    fun ends(context: Context, pick: GradientPick, argb: Int): IntArray = withAlpha(ends(context, pick), argb)

    // As ends, once the wallpaper has been read; null before.
    fun known(pick: GradientPick, argb: Int): IntArray? =
        cached?.let { withAlpha(WallpaperGradients.ends(it, pick), argb) }

    // The wallpaper read, for known.
    fun read(context: Context) {
        pairs(context)
    }

    private fun pairs(context: Context): List<Pair<Int, Int>> = cached ?: readPairs(context).also { cached = it }

    private fun withAlpha(ends: IntArray, argb: Int): IntArray =
        ends.map { (argb and ALPHA) or (it and RGB) }.toIntArray()

    private fun readPairs(context: Context): List<Pair<Int, Int>> {
        val colors = runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull()
        val found = listOfNotNull(colors?.primaryColor, colors?.secondaryColor, colors?.tertiaryColor)
            .map { it.toArgb() or ALPHA }
        return WallpaperGradients.pairs(found.ifEmpty { listOf(FALLBACK) })
    }

    private const val ALPHA = 0xFF000000.toInt()
    private const val RGB = 0x00FFFFFF
    private const val FALLBACK = 0xFF5B6B8C.toInt()
}

// Nebula: which wallpaper gradient, how bright (its middle lightness in
// percent, WallpaperGradient.LIGHT_MIN to LIGHT_MAX), and whether flipped:
// its light end at the lower left, its dark one at the upper right.
@kotlinx.serialization.Serializable
data class GradientPick(val index: Int, val light: Int = WallpaperGradient.LIGHT_DEFAULT, val flip: Boolean = false)

// Nebula: the gradients made of a wallpaper's colours (main first), apart
// from Android for the tests: each pair, then the main colour alone, dark to
// light; each end vivid, the first darker and the second lighter.
object WallpaperGradients {

    // Each pair of the colours, then the main one alone (dark to light).
    fun pairs(colors: List<Int>): List<Pair<Int, Int>> =
        colors.indices.flatMap { a -> (a + 1 until colors.size).map { b -> colors[a] to colors[b] } } +
            (colors.first() to colors.first())

    // A pair's two ends, vivid, SPREAD darker and lighter than the pick's
    // brightness.
    fun ends(pairs: List<Pair<Int, Int>>, pick: GradientPick): IntArray {
        val (start, end) = pairs.getOrElse(pick.index) { pairs.first() }
        val middle = pick.light.coerceIn(WallpaperGradient.LIGHT_MIN, WallpaperGradient.LIGHT_MAX) / PERCENT
        val ends = intArrayOf(vivid(start, middle - SPREAD), vivid(end, middle + SPREAD))
        return if (pick.flip) ends.reversedArray() else ends
    }

    fun from(colors: List<Int>): List<IntArray> = pairs(colors).indices.map { ends(pairs(colors), GradientPick(it)) }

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
    private const val PERCENT = 100f
    private const val SPREAD = 0.18f
}

// Nebula: which surfaces are filled with a wallpaper gradient, and which one,
// as the stored style config says (Styles.resolve reads it through follow),
// for the drawables to read without the prefs.
object SurfaceGradients {

    @Volatile
    private var on: Map<SurfaceId, GradientPick> = emptyMap()

    // The stored config decoded, and the wallpaper read for known.
    fun follow(context: Context, storedConfig: String): StyleConfig {
        WallpaperGradient.read(context)
        return StyleConfig.decode(storedConfig)
    }

    // The styles as drawn (each surface's own, in the mode showing), noted
    // for the drawables, and handed on.
    fun noted(styles: Map<SurfaceId, SurfaceStyle>): Map<SurfaceId, SurfaceStyle> {
        on = styles.mapNotNull { (id, style) -> style.surface.gradientPick()?.let { id to it } }.toMap()
        return styles
    }

    fun has(surface: SurfaceId): Boolean = surface in on

    // The surface's gradient at argb's alpha, or null for a plain colour.
    fun ends(surface: SurfaceId, argb: Int): IntArray? = on[surface]?.let { WallpaperGradient.known(it, argb) }

    // A surface's shape filled with its colour: argb, or its gradient at
    // argb's alpha. Every surface sets its colour through here (or through a
    // BackdropDrawable, which does this itself).
    fun fill(drawable: GradientDrawable?, surface: SurfaceId, argb: Int) {
        drawable ?: return
        // One that draws the blur keeps the colour itself, for its opacity.
        if (drawable is com.supernova.launcher.ui.backdrop.BackdropDrawable) {
            drawable.setColor(argb)
            return
        }
        val ends = ends(surface, argb)
        if (ends != null) {
            drawable.orientation = WallpaperGradient.ORIENTATION
            drawable.colors = ends
        } else {
            drawable.setColor(argb)
        }
    }
}

// Nebula: a colour's gradient, if it is one.
fun ColorSpec.gradientPick(): GradientPick? =
    if (gradient) GradientPick(gradientIndex, gradientLight, gradientFlip) else null
