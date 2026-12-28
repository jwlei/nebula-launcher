package com.supernova.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.children
import androidx.core.view.isGone
import com.supernova.launcher.data.LauncherPrefs

// Nebula: the drawer's tabs and the buttons beside them, Search by index's and
// the Sort button. The buttons stand right next to the tabs, on the side and in
// the order they are in the layout, and Tab alignment places them all as one:
// with only the tabs in the middle, a button at their end left an empty strip
// at the other and the row looked pushed to the button's side (#35).
class DrawerTabsRow @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    ViewGroup(context, attrs) {

    // Tab alignment's Center, else from the row's start.
    var centered = false
        set(value) {
            if (field != value) requestLayout()
            field = value
        }

    private val tabs: View? get() = children.firstOrNull { it !is ImageView }

    // An INVISIBLE one too, whose room is kept: the Sort button while a query
    // filters the list.
    private val buttons: List<View> get() = children.filter { it is ImageView && !it.isGone }.toList()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val buttons = buttons
        buttons.forEach { measureChild(it, widthMeasureSpec, heightMeasureSpec) }
        val taken = buttons.sumOf { it.measuredWidth }
        val room = (width - paddingLeft - paddingRight - taken).coerceAtLeast(0)
        tabs?.measure(
            MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST),
            getChildMeasureSpec(heightMeasureSpec, paddingTop + paddingBottom, LayoutParams.WRAP_CONTENT)
        )
        val tallest = maxOf(tabs?.measuredHeight ?: 0, buttons.maxOfOrNull { it.measuredHeight } ?: 0)
        setMeasuredDimension(width, resolveSize(tallest + paddingTop + paddingBottom, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val tabs = tabs ?: return
        val (before, after) = buttons.partition { indexOfChild(it) < indexOfChild(tabs) }
        val places = Places.of(
            room = width - paddingLeft - paddingRight,
            tabs = tabs.measuredWidth,
            before = before.map { it.measuredWidth },
            after = after.map { it.measuredWidth },
            centered = centered
        )
        put(tabs, places.tabs)
        before.zip(places.before, ::put)
        after.zip(places.after, ::put)
    }

    // start: from the row's start, which is its right in a right-to-left one.
    private fun put(view: View, start: Int) {
        val room = width - paddingLeft - paddingRight
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val left = paddingLeft + Places.fromLeft(start, view.measuredWidth, room, rtl)
        val top = paddingTop + (height - paddingTop - paddingBottom - view.measuredHeight) / 2
        view.layout(left, top, left + view.measuredWidth, top + view.measuredHeight)
    }

    companion object {
        // Whether the drawer has this row: for its tabs, or for Search by
        // index's button alone.
        fun shows(prefs: LauncherPrefs, hasTabs: Boolean): Boolean =
            hasTabs || DrawerSearchRow.besideTabs(prefs) != DrawerIndexButton.OFF
    }

    // Where each starts, from the row's start.
    data class Places(val tabs: Int, val before: List<Int>, val after: List<Int>) {
        companion object {
            // before, after: how wide each button on that side of the tabs is,
            // in the row's order. Centred, the tabs and the buttons are in the
            // middle together. Tabs too wide for the row are measured to what
            // the buttons leave of it, and scroll there. With no tabs the
            // buttons keep to their ends of the row.
            fun of(room: Int, tabs: Int, before: List<Int>, after: List<Int>, centered: Boolean): Places {
                if (tabs == 0) return Places(0, inARow(0, before), inARow(room - after.sum(), after))
                val spare = (room - before.sum() - tabs - after.sum()).coerceAtLeast(0)
                val first = if (centered) spare / 2 else 0
                val start = first + before.sum()
                return Places(start, inARow(first, before), inARow(start + tabs, after))
            }

            // A place from the row's start as one from its left.
            fun fromLeft(start: Int, width: Int, room: Int, rtl: Boolean): Int =
                if (rtl) room - start - width else start

            private fun inARow(from: Int, widths: List<Int>): List<Int> =
                widths.runningFold(from, Int::plus).dropLast(1)
        }
    }
}
