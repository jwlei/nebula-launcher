package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.core.graphics.createBitmap
import com.supernova.launcher.ui.theme.ContrastRatio

// Nebula: a plate behind an icon that can't be seen on the page it is offered
// on: the white line packs (Arcticons, Whicons) on a light page, black ones on a
// dark. For lists of icons only; on the home screen an icon is drawn as it is.
internal object IconBacking {

    private const val SAMPLE_PX = 48
    private const val ALPHA_SHIFT = 24

    // Under this a pixel is an edge or a shadow, not the drawing.
    private const val SOLID = 96
    private const val STANDS_OUT = 1.5

    // An icon with less than this of it standing out is lost on the page.
    private const val ENOUGH = 0.1
    private const val INSET = 0.12f
    private const val CORNER = 0.3f
    private const val STRENGTH = 0.8f

    fun isLost(pixels: IntArray, page: Int): Boolean {
        val solid = pixels.filter { it ushr ALPHA_SHIFT >= SOLID }
        return solid.isNotEmpty() && solid.count { ContrastRatio.of(it, page) >= STANDS_OUT } < solid.size * ENOUGH
    }

    // Off the main thread where there are many: it draws the icon once, small.
    fun on(page: Int, icon: Drawable): Drawable {
        val width = icon.intrinsicWidth
        if (width <= 0 || icon.intrinsicHeight <= 0 || !isLost(sample(icon), page)) return icon
        val plate = GradientDrawable().apply {
            setColor(ContrastRatio.mix(page, ContrastRatio.stronger(page), STRENGTH))
            cornerRadius = width * CORNER
        }
        val inset = (width * INSET).toInt()
        return LayerDrawable(arrayOf(plate, icon)).apply { setLayerInset(1, inset, inset, inset, inset) }
    }

    private fun sample(icon: Drawable): IntArray {
        val bitmap = createBitmap(SAMPLE_PX, SAMPLE_PX)
        // A copy, so the icon's own bounds stay.
        icon.ownCopy().apply { setBounds(0, 0, SAMPLE_PX, SAMPLE_PX) }.draw(Canvas(bitmap))
        return IntArray(SAMPLE_PX * SAMPLE_PX).also {
            bitmap.getPixels(it, 0, SAMPLE_PX, 0, 0, SAMPLE_PX, SAMPLE_PX)
        }
    }
}
