package com.supernova.launcher.ui.settings.color

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.view.ViewCompat
import com.supernova.launcher.ui.dp

// Nebula: the picker's square, for one hue: saturation from left to right,
// brightness from top to bottom, and a knob at the colour picked. A drag
// reports as it goes (done = false) and once more as it ends.
class ColorPlaneView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var hue = 0f
        set(value) {
            if (field == value) return
            field = value
            shaded = false
            invalidate()
        }
    var saturation = 0f
        private set
    var brightness = 0f
        private set

    var onChange: ((saturation: Float, brightness: Float, done: Boolean) -> Unit)? = null

    private val radius = context.dp(RADIUS_DP).toFloat()
    private val knob = context.dp(KNOB_DP) / 2f
    private val plane = RectF()
    private val across = Paint(Paint.ANTI_ALIAS_FLAG)
    private val down = Paint(Paint.ANTI_ALIAS_FLAG)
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

    init {
        // Nebula: a screen reader moves the knob a step at a time (PlaneStep);
        // before, the square was read but could not be set.
        PlaneStep.entries.forEach { step ->
            ViewCompat.addAccessibilityAction(this, context.getString(step.label)) { _, _ ->
                show(step.saturation(saturation), step.brightness(brightness))
                onChange?.invoke(saturation, brightness, true)
                true
            }
        }
    }

    fun show(saturation: Float, brightness: Float) {
        this.saturation = saturation.coerceIn(0f, 1f)
        this.brightness = brightness.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        // The knob may stand over the edge, so the square keeps clear of it.
        plane.set(knob, knob, w - knob, h - knob)
        shaded = false
    }

    override fun onDraw(canvas: Canvas) {
        if (!shaded) shade()
        canvas.drawRoundRect(plane, radius, radius, across)
        canvas.drawRoundRect(plane, radius, radius, down)
        val x = plane.left + saturation * plane.width()
        val y = plane.top + (1 - brightness) * plane.height()
        knobFill.color = Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
        canvas.drawCircle(x, y, knob, knobFill)
        canvas.drawCircle(x, y, knob - knobRing.strokeWidth / 2, knobRing)
        canvas.drawCircle(x, y, knob, knobShade)
    }

    private fun shade() {
        across.shader = LinearGradient(
            plane.left, 0f, plane.right, 0f,
            Color.WHITE, Color.HSVToColor(floatArrayOf(hue, 1f, 1f)), Shader.TileMode.CLAMP
        )
        down.shader = LinearGradient(
            0f, plane.top, 0f, plane.bottom, Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP
        )
        shaded = true
    }

    // A screen reader hears what it holds (the panel sets its state) and
    // steps it with the actions above; the hex field sets a colour exactly.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled || plane.isEmpty) return false
        val handled = when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // A bottom sheet or a scroller would take the drag otherwise.
                parent?.requestDisallowInterceptTouchEvent(true)
                moveTo(event, done = false)
                true
            }
            MotionEvent.ACTION_MOVE -> {
                moveTo(event, done = false)
                true
            }
            MotionEvent.ACTION_UP -> {
                moveTo(event, done = true)
                true
            }
            MotionEvent.ACTION_CANCEL -> {
                onChange?.invoke(saturation, brightness, true)
                true
            }
            else -> false
        }
        return handled || super.onTouchEvent(event)
    }

    private fun moveTo(event: MotionEvent, done: Boolean) {
        show(
            (event.x - plane.left) / plane.width(),
            1 - (event.y - plane.top) / plane.height()
        )
        onChange?.invoke(saturation, brightness, done)
    }

    private companion object {
        const val RADIUS_DP = 20
        const val KNOB_DP = 30
        const val RING_DP = 3
        const val SHADE = 0x40000000
    }
}
