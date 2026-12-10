package com.supernova.launcher.ui.backdrop

// Nebula: a screenshot holds the status and navigation bars (the clock,
// the icons, the gesture handle) over the wallpaper. Each bar's strip is
// painted over with the line of wallpaper just inside it, stretched out to
// the edge, so the picture is the wallpaper alone. Blurred, the seam does
// not show. Pure, on ARGB ints, for a plain unit test.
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
        for (y in 0 until top) copyRow(pixels, width, from = top, to = y)
        for (y in height - bottom until height) copyRow(pixels, width, from = height - bottom - 1, to = y)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until left) pixels[row + x] = pixels[row + left]
            for (x in width - right until width) pixels[row + x] = pixels[row + width - right - 1]
        }
    }

    private fun copyRow(pixels: IntArray, width: Int, from: Int, to: Int) =
        System.arraycopy(pixels, from * width, pixels, to * width, width)
}
