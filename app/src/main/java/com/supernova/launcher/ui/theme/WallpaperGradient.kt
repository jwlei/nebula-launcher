package com.supernova.launcher.ui.theme

import android.app.WallpaperManager
import android.content.Context
import android.graphics.drawable.GradientDrawable

// Nebula: the wallpaper gradients, fills any surface's colour can be (the
// picker's Wallpaper drawer, ColorSpec.gradient): each pair of the
// wallpaper's own colours, each colour from dark to light, and the main one
// to its opposite on the colour wheel, made vivid enough to read as a
// gradient (WallpaperGradients.vivid), laid in the direction picked. Read
// once per wallpaper (Styles.onWallpaperChanged).
object WallpaperGradient {


    // The brightness slider, in percent: at 50 the gradient is its own
    // colours, over it they go toward white and under it toward black
    // (WallpaperGradients.lit).
    const val LIGHT_DEFAULT = 50
    const val LIGHT_MIN = 0
    const val LIGHT_MAX = 100

    @Volatile
    private var cached: List<Pair<Int, Int>>? = null

    @Volatile
    private var found: List<Int>? = null

    fun clear() {
        cached = null
        found = null
    }

    // How many there are: at least one.
    fun count(context: Context): Int = pairs(context).size

    // Nebula (C2): the wallpaper's colours as the gradients are made from
    // them, grouped by colour family (WallpaperFamilies); with no colours
    // read, the gradients' stand-in colour, without solids.
    fun families(context: Context): List<WallpaperFamilies.Family> {
        val own = wallpaperColors(context)
        val vivid = { color: Int -> WallpaperGradients.vivid(color, VIVID_LIGHT) }
        return WallpaperFamilies.of(own.ifEmpty { listOf(FALLBACK) }, if (own.isEmpty()) null else vivid)
    }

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

    private fun pairs(context: Context): List<Pair<Int, Int>> = cached
        ?: WallpaperGradients.pairs(wallpaperColors(context).ifEmpty { listOf(FALLBACK) }).also { cached = it }

    private fun withAlpha(ends: IntArray, argb: Int): IntArray =
        ends.map { (argb and ALPHA) or (it and RGB) }.toIntArray()

    // Android's three for the wallpaper, most used first.
    private fun wallpaperColors(context: Context): List<Int> = found ?: run {
        val colors = runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull()
        listOfNotNull(colors?.primaryColor, colors?.secondaryColor, colors?.tertiaryColor)
            .map { it.toArgb() or ALPHA }
            .also { found = it }
    }

    private const val ALPHA = 0xFF000000.toInt()
    private const val RGB = 0x00FFFFFF
    private const val FALLBACK = 0xFF5B6B8C.toInt()
    private const val VIVID_LIGHT = 0.5f
}

// Nebula: which wallpaper gradient, how bright (its middle lightness in
// percent, WallpaperGradient.LIGHT_MIN to LIGHT_MAX), and which way it runs
// (angle, one of WallpaperGradient.DIRECTIONS). flip is from before the
// direction could be picked: a flipped one runs the opposite way.
@kotlinx.serialization.Serializable
data class GradientPick(
    val index: Int,
    val light: Int = WallpaperGradient.LIGHT_DEFAULT,
    val flip: Boolean = false,
    val angle: Int = GradientDirection.DEFAULT
) {
    val direction: Int get() = (angle + if (flip) HALF_TURN else 0).mod(FULL_TURN)

    // The same, in a direction of its own, flip folded into it.
    fun toward(direction: Int) = copy(flip = false, angle = direction)

    private companion object {
        const val HALF_TURN = 180
        const val FULL_TURN = 360
    }
}

// Nebula: the gradients made of a wallpaper's colours (main first), apart
// from Android for the tests: each end vivid, the first darker and the
// second lighter.
object WallpaperGradients {

    // Each pair of the colours, then the main one alone (dark to light):
    // the first ones offered, whose places picks are stored by. Then the
    // others alone, and the main one to its opposite on the colour wheel.
    fun pairs(colors: List<Int>): List<Pair<Int, Int>> {
        val main = colors.first()
        return colors.indices.flatMap { a -> (a + 1 until colors.size).map { b -> colors[a] to colors[b] } } +
            (main to main) +
            colors.drop(1).map { it to it } +
            (main to turned(main, HALF_TURN))
    }

    // A pair's two ends, vivid, SPREAD darker and lighter than the middle,
    // then both as bright as the pick says.
    fun ends(pairs: List<Pair<Int, Int>>, pick: GradientPick): IntArray {
        val (start, end) = pairs.getOrElse(pick.index) { pairs.first() }
        // Which way it runs is the drawing's (WallpaperGradient.orientation).
        return intArrayOf(vivid(start, lit(MIDDLE - SPREAD, pick.light)), vivid(end, lit(MIDDLE + SPREAD, pick.light)))
    }

    // A lightness at a brightness in percent: its own at 50, toward white
    // over it and toward black under it, the hue and saturation kept, so a
    // bright gradient is a pastel of its colours and not a grey veil. It
    // stops short of plain white and black, where no gradient is left.
    fun lit(lightness: Float, percent: Int): Float {
        val light = percent.coerceIn(WallpaperGradient.LIGHT_MIN, WallpaperGradient.LIGHT_MAX)
        val shift = (light - WallpaperGradient.LIGHT_DEFAULT) / HALF * REACH
        return if (shift >= 0) lightness + (1 - lightness) * shift else lightness * (1 + shift)
    }

    // A colour turned round the colour wheel by degrees, as bright.
    fun turned(color: Int, degrees: Float): Int {
        val (hue, saturation, lightness) = hslOf(color)
        return hsl((hue + degrees).mod(FULL_CIRCLE), saturation, lightness)
    }

    fun from(colors: List<Int>): List<IntArray> = pairs(colors).indices.map { ends(pairs(colors), GradientPick(it)) }

    // A colour at the given lightness, its saturation raised to read; a
    // grey stays grey. In plain arithmetic (HSL), so it runs in the tests.
    fun vivid(color: Int, lightness: Float): Int {
        val (hue, saturation) = hslOf(color)
        val s = if (saturation > GREY) saturation.coerceAtLeast(MIN_SATURATION).coerceAtMost(1f) else 0f
        return hsl(hue, s, lightness)
    }

    // Hue (degrees), saturation and lightness (0 to 1).
    internal fun hslOf(color: Int): Triple<Float, Float, Float> {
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
        return Triple(hue, saturation, mid)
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
    private const val HALF = 50f
    private const val MIDDLE = 0.5f
    private const val REACH = 0.85f
    private const val SPREAD = 0.18f
    private const val HALF_TURN = 180f
    private const val FULL_CIRCLE = 360f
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

    // The surface's gradient as picked, or null for a plain colour.
    fun pick(surface: SurfaceId): GradientPick? = on[surface]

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
            drawable.orientation = GradientDirection.orientation(on[surface]?.direction ?: GradientDirection.DEFAULT)
            drawable.colors = ends
        } else {
            drawable.setColor(argb)
        }
    }
}

// Nebula: a colour's gradient, if it is one.
fun ColorSpec.gradientPick(): GradientPick? =
    if (gradient) GradientPick(gradientIndex, gradientLight, gradientFlip, gradientAngle) else null
