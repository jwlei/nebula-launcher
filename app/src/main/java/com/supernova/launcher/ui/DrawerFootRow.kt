package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R

// Nebula: the favorites row at the foot of the app drawer (TopRowPlace.BOTTOM),
// over the drawer dock when a tab has one. Like that dock (DrawerDockRow) it
// lies over the list's foot and takes no room in the sheet, so the list keeps
// one height on every tab and pads its end by space instead; that makes it the
// same in all three drawer styles. The rows themselves are the ones the list's
// header holds with Position at the top (DrawerTopRows), put in here.
//
// A tab swipe moves them with their tab: own is the showing tab's, peek the
// one coming in. Each stands over its own tab's dock (Edges.under).
// DrawerController fills, places and hides them.
internal class DrawerFootRow(
    private val context: Context,
    own: DrawerTopRows,
    peek: DrawerTopRows,
    // What a drag that starts on the rows does, as one on the list: the pull
    // that closes the drawer and the swipe to another tab.
    private val gestures: Gestures
) {
    // on: the list the listeners were made for.
    class Gestures(val on: RecyclerView, val listeners: () -> List<RecyclerView.OnItemTouchListener>)

    // Where a tab's rows stand, in px: the side padding of its list, what lies
    // under them (a dock, the navigation bar), and whether the short rule that
    // parts them from the list shows.
    data class Edges(val left: Int = 0, val right: Int = 0, val under: Int = 0, val ruled: Boolean = true)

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
    // none, and how far up from the list's foot they reach.
    val space: Int get() = ownSide.space
    val cover: Int get() = ownSide.cover

    // How tall one row is here.
    fun heightOfOne(rows: DrawerTopRows): Int = rows.lonePx + context.dp(RULE_DP)

    // The same for the tab coming in.
    val peekSpace: Int get() = peekSide.space
    val peekCover: Int get() = peekSide.cover

    // Told when space changes, so the list pads its end to match.
    var onSpaceChanged: (() -> Unit)? = null
    private var lastSpace = 0

    // The showing tab's rows, bound or fitted anew; the header has them when
    // they aren't shown here. True when they came or went.
    fun show(visible: Boolean): Boolean {
        val changed = visible != ownSide.isVisible
        if (visible) ownSide.rows.putIn(ownSide, at = 1, upward = true)
        ownSide.visibility = if (visible) View.VISIBLE else View.GONE
        refresh()
        return changed
    }

    fun place(edges: Edges) = ownSide.place(edges)

    fun showPeek(visible: Boolean) {
        if (visible) peekSide.rows.putIn(peekSide, at = 1, upward = true)
        peekSide.visibility = if (visible) View.VISIBLE else View.GONE
        refresh()
    }

    fun placePeek(edges: Edges) = peekSide.place(edges)

    // A swipe at offset px, the next tab a page over on the other side.
    fun follow(offset: Float, pageWidth: Int) {
        ownSide.translationX = offset
        peekSide.translationX = offset + if (offset < 0) pageWidth else -pageWidth
    }

    // In place again: the swipe landed or went back.
    fun settle() {
        ownSide.translationX = 0f
        if (peekSide.isVisible) showPeek(false)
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
        view.visibility = if (ownSide.isVisible || peekSide.isVisible) View.VISIBLE else View.GONE
        val parent = view.parent as? View
        val width = if (parent == null) 0 else parent.width - parent.paddingLeft - parent.paddingRight
        if (width > 0) listOf(ownSide, peekSide).filter { it.isVisible }.forEach {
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
    // icons, which would reach the list under it.
    @SuppressLint("ViewConstructor")
    private inner class Side(val rows: DrawerTopRows) : LinearLayout(context) {
        private val rule = View(context).apply { setBackgroundResource(R.drawable.bg_drawer_divider) }
        private var under = 0
        private var taker: RecyclerView.OnItemTouchListener? = null

        val space: Int get() = if (isVisible) measuredHeight else 0
        val cover: Int get() = space.let { if (it == 0) 0 else it + under }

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
            if (rule.isVisible != edges.ruled) {
                rule.isVisible = edges.ruled
                refresh()
            }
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
            taker = taker ?: gestures.listeners().firstOrNull { it.onInterceptTouchEvent(gestures.on, ev) }
            return taker != null
        }

        // No click of its own. A press between the icons comes here at once,
        // with no child to intercept it from.
        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            val taking = taker
            if (taking != null) taking.onTouchEvent(gestures.on, event) else onInterceptTouchEvent(event)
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

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

        // The rule the rows have under them at the top (DrawerSortBars).
        const val RULE_WIDTH_DP = 72
        const val RULE_HEIGHT_DP = 2
        const val RULE_OVER_DP = 6
        const val RULE_UNDER_DP = 2
        const val RULE_DP = RULE_OVER_DP + RULE_HEIGHT_DP + RULE_UNDER_DP
    }
}
