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
// the Sort button. The tabs are placed first, as if they were alone; the
// buttons then go right next to them, on the side and in the order they are in
// the layout. Shared out by weight, as a LinearLayout does, a button's room
// pushed centred tabs off the middle.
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
        val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) {
            width - paddingRight - start - view.measuredWidth
        } else {
            paddingLeft + start
        }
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
            // in the row's order. Tabs too wide to be in the middle with them
            // beside them move over just enough for them. With no tabs the
            // buttons keep to their ends of the row.
            fun of(room: Int, tabs: Int, before: List<Int>, after: List<Int>, centered: Boolean): Places {
                if (tabs == 0) return Places(0, inARow(0, before), inARow(room - after.sum(), after))
                val least = before.sum()
                val most = (room - tabs - after.sum()).coerceAtLeast(least)
                val start = (if (centered) (room - tabs) / 2 else 0).coerceIn(least, most)
                return Places(start, inARow(start - least, before), inARow(start + tabs, after))
            }

            private fun inARow(from: Int, widths: List<Int>): List<Int> =
                widths.runningFold(from, Int::plus).dropLast(1)
        }
    }
}
