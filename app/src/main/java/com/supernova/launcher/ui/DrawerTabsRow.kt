package com.supernova.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.children
import androidx.core.view.isVisible

// Nebula: the drawer's tabs and the Search by index button beside them. The
// tabs are placed first, as if they were alone; the button then goes right
// next to them, on the side it is in the layout. Shared out by weight, as a
// LinearLayout does, the button's room pushed centred tabs off the middle.
class DrawerTabsRow @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    ViewGroup(context, attrs) {

    // Tab alignment's Center, else from the row's start.
    var centered = false
        set(value) {
            if (field != value) requestLayout()
            field = value
        }

    private val tabs: View? get() = children.firstOrNull { it !is ImageView }
    private val button: View? get() = children.firstOrNull { it is ImageView && it.isVisible }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        button?.let { measureChild(it, widthMeasureSpec, heightMeasureSpec) }
        val room = (width - paddingLeft - paddingRight - (button?.measuredWidth ?: 0)).coerceAtLeast(0)
        tabs?.measure(
            MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST),
            getChildMeasureSpec(heightMeasureSpec, paddingTop + paddingBottom, LayoutParams.WRAP_CONTENT)
        )
        val tallest = maxOf(tabs?.measuredHeight ?: 0, button?.measuredHeight ?: 0)
        setMeasuredDimension(width, resolveSize(tallest + paddingTop + paddingBottom, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val tabs = tabs ?: return
        val button = button
        val places = Places.of(
            room = width - paddingLeft - paddingRight,
            tabs = tabs.measuredWidth,
            button = button?.measuredWidth ?: 0,
            before = button != null && indexOfChild(button) < indexOfChild(tabs),
            centered = centered
        )
        put(tabs, places.tabs)
        button?.let { put(it, places.button) }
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

    // Where each starts, from the row's start.
    data class Places(val tabs: Int, val button: Int) {
        companion object {
            // before: the button comes before the tabs. Tabs too wide to be in
            // the middle with it beside them move over just enough for it.
            // With no tabs it keeps to its end of the row.
            fun of(room: Int, tabs: Int, button: Int, before: Boolean, centered: Boolean): Places {
                if (tabs == 0) return Places(0, if (before) 0 else room - button)
                val least = if (before) button else 0
                val most = (room - tabs - if (before) 0 else button).coerceAtLeast(least)
                val start = (if (centered) (room - tabs) / 2 else 0).coerceIn(least, most)
                return Places(start, if (before) start - button else start + tabs)
            }
        }
    }
}
