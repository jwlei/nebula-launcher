package com.supernova.launcher.ui.settings.color

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.SeekBar
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.ui.dp

// Nebula: one of the picker's bars, a pill with a knob: Hue runs round the
// colour wheel, Opacity from clear to the colour over a checkerboard.
// Its value is a fraction, 0-1; a drag reports as it goes (done = false)
// and once more as it ends. A screen reader moves it a step at a time.
class ColorBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    enum class Kind { HUE, OPACITY }

    var kind = Kind.HUE
        set(value) {
            field = value
            shaded = false
            invalidate()
        }

    var fraction = 0f
        private set

    // Opacity: the colour faded across the bar, solid.
    var color = Color.RED
        set(value) {
            if (field == value) return
            field = value
            shaded = false
            invalidate()
        }

    // How far a screen reader's step moves it, and what it says.
    var step = DEFAULT_STEP
    var describe: (Float) -> CharSequence = { "${Math.round(it * PERCENT)}%" }

    var onChange: ((fraction: Float, done: Boolean) -> Unit)? = null

    private val knob = context.dp(KNOB_DP) / 2f
    private val track = RectF()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val board by lazy { Checker.paint(context) }
    private val knobFill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val knobRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(RING_DP).toFloat()
        color = Color.WHITE
    }
    private val knobShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(1).toFloat()
        color = SHADE
    }
    private var shaded = false

    fun show(fraction: Float) {
        this.fraction = fraction.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val half = context.dp(TRACK_DP) / 2f
        track.set(knob, h / 2f - half, w - knob, h / 2f + half)
        shaded = false
    }

    override fun onDraw(canvas: Canvas) {
        if (!shaded) shade()
        val round = track.height() / 2
        if (kind == Kind.OPACITY) canvas.drawRoundRect(track, round, round, board)
        canvas.drawRoundRect(track, round, round, fill)
        val x = track.left + fraction * track.width()
        val y = track.centerY()
        if (kind == Kind.OPACITY) canvas.drawCircle(x, y, knob, board)
        knobFill.color = knobColor()
        canvas.drawCircle(x, y, knob, knobFill)
        canvas.drawCircle(x, y, knob - knobRing.strokeWidth / 2, knobRing)
        canvas.drawCircle(x, y, knob, knobShade)
    }

    private fun knobColor(): Int = when (kind) {
        Kind.HUE -> Color.HSVToColor(floatArrayOf(fraction * FULL_HUE, 1f, 1f))
        Kind.OPACITY -> ColorUtils.setAlphaComponent(color, Math.round(fraction * ALPHA_MAX))
    }

    private fun shade() {
        fill.shader = when (kind) {
            Kind.HUE -> LinearGradient(
                track.left, 0f, track.right, 0f,
                IntArray(HUE_STOPS) { Color.HSVToColor(floatArrayOf(it * FULL_HUE / (HUE_STOPS - 1), 1f, 1f)) },
                null, Shader.TileMode.CLAMP
            )
            Kind.OPACITY -> LinearGradient(
                track.left, 0f, track.right, 0f, color and RGB, color or OPAQUE, Shader.TileMode.CLAMP
            )
        }
        shaded = true
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled || track.isEmpty) return false
        val handled = when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // A bottom sheet or a scroller would take the drag otherwise.
                parent?.requestDisallowInterceptTouchEvent(true)
                moveTo(event.x, done = false)
                true
            }
            MotionEvent.ACTION_MOVE -> {
                moveTo(event.x, done = false)
                true
            }
            MotionEvent.ACTION_UP -> {
                moveTo(event.x, done = true)
                true
            }
            MotionEvent.ACTION_CANCEL -> {
                onChange?.invoke(fraction, true)
                true
            }
            else -> false
        }
        return handled || super.onTouchEvent(event)
    }

    private fun moveTo(x: Float, done: Boolean) {
        show((x - track.left) / track.width())
        onChange?.invoke(fraction, done)
    }

    // Read and moved as a slider.
    override fun getAccessibilityClassName(): CharSequence = SeekBar::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(
            AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT, 0f, 1f, fraction
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            info.stateDescription = describe(fraction)
        }
        if (fraction > 0f) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
        if (fraction < 1f) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        val delta = when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> step
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> -step
            else -> return super.performAccessibilityAction(action, arguments)
        }
        show(fraction + delta)
        onChange?.invoke(fraction, true)
        return true
    }

    private companion object {
        // Nebula: a slim track with a smaller knob; the view stays taller
        // than both, for the finger.
        const val KNOB_DP = 22
        const val TRACK_DP = 12
        const val RING_DP = 2
        const val SHADE = 0x40000000
        const val HUE_STOPS = 7
        const val FULL_HUE = 360f
        const val DEFAULT_STEP = 0.01f
        const val PERCENT = 100
        const val ALPHA_MAX = 255
        const val RGB = 0x00FFFFFF
        const val OPAQUE = 0xFF000000.toInt()
    }
}
