package com.supernova.launcher.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.graphics.Outline
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.ViewTreeObserver
import androidx.core.animation.doOnEnd
import com.supernova.launcher.databinding.ViewSearchOverlayBinding
import com.supernova.launcher.ui.SearchBarGrowth.Box
import kotlin.math.roundToInt

// Nebula: a floating search window that grows out of the home screen's search
// bar and closes back into it (SearchWindowAnimation.BAR): the bar tapped
// becomes the window's field, and the window opens out from round it. The
// window is laid out in its place from the first frame, takes touches and
// typing there, and is only cut to the part that shows and moved so that its
// field starts on the bar (SearchBarGrowth).
//
// shift: how far down the keyboard's ride holds the window now
// (SearchWindowRide), which this adds to. The bar's place is fixed and the
// window's own is read each frame, so the two motions run into one.
internal class SearchBarGrow(private val ui: ViewSearchOverlayBinding, private val shift: () -> Float) {

    private val card: View = ui.root
    private val pill: View = ui.searchPill

    // The bar the window opened from, for the way back; null once it has
    // opened another way.
    var opener: View? = null
        private set

    // The bar while the window moves out of it or in, its place in the
    // window's parent, and how far the window is out, 0 to 1.
    private var moving: View? = null
    private var start = Box(0f, 0f, 0f, 0f)
    private var at = 0f
    private var motion: ValueAnimator? = null

    // The bar's opacity as it was, and as last set here: changed since,
    // someone else has it.
    private var ownAlpha = 1f
    private var barAlpha = 1f
    private var barCorner = 0f

    private val visible = object : ViewOutlineProvider() {
        var box = Box(0f, 0f, 0f, 0f)
        var corner = 0f

        // The background's own outline first, for its alpha: a see-through
        // window casts a fainter shadow.
        override fun getOutline(view: View, outline: Outline) {
            view.background?.getOutline(outline)
            val alpha = outline.alpha
            outline.setRoundRect(
                box.left.roundToInt(), box.top.roundToInt(), box.right.roundToInt(), box.bottom.roundToInt(), corner
            )
            outline.alpha = alpha
        }
    }

    // Before every frame while it moves: the keyboard lifts the window, and
    // results that come in lay it out again.
    private val follow = ViewTreeObserver.OnPreDrawListener {
        if (moving != null) place()
        true
    }

    init {
        card.watchTreeWhileInWindow(
            add = { addOnPreDrawListener(follow) },
            remove = { removeOnPreDrawListener(follow) }
        )
    }

    // Whether the window can grow out of this bar: one in sight, at the end
    // of the screen the window has its field on (up: at the foot).
    fun fits(bar: View, up: Boolean): Boolean {
        val parent = card.parent as? View ?: return false
        return bar.isAttachedToWindow && bar.isShown && bar.width > 0 &&
            SearchBarGrowth.fits(bar.placeIn(parent), parent.width, parent.height, up)
    }

    // corner: the bar's, in px.
    fun open(bar: View, corner: Float, ms: Long) {
        // Tapped again on the way back into it: out from where it is.
        if (moving !== bar) {
            stop()
            at = 0f
        }
        PressScale.release(bar)
        card.animate().cancel()
        card.alpha = 1f
        card.scaleX = 1f
        card.scaleY = 1f
        opener = bar
        barCorner = corner
        move(bar, 1f, ms) {}
    }

    // Back into the bar it opened from. False where it opened another way, or
    // that bar has gone from sight since; the window is then whole, for the
    // other motion to take out.
    fun close(up: Boolean, ms: Long, gone: () -> Unit): Boolean {
        val bar = opener?.takeIf { ms > 0L && fits(it, up) }
        if (bar == null) {
            stop()
            return false
        }
        if (moving == null) at = 1f
        move(bar, 0f, ms, gone)
        return true
    }

    // Cut short where it is, everything as it was: the window whole and the
    // bar in sight.
    fun stop() {
        motion.also { motion = null }?.cancel()
        release()
        opener = null
    }

    // The screen has turned under it: where it was going, at once.
    fun finish() {
        motion?.end()
    }

    private fun move(bar: View, to: Float, ms: Long, arrived: () -> Unit) {
        motion.also { motion = null }?.cancel()
        start = bar.placeIn(card.parent as View)
        if (moving == null) {
            ownAlpha = bar.alpha
            barAlpha = ownAlpha
        }
        moving = bar
        card.outlineProvider = visible
        motion = ValueAnimator.ofFloat(at, to).apply {
            duration = ms
            interpolator = Motion.OUT
            addUpdateListener {
                at = it.animatedValue as Float
                card.invalidate()
            }
            doOnEnd {
                if (motion === it) {
                    motion = null
                    release()
                    arrived()
                }
            }
            start()
        }
    }

