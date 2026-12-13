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
// (BackdropDrawable), or it would rub out what is behind it too.
data class EdgeFade(private val widthPx: Float, private val sides: BorderSides) {

    private class Band(val area: RectF, val shader: Shader)

    private val paint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
    private val builtFor = RectF()
    private var builtCorner = -1f
    private var bands: List<Band> = emptyList()

    // corner: the radius of the surface's corners, which the fade follows.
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
        val reach = reach(widthPx, shortest)
        val round = if (sides == BorderSides.ALL) corner.coerceIn(reach, shortest / 2) else 0f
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
        private const val STEPS = 8
        private const val OPAQUE = 255
        private const val ALPHA_SHIFT = 24
        // The middle third stays whole, however thin the surface.
        private const val MOST = 3

        private val INWARDS = IntArray(STEPS + 1) {
            (erased(it / STEPS.toFloat()) * OPAQUE).roundToInt() shl ALPHA_SHIFT
        }

        // How far in the fade runs, on a surface this many pixels across.
        fun reach(widthPx: Float, shortest: Float): Float = widthPx.coerceIn(0f, shortest / MOST)

        // How much is rubbed out, `along` the way in from the edge (0 to 1):
        // all of it, easing to nothing at both ends so neither shows.
        fun erased(along: Float): Float {
            val t = along.coerceIn(0f, 1f)
            return 1f - t * t * (EASE - 2 * t)
        }

        private const val EASE = 3f
    }
}
