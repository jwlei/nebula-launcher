package com.supernova.launcher.ui.backdrop

// Nebula: a screenshot holds the status and navigation bars (the clock,
// the icons, the gesture handle) over the wallpaper. Each bar's strip is
// painted over with the wallpaper beside it, mirrored, so the picture is the
// wallpaper alone. One line of it stretched to the edge showed as streaks
// wherever the picture is drawn without a blur (the settings previews).
// Pure, on ARGB ints, for a plain unit test.
object BarFill {

    data class Bars(val left: Int = 0, val top: Int = 0, val right: Int = 0, val bottom: Int = 0)

    // bars: the left, top, right and bottom bars' thickness, in pixels.
    fun fill(pixels: IntArray, width: Int, bars: Bars) {
        if (width <= 0) return
        val left = bars.left
        val top = bars.top
        val right = bars.right
        val bottom = bars.bottom
        val height = pixels.size / width
        // Bars that would leave nothing between them are ignored.
        if (top + bottom >= height || left + right >= width) return
        val rows = top until height - bottom
        val columns = left until width - right
        for (y in 0 until height) if (y !in rows) copyRow(pixels, width, from = mirrored(y, rows), to = y)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until left) pixels[row + x] = pixels[row + mirrored(x, columns)]
            for (x in width - right until width) pixels[row + x] = pixels[row + mirrored(x, columns)]
        }
    }

    // The line inside clear that a line outside it reflects: the nearest for
    // the one next to it, and on inwards; the far edge's once clear runs out.
    private fun mirrored(line: Int, clear: IntRange): Int =
        if (line < clear.first) {
            (2 * clear.first - 1 - line).coerceAtMost(clear.last)
        } else {
            (2 * clear.last + 1 - line).coerceAtLeast(clear.first)
        }

    private fun copyRow(pixels: IntArray, width: Int, from: Int, to: Int) =
        System.arraycopy(pixels, from * width, pixels, to * width, width)
}
