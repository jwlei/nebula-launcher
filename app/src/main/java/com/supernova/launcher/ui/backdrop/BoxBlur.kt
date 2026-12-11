package com.supernova.launcher.ui.backdrop

// Nebula: the backdrop's blur. Three box averages across and down approach a
// Gaussian; edges repeat their last pixel. Pure, on ARGB ints, so it runs in
// a plain unit test. Each channel is summed in its own Int, with no lists or
// lambdas in the loop: this runs over every pixel six times.
object BoxBlur {

    private const val PASSES = 3
    private const val CHANNEL = 0xFF
    private const val ALPHA = 24
    private const val RED = 16
    private const val GREEN = 8

    fun blur(pixels: IntArray, width: Int, radius: Int): IntArray {
        if (radius <= 0 || width <= 0) return pixels.copyOf()
        val image = pixels.copyOf()
        val scratch = IntArray(image.size)
        val height = image.size / width
        repeat(PASSES) {
            pass(image, scratch, lines = height, length = width, lineStep = width, step = 1, radius = radius)
            pass(scratch, image, lines = width, length = height, lineStep = 1, step = width, radius = radius)
        }
        return image
    }

    // One box average along each line (a row, or a column), src to dst. A
    // line starts at line * lineStep and its pixels are step apart.
    @Suppress("LongParameterList")
    private fun pass(src: IntArray, dst: IntArray, lines: Int, length: Int, lineStep: Int, step: Int, radius: Int) {
        val count = 2 * radius + 1
        val last = length - 1
        for (line in 0 until lines) {
            val start = line * lineStep
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (i in -radius..radius) {
                val p = src[start + i.coerceIn(0, last) * step]
                a += p ushr ALPHA
                r += p ushr RED and CHANNEL
                g += p ushr GREEN and CHANNEL
                b += p and CHANNEL
            }
            for (i in 0..last) {
                dst[start + i * step] =
                    (a / count shl ALPHA) or (r / count shl RED) or (g / count shl GREEN) or (b / count)
                val incoming = src[start + minOf(i + radius + 1, last) * step]
                val outgoing = src[start + maxOf(i - radius, 0) * step]
                a += (incoming ushr ALPHA) - (outgoing ushr ALPHA)
                r += (incoming ushr RED and CHANNEL) - (outgoing ushr RED and CHANNEL)
                g += (incoming ushr GREEN and CHANNEL) - (outgoing ushr GREEN and CHANNEL)
                b += (incoming and CHANNEL) - (outgoing and CHANNEL)
            }
        }
    }
}
