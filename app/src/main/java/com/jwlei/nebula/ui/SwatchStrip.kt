package com.jwlei.nebula.ui

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import androidx.core.view.children

// Nebula: a row of swatches that scrolls sideways, and shows that it does: the
// gaps are widened so the last swatch in view is cut in half by the edge, on
// any width (SwatchPeek), under a fading edge (the layout's). The swatches are
// one size, in a LinearLayout whose padding keeps the first off the edge:
// the scroller's own would hold the fade away from it.
class SwatchStrip @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : HorizontalScrollView(context, attrs) {

    private val line get() = getChildAt(0) as LinearLayout
    private val leastGap = context.dp(GAP_DP)
    private var toReveal: View? = null

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        spread(MeasureSpec.getSize(widthMeasureSpec))
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun spread(width: Int) {
        val size = line.children.firstOrNull()?.layoutParams?.width ?: return
        val gap = SwatchPeek.gap(width, line.paddingStart, size, leastGap, line.childCount)
        if (line.children.all { it.sideMargin == gap }) return
        // Set in place: a new layout asked for while one is made would run
        // the whole sheet's again. The same on both sides, so for right to
        // left too.
        line.children.forEach { (it.layoutParams as MarginLayoutParams).setMargins(gap, 0, gap, 0) }
        line.forceLayout()
    }

    private val View.sideMargin get() = (layoutParams as MarginLayoutParams).leftMargin

    // Scrolls to the swatch, or once the row has a place on screen: the
    // sheet picks one before it opens.
    fun reveal(swatch: View) {
        toReveal = swatch
        if (isLaidOut && !isLayoutRequested) scrollToPicked(jump = false)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        scrollToPicked(jump = true)
    }

    // The row alone is asked: asked of the swatch itself, the whole sheet
    // would scroll to it.
    private fun scrollToPicked(jump: Boolean) {
        val swatch = toReveal ?: return
        toReveal = null
        requestChildRectangleOnScreen(line, Rect(swatch.left, swatch.top, swatch.right, swatch.bottom), jump)
    }

    private companion object {
        const val GAP_DP = 4
    }
}

internal object SwatchPeek {

    // The gap on each side of a swatch, no less than least, with which the
    // right edge of a row of that width cuts one in half, as many whole ones
    // before it as there is room for. least where they all fit, or where not
    // even one and a half do. All in pixels; inset is before the first.
    fun gap(width: Int, inset: Int, size: Int, least: Int, count: Int): Int {
        val fits = inset * 2 + count * (size + least * 2) <= width
        // whole swatches with their gaps, one gap more and half a swatch.
        val room = width - inset - size / 2
        val whole = ((room - least) / (size + least * 2)).coerceAtMost(count - 1)
        if (fits || whole < 1) return least
        // To the nearest pixel: rounded down, a long row's add up to a swatch
        // cut well past its half.
        val gaps = whole * 2 + 1
        return (room - whole * size + gaps / 2) / gaps
    }
}
