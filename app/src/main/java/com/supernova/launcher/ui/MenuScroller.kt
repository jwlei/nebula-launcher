package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
import android.widget.LinearLayout
import android.widget.ScrollView

// Nebula: the long-press menu's rows, which scroll when there are more than
// it has room for, and the hint that says so (MenuHintLook).
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class MenuScroller(context: Context, wear: MenuHintPaint.Wear, speed: Float) : ScrollView(context) {

    // Null for no hint: it then draws as any ScrollView.
    var look: MenuHintLook? = null
        set(value) {
            field = value
            follow()
        }

    // A settings preview's: the scrollbar stays.
    var still: Boolean = false
        set(value) {
            field = value
            follow()
        }

    // A settings preview's too: less room than its rows take, for the hint.
    var short: Boolean = false

    // Room round the rows for the pills' shadows, outside the menu's own edge.
    var rimPx: Int = 0

    // The menu's arrow to what it was opened from: whether it is on the top
    // edge, and where along it. Null for none.
    var pointer: Pair<Boolean, Float>? = null

    // A fold opened or closed: to its rows, or back to where the menu stood.
    val folds = FoldGlide(this, speed)

    private val paint = MenuHintPaint(this, wear)
    private val bar = ScrollbarFade(this, held = { false }, durationMs = { (Motion.SHORT_MS * speed).toLong() })

    init {
        isVerticalScrollBarEnabled = false
    }

    private fun follow() {
        bar.hides = look == MenuHintLook.SCROLLBAR && !still
        invalidate()
    }

    private fun hidden() = MenuHintMath.hidden(scrollY, height, getChildAt(0)?.height ?: 0)

    override fun draw(canvas: Canvas) {
        val look = look
        val hidden = hidden()
        if (look == null || !hidden.any) {
            super.draw(canvas)
            return
        }
        paint.rows(canvas, look, hidden) { super.draw(canvas) }
        if (look.arrow) paint.arrows(canvas, look, hidden)
        if (look == MenuHintLook.SCROLLBAR) paint.bar(canvas, hidden, bar.shade)
    }

    // How much of that room it is to take, once measured: all of it, but for
    // the Cut row look.
    fun fit(room: Int): Int {
        val rows = (getChildAt(0) as? LinearLayout)?.takeIf { look == MenuHintLook.CUT_ROW } ?: return room
        val least = (LEAST_DP * resources.displayMetrics.density).toInt()
        val scrolled = folds.target(room) ?: scrollY
        // The menu's own foot is above the room for the pills' shadows.
        return rimPx + MenuCutRow.height(
            MenuCutRow.rows(rows), rows.measuredHeight - rimPx, room - rimPx, scrolled, least
        )
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (!short) return
        val room = ((getChildAt(0)?.measuredHeight ?: 0) * SHORT_SHARE).toInt()
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(fit(room), MeasureSpec.EXACTLY))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        folds.laidOut()
        // As the menu opens, and as a fold in it makes it longer.
        if (hidden().any) bar.used()
        invalidate()
    }

    override fun onScrollChanged(left: Int, top: Int, oldLeft: Int, oldTop: Int) {
        super.onScrollChanged(left, top, oldLeft, oldTop)
        bar.used()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        bar.rest()
    }

    // How near an edge a row that takes the focus may stay (a screen reader's,
    // a keyboard's): past the hint, or it would be faded or cut there.
    override fun getVerticalFadingEdgeLength(): Int =
        look?.let { paint.reach(it).toInt() } ?: super.getVerticalFadingEdgeLength()

    // Where the rows are cut a press is the menu's, to scroll it by: the row
    // hidden there must not open.
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        val taken = super.onInterceptTouchEvent(ev)
        val pressed = look.takeIf { ev.actionMasked == MotionEvent.ACTION_DOWN }
        return taken || pressed != null && paint.cuts(pressed, hidden(), ev.y)
    }

    private companion object {
        const val SHORT_SHARE = 0.6f

        // The Cut row look keeps a row and a half.
        const val LEAST_DP = 64f
    }
}
