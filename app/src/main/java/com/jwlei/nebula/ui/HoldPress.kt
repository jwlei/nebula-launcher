package com.jwlei.nebula.ui

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.LinearLayout

// Nebula: a view's long press at the time set for it (HoldDelay). Android has
// one time for the whole phone, which an app can't change for its views, so
// this times the press beside it: `fire` runs the view's own long press, and
// while it waits Android's is turned down (`waiting`), which leaves the press
// a tap. With no time set it does nothing and Android's stands.
class HoldPress(private val view: View) {

    private val slop = ViewConfiguration.get(view.context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f

    // The time isn't up yet: a long press now is Android's own.
    var waiting = false
        private set

    // The press has been a long press: the rest of it is no tap or swipe.
    var held = false
        private set

    private val fire = Runnable {
        waiting = false
        if (view.isAttachedToWindow && view.performLongClick(downX, downY)) {
            letGo()
            held = true
        }
    }

    // Ahead of the view's own handling. True when the event is not for it.
    fun onTouch(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> press(event)
            // As Android has it: only a finger off the view calls it off.
            MotionEvent.ACTION_MOVE -> if (!isOver(event.x, event.y)) stop()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> stop()
        }
        return held
    }

    fun stop() {
        waiting = false
        view.removeCallbacks(fire)
    }

    private fun press(event: MotionEvent) {
        stop()
        held = false
        if (!HoldDelay.own || !view.isLongClickable) return
        downX = event.x
        downY = event.y
        waiting = true
        view.postDelayed(fire, HoldDelay.menuMs)
    }

    private fun isOver(x: Float, y: Float): Boolean =
        x >= -slop && y >= -slop && x < view.width + slop && y < view.height + slop

    // Android still has the press down: without this its lift was a tap.
    private fun letGo() {
        val now = android.os.SystemClock.uptimeMillis()
        val cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, downX, downY, 0)
        view.onTouchEvent(cancel)
        cancel.recycle()
    }
}

// A view whose long press is timed by a HoldPress of its own.
interface HoldTimed {
    val holdPress: HoldPress
}

// For a view of Android's with no touch listener of its own. The
// click stays View's own.
@android.annotation.SuppressLint("ClickableViewAccessibility")
fun View.setOnHoldListener(onHold: (View) -> Unit) {
    val press = HoldPress(this)
    setOnTouchListener { _, event -> press.onTouch(event) }
    setOnLongClickListener {
        if (!press.waiting) onHold(it)
        !press.waiting
    }
}

// A row or cell for an app, whose touch listener is its gestures'.
open class HoldLinearLayout(context: Context) : LinearLayout(context), HoldTimed {

    // By lazy: LinearLayout's constructor may ask before it is there.
    override val holdPress by lazy { HoldPress(this) }

    // The click stays View's own.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = holdPress.onTouch(event) || super.onTouchEvent(event)

    override fun performLongClick(): Boolean = !holdPress.waiting && super.performLongClick()

    override fun cancelLongPress() {
        super.cancelLongPress()
        holdPress.stop()
    }
}
