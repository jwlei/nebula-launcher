package com.supernova.launcher.data

// Nebula: the pixel work of a themed icon with no plate (BareGlyph), on
// ARGB ints or alphas (0-255), row by row. A bare glyph has no plate or icon
// shape to size it, so it is sized by its own drawn pixels; a picture with no
// glyph to take has no plate colour to blend toward, so its lightness becomes
// the glyph colour's opacity instead.
object BareGlyphs {

    // How much of the icon a bare glyph's longer side spans, whatever room
    // its app left around it, with no icon pack to go by: beside a pack it
    // is as wide as the pack's own art (IconRenderer.packArtShare). Tuned on
    // a device to a pack of bare glyphs (Whicons).
    const val FITTED_SIZE = 0.88f

    // Where a glyph's whole canvas is drawn, in shares (0-1) of the icon's
    // width and height from its top left corner. It reaches past the icon
    // when the glyph is small on its canvas.
    data class Fit(val left: Float, val top: Float, val width: Float, val height: Float)

    // The canvas placed so the box around its drawn pixels sits in the
    // middle of the icon, its longer side `size` of the icon's; null when
    // nothing is drawn.
    fun fit(alpha: IntArray, width: Int, height: Int, size: Float = FITTED_SIZE): Fit? {
        var left = width
        var top = height
        var right = -1
        var bottom = -1
        for (i in alpha.indices) {
            if (alpha[i] < MIN_DRAWN_ALPHA) continue
            val (x, y) = i % width to i / width
            left = minOf(left, x)
            right = maxOf(right, x)
            top = minOf(top, y)
            bottom = maxOf(bottom, y)
        }
        if (right < left) return null
        val share = size / maxOf(right - left + 1, bottom - top + 1)
        return Fit(
            CENTRE - share * (left + right + 1) / 2f,
            CENTRE - share * (top + bottom + 1) / 2f,
            share * width,
            share * height
        )
    }

    // A picture with no glyph to take, in the glyph colour alone: each
    // pixel's lightness, stretched over the picture's own range as
    // ThemedGlyph.tinted stretches it, sets how opaque it is. For a light
    // glyph colour the lighter pixels are the more opaque, for a dark one
    // the darker, and none goes under MIN_OPACITY, so the whole shape stays
    // visible. A picture of one flat shade is drawn solid. Clear pixels stay
    // clear.
    fun tinted(pixels: IntArray, glyph: Int): IntArray {
        val light = ThemedGlyph.lightness(glyph) >= HALF
        // Drawn from black to white, the picture's grey is its stretched
        // lightness; a flat shade comes out in the "glyph" end, so solid.
        val grey = if (light) ThemedGlyph.tinted(pixels, BLACK, WHITE) else ThemedGlyph.tinted(pixels, WHITE, BLACK)
        val rgb = glyph and RGB_BITS
        return IntArray(pixels.size) { i ->
            val alpha = grey[i] ushr ALPHA_SHIFT
            val tone = grey[i] and CHANNEL
            val weight = if (light) tone else FULL - tone
            val opacity = MIN_OPACITY + (FULL - MIN_OPACITY) * weight / FULL
            if (alpha == 0) 0 else ((alpha * opacity / FULL) shl ALPHA_SHIFT) or rgb
        }
    }

    private const val FULL = 255
    private const val HALF = 128
    private const val CHANNEL = 0xFF
    private const val ALPHA_SHIFT = 24
    private const val RGB_BITS = 0xFFFFFF
    private const val BLACK = 0xFF000000.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()

    // The middle of the icon, as a share of its side.
    private const val CENTRE = 0.5f

    // Fainter than this (0-255), a pixel is a glyph's anti-aliased rim or a
    // soft glow around it, not part of its shape.
    private const val MIN_DRAWN_ALPHA = 16

    // How opaque (0-255) the faintest part of a tinted picture is drawn.
    private const val MIN_OPACITY = 90
}
