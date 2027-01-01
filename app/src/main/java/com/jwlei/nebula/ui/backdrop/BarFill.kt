package com.jwlei.nebula.ui.backdrop

import kotlin.math.abs

// Nebula: a screenshot holds the status and navigation bars' clock, icons and
// gesture handle over the wallpaper. The wallpaper under them is there too, so
// only what is drawn on it goes: along each line across a bar, anything
// brighter or darker than its surroundings and shorter than most of the bar
// takes the colour beside it (an opening and a closing, as image editors call
// them). The clock and icons are all light or all dark, so that is asked once for
// the bar: asked for each line, two stars on one had the sky between them filled
// with their light (#70). Something drawn can have the other kind inside it, as a
// battery has its percentage: such gaps are filled first and go with it, or the
// digits would pass for the wallpaper (#70). What is taken off is then evened out with what is
// round it, as each line alone ends in a colour of its own and shows as a streak.
// A bar the phone paints solid hides the wallpaper, and takes the part
// next to it, mirrored. A gesture handle is GestureHandle's. Pure, on ARGB ints, for a plain unit test.
object BarFill {

    // handle: the bottom one holds a gesture handle, not buttons.
    data class Bars(
        val left: Int = 0, val top: Int = 0, val right: Int = 0, val bottom: Int = 0, val handle: Boolean = false
    ) {
        // The bars in a picture shrunk this many times, whole pixels.
        fun shrunk(by: Int) = Bars(up(left, by), up(top, by), up(right, by), up(bottom, by), handle)

        private fun up(size: Int, by: Int) = (size + by - 1) / by
    }

    // One bar's strip: lines across it, each from the screen's edge inwards.
    private class Strip(
        private val start: Int, private val along: Int, private val inward: Int,
        val lines: Int, val thickness: Int, val depth: Int
    ) {
        fun at(line: Int, into: Int): Int = start + line * along + into * inward
    }

    fun fill(pixels: IntArray, width: Int, bars: Bars) {
        if (width <= 0) return
        val height = pixels.size / width
        // Bars that would leave nothing between them are ignored.
        if (bars.top + bars.bottom >= height || bars.left + bars.right >= width) return
        listOf(
            Strip(0, 1, width, width, bars.top, height - bars.bottom),
            Strip((height - 1) * width, 1, -width, width, if (bars.handle) 0 else bars.bottom, height - bars.top),
            Strip(0, width, 1, height, bars.left, width - bars.right),
            Strip(width - 1, width, -1, height, bars.right, width - bars.left)
        ).filter { it.thickness > 0 }.forEach { paint(pixels, it) }
        if (bars.handle) GestureHandle.erase(pixels, width, bars.bottom)
    }

    private fun paint(pixels: IntArray, strip: Strip) {
        val lines = Array(strip.lines) { Line(pixels, strip, it) }
        val light = lines.sumOf { it.lightness } >= lines.sumOf { it.darkness }
        val bare = Array(strip.lines) { lines[it].bare(light) }
        val covered = covered(pixels, strip, bare)
        if (!covered) even(lines, bare)
        for (line in 0 until strip.lines) for (into in 0 until strip.thickness) {
            pixels[strip.at(line, into)] = if (covered) {
                pixels[strip.at(line, (2 * strip.thickness - 1 - into).coerceAtMost(strip.depth - 1))]
            } else {
                bare[line][into]
            }
        }
    }

    // One line across the bar: as it is, with the gaps in what is light or in
    // what is dark on it filled, and with that taken off.
    private class Line(pixels: IntArray, strip: Strip, line: Int) {
        private val length = minOf(strip.depth, 2 * strip.thickness)
        private val whole = IntArray(length) { pixels[strip.at(line, it)] }
        private val light = IntArray(length) { OPAQUE }
        private val dark = IntArray(length) { OPAQUE }
        private val noLight = IntArray(length) { OPAQUE }
        private val noDark = IntArray(length) { OPAQUE }
        private val bar = 0 until strip.thickness

        init {
            val reach = (strip.thickness * REACH).toInt().coerceAtLeast(1)
            val gap = (strip.thickness * GAP).toInt()
            for (shift in CHANNELS) {
                val values = pastEdge(IntArray(length) { whole[it] ushr shift and CHANNEL }, 2 * reach)
                val noDarkGaps = closed(values, gap)
                val noLightGaps = opened(values, gap)
                val opened = opened(noDarkGaps, reach)
                val closed = closed(noLightGaps, reach)
                for (i in 0 until length) {
                    light[i] = light[i] or (noDarkGaps[i + 2 * reach] shl shift)
                    dark[i] = dark[i] or (noLightGaps[i + 2 * reach] shl shift)
                    noLight[i] = noLight[i] or (opened[i + 2 * reach] shl shift)
                    noDark[i] = noDark[i] or (closed[i + 2 * reach] shl shift)
                }
            }
        }