    private fun place() {
        if (card.width <= 0 || card.height <= 0 || pill.height <= 0) return
        val rides = shift()
        val window = Box(
            card.left.toFloat(), card.top + rides, card.right.toFloat(), card.bottom + rides
        )
        val frame = SearchBarGrowth.at(at, start, window, field())
        card.translationY = rides + frame.lift
        // Set, not laid out: the next layout has its own place for it.
        pill.left = frame.fieldLeft.roundToInt()
        pill.right = frame.fieldRight.roundToInt()
        visible.box = frame.visible
        visible.corner = barCorner + (card.dp(SearchWindowLook.RADIUS_DP) - barCorner) * at
        card.invalidateOutline()
        ui.searchResults.alpha = frame.results
        fadeBar(frame.bar)
    }

    // The field where the window lays it out.
    private fun field(): Box {
        val gaps = pill.layoutParams as ViewGroup.MarginLayoutParams
        return Box(
            (card.paddingLeft + gaps.leftMargin).toFloat(), pill.top.toFloat(),
            (card.width - card.paddingRight - gaps.rightMargin).toFloat(), pill.bottom.toFloat()
        )
    }

    private fun fadeBar(share: Float) {
        val bar = moving ?: return
        if (bar.alpha != barAlpha) return
        bar.alpha = ownAlpha * share
        barAlpha = bar.alpha
    }

    private fun release() {
        if (moving == null) return
        fadeBar(1f)
        moving = null
        card.outlineProvider = ViewOutlineProvider.BACKGROUND
        card.translationY = shift()
        if (card.width > 0) {
            val field = field()
            pill.left = field.left.roundToInt()
            pill.right = field.right.roundToInt()
        }
        ui.searchResults.alpha = 1f
    }
}

// Touches here do nothing of their own while asked, and a tap calls onTap.
@SuppressLint("ClickableViewAccessibility")
internal fun View.onTapWhile(asked: () -> Boolean, onTap: () -> Unit) = setOnTouchListener { _, event ->
    val takes = asked()
    if (takes && event.actionMasked == MotionEvent.ACTION_UP) onTap()
    takes
}

private fun View.placeIn(parent: View): Box {
    val spot = IntArray(2)
    parent.getLocationInWindow(spot)
    val parentX = spot[0]
    val parentY = spot[1]
    getLocationInWindow(spot)
    val left = (spot[0] - parentX).toFloat()
    val top = (spot[1] - parentY).toFloat()
    return Box(left, top, left + width, top + height)
}

// The arithmetic of it, in px, for tests.
internal object SearchBarGrowth {
    const val OPEN_MS = 220L
    const val CLOSE_MS = 160L

    // The results come in over this part of the way, and the bar is back in
    // sight, behind the window, over the rest of it.
    private const val RESULTS_FROM = 0.4f
    private const val RESULTS_TO = 0.8f

    // A place on the screen. Not a RectF, for tests.
    data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val middleX: Float get() = (left + right) / 2f
        val middleY: Float get() = (top + bottom) / 2f
    }

    // lift: how far the window is moved down (up below 0). The rest in the
    // window's own px: the part of it that shows, and its field's sides.
    // results, bar: their opacity.
    data class Frame(
        val lift: Float,
        val visible: Box,
        val fieldLeft: Float,
        val fieldRight: Float,
        val results: Float,
        val bar: Float
    )

    // The bar and the window's field at the same end of the screen: a field
    // that came from the other end would cross all of it.
    fun fits(bar: Box, width: Int, height: Int, up: Boolean): Boolean {
        val inSight = bar.middleX > 0f && bar.middleX < width && bar.middleY > 0f && bar.middleY < height
        return inSight && (bar.middleY > height / 2f) == up
    }

    // at: 0 on the bar, 1 in its place. bar and window in the screen's px;
    // field where the window lays it out, in the window's own.
    fun at(at: Float, bar: Box, window: Box, field: Box): Frame {
        val lift = (bar.middleY - (window.top + field.middleY)) * (1f - at)
        val top = window.top + lift
        return Frame(
            lift = lift,
            visible = Box(
                (mix(bar.left, window.left, at) - window.left).coerceAtLeast(0f),
                mix(bar.top, window.top, at) - top,
                (mix(bar.right, window.right, at) - window.left).coerceAtMost(window.right - window.left),
                mix(bar.bottom, window.bottom, at) - top
            ),
            fieldLeft = mix(bar.left - window.left, field.left, at),
            fieldRight = mix(bar.right - window.left, field.right, at),
            results = part(at, RESULTS_FROM, RESULTS_TO),
            bar = part(at, RESULTS_TO, 1f)
        )
    }

    private fun mix(from: Float, to: Float, at: Float): Float = from + (to - from) * at

    private fun part(at: Float, from: Float, to: Float): Float = ((at - from) / (to - from)).coerceIn(0f, 1f)
}
