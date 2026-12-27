package com.supernova.launcher.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.animation.AnimationUtils
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

// Nebula: the one frame that shows what the drop will do (DropOutcome), over
// the page's items. White on the cells the item will take, also when those
// aren't the ones under the finger; a ring in the accent round an icon it
// makes a folder with; dashed and red where the page has no room. It slides
// from one target to the next. With it go the lines the item is in line with
// (GuideLines); its sides are green where the room beside them is even.
class DropFrameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : DragGridView(context, attrs) {

    enum class Look { LANDS, JOINS, REFUSED }

    // The frame at one target, in this view's pixels; a ring is as round as
    // it is wide. filled: not round an item that stands there already.
    data class Mark(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val radius: Float,
        val look: Look,
        val filled: Boolean = true
    )

    // How long each change takes; 0 for at once.
    data class Timing(val slideMs: Long, val fadeMs: Long, val guideMs: Long, val pulseMs: Long)

    private val dash = DashPathEffect(floatArrayOf(DASH_ON_DP * density, DASH_OFF_DP * density), 0f)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val casing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(CASING_ALPHA, 0, 0, 0)
    }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    // The theme's accent (AccentTheme), set by whoever shows the grid.
    var accent: Int = Color.WHITE

    private var layout: GridLayout? = null
    private var mark: Mark? = null
    private var hints = LandingHints()
    private val guideLines = GuideLines(density)
    private var pulseStart = 0L
    private var timing = Timing(0L, 0L, 0L, 0L)

    // The frame as drawn, mid-slide while slideAnimator runs.
    private val at = RectF()
    private var atRadius = 0f
    private val from = RectF()
    private var fromRadius = 0f
    private var slideAnimator: ValueAnimator? = null

    // mark: null for no frame. It slides there, or stands there at once when
    // none was shown.
    fun show(layout: GridLayout, mark: Mark?, hints: LandingHints, timing: Timing) {
        this.timing = timing
        if (hints != this.hints) take(hints)
        val moved = mark != this.mark || layout != this.layout
        if (moved || !showing) {
            val before = this.mark.takeIf { showing }
            this.layout = layout
            this.mark = mark
            if (mark == null) slideAnimator?.cancel() else moveTo(mark, if (before == null) 0L else timing.slideMs)
            invalidate()
        }
        appear(timing.fadeMs)
    }

    // The frame beats once as the room comes out even.
    private fun take(next: LandingHints) {
        val now = AnimationUtils.currentAnimationTimeMillis()
        guideLines.show(next, now)
        val locksAcross = next.evenAcross && !hints.evenAcross
        val locksDown = next.evenDown && !hints.evenDown
        if (locksAcross || locksDown) pulseStart = now
        hints = next
        invalidate()
    }

    override fun clear() {
        slideAnimator?.cancel()
        mark = null
        take(LandingHints())
        super.clear()
    }

    private fun moveTo(to: Mark, slideMs: Long) {
        slideAnimator?.cancel()
        if (slideMs <= 0L) {
            slid(to, 1f)
            return
        }
        from.set(at)
        fromRadius = atRadius
        slideAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = slideMs
            interpolator = Motion.MOVE
            addUpdateListener { slid(to, it.animatedValue as Float) }
            start()
        }
    }

    private fun slid(to: Mark, t: Float) {
        at.set(
            lerp(from.left, to.left, t), lerp(from.top, to.top, t),
            lerp(from.right, to.right, t), lerp(from.bottom, to.bottom, t)
        )
        atRadius = lerp(fromRadius, to.radius, t)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val mark = mark ?: return
        val now = AnimationUtils.currentAnimationTimeMillis()
        val fading = layout?.let { guideLines.draw(canvas, it, accent, now, timing.guideMs) } ?: false
        val pulse = GuideLines.partOf(now - pulseStart, timing.pulseMs)
        drawFrame(canvas, mark, PULSE_DP * sin(PI.toFloat() * pulse))
        if (hints.evenAcross != hints.evenDown) drawEvenSides(canvas)
        if (fading || pulse < 1f) postInvalidateOnAnimation()
    }

    // The two straight sides with even room beside them, over the white.
    private fun drawEvenSides(canvas: Canvas) {
        edge.color = GuideLines.EVEN_COLOR
        val corner = min(atRadius, min(at.width(), at.height()) / 2f)
        if (hints.evenAcross) {
            canvas.drawLine(at.left, at.top + corner, at.left, at.bottom - corner, edge)
            canvas.drawLine(at.right, at.top + corner, at.right, at.bottom - corner, edge)
        } else {
            canvas.drawLine(at.left + corner, at.top, at.right - corner, at.top, edge)
            canvas.drawLine(at.left + corner, at.bottom, at.right - corner, at.bottom, edge)
        }
    }

    private fun drawFrame(canvas: Canvas, mark: Mark, widerDp: Float) {
        val tint = when (mark.look) {
            Look.LANDS -> if (hints.evenAcross && hints.evenDown) GuideLines.EVEN_COLOR else Color.WHITE
            Look.JOINS -> accent
            Look.REFUSED -> REFUSED_COLOR
        }
        val fillAlpha = when (mark.look) {
            Look.LANDS -> LANDS_FILL
            Look.JOINS -> JOINS_FILL
            Look.REFUSED -> REFUSED_FILL
        }
        val width = ((if (mark.look == Look.JOINS) RING_DP else EDGE_DP) + widerDp) * density
        edge.color = tint
        edge.strokeWidth = width
        casing.strokeWidth = width + CASING_DP * density
        val dashes = dash.takeIf { mark.look == Look.REFUSED }
        edge.pathEffect = dashes
        casing.pathEffect = dashes
        if (mark.filled) {
            fill.color = ColorUtils.setAlphaComponent(if (mark.look == Look.LANDS) Color.WHITE else tint, fillAlpha)
            canvas.drawRoundRect(at, atRadius, atRadius, fill)
        }
        canvas.drawRoundRect(at, atRadius, atRadius, casing)
        canvas.drawRoundRect(at, atRadius, atRadius, edge)
    }

    private companion object {
        const val EDGE_DP = 2f

        // How much wider the edge gets as the room comes out even.
        const val PULSE_DP = 1f
        const val RING_DP = 3f
        // Black under the edge, 1dp past it on each side.
        const val CASING_DP = 2f
        const val CASING_ALPHA = 61 // 0.24
        const val LANDS_FILL = 51 // 0.20
        const val JOINS_FILL = 56 // 0.22
        const val REFUSED_FILL = 36 // 0.14
        const val REFUSED_COLOR = 0xFFFF6B5E.toInt()
        const val DASH_ON_DP = 6f
        const val DASH_OFF_DP = 4f

        // Exact at both ends.
        fun lerp(from: Float, to: Float, t: Float): Float = if (t == 1f) to else from + (to - from) * t
    }
}
