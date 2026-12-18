package com.supernova.launcher.data

import android.graphics.Canvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import com.supernova.launcher.data.Pixels.alpha
import com.supernova.launcher.ui.theme.ContrastRatio

// Nebula: glass takes an icon's backing away and lets whatever lies behind
// the pane show in its place: the wallpaper, a light or a dark drawer. Art
// in the shade of one of those is lost on it: Phone's and Messages' white
// glyphs on a light wallpaper, Files' and Camera's dark parts on a dark
// drawer. Such an icon keeps as little of its own backing under the pane as
// lets its art stand out on black and on white alike. Art that reads on both
// (most logos, being coloured) keeps none, and stays clear glass.
//
// Plain ARGB ints, unpremultiplied (Bitmap.getPixels order), so the rule runs
// in a unit test.
internal object GlassReadable {

    // How far the art should stand from what it is seen on: enough to make
    // out a glyph's shape. Never more than the app's own plate gives it.
    const val MIN_CONTRAST = 2.0

    // The backing to draw under the pane, at the opacity found, or null for
    // none. front, back: the layers as they are drawn (back already cleared of
    // its backing; null where a layer isn't drawn). pane: the pane's body as
    // drawn on nothing (paneColor).
    fun plate(front: IntArray?, back: IntArray?, backing: Int, pane: Int): Int? {
        val art = artLuminance(front, back) ?: return null
        val goal = minOf(MIN_CONTRAST, worstContrast(art, backing, pane, STEPS))
        val step = (0..STEPS).first { it == STEPS || worstContrast(art, backing, pane, it) >= goal }
        return step.takeIf { it > 0 }?.let { (it * OPAQUE / STEPS shl ALPHA_SHIFT) or (backing and RGB) }
    }

    // As plate, on the pane painter draws for glass; null with no backing.
    fun plate(painter: GlassPainter, glass: PaneGlass, front: IntArray?, back: IntArray?, backing: Int?): Int? =
        backing?.let { plate(front, back, it, paneColor(painter, glass)) }

    // The pane's body (GlassPainter.drawPane) on a clear pixel, read back.
    private fun paneColor(painter: GlassPainter, glass: PaneGlass): Int {
        val bitmap = createBitmap(1, 1)
        painter.drawPane(Canvas(bitmap), glass, 1, 1)
        val color = bitmap[0, 0]
        bitmap.recycle()
        return color
    }

    // The art's mean relative luminance, each pixel at its opacity, the front
    // over the back; null for no art.
    private fun artLuminance(front: IntArray?, back: IntArray?): Double? {
        val size = front?.size ?: back?.size ?: return null
        var sum = 0.0
        var weight = 0.0
        for (index in 0 until size) {
            val pixel = pick(front?.get(index) ?: 0, back?.get(index) ?: 0) ?: continue
            sum += ContrastRatio.luminance(pixel) * alpha(pixel)
            weight += alpha(pixel)
        }
        return if (weight == 0.0) null else sum / weight
    }

    // What shows of a pixel: the front where it is solid, else the back.
    private fun pick(front: Int, back: Int): Int? = when {
        alpha(front) >= SOLID -> front
        alpha(back) >= SOLID -> back
        else -> null
    }

    // The lesser of the art's contrast on black and on white, with the
    // backing under the pane at step twentieths of its opacity.
    private fun worstContrast(art: Double, backing: Int, pane: Int, step: Int): Double {
        val plate = (step * OPAQUE / STEPS shl ALPHA_SHIFT) or (backing and RGB)
        val onBlack = ContrastRatio.between(art, seen(BLACK, plate, pane))
        return minOf(onBlack, ContrastRatio.between(art, seen(WHITE, plate, pane)))
    }

    // The luminance behind the art: what lies behind, the plate over it, the
    // pane over both.
    private fun seen(behind: Int, plate: Int, pane: Int): Double =
        ContrastRatio.luminance(ContrastRatio.over(pane, ContrastRatio.over(plate, behind)))

    // The plate's opacity is tried in twentieths.
    private const val STEPS = 20
    private const val SOLID = 128
    private const val OPAQUE = 255
    private const val ALPHA_SHIFT = 24
    private const val RGB = 0xFFFFFF
    private const val BLACK = 0xFF000000.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
}
