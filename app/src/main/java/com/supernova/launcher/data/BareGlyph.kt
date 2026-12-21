package com.supernova.launcher.data

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.core.graphics.withClip
import kotlin.math.roundToInt

// Nebula: a themed icon with no plate, its glyph alone. The renderer knows it
// by this type and draws it as it is (IconRenderer.renderRaw): no plate, no
// icon shape, no glass, but the icons' shadow. `glyph` is drawn where `fit`
// places its canvas in whatever bounds this is given, so a vector glyph is
// drawn at the icon's own size rather than stretched from a smaller copy.
class BareGlyph(private val glyph: Drawable, private val fit: BareGlyphs.Fit) : Drawable() {

    override fun draw(canvas: Canvas) {
        val width = bounds.width()
        val height = bounds.height()
        glyph.setBounds(
            bounds.left + (width * fit.left).roundToInt(),
            bounds.top + (height * fit.top).roundToInt(),
            bounds.left + (width * (fit.left + fit.width)).roundToInt(),
            bounds.top + (height * (fit.top + fit.height)).roundToInt()
        )
        // A small glyph's canvas reaches past the icon; only the icon's part
        // is drawn.
        canvas.withClip(bounds) { glyph.draw(this) }
    }

    override fun setAlpha(alpha: Int) {
        glyph.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        glyph.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
