package com.jwlei.nebula.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.jwlei.nebula.R
import com.jwlei.nebula.data.StackStyle
import com.jwlei.nebula.widget.NebulaWidgetHostView
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.graphics.withClip
import androidx.core.view.ViewCompat
import androidx.core.view.isInvisible
import kotlin.math.abs
import kotlin.math.sign

// Which widget a sideways swipe goes to. dx: the finger's travel, right positive.
internal object StackSwipe {

    // A swipe left brings the next one, as a page turn does. Round and round.
    fun neighbour(shown: Int, count: Int, dx: Float): Int = (shown + if (dx < 0f) 1 else -1).mod(count)

    // Far enough, or fast enough that way; a flick back leaves it. A third is
    // enough: at half, a slow swipe over most of a widget sprang back. One
    // brought back past its start stays too, by the way it setOut (SwipeTurn).
    fun turns(dx: Float, velocity: Float, setOut: Float, width: Int, fling: Int): Boolean =
        SwipeTurn.side(dx, if (abs(velocity) >= fling) velocity else 0f, setOut, width / FAR_PART) != 0

    // Where the one showing is now that the same pages are in another order;
    // null when that isn't what changed.
    fun <T> followed(was: List<T>, now: List<T>, shown: Int): Int? {
        val reordered = was != now && was.size == now.size && was.toSet() == now.toSet()
        return if (reordered) now.indexOf(was[shown]) else null
    }

    private const val FAR_PART = 3f
}

// Nebula: the widgets of a stack (WidgetStacks), one showing, the others a
// swipe away, sideways or up and down as its StackStyle says. The swipe is
// the stack's from its start: it loops, so there is no end at which the page
// would turn. Everything is drawn inside its own box.
// A view's touch, drawing and window overrides make up most of its functions.
@Suppress("TooManyFunctions")
@SuppressLint("ViewConstructor")
class WidgetStackView(context: Context, private val onShown: (Int) -> Unit) : FrameLayout(context) {

    var pages: List<View> = emptyList()
        private set
    private var shown = 0
    private val slop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val fling = ViewConfiguration.get(context).scaledMinimumFlingVelocity * FLING_TIMES
    private val dots = StackDots(this)
    private var settling: ValueAnimator? = null
    // Nebula: only while a finger is down; a tracker is pooled, so it goes
    // back with the gesture's end (dropVelocity).
    private var velocity: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var offset = 0f
    private var style = StackStyle()
    private val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val panelRect = RectF()
    private var panelRadius = 0f
    val vertical: Boolean get() = style.vertical

    // Turned on by itself while in view, never under a finger.
    private val autoTurn = Runnable { turnByItself() }

    // Animations.factor, read at each turn: 0 and a turn lands at once.
    var speed: () -> Float = { 1f }

    init {
        setWillNotDraw(false)
        // A screen reader has no swipe to give the stack: the other widgets are
        // among the stack's actions ("Widget stack, 2 of 3").
        ViewCompat.addAccessibilityAction(this, context.getString(R.string.stack_next)) { _, _ -> turnBy(NEXT) }
        ViewCompat.addAccessibilityAction(this, context.getString(R.string.stack_previous)) { _, _ -> turnBy(-NEXT) }
        // A stop of its own: with no tap to take it was read as part of
        // the page, and its actions were out of reach.
        ViewCompat.setScreenReaderFocusable(this, true)
    }

    // As a swipe that way would turn it. dx: NEXT for the next one.
    private fun turnBy(dx: Float): Boolean {
        if (!idle || pages.size < 2) return false
        removeCallbacks(autoTurn)
        offset = dx
        finish(turn = true)
        scheduleAutoTurn()
        return true
    }

    private fun describe() {
        contentDescription =
            if (pages.size > 1) context.getString(R.string.stack_position, shown + 1, pages.size) else null
    }

