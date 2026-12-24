package com.supernova.launcher.widget

import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.GridView
import androidx.core.view.children

// Nebula: the lists in a widget that comes back into the window. Android marks
// a list that does as changed, and until its next layout a tap on a row does
// nothing; one that kept its size was given none. That layout also takes a list
// back to its top unless it is told where it was.
internal object WidgetLists {

    // Before the lists themselves are back, while they still are as they were.
    fun layOutAgain(view: View) {
        when (view) {
            is AbsListView -> {
                val holds = holdsPlace(view.firstVisiblePosition, view.adapter?.count ?: 0)
                if (holds) atItsPlace(view) else view.requestLayout()
            }
            is ViewGroup -> view.children.forEach(::layOutAgain)
        }
    }

    // Whether the row a list stood at (first) is still one of its adapter's
    // (count). The list still counts the rows it had as it left the window,
    // and an update that came meanwhile may have left fewer: asked for the id
    // of a row past its end, the adapter of a widget that hands over its own
    // items throws, and that would be the launcher's crash. Such a list is
    // laid out from its top.
    fun holdsPlace(first: Int, count: Int): Boolean = first in 0 until count

    private fun atItsPlace(view: AbsListView) {
        when (view) {
            // A grid can't be told a place of its own under touch, only be
            // given its saved one again.
            is GridView -> view.onRestoreInstanceState(view.onSaveInstanceState())
            else -> view.getChildAt(0)?.let { first ->
                view.setSelectionFromTop(view.firstVisiblePosition, first.top - view.listPaddingTop)
            }
        }
    }
}
