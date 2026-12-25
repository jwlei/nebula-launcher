package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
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

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (!short) return
        val room = ((getChildAt(0)?.measuredHeight ?: 0) * SHORT_SHARE).toInt()
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(room, MeasureSpec.EXACTLY))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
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
        return taken || ev.actionMasked == MotionEvent.ACTION_DOWN && look?.let { isCut(it, ev.y) } == true
    }

    private fun isCut(look: MenuHintLook, y: Float): Boolean {
        val hidden = hidden()
        return y < paint.edge(look, hidden.above).cut || y > height - paint.edge(look, hidden.below).cut
    }

    private companion object {
        const val SHORT_SHARE = 0.6f
    }
}
