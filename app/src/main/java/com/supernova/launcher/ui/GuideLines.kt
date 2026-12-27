package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

// Nebula: what a landing is in line with (AlignmentGuides). evenAcross and
// evenDown: it has as much room on its left as on its right, or above as
// below (EvenRoom).
data class LandingHints(
    val guides: List<AlignmentGuides.Guide> = emptyList(),
    val evenAcross: Boolean = false,
    val evenDown: Boolean = false
)

// Nebula: the one beat a frame gives as the room beside the item comes out
// even: how much wider its line is, in dp, `ofMs` for the whole of it.
internal class EvenBeat {

    private var start = 0L
    private var hints = LandingHints()

    fun show(next: LandingHints, now: Long) {
        val locksAcross = next.evenAcross && !hints.evenAcross
        val locksDown = next.evenDown && !hints.evenDown
        if (locksAcross || locksDown) start = now
        hints = next
    }

    fun widerDp(now: Long, ofMs: Long): Float =
        WIDER_DP * sin(PI.toFloat() * GuideLines.partOf(now - start, ofMs))

    fun beating(now: Long, ofMs: Long): Boolean = GuideLines.partOf(now - start, ofMs) < 1f

    private companion object {
        const val WIDER_DP = 1f
    }
}

// Nebula: how those lines are drawn, for DropFrameView: a guide in the
// accent, dashed through a centre, from one dot to another; the page's middle
// from one edge of the screen to the other, in green where the room is even.
// Each over a wider casing (GridInk).
internal class GuideLines(private val density: Float) {

    private class Shown(val guide: AlignmentGuides.Guide, val since: Long)

    private val dash = DashPathEffect(floatArrayOf(DASH_ON_DP * density, DASH_OFF_DP * density), 0f)
    private val dot = GridDot(density)
    private val casing = stroke()
    private val line = stroke()
    private var casingColor = Color.BLACK
    private var shown: List<Shown> = emptyList()
    private var hints = LandingHints()

    private fun stroke() = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    // A guide that was up already doesn't fade in again.
    fun show(next: LandingHints, now: Long) {
        hints = next
        shown = next.guides.map { guide ->
            val before = shown.firstOrNull { it.guide.vertical == guide.vertical && it.guide.at == guide.at }
            Shown(guide, before?.since ?: now)
        }
    }

    // Whether a guide is still fading in, over `fadeMs`.
    fun draw(canvas: Canvas, grid: GridLayout, ink: GridInk, now: Long, fadeMs: Long): Boolean {
        casingColor = ink.casing
        dot.ink = ink
        drawEven(canvas, grid, ink.even)
        var fading = false
        for (i in shown.indices) {
            val part = partOf(now - shown[i].since, fadeMs)
            drawGuide(canvas, shown[i].guide, ink.accent, part)
            fading = fading || part < 1f
        }
        // Over every line, so that each ends in its dots.
        for (i in shown.indices) drawEnds(canvas, shown[i].guide, partOf(now - shown[i].since, fadeMs))
        return fading
    }

    private fun drawEven(canvas: Canvas, grid: GridLayout, tint: Int) {
        if (!hints.evenAcross && !hints.evenDown) return
        style(EVEN_DP, null, tint, 1f)
        if (hints.evenAcross) drawLine(canvas, true, (grid.left + grid.right) / 2f, grid.screen.top, grid.screen.bottom)
        if (hints.evenDown) drawLine(canvas, false, (grid.top + grid.bottom) / 2f, grid.screen.left, grid.screen.right)
    }

    private fun drawGuide(canvas: Canvas, guide: AlignmentGuides.Guide, accent: Int, part: Float) {
        style(GUIDE_DP, dash.takeIf { guide.centre }, ColorUtils.setAlphaComponent(accent, GUIDE_ALPHA), part)
        drawLine(canvas, guide.vertical, guide.at, guide.from, guide.to)
    }

    private fun drawEnds(canvas: Canvas, guide: AlignmentGuides.Guide, part: Float) {
        if (guide.wholePage) return
        for (end in floatArrayOf(guide.from, guide.to)) {
            val (x, y) = if (guide.vertical) guide.at to end else end to guide.at
            dot.draw(canvas, x, y, 1f, part)
        }
    }

    private fun style(widthDp: Float, dashes: DashPathEffect?, tint: Int, part: Float) {
        line.strokeWidth = widthDp * density
        casing.strokeWidth = (widthDp + CASING_DP) * density
        line.pathEffect = dashes
        casing.pathEffect = dashes
        line.color = tint
        line.alpha = (line.alpha * part).toInt()
        casing.color = casingColor
        casing.alpha = (CASING_ALPHA * part).toInt()
    }

    private fun drawLine(canvas: Canvas, vertical: Boolean, at: Float, from: Float, to: Float) {
        if (vertical) {
            canvas.drawLine(at, from, at, to, casing)
            canvas.drawLine(at, from, at, to, line)
        } else {
            canvas.drawLine(from, at, to, at, casing)
            canvas.drawLine(from, at, to, at, line)
        }
    }

    companion object {
        private const val EVEN_DP = 1.5f
        private const val GUIDE_DP = 1f
        private const val GUIDE_ALPHA = 230 // 0.9

        // The casing under a line, 1dp past it on each side.
        private const val CASING_DP = 2f
        private const val CASING_ALPHA = 115 // 0.45

        private const val DASH_ON_DP = 4f
        private const val DASH_OFF_DP = 3f

        // The straight sides of a frame with even room beside them, over its
        // own line, in `line`'s colour; all of it when it is even both ways.
        fun drawEvenSides(canvas: Canvas, at: RectF, radius: Float, hints: LandingHints, line: Paint) {
            val corner = min(radius, min(at.width(), at.height()) / 2f)
            if (hints.evenAcross && hints.evenDown) {
                canvas.drawRoundRect(at, corner, corner, line)
            } else if (hints.evenAcross) {
                canvas.drawLine(at.left, at.top + corner, at.left, at.bottom - corner, line)
                canvas.drawLine(at.right, at.top + corner, at.right, at.bottom - corner, line)
            } else if (hints.evenDown) {
                canvas.drawLine(at.left + corner, at.top, at.right - corner, at.top, line)
                canvas.drawLine(at.left + corner, at.bottom, at.right - corner, at.bottom, line)
            }
        }

        // How much of `ofMs` has passed; all of it when there is none.
        fun partOf(passedMs: Long, ofMs: Long): Float =
            if (ofMs <= 0L) 1f else (passedMs / ofMs.toFloat()).coerceIn(0f, 1f)
    }
}
