package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import androidx.core.view.isInvisible
import kotlin.math.abs
import kotlin.math.sign

// Which widget a sideways swipe goes to. dx: the finger's travel, right positive.
internal object StackSwipe {

    // A swipe left brings the next one, as a page turn does. Round and round.
    fun neighbour(shown: Int, count: Int, dx: Float): Int = (shown + if (dx < 0f) 1 else -1).mod(count)

    // Far enough, or fast enough that way; a flick back leaves it.
    fun turns(dx: Float, velocity: Float, width: Int, fling: Int): Boolean =
        if (abs(velocity) >= fling) sign(velocity) == sign(dx) else abs(dx) > width / 2f
}

// Nebula: the widgets of a stack (WidgetStacks), one showing, the others a
// sideways swipe away. The swipe is the stack's from its start: it loops, so
// there is no end at which the page would turn.
@SuppressLint("ViewConstructor")
class WidgetStackView(context: Context, private val onShown: (Int) -> Unit) : FrameLayout(context) {

    var pages: List<View> = emptyList()
        private set
    private var shown = 0
    private val slop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val fling = ViewConfiguration.get(context).scaledMinimumFlingVelocity * FLING_TIMES
    private val dots = StackDots(this)
    private var settling: ValueAnimator? = null
    private val velocity = VelocityTracker.obtain()
    private var downX = 0f
    private var downY = 0f
    private var offset = 0f

    // Whose the stream is has been settled; swiping: the stack's.
    private var decided = false
    private var swiping = false

    fun show(views: List<View>, index: Int) {
        settling?.end()
        if (views != pages) {
            removeAllViews()
            views.forEach { view ->
                (view.parent as? ViewGroup)?.removeView(view)
                addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            }
            pages = views
        }
        shown = index.coerceIn(0, pages.lastIndex)
        place(0f)
    }

    // A long press took the stream: what follows is a drag, not a swipe.
    fun onHeld() {
        decided = true
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> onDown(ev)
            MotionEvent.ACTION_MOVE -> {
                velocity.addMovement(ev)
                if (!decided) decide(ev)
            }
            MotionEvent.ACTION_POINTER_DOWN -> decided = true
        }
        return swiping
    }

    private fun onDown(ev: MotionEvent) {
        settling?.end()
        downX = ev.x
        downY = ev.y
        decided = false
        swiping = false
        velocity.clear()
        velocity.addMovement(ev)
        // The pager would take a sideways move at its own slop, before this
        // view is asked.
        parent?.requestDisallowInterceptTouchEvent(true)
    }

    private fun decide(ev: MotionEvent) {
        val vertical = PageSwipeGuard.isVerticalSwipe(ev.x - downX, ev.y - downY, slop) ?: return
        decided = true
        if (vertical) {
            parent?.requestDisallowInterceptTouchEvent(false)
        } else {
            swiping = true
            // From here, so the widget doesn't jump by the slop.
            downX = ev.x
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        velocity.addMovement(ev)
        if (swiping) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> place((ev.x - downX).coerceIn(-width.toFloat(), width.toFloat()))
                MotionEvent.ACTION_UP -> {
                    velocity.computeCurrentVelocity(MS_PER_S)
                    finish(turn = offset != 0f && StackSwipe.turns(offset, velocity.xVelocity, width, fling))
                }
                MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> finish(turn = false)
            }
        }
        return true
    }

    private fun finish(turn: Boolean) {
        swiping = false
        val next = if (turn) StackSwipe.neighbour(shown, pages.size, offset) else shown
        settling = ValueAnimator.ofFloat(offset, if (turn) sign(offset) * width else 0f).apply {
            duration = SETTLE_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { place(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    settling = null
                    shown = next
                    place(0f)
                    if (turn) onShown(next)
                }
            })
            start()
        }
    }

    // The one showing, moved by dx, and the one it uncovers beside it. The
    // others stay laid out, so they know their size before they are seen.
    private fun place(dx: Float) {
        offset = dx
        val beside = if (dx == 0f) shown else StackSwipe.neighbour(shown, pages.size, dx)
        pages.forEachIndexed { index, view ->
            view.isInvisible = index != shown && index != beside
            view.translationX = if (index == shown) dx else dx - sign(dx) * width
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        settling?.end()
        super.onDetachedFromWindow()
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        dots.draw(canvas, pages.size, shown)
    }

    private companion object {
        const val SETTLE_MS = 220L
        const val MS_PER_S = 1000
        const val FLING_TIMES = 4
    }
}

// Which one it is, over the stack's foot: light with a dark edge, to show on
// any widget.
private class StackDots(private val view: View) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(canvas: Canvas, count: Int, shown: Int) {
        val density = view.resources.displayMetrics.density
        val step = STEP_DP * density
        val y = view.height - FOOT_DP * density
        val left = (view.width - step * (count - 1)) / 2f
        repeat(count) { index ->
            val x = left + step * index
            paint.color = EDGE
            canvas.drawCircle(x, y, (RADIUS_DP + 1f) * density, paint)
            paint.color = if (index == shown) Color.WHITE else OTHER
            canvas.drawCircle(x, y, RADIUS_DP * density, paint)
        }
    }

    private companion object {
        const val RADIUS_DP = 2.5f
        const val STEP_DP = 10f
        const val FOOT_DP = 8f
        const val EDGE = 0x66000000
        const val OTHER = 0x80FFFFFF.toInt()
    }
}
