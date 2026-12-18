package com.supernova.launcher.ui.theme

// Nebula (C2): the wallpaper's colours and gradients grouped by colour
// family, for the picker's Wallpaper section. Each wallpaper colour is a
// group: the colour, its vivid version, and the gradients made from it alone
// (the main colour's also holds the one to its opposite). Gradients that mix
// two of the colours are a Mixed group, last. Groups run round the colour
// wheel, red to magenta, with greys after them; a group's colours go dark to
// light.
//
// A gradient is named by its place in WallpaperGradients.pairs(), which is
// what a pick stores (GradientPick.index), so the grouping only changes
// where a swatch sits, never what a stored pick draws.
object WallpaperFamilies {

    // color: the wallpaper colour, null for Mixed; solids: the colours to
    // pick; gradients: places in WallpaperGradients.pairs().
    class Family(val color: Int?, val solids: List<Int>, val gradients: List<Int>)

    // colors: the wallpaper's, the main one first; vivid: a colour's vivid
    // version, null to offer no solids.
    fun of(colors: List<Int>, vivid: ((Int) -> Int)?): List<Family> {
        if (colors.isEmpty()) return emptyList()
        val n = colors.size
        // pairs(): every two colours, then the main one alone, the others
        // alone, the main one to its opposite.
        val mixedCount = n * (n - 1) / 2
        val mainAlone = mixedCount
        val opposite = mixedCount + n
        val own = colors.mapIndexed { i, color ->
            val gradients = if (i == 0) listOf(mainAlone, opposite) else listOf(mainAlone + i)
            val solids = vivid?.let { listOf(color, it(color)).sortedBy(::lightness) }.orEmpty()
            Family(color, solids, gradients)
        }.sortedWith(compareBy({ isNeutral(it.color ?: 0) }, { hue(it.color ?: 0) }, { lightness(it.color ?: 0) }))
        val mixed = if (mixedCount > 0) {
            listOf(Family(null, emptyList(), (0 until mixedCount).toList()))
        } else {
            emptyList()
        }
        return own + mixed
    }

    // The colours without those that look like one before them: a
    // wallpaper's three are often shades of one.
    fun distinct(colors: List<Int>): List<Int> =
        colors.fold(emptyList()) { kept, color -> if (kept.any { alike(it, color) }) kept else kept + color }

    // Gradients, each by its two ends, grouped with those that look alike:
    // the places in each group, the first the one to show.
    fun alikeGroups(ends: List<IntArray>): List<List<Int>> =
        ends.indices.fold(emptyList()) { groups, place ->
            val at = groups.indexOfFirst { group ->
                val first = ends[group.first()]
                alike(first[0], ends[place][0]) && alike(first[1], ends[place][1])
            }
            if (at < 0) groups + listOf(listOf(place)) else groups.mapIndexed { i, g -> if (i == at) g + place else g }
        }

    // Too close to tell apart as swatches side by side.
    fun alike(a: Int, b: Int): Boolean {
        val (hueA, saturationA, lightA) = WallpaperGradients.hslOf(a)
        val (hueB, saturationB, lightB) = WallpaperGradients.hslOf(b)
        val turn = kotlin.math.abs(hueA - hueB).let { minOf(it, FULL_CIRCLE - it) }
        val greys = saturationA < NEUTRAL_SATURATION && saturationB < NEUTRAL_SATURATION
        return kotlin.math.abs(lightA - lightB) < ALIKE_LIGHT &&
            (greys || (turn < ALIKE_HUE && kotlin.math.abs(saturationA - saturationB) < ALIKE_SATURATION))
    }

    // A grey, black or white, which has no place round the wheel.
    fun isNeutral(color: Int): Boolean {
        val (_, saturation, light) = WallpaperGradients.hslOf(color)
        return saturation < NEUTRAL_SATURATION || light < NEUTRAL_DARK || light > NEUTRAL_LIGHT
    }

    fun hue(color: Int): Float = WallpaperGradients.hslOf(color).first

    fun lightness(color: Int): Float = WallpaperGradients.hslOf(color).third

    private const val FULL_CIRCLE = 360f
    private const val ALIKE_HUE = 10f
    private const val ALIKE_LIGHT = 0.08f
    private const val ALIKE_SATURATION = 0.25f
    private const val NEUTRAL_SATURATION = 0.12f
    private const val NEUTRAL_DARK = 0.06f
    private const val NEUTRAL_LIGHT = 0.96f
}
