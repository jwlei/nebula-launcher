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

    // A grey, black or white, which has no place round the wheel.
    fun isNeutral(color: Int): Boolean {
        val (_, saturation, light) = WallpaperGradients.hslOf(color)
        return saturation < NEUTRAL_SATURATION || light < NEUTRAL_DARK || light > NEUTRAL_LIGHT
    }

    fun hue(color: Int): Float = WallpaperGradients.hslOf(color).first

    fun lightness(color: Int): Float = WallpaperGradients.hslOf(color).third

    private const val NEUTRAL_SATURATION = 0.12f
    private const val NEUTRAL_DARK = 0.06f
    private const val NEUTRAL_LIGHT = 0.96f
}
