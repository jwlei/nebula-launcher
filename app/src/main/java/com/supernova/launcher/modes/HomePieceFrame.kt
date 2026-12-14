package com.supernova.launcher.modes

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import com.supernova.launcher.ui.dp
import kotlin.math.hypot

// Nebula: what each piece of a launcher mode is drawn in. Held where the
// piece has nothing of its own to hold, it opens its menu and lifts for a
// drag, as a widget does.
@SuppressLint("ViewConstructor") // Only ever made in code.
open class HomePieceFrame(context: Context) : FrameLayout(context) {

    var onHold: (View) -> Unit = {}
    protected open val holdMs: Long = ViewConfiguration.getLongPressTimeout().toLong()

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var held = false
    private val hold = Runnable {
        held = true
        cancelChildren()
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onHold(this)
    }

    init {
        // A letter swells past its column, a tile's shadow past its piece.
        clipChildren = false
        clipToPadding = false
    }

    // Whether a press there is the piece's, and not on an app.
    protected open fun holdsAt(x: Float, y: Float): Boolean = true

    // Every event, as a child may keep the stream from onInterceptTouchEvent.
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val ends = ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL
        when {
            ev.actionMasked == MotionEvent.ACTION_DOWN -> {
                held = false
                downX = ev.x
                downY = ev.y
                if (holdsAt(ev.x, ev.y)) postDelayed(hold, holdMs)
            }
            ends || ev.pointerCount > 1 || hypot(ev.x - downX, ev.y - downY) > slop -> removeCallbacks(hold)
        }
        // Once held, the rest of the press is the menu's or the drag's.
        if (held) return true
        return super.dispatchTouchEvent(ev) || ev.actionMasked == MotionEvent.ACTION_DOWN
    }

    private fun cancelChildren() {
        val now = android.os.SystemClock.uptimeMillis()
        val cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, downX, downY, 0)
        super.dispatchTouchEvent(cancel)
        cancel.recycle()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hold)
        super.onDetachedFromWindow()
    }

    protected fun plateOf(color: Int, radiusDp: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp)
    }
}