        // How far what is light on it, or dark, stands out. Squared, so that a
        // clock on a few lines outweighs the wallpaper's own grain on them all.
        val lightness = most(light, noLight)
        val darkness = most(dark, noDark)

        // Which pixels were drawn on, once bare was asked.
        var drawn = BooleanArray(0)
            private set

        fun bare(light: Boolean): IntArray {
            val full = if (light) this.light else dark
            val clean = if (light) noLight else noDark
            drawn = BooleanArray(bar.count()) { apart(full[it], clean[it]) > DETAIL }
            return IntArray(drawn.size) { if (drawn[it]) clean[it] else whole[it] }
        }

        private fun most(full: IntArray, clean: IntArray): Long =
            bar.maxOf { apart(full[it], clean[it]) }.toLong().let { it * it }
    }

    // Each pixel that was drawn on takes the middle colour of those round it.
    private fun even(lines: Array<Line>, bare: Array<IntArray>) {
        val before = Array(bare.size) { bare[it].copyOf() }
        for (line in bare.indices) for (into in bare[line].indices) {
            if (lines[line].drawn[into]) bare[line][into] = mean(before, line, into)
        }
    }

    private fun mean(bare: Array<IntArray>, line: Int, into: Int): Int {
        val lines = maxOf(line - EVEN, 0)..minOf(line + EVEN, bare.size - 1)
        val depths = maxOf(into - EVEN, 0)..minOf(into + EVEN, bare[line].size - 1)
        val count = lines.count() * depths.count()
        return CHANNELS.fold(OPAQUE) { color, shift ->
            val sum = lines.sumOf { l -> depths.sumOf { bare[l][it] ushr shift and CHANNEL } }
            color or (sum / count shl shift)
        }
    }

    // The line carried on past the screen's edge the way it runs up to it, so
    // that a slope is still one there and not the end of something drawn.
    private fun pastEdge(values: IntArray, extra: Int): IntArray = IntArray(values.size + extra) { i ->
        if (i >= extra) values[i - extra] else 2 * values[0] - values[(extra - i).coerceAtMost(values.size - 1)]
    }

    // Without what is lighter than its surroundings and at most twice reach long.
    private fun opened(values: IntArray, reach: Int): IntArray =
        around(around(values, reach, ::minOf), reach, ::maxOf)

    // The same for what is darker.
    private fun closed(values: IntArray, reach: Int): IntArray =
        around(around(values, reach, ::maxOf), reach, ::minOf)

    // The least or the most of the values up to reach away from each.
    private inline fun around(values: IntArray, reach: Int, pick: (Int, Int) -> Int): IntArray =
        IntArray(values.size) { i ->
            var kept = values[i]
            for (j in maxOf(i - reach, 0)..minOf(i + reach, values.size - 1)) kept = pick(kept, values[j])
            kept
        }

    // A bar of one solid colour that the wallpaper beside it doesn't have.
    private fun covered(pixels: IntArray, strip: Strip, bare: Array<IntArray>): Boolean {
        if (strip.thickness >= strip.depth) return false
        val color = bare[0][0]
        val solid = bare.all { line -> line.all { apart(it, color) <= SOLID } }
        return solid && (0 until strip.lines).sumOf { apart(pixels[strip.at(it, strip.thickness)], color) } >
            strip.lines * DETAIL
    }

    // The most any one channel differs.
    private fun apart(a: Int, b: Int): Int =
        CHANNELS.maxOf { abs((a ushr it and CHANNEL) - (b ushr it and CHANNEL)) }

    private const val GREEN = 8
    private const val RED = 16
    private val CHANNELS = intArrayOf(0, GREEN, RED)
    private const val CHANNEL = 0xFF
    private const val OPAQUE = 0xFF shl 24

    // Each way, as a share of the bar: together, what is drawn can be up to
    // three quarters of it across.
    private const val REACH = 0.38f
    // The same for a gap in it: up to a quarter of the bar, as high as digits
    // in a battery are.
    private const val GAP = 0.12f
    // Less than this from its surroundings is the wallpaper's own detail.
    private const val DETAIL = 10
    private const val SOLID = 2
    // How many pixels each way a patched one is evened out over.
    private const val EVEN = 4
}
