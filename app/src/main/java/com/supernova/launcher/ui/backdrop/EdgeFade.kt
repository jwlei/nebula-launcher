package com.supernova.launcher.ui.backdrop

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.supernova.launcher.ui.theme.BorderSides
import kotlin.math.roundToInt

// Nebula: the Faded blur border (BorderType.FADE). It rubs out what a
// surface has drawn, blur and colour alike, more and more towards its
// edges, so the blurred wallpaper turns into the sharp one behind it with
// no line between them. Drawn in a layer of the surface's own
// (BackdropDrawable), or it would rub out what is behind it too. share: how
// much of the way in it runs, 1 for all of it.
data class EdgeFade(
    private val widthPx: Float,
    private val sides: BorderSides,
    private val share: Float = 1f
) {

    // The same fade run shorter, for a lighter blur under the surface's own:
    // the wallpaper blurs a little before it blurs in full, so neither the
    // blur nor the colour has a visible start.
    val light: EdgeFade by lazy(LazyThreadSafetyMode.NONE) { copy(share = LIGHT_SHARE) }

    // How far past the surface's edge it starts, where there is room.
    val outset: Float get() = widthPx * OUTSET_SHARE

    // area with that room, on the sides that fade.
    fun grow(area: RectF) {
        if (sides.left) area.left -= outset
        if (sides.top) area.top -= outset
        if (sides.right) area.right += outset
        if (sides.bottom) area.bottom += outset
    }

    private class Band(val area: RectF, val shader: Shader)

    private val paint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
    private val builtFor = RectF()
    private var builtCorner = -1f
    private var bands: List<Band> = emptyList()

    // corner: the radius set for the surface, which what the fade leaves
    // whole has (round).
    fun erase(canvas: Canvas, area: RectF, corner: Float) {
        if (area.isEmpty) return
        if (area != builtFor || corner != builtCorner) {
            builtFor.set(area)
            builtCorner = corner
            bands = build(RectF(area), corner)
        }
        bands.forEach {
            paint.shader = it.shader
            canvas.drawRect(it.area, paint)
        }
    }

    // All round, the sides stop where the corners start, and each corner
    // is a quarter of a ring; along some sides only, each runs its length.
    private fun build(area: RectF, corner: Float): List<Band> {
        val shortest = minOf(area.width(), area.height())
        val round = if (sides == BorderSides.ALL) round(corner, widthPx, shortest) else 0f
        val reach = share * when (sides) {
            BorderSides.ALL -> reach(widthPx, shortest, opposite = true)
            BorderSides.LEFT_RIGHT -> reach(widthPx, area.width(), opposite = true)
            else -> reach(widthPx, area.height(), opposite = sides.top && sides.bottom)
        }
        val left = area.left + round
        val right = area.right - round
        val top = area.top + round
        val bottom = area.bottom - round
        return buildList {
            if (sides.top) add(Band(RectF(left, area.top, right, area.top + reach), down(area.top, reach)))
            if (sides.bottom) add(Band(RectF(left, area.bottom - reach, right, area.bottom), down(area.bottom, -reach)))
            if (sides.left) add(Band(RectF(area.left, top, area.left + reach, bottom), across(area.left, reach)))
            if (sides.right) add(Band(RectF(area.right - reach, top, area.right, bottom), across(area.right, -reach)))
            if (round > 0f) {
                add(Band(RectF(area.left, area.top, left, top), ring(left, top, round, reach)))
                add(Band(RectF(right, area.top, area.right, top), ring(right, top, round, reach)))
                add(Band(RectF(area.left, bottom, left, area.bottom), ring(left, bottom, round, reach)))
                add(Band(RectF(right, bottom, area.right, area.bottom), ring(right, bottom, round, reach)))
            }
        }
    }

    private fun down(from: Float, by: Float) =
        LinearGradient(0f, from, 0f, from + by, INWARDS, null, Shader.TileMode.CLAMP)

    private fun across(from: Float, by: Float) =
        LinearGradient(from, 0f, from + by, 0f, INWARDS, null, Shader.TileMode.CLAMP)

    // Nothing rubbed out up to the fade's start, all of it at the curve.
    private fun ring(x: Float, y: Float, round: Float, reach: Float): Shader {
        val stops = FloatArray(STEPS + 1) { (round - reach + reach * it / STEPS) / round }
        return RadialGradient(x, y, round, INWARDS.reversedArray(), stops, Shader.TileMode.CLAMP)
    }

    companion object {
        private const val STEPS = 16
        private const val OPAQUE = 255
        private const val ALPHA_SHIFT = 24
        // However thin the surface, something of it stays whole: a strip
        // down the middle of two fades, more behind a single one.
        private const val MOST_EACH = 0.45f
        private const val MOST_ALONE = 0.8f
        private const val LIGHT_SHARE = 0.6f
        private const val OUTSET_SHARE = 0.25f

        private val INWARDS = IntArray(STEPS + 1) {
            (erased(it / STEPS.toFloat()) * OPAQUE).roundToInt() shl ALPHA_SHIFT
        }

        // How far in the fade runs, on a surface this many pixels across;
        // opposite: another comes to meet it from the other side.
        fun reach(widthPx: Float, across: Float, opposite: Boolean): Float =
            widthPx.coerceIn(0f, across * if (opposite) MOST_EACH else MOST_ALONE)

        // The radius of the fade's outer edge, on a surface this many pixels
        // at its shortest: its inner edge, where nothing is rubbed out, is
        // that much less the fade, and so has the corner that was set.
        fun round(corner: Float, widthPx: Float, shortest: Float): Float =
            (corner + reach(widthPx, shortest, opposite = true)).coerceAtMost(shortest / 2)

        // How much is rubbed out, `along` the way in from the edge (0 to 1):
        // all of it, easing to nothing at both ends so neither shows.
        fun erased(along: Float): Float {
            val t = along.coerceIn(0f, 1f)
            return 1f - t * t * (EASE - 2 * t)
        }

        private const val EASE = 3f
    }
}
