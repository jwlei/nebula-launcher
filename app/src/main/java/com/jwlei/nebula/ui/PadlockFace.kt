package com.jwlei.nebula.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withScale
import kotlin.math.roundToInt

// Nebula: how a PadlockButton is drawn: a round plate with the padlock, a ring
// that fills round it and a glow past it, each as far along as PadlockMotion
// has it.
internal class PadlockFace {

    enum class Part {
        // How far it is pushed in under the finger.
        PUSH,

        // How far the hold has come.
        FILL,

        // How far the shackle is open, or a little past it.
        SHACKLE,

        // How far the glow has faded, once it is open.
        GLOW
    }

    private val glyph = PadlockGlyph(0)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private var plate = Color.DKGRAY
    private var ink = Color.WHITE
    private val along = FloatArray(Part.entries.size)

    operator fun get(part: Part): Float = along[part.ordinal]

    operator fun set(part: Part, to: Float) {
        along[part.ordinal] = to
        // It gives a little before it opens.
        glyph.open = maxOf(this[Part.SHACKLE], STRAIN * this[Part.FILL])
    }

    fun wear(plate: Int, ink: Int) {
        this.plate = plate
        this.ink = ink
        glyph.ink(ink)
    }

    fun shut() = Part.entries.forEach { this[it] = 0f }

    fun draw(canvas: Canvas, width: Int) {
        val middle = width / 2f
        // The glow's room is the view's own, round the plate.
        val room = width * GLOW_PART
        val edge = middle - room
        drawGlow(canvas, middle, edge, room)
        val scale = 1f - SINKS * this[Part.PUSH]
        canvas.withScale(scale, scale, middle, middle) {
            paint.color = plate
            drawCircle(middle, middle, edge, paint)
            paint.color = faded(ink, SHADE * this@PadlockFace[Part.PUSH].coerceIn(0f, 1f))
            drawCircle(middle, middle, edge, paint)
            drawRing(this, middle, edge)
            val half = (edge * GLYPH_PART).roundToInt()
            val at = middle.roundToInt()
            glyph.setBounds(at - half, at - half, at + half, at + half)
            glyph.draw(this)
        }
    }

    // Wider as the hold goes on.
    private fun drawGlow(canvas: Canvas, middle: Float, edge: Float, room: Float) {
        val filled = this[Part.FILL]
        val strength = filled * (1f - this[Part.GLOW])
        if (strength <= 0f) return
        paint.color = faded(ink, GLOW_STRENGTH * strength)
        canvas.drawCircle(middle, middle, edge + room * filled, paint)
    }

    private fun drawRing(canvas: Canvas, middle: Float, edge: Float) {
        line.strokeWidth = edge * RING_PART
        val r = edge - line.strokeWidth
        line.color = faded(ink, RING_FAINT)
        canvas.drawCircle(middle, middle, r, line)
        if (this[Part.FILL] <= 0f) return
        line.color = ink
        canvas.drawArc(middle - r, middle - r, middle + r, middle + r, TOP, ROUND * this[Part.FILL], false, line)
    }

    private fun faded(color: Int, by: Float): Int =
        ColorUtils.setAlphaComponent(color, (Color.alpha(color) * by).roundToInt())

    private companion object {
        const val STRAIN = 0.14f

        // Parts of the view's width, or of the plate's radius.
        const val GLOW_PART = 0.1f
        const val GLYPH_PART = 0.44f
        const val RING_PART = 0.085f

        const val SINKS = 0.07f
        const val SHADE = 0.1f
        const val GLOW_STRENGTH = 0.22f
        const val RING_FAINT = 0.24f
        const val ROUND = 360f
        const val TOP = -90f
    }
}
