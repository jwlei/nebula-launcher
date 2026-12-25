package com.supernova.launcher.ui.settings

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup

// Nebula: a bar's title and its value, the two children, in one line, the
// value at its end. Where they don't both fit there (a large font, "Same as
// Folders · 100%") the value goes on a line of its own under the title, which
// had only what the value left and broke inside its words.
internal class BarHeader @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    // While its bar is dragged the value changes with every step: once under
    // the title it stays there till the bar is let go, so nothing moves.
    var held = false
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    private var under = false

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val room = width - paddingLeft - paddingRight
        val title = getChildAt(0)
        val value = getChildAt(1)
        title.measure(ANY, ANY)
        value.measure(ANY, ANY)
        under = isUnder(room, title.measuredWidth, valueRoom(value), wasUnder = held && under)
        title.measure(atMost(room), ANY)
        if (under) value.measure(atMost(room), ANY)
        val height = if (under) {
            title.measuredHeight + value.measuredHeight
        } else {
            maxOf(title.measuredHeight, value.measuredHeight)
        }
        setMeasuredDimension(width, height + paddingTop + paddingBottom)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val title = getChildAt(0)
        val value = getChildAt(1)
        if (under) {
            place(title, paddingLeft, paddingTop)
            place(value, paddingLeft, paddingTop + title.measuredHeight)
        } else {
            val middle = paddingTop + (b - t - paddingTop - paddingBottom) / 2
            place(title, paddingLeft, middle - title.measuredHeight / 2)
            val end = r - l - paddingRight - (value.layoutParams as MarginLayoutParams).rightMargin
            place(value, end - value.measuredWidth, middle - value.measuredHeight / 2)
        }
    }

    private fun place(view: View, left: Int, top: Int) =
        view.layout(left, top, left + view.measuredWidth, top + view.measuredHeight)

    // With the gap before it and the control column after it.
    private fun valueRoom(value: View): Int {
        val margins = value.layoutParams as MarginLayoutParams
        return margins.leftMargin + value.measuredWidth + margins.rightMargin
    }

    override fun generateLayoutParams(attrs: AttributeSet): LayoutParams = MarginLayoutParams(context, attrs)

    companion object {
        private const val ANY = MeasureSpec.UNSPECIFIED

        private fun atMost(width: Int) = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST)

        // Whether the value goes under the title: the two don't fit side by
        // side, or it was there already and has to stay.
        fun isUnder(room: Int, title: Int, value: Int, wasUnder: Boolean): Boolean = wasUnder || title + value > room
    }
}
