package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import androidx.core.graphics.withTranslation
import androidx.recyclerview.widget.RecyclerView

// Nebula: what an open folder's Scroll hint draws over its apps (FolderHint):
// the arrows, the scrollbar, and the dots of a folder that moves up and down.
// Laid over the list and kept as large as it is (a view that filled what the
// list is in made the card as large as the screen), since the list fades or
// cuts whatever it draws at its edges itself. The dots are drawn beside it.
// A Folder widget's marks are the same.
// dotsUnder: it also draws the dots of one that moves sideways, in the list's
// bottom padding; an open folder has its page dots for that.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class FolderHintMarks(
    context: Context,
    private val list: RecyclerView,
    private val dotsUnder: Boolean = false
) : View(context) {

    private val unit = resources.displayMetrics.density
    private val arrow = HintArrow(unit)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private var hint: FolderHint? = null
    private var color = Color.WHITE

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        // The list's own way of saying it scrolled, which a new layout
        // manager leaves in place.
        list.setOnScrollChangeListener { _, _, _, _, _ -> invalidate() }
        list.addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            val size = layoutParams
            if (size != null && (size.width != right - left || size.height != bottom - top)) {
                size.width = right - left
                size.height = bottom - top
                post { requestLayout() }
            }
            invalidate()
        }
    }

    fun wear(hint: FolderHint?, text: Int) {
        this.hint = hint
        color = text
        arrow.color = text
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val hint = hint ?: return
        val hidden = FolderScrollHint.hidden(list)
        if (!hidden.any) return
        val vertical = list.layoutManager?.canScrollVertically() == true
        canvas.withTranslation((list.left - left).toFloat(), (list.top - top).toFloat()) {
            when {
                hint.arrow -> arrows(this, hint, hidden, vertical)
                hint == FolderHint.SCROLLBAR -> bar(this, hidden, vertical)
                hint == FolderHint.DOTS && vertical -> dots(this, hidden)
                hint == FolderHint.DOTS && dotsUnder -> dotsBelow(this, hidden)
            }
        }
    }

    private fun arrows(canvas: Canvas, hint: FolderHint, hidden: MenuHintMath.Hidden, vertical: Boolean) {
        val edge = (if (hint.stripDp > 0) hint.stripDp / 2f else EDGE_DP) * unit
        val full = ARROW_FULL_DP * unit
        val before = MenuHintMath.shade(hidden.above, gone = 0f, over = full)
        val after = MenuHintMath.shade(hidden.below, gone = 0f, over = full)
        val w = list.width.toFloat()
        val h = list.height.toFloat()
        if (vertical) {
            arrow.draw(canvas, w / 2, edge, HintArrow.UP, before)
            arrow.draw(canvas, w / 2, h - edge, HintArrow.DOWN, after)
        } else {
            arrow.draw(canvas, edge, h / 2, HintArrow.LEFT, before)
            arrow.draw(canvas, w - edge, h / 2, HintArrow.RIGHT, after)
        }
    }

    // At the end of a folder that moves up and down, under one that moves
    // sideways.
    private fun bar(canvas: Canvas, hidden: MenuHintMath.Hidden, vertical: Boolean) {
        val thick = BAR_DP * unit
        val end = BAR_END_DP * unit
        val length = (if (vertical) list.height else list.width).toFloat()
        val thumb = MenuHintMath.thumb(length - 2 * end, length.toInt(), hidden, BAR_SHORTEST_DP * unit)
        ink.color = color
        ink.alpha = BAR_ALPHA
        val from = end + thumb.top
        if (vertical) {
            val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) 0f else list.width - thick
            canvas.drawRoundRect(left, from, left + thick, from + thumb.length, thick / 2, thick / 2, ink)
        } else {
            val top = list.height - thick
            canvas.drawRoundRect(from, top, from + thumb.length, top + thick, thick / 2, thick / 2, ink)
        }
    }

    // Down the side, in the card's padding where it has room for them.
    private fun dots(canvas: Canvas, hidden: MenuHintMath.Hidden) {
        val count = FolderHintMath.dots(list.computeVerticalScrollExtent(), list.computeVerticalScrollRange())
        if (count < 2) return
        val lit = FolderHintMath.lit(hidden, count)
        val radius = DOT_DP * unit / 2
        val step = DOT_STEP_DP * unit
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val beside = ((parent as? View)?.let { if (rtl) it.paddingLeft else it.paddingRight } ?: 0) / 2f
        // Outside the apps with room there, else on their edge.
        val out = if (beside >= radius * 2) beside else -radius * 2
        val x = if (rtl) -out else list.width + out
        val first = list.height / 2f - step * (count - 1) / 2
        for (dot in 0 until count) canvas.drawCircle(x, first + dot * step, radius, dotInk(dot == lit))
    }

    private fun dotsBelow(canvas: Canvas, hidden: MenuHintMath.Hidden) {
        val count = FolderHintMath.dots(list.computeHorizontalScrollExtent(), list.computeHorizontalScrollRange())
        val lit = FolderHintMath.lit(hidden, count)
        val step = DOT_STEP_DP * unit
        val first = list.width / 2f - step * (count - 1) / 2
        val y = list.height - list.paddingBottom / 2f
        for (dot in 0 until count) canvas.drawCircle(first + dot * step, y, DOT_DP * unit / 2, dotInk(dot == lit))
    }

    private fun dotInk(lit: Boolean): Paint = ink.also {
        it.color = color
        it.alpha = if (lit) Color.alpha(color) else (Color.alpha(color) * DOT_DIM).toInt()
    }

    private companion object {
        // From the edge to an arrow's middle: inside the fade.
        const val EDGE_DP = 6f

        // An arrow is all there with this much past its edge.
        const val ARROW_FULL_DP = 10f
        const val BAR_DP = 3f
        const val BAR_END_DP = 4f
        const val BAR_SHORTEST_DP = 24f
        const val BAR_ALPHA = 0x66
        const val DOT_DP = 6f
        const val DOT_STEP_DP = 12f
        const val DOT_DIM = 0.4f
    }
}
