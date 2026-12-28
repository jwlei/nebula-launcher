package com.supernova.launcher.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import kotlin.math.abs

// Nebula: the favorites row at the foot of the app drawer's list
// (TopRowPlace.BOTTOM), over the drawer dock when a tab has one. In the
// Horizontal pages it is in the first page instead (PageHolder). Like that dock
// (DrawerDockRow) it lies over the list's foot and takes no room in the sheet,
// so the list keeps one height on every tab and pads its end by space instead.
// The rows themselves are the ones the list's header holds with Position at the
// top (DrawerTopRows), put in here.
//
// It belongs to the list's start, as that header does: scrolled away from it
// (FootRest) the row fades out and the list has all of the height, and back
// there it comes in again.
//
// A tab swipe moves them with their tab: own is the showing tab's, peek the
// one coming in. Each stands over its own tab's dock (Edges.under).
// DrawerController fills, places and hides them.
internal class DrawerFootRow(
    private val context: Context,
    own: DrawerTopRows,
    peek: DrawerTopRows,
    // What a drag that starts on the rows does, as one on the list: the pull
    // that closes the drawer, the swipe to another tab and the scroll.
    private val gestures: Gestures
) {
    // on: the list the listeners were made for.
    class Gestures(val on: RecyclerView, val listeners: () -> List<RecyclerView.OnItemTouchListener>)

    // Where a tab's rows stand, in px: the side padding of its list, and what
    // lies under them (a dock, the navigation bar).
    data class Edges(val left: Int = 0, val right: Int = 0, val under: Int = 0)

    private val ownSide = Side(own)
    private val peekSide = Side(peek).apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    val view: FrameLayout = Overlay(context).apply {
        visibility = View.GONE
        clipChildren = false
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP)
        listOf(ownSide, peekSide).forEach {
            it.visibility = View.GONE
            addView(it, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
        }
        addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> notifySpace() }
    }

    // The room the list leaves at its end for the showing tab's rows, 0 with
    // none or while they are away.
    val space: Int get() = ownSide.space

    // Whether that tab has them, at its list's start.
    val on: Boolean get() = ownSide.on

    // How far up from its foot the list is hidden, over what lies under the
    // rows (dockCover, 0 for no dock): less and less as they fade.
    fun cover(dockCover: Int): Int =
        if (on) dockCover + ((ownSide.cover - dockCover) * (1f - gone)).toInt() else dockCover

    // How far the rows are from showing, 0 to 1.
    val gone: Float get() = fade.at
    private val fade = StepFade { gone ->
        // Ahead of the list's rows, which come out from under them.
        ownSide.alpha = (1f - gone * FADE_AHEAD).coerceAtLeast(0f)
        ownSide.translationY = gone * context.dp(FADE_DOWN_DP)
        refresh()
        onFaded?.invoke()
    }

    // The same for the tab coming in.
    val peekSpace: Int get() = peekSide.space
    val peekCover: Int get() = peekSide.cover

    // Told when space changes, so the list pads its end to match, and at each
    // step of a fade, for the list's cut.
    var onSpaceChanged: (() -> Unit)? = null
    var onFaded: (() -> Unit)? = null
    private var lastSpace = 0

    // The showing tab's rows, bound or fitted anew; the header has them when
    // they aren't shown here. True when they came or went.
    fun show(visible: Boolean): Boolean {
        val changed = visible != ownSide.on
        if (visible) ownSide.rows.putIn(ownSide, at = 1, upward = true)
        ownSide.on = visible
        refresh()
        return changed
    }

    // Whether the rows are away, the list having left its start.
    val away: Boolean get() = ownSide.away

    // The list left its start or came back to it: over durationMs, at once
    // with 0. The list has the rows' room from the first frame.
    fun leave(away: Boolean, durationMs: Long) {
        if (away == ownSide.away && durationMs > 0L) return
        ownSide.away = away
        // A slide of the tab's own (slideIn) gives way.
        ownSide.animate().cancel()
        fade.to(if (away) 1f else 0f, if (ownSide.on) durationMs else 0L)
    }

    // peek: the rows of the tab coming in.
    fun place(edges: Edges, peek: Boolean = false) = (if (peek) peekSide else ownSide).place(edges)

    fun showPeek(visible: Boolean) {
        if (visible) peekSide.rows.putIn(peekSide, at = 1, upward = true)
        peekSide.on = visible
        refresh()
    }

    // A swipe at offset px, the next tab a page over on the other side.
    fun follow(offset: Float, pageWidth: Int) {
        ownSide.translationX = offset
        peekSide.translationX = offset + if (offset < 0) pageWidth else -pageWidth
    }

    // In place again: the swipe landed or went back.
    fun settle() {
        ownSide.translationX = 0f
        if (peekSide.on) showPeek(false)
    }

    // A tab picked: its rows slide in from that side and fade up, with the
    // list, as its dock's do.
    fun slideIn(direction: Int, fraction: Float, durationMs: Long) {
        if (!ownSide.isVisible || ownSide.width == 0) return
        ownSide.animate().cancel()
        ownSide.translationX = direction * ownSide.width * fraction
        ownSide.alpha = 0f
        ownSide.animate().setDuration(durationMs).setInterpolator(Motion.OUT).translationX(0f).alpha(1f).start()
    }

    // Measured here rather than at the next layout, so the list's padding is
    // right in the frame the rows come, as the dock's is.
    fun refresh() {
        ownSide.isVisible = ownSide.on && gone < 1f
        peekSide.isVisible = peekSide.on
        view.isVisible = ownSide.isVisible || peekSide.isVisible
        val parent = view.parent as? View
        val width = if (parent == null) 0 else parent.width - parent.paddingLeft - parent.paddingRight
        if (width > 0) listOf(ownSide, peekSide).filter { it.on }.forEach {
            it.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
        }
        notifySpace()
    }

    private fun notifySpace() {
        if (space == lastSpace) return
        lastSpace = space
        onSpaceChanged?.invoke()
    }

    // One tab's: the rule, then the rows. It holds the presses between its
    // icons, which would reach the list under it, but for those beside them,
    // where the list's letters or scrollbar are.
    @SuppressLint("ViewConstructor")
    private inner class Side(val rows: DrawerTopRows) : LinearLayout(context) {
        private val rule = View(context).apply { setBackgroundResource(R.drawable.bg_drawer_divider) }
        private var under = 0
        private var taker: RecyclerView.OnItemTouchListener? = null
        private val scroll = ScrollFrom(this, gestures.on)

        // Whether the tab has rows, and whether its list has left its start.
        var on = false
        var away = false

        val space: Int get() = if (on && !away) measuredHeight else 0
        val cover: Int get() = if (on) measuredHeight + under else 0

        init {
            orientation = VERTICAL
            isClickable = true
            clipChildren = false
            val size = LayoutParams(context.dp(RULE_WIDTH_DP), context.dp(RULE_HEIGHT_DP))
            size.gravity = Gravity.CENTER_HORIZONTAL
            size.topMargin = context.dp(RULE_OVER_DP)
            size.bottomMargin = context.dp(RULE_UNDER_DP)
            addView(rule, size)
        }

        fun place(edges: Edges) {
            under = edges.under
            if (paddingLeft != edges.left || paddingRight != edges.right) setPadding(edges.left, 0, edges.right, 0)
            val at = layoutParams as ViewGroup.MarginLayoutParams
            if (at.bottomMargin == edges.under) return
            at.bottomMargin = edges.under
            layoutParams = at
        }

        // A tap and a long press stay the icons' own: each listener takes the
        // gesture only past its slop, and a held icon's menu keeps its parents
        // out (LiveDragController).
        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            if (ev.actionMasked == MotionEvent.ACTION_DOWN) taker = null
            if (scroll.starts(ev)) return true
            taker = taker ?: gestures.listeners().firstOrNull { it.onInterceptTouchEvent(gestures.on, ev) }
            return taker != null
        }

        // No click of its own. A press between the icons comes here at once,
        // with no child to intercept it from.
        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            val beside = event.x < paddingLeft || event.x >= width - paddingRight
            if (event.actionMasked == MotionEvent.ACTION_DOWN && beside) return false
            val taking = taker
            when {
                scroll.on -> scroll.follow(event)
                taking != null -> taking.onTouchEvent(gestures.on, event)
                else -> onInterceptTouchEvent(event)
            }
            return true
        }
    }

    // Takes no room in the sheet's column: it pulls its top up by its own
    // height, over the end of the list above it (as DrawerDockRow's).
    private class Overlay(context: Context) : FrameLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            (layoutParams as? ViewGroup.MarginLayoutParams)?.let { it.topMargin = -measuredHeight }
        }
    }

    internal companion object {
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

        // The rule the rows have under them at the top (DrawerSortBars).
        private const val RULE_WIDTH_DP = 72
        private const val RULE_HEIGHT_DP = 2
        private const val RULE_OVER_DP = 6
        private const val RULE_UNDER_DP = 2
        const val RULE_DP = RULE_OVER_DP + RULE_HEIGHT_DP + RULE_UNDER_DP

        // How far down the rows go as they fade, and how much sooner than that
        // they are out of sight.
        private const val FADE_AHEAD = 1.7f
        private const val FADE_DOWN_DP = 12
    }
}