    // Its look and layout. panelColor: the widgets' panel colour, drawn at
    // the style's alpha; cornerPx: the widgets' corner radius.
    fun apply(next: StackStyle, panelColor: Int, cornerPx: Float) {
        style = next
        val inset = dp(next.paddingDp)
        setPadding(inset, inset, inset, inset)
        panelPaint.color = panelColor
        panelPaint.alpha = next.backgroundAlpha * ALPHA_MAX / StackStyle.MAX_ALPHA
        panelRadius = cornerPx
        place(0f)
        scheduleAutoTurn()
    }

    // Whose the stream is has been settled; swiping: the stack's.
    private var decided = false
    private var swiping = false
    // The way the swipe set out: below 0 left, or up.
    private var setOut = 0f

    // index: the one to show, asked for once a turn under way has ended. Read
    // before that it is the one turned from, and the stack sprang back to it.
    fun show(views: List<View>, index: () -> Int) {
        settling?.end()
        if (views != pages) {
            removeAllViews()
            views.forEach { view ->
                (view.parent as? ViewGroup)?.removeView(view)
                addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            }
            pages = views
        }
        shown = index().coerceIn(0, pages.lastIndex)
        place(0f)
        describe()
    }

    // Nebula: an icon of the open folder showing is being moved about: the
    // stack doesn't turn away from under it.
    var still = false
        set(value) {
            field = value
            scheduleAutoTurn()
        }

