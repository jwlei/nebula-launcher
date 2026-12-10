package com.supernova.launcher.ui.backdrop

// Nebula: the backdrop's blur. Three box averages across and down approach a
// Gaussian; edges repeat their last pixel. Pure, on ARGB ints, so it runs in
// a plain unit test. The image is small (Backdrop keeps a sixteenth of the
// screen), so this costs a few milliseconds.
object BoxBlur {

    private const val PASSES = 3
    private const val CHANNEL = 0xFF
    private const val ALPHA = 24
    private const val RED = 16
    private const val GREEN = 8
    private const val BLUE = 0
    private val SHIFTS = listOf(ALPHA, RED, GREEN, BLUE)

    fun blur(pixels: IntArray, width: Int, radius: Int): IntArray {
        if (radius <= 0 || width <= 0) return pixels.copyOf()
        val image = pixels.copyOf()
        val scratch = IntArray(image.size)
        repeat(PASSES) {
            pass(image, scratch, width, radius, across = true)
            pass(scratch, image, width, radius, across = false)
        }
        return image
    }

    // One box average along each row (across) or each column, src to dst.
    private fun pass(src: IntArray, dst: IntArray, width: Int, radius: Int, across: Boolean) {
        val height = src.size / width
        val lines = if (across) height else width
        val length = if (across) width else height
        val step = if (across) 1 else width
        val sums = IntArray(SHIFTS.size)
        for (line in 0 until lines) {
            val start = if (across) line * width else line
            fun at(i: Int) = src[start + i.coerceIn(0, length - 1) * step]
            sums.fill(0)
            for (i in -radius..radius) add(sums, at(i), 1)
            for (i in 0 until length) {
                dst[start + i * step] = average(sums, 2 * radius + 1)
                add(sums, at(i + radius + 1), 1)
                add(sums, at(i - radius), -1)
            }
        }
    }

    private fun add(sums: IntArray, pixel: Int, sign: Int) {
        SHIFTS.forEachIndexed { channel, shift -> sums[channel] += sign * (pixel ushr shift and CHANNEL) }
    }

    private fun average(sums: IntArray, count: Int): Int =
        SHIFTS.indices.fold(0) { pixel, channel -> pixel or ((sums[channel] / count) shl SHIFTS[channel]) }
}
