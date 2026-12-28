package com.supernova.launcher.ui.settings

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.supernova.launcher.data.LauncherPrefs
import kotlin.math.ceil

// Nebula: a bar's title and its value, the two children, in one line, the
// value at its end. Where they don't both fit there (a large font, "Same as
// Folders · 100%") the value goes on a line of its own under the title, which
// had only what the value left and broke inside its words.
internal class BarHeader @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    // What else the value can say: it goes by the widest of them, so it is on
    // the same line whatever the bar is at.
    var others = emptyList<CharSequence>()
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    // While its bar is dragged one wider still takes it under the title, and
    // there it stays till the bar is let go, so nothing moves.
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
        val value = getChildAt(1) as TextView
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
    private fun valueRoom(value: TextView): Int {
        val margins = value.layoutParams as MarginLayoutParams
        val widest = others.maxOfOrNull { ceil(value.paint.measureText(it, 0, it.length)).toInt() } ?: 0
        val width = maxOf(value.measuredWidth, widest + value.paddingLeft + value.paddingRight)
        return margins.leftMargin + width + margins.rightMargin
    }

    override fun generateLayoutParams(attrs: AttributeSet): LayoutParams = MarginLayoutParams(context, attrs)

    companion object {
        private const val ANY = MeasureSpec.UNSPECIFIED

        // The value at either end of a bar, the longest number it has, and
        // what the row says while it follows another.
        fun texts(item: SettingItem.Slider, prefs: LauncherPrefs): List<CharSequence> =
            listOfNotNull(item.display(item.min), item.display(item.maxFor(prefs)), item.following?.invoke())

        private fun atMost(width: Int) = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST)

        // Whether the value goes under the title: the two don't fit side by
        // side, or it was there already and has to stay.
        fun isUnder(room: Int, title: Int, value: Int, wasUnder: Boolean): Boolean = wasUnder || title + value > room
    }
}