// How tall one row is there.
internal fun DrawerTopRows.heightAtFoot(context: Context): Int = lonePx + context.dp(DrawerFootRow.RULE_DP)

// at: from 0 to 1. step: told of it, at once and at each frame of a fade.
private class StepFade(private val step: (Float) -> Unit) {
    var at = 0f
        private set
    private var running: ValueAnimator? = null

    // At once with 0.
    fun to(end: Float, durationMs: Long) {
        running?.cancel()
        running = null
        if (durationMs == 0L) return set(end)
        // The first frame, so what follows from the start of it needn't wait.
        set(at)
        running = ValueAnimator.ofFloat(at, end).apply {
            duration = durationMs
            interpolator = Motion.OUT
            addUpdateListener { set(it.animatedValue as Float) }
            start()
        }
    }

    private fun set(to: Float) {
        at = to
        step(to)
    }
}

// A drag up from the rows, which scrolls the list they lie over: the list gets
// it from where the finger was put down, as if nothing were over it.
private class ScrollFrom(private val rows: View, private val list: RecyclerView) {
    private val slop = ViewConfiguration.get(rows.context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f

    // Whether the list has the finger.
    var on = false
        private set

    fun starts(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            on = false
            downX = ev.rawX
            downY = ev.rawY
        }
        val up = downY - ev.rawY
        val moved = ev.actionMasked == MotionEvent.ACTION_MOVE && up > slop && up > abs(ev.rawX - downX)
        if (on || !moved) return on
        on = true
        val down = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_DOWN }
        give(down, downX, downY)
        return true
    }

    fun follow(ev: MotionEvent) {
        give(MotionEvent.obtain(ev), ev.rawX, ev.rawY)
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) on = false
    }

    // The rows move as they fade, so the place is taken from the screen.
    private fun give(event: MotionEvent, rawX: Float, rawY: Float) {
        val at = IntArray(2).also(list::getLocationOnScreen)
        event.setLocation(rawX - at[0], rawY - at[1])
        list.onTouchEvent(event)
        event.recycle()
    }
}
