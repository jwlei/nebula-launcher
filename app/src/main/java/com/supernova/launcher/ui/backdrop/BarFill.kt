package com.supernova.launcher.ui.backdrop

import kotlin.math.abs

// Nebula: a screenshot holds the status and navigation bars' clock, icons and
// gesture handle over the wallpaper. The wallpaper under them is there too, so
// only what is drawn on it goes: along each line across a bar, anything
// brighter or darker than its surroundings and shorter than most of the bar
// takes the colour beside it (an opening and a closing, as image editors call
// them). A bar the phone paints solid hides the wallpaper, and takes the part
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

    // bars: the left, top, right and bottom bars' thickness, in pixels.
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
        val bare = Array(strip.lines) { bare(pixels, strip, it) }
        val covered = covered(pixels, strip, bare)
        for (line in 0 until strip.lines) for (into in 0 until strip.thickness) {
            pixels[strip.at(line, into)] = if (covered) {
                pixels[strip.at(line, (2 * strip.thickness - 1 - into).coerceAtMost(strip.depth - 1))]
            } else {
                bare[line][into]
            }
        }
    }

    // One line of the bar without what is drawn on it.
    private fun bare(pixels: IntArray, strip: Strip, line: Int): IntArray {
        val length = minOf(strip.depth, 2 * strip.thickness)
        val reach = (strip.thickness * REACH).toInt().coerceAtLeast(1)
        val whole = IntArray(length) { pixels[strip.at(line, it)] }
        val light = IntArray(length) { OPAQUE }
        val dark = IntArray(length) { OPAQUE }
        for (shift in CHANNELS) {
            val values = pastEdge(IntArray(length) { whole[it] ushr shift and CHANNEL }, 2 * reach)
            val opened = around(around(values, reach, ::minOf), reach, ::maxOf)
            val closed = around(around(values, reach, ::maxOf), reach, ::minOf)
            for (i in 0 until length) {
                light[i] = light[i] or (opened[i + 2 * reach] shl shift)
                dark[i] = dark[i] or (closed[i + 2 * reach] shl shift)
            }
        }
        // What is drawn across one line is all light or all dark: the one that
        // stands out more. Doing both would also shift the wallpaper beside it.
        val bar = 0 until strip.thickness
        val clean = if (bar.maxOf { apart(whole[it], light[it]) } >= bar.maxOf { apart(whole[it], dark[it]) }) {
            light
        } else {
            dark
        }
        return IntArray(strip.thickness) { if (apart(whole[it], clean[it]) > DETAIL) clean[it] else whole[it] }
    }

    // The line carried on past the screen's edge the way it runs up to it, so
    // that a slope is still one there and not the end of something drawn.
    private fun pastEdge(values: IntArray, extra: Int): IntArray = IntArray(values.size + extra) { i ->
        if (i >= extra) values[i - extra] else 2 * values[0] - values[(extra - i).coerceAtMost(values.size - 1)]
    }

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
    // Less than this from its surroundings is the wallpaper's own detail.
    private const val DETAIL = 10
    private const val SOLID = 2
}