    // A long press took the stream: what follows is a drag, not a swipe.
    fun onHeld() {
        decided = true
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> onDown(ev)
            MotionEvent.ACTION_MOVE -> {
                track(ev)
                if (!decided) decide(ev)
            }
            MotionEvent.ACTION_POINTER_DOWN -> decided = true
            // The widget under the finger kept the gesture to its end.
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dropVelocity()
        }
        return swiping
    }

    private fun track(ev: MotionEvent) {
        (velocity ?: VelocityTracker.obtain().also { velocity = it }).addMovement(ev)
    }

    private fun dropVelocity() {
        velocity?.recycle()
        velocity = null
    }

    private fun onDown(ev: MotionEvent) {
        removeCallbacks(autoTurn)
        settling?.end()
        downX = ev.x
        downY = ev.y
        decided = false
        swiping = false
        dropVelocity()
        track(ev)
        // The pager would take a sideways move at its own slop, before this
        // view is asked. A stack of one has nothing to turn to: its swipes
        // are the page's, as a plain widget's are.
        if (turns) parent?.requestDisallowInterceptTouchEvent(true)
    }

    val turns: Boolean get() = pages.size > 1

    private fun decide(ev: MotionEvent) {
        val vertical = PageSwipeGuard.isVerticalSwipe(ev.x - downX, ev.y - downY, slop) ?: return
        decided = true
        // An open folder that moves sideways goes first, to its last page.
        val inside = !vertical && insideTurns(ev.x - downX)
        if (turns && vertical == this.vertical && !inside) {
            swiping = true
            setOut = sign(if (vertical) ev.y - downY else ev.x - downX)
            // From here, so the widget doesn't jump by the slop.
            downX = ev.x
            downY = ev.y
        } else if (!inside) {
            parent?.requestDisallowInterceptTouchEvent(false)
        }
    }

    // Whether the open folder showing has a page that way. The swipe is then
    // kept for it: given back, a fast one is the home pages' before the
    // folder has seen it go far enough.
    private fun insideTurns(dx: Float): Boolean =
        (pages.getOrNull(shown) as? NebulaWidgetHostView)?.hosted?.turns(dx) == true

    // Nebula: auto-turn takes up again when a gesture ends, however it ends:
    // a tap the widget under the finger kept, or a swipe the drawer or the
    // pager took away, never reaches onTouchEvent's lift.
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val handled = super.dispatchTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            scheduleAutoTurn()
        }
        return handled
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        track(ev)
        if (swiping) {
            val span = span().toFloat()
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    val travel = if (vertical) ev.y - downY else ev.x - downX
                    place(travel.coerceIn(-span, span))
                }
                MotionEvent.ACTION_UP -> {
                    val tracker = velocity?.apply { computeCurrentVelocity(MS_PER_S) }
                    val speed = (if (vertical) tracker?.yVelocity else tracker?.xVelocity) ?: 0f
                    finish(turn = StackSwipe.turns(offset, speed, setOut, span.toInt(), fling))
                }
                MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> finish(turn = false)
            }
        }
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            dropVelocity()
            scheduleAutoTurn()
        }
        return true
    }

    // The distance a page travels: the box inside the padding, along the swipe.
    private fun span(): Int =
        if (vertical) height - paddingTop - paddingBottom else width - paddingLeft - paddingRight

    private fun scheduleAutoTurn() {
        removeCallbacks(autoTurn)
        // Nebula: not while the home screen is out of sight, where a turn
        // would only spend the battery.
        val visible = isAttachedToWindow && windowVisibility == View.VISIBLE && !still
        if (style.autoTurnSeconds > 0 && pages.size > 1 && visible) {
            postDelayed(autoTurn, style.autoTurnSeconds * MS_PER_S.toLong())
        }
    }

    private val idle: Boolean get() = !swiping && settling == null

    // Nebula: nor behind an open menu or another window: "Take this one out"
    // is about the widget that can be seen. Nor on a page beside the one in
    // view, nor behind the drawer.
    private fun turnByItself() {
        val seen = hasWindowFocus() && isSeen()
        if (idle && seen && pages.size > 1) {
            offset = NEXT
            finish(turn = true)
        }
        scheduleAutoTurn()
    }

    private fun finish(turn: Boolean) {
        swiping = false
        val next = if (turn) StackSwipe.neighbour(shown, pages.size, offset) else shown
        settling = ValueAnimator.ofFloat(offset, if (turn) sign(offset) * span() else 0f).apply {
            duration = (SETTLE_MS * speed()).toLong()
            interpolator = Motion.OUT
            addUpdateListener { place(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    settling = null
                    shown = next
                    place(0f)
                    describe()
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
        val span = span()
        pages.forEachIndexed { index, view ->
            view.isInvisible = index != shown && index != beside
            val at = if (index == shown) dx else dx - sign(dx) * span
            view.translationX = if (vertical) 0f else at
            view.translationY = if (vertical) at else 0f
        }
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        scheduleAutoTurn()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(autoTurn)
        settling?.end()
        dropVelocity()
        super.onDetachedFromWindow()
    }

    // Nebula: auto-turn stops while the home screen is hidden (scheduleAutoTurn).
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        scheduleAutoTurn()
    }

    override fun onDraw(canvas: Canvas) {
        if (panelPaint.alpha == 0) return
        panelRect.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(panelRect, panelRadius, panelRadius, panelPaint)
    }

    // The pages are cut at the edges of the room inside the padding, since the
    // page the stack sits on lets its children draw past theirs (a widget's
    // shadow, an icon's lift). The dots are drawn over that, in the stack's box.
    override fun dispatchDraw(canvas: Canvas) {
        canvas.withClip(paddingLeft, paddingTop, width - paddingRight, height - paddingBottom) {
            super.dispatchDraw(canvas)
        }
        when (style.indicator) {
            StackStyle.Indicator.DOTS -> dots.draw(canvas, pages.size, shown, top = false)
            StackStyle.Indicator.DOTS_TOP -> dots.draw(canvas, pages.size, shown, top = true)
            StackStyle.Indicator.NONE -> Unit
        }
    }

    private companion object {
        const val SETTLE_MS = 220L
        const val MS_PER_S = 1000
        const val FLING_TIMES = 4
        const val ALPHA_MAX = 255
        // The start of a swipe to the next widget: a hair to the left.
        const val NEXT = -1f
    }
}

// Which one it is, over the stack's foot: light with a dark edge, to show on
// any widget. Also in the preview of a widget's page (StackFrame).
internal class StackDots(private val view: View) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(canvas: Canvas, count: Int, shown: Int, top: Boolean) {
        if (count < 2) return
        val density = view.resources.displayMetrics.density
        val step = STEP_DP * density
        val y = if (top) FOOT_DP * density else view.height - FOOT_DP * density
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
