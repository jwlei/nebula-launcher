package com.jwlei.nebula.ui

import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

// Nebula: the long-press menu's icons that open rows under them (Add to with
// the actions as icons). content: the menu's rows. The rows wait to go in
// until the icons are shared out over their own.
internal class MenuIconFolds(private val content: LinearLayout, private val folds: MenuFolds) {

    private val waiting = mutableListOf<Pair<View, List<LinearLayout>>>()

    fun add(head: View, inner: List<LinearLayout>, plate: Int) {
        // Their whole names are longer than a fold's usual ones.
        inner.forEach { (it.getChildAt(1) as TextView).maxLines = 2 }
        folds.wireIcon(head, inner, plate)
        waiting += head to inner
    }

    // Each icon's rows go under the row of icons it ended up in. The menu
    // keeps the width it opens with, and a row of icons can be narrower than
    // their words: it is made wide enough for them from the start.
    fun place() {
        waiting.forEach { (head, inner) ->
            var at = content.indexOfChild(head.parent as View) + 1
            inner.forEach { row ->
                row.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
                val width = row.measuredWidth + content.paddingLeft + content.paddingRight
                content.minimumWidth = maxOf(content.minimumWidth, width)
                content.addView(row, at++)
            }
        }
        waiting.clear()
    }
}
