package com.supernova.launcher.ui.backdrop

// Nebula: takes the gesture handle off the wallpaper's picture and leaves the
// rest of the strip behind the navigation bar as it is. BarFill's filter,
// made for a clock and icons anywhere along a bar, also took the wallpaper's
// own detail with it, the whole way across: streaks at the foot of every
// preview that shows it without a blur. The handle is one pill in the middle,
// so it is looked for there, and where none stands out nothing is painted.
// Pure, on ARGB ints, for a plain unit test.
internal object GestureHandle {

    // Where the handle is: rows and columns of the picture.
    data class Box(val rows: IntRange, val columns: IntRange)

    // bar: the navigation bar's height, at the foot of the picture.
    fun erase(pixels: IntArray, width: Int, bar: Int) {
        val box = find(pixels, width, bar) ?: return
        val height = pixels.size / width
        val above = box.rows.first - 1
        val below = (box.rows.last + 1).takeIf { it < height } ?: above
        val steps = box.rows.last - box.rows.first + 2
        for (x in box.columns) {
            val from = pixels[above * width + x]
            val to = pixels[below * width + x]
            for (y in box.rows) pixels[y * width + x] = mix(from, to, y - above, steps)
        }
    }

    fun find(pixels: IntArray, width: Int, bar: Int): Box? {
        val roomy = bar >= MIN_BAR && pixels.size / width - bar >= 2 && width * MIDDLE >= 1
        val found = if (roomy) standingOut(middleLevels(pixels, width, bar)) else null
        return found?.let { (core, contrast) -> box(pixels, width, bar, core, contrast) }
    }

    // Each row's level across the middle, from one above the bar down.
    private fun middleLevels(pixels: IntArray, width: Int, bar: Int): IntArray {
        val start = pixels.size / width - bar - 1
        val reach = (width * MIDDLE).toInt()
        val columns = width / 2 - reach..width / 2 + reach
        return IntArray(bar + 1) { row ->
            columns.sumOf { level(pixels[(start + row) * width + it]) } / (2 * reach + 1)
        }
    }

    // The whole pill, out from its core: the rows, of middleLevels, that
    // stand out in the middle, and by how much.
    private fun box(pixels: IntArray, width: Int, bar: Int, core: IntRange, contrast: Int): Box {
        val height = pixels.size / width
        val top = height - bar
        val middle = width / 2
        val rows = core.first + top - 1..core.last + top - 1
        // The pill's soft edge is a pixel outside what stands out.
        val grown = rows.first - 1..(rows.last + 1).coerceAtMost(height - 1)

        // How much a column's part of those rows differs from what is beside it.
        fun differs(x: Int): Int {
            val below = (grown.last + 1).coerceAtMost(height - 1)
            val beside = (level(pixels[(grown.first - 1) * width + x]) + level(pixels[below * width + x])) / 2
            return rows.sumOf { level(pixels[it * width + x]) } / (rows.last - rows.first + 1) - beside
        }
        // Averaged over a few columns: the wallpaper's detail is in them too.
        fun isHandle(x: Int): Boolean {
            val near = (x - SMOOTH).coerceAtLeast(0)..(x + SMOOTH).coerceAtMost(width - 1)
            val mean = near.sumOf(::differs) / (near.last - near.first + 1)
            return if (contrast > 0) mean * 2 > contrast else mean * 2 < contrast
        }
        val limit = (width * WIDEST).toInt()
        val half = maxOf(
            (0..limit).takeWhile { isHandle(middle - it) }.size, (0..limit).takeWhile { isHandle(middle + it) }.size
        ) + SMOOTH
        return Box(grown, (middle - half).coerceAtLeast(0)..(middle + half).coerceAtMost(width - 1))
    }

    // The rows lighter, or darker, than both the row above and the row below
    // them, by the most; and by how much, below zero for darker.
    private fun standingOut(levels: IntArray): Pair<IntRange, Int>? {
        var best: Pair<IntRange, Int>? = null
        for (first in 1 until levels.size - 1) for (last in first until levels.size - 1) {
            val inside = first..last
            val lighter = inside.minOf { levels[it] } - maxOf(levels[first - 1], levels[last + 1])
            val darker = inside.maxOf { levels[it] } - minOf(levels[first - 1], levels[last + 1])
            val by = if (lighter > -darker) lighter else darker
            val stands = if (by == lighter) lighter >= CONTRAST else darker <= -CONTRAST
            if (stands && kotlin.math.abs(by) > kotlin.math.abs(best?.second ?: 0)) best = inside to by
        }
        return best
    }

    private fun level(pixel: Int): Int =
        ((pixel ushr RED and CHANNEL) + (pixel ushr GREEN and CHANNEL) + (pixel and CHANNEL)) / CHANNELS

    private fun mix(from: Int, to: Int, step: Int, steps: Int): Int {
        fun channel(shift: Int): Int {
            val a = from ushr shift and CHANNEL
            val b = to ushr shift and CHANNEL
            return a + (b - a) * step / steps shl shift
        }
        return OPAQUE or channel(RED) or channel(GREEN) or channel(0)
    }

    private const val GREEN = 8
    private const val RED = 16
    private const val CHANNELS = 3
    private const val CHANNEL = 0xFF
    private const val OPAQUE = 0xFF shl 24

    // Shorter than this, the bar has no room for a handle and what is round it.
    private const val MIN_BAR = 4
    // Each way from the middle, as a share of the width: the part every
    // handle covers, and the furthest one reaches.
    private const val MIDDLE = 0.04f
    private const val WIDEST = 0.3f
    private const val SMOOTH = 2
    // A handle closer than this to the wallpaper round it isn't seen either.
    private const val CONTRAST = 12
}
