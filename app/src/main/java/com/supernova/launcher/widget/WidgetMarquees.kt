package com.supernova.launcher.widget

import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.TextView
import com.supernova.launcher.ui.isSeen

// Keeps the marquees of a widget's focus-taking TextViews (holders) running by
// selecting them.
// Nebula: while the widget can be seen (isSeen). Every one of them ran before,
// on the pages beside the one in view and behind the open drawer, and a text
// that moves has the screen drawn again for each frame. Looked at before each
// frame, and only in a widget with such a text: whatever brings it back into
// view is drawn too.
internal class WidgetMarquees(private val widget: View, private val holders: Set<TextView>) {

    private var seen = true
    private var watched: ViewTreeObserver? = null
    private val look = ViewTreeObserver.OnPreDrawListener {
        val now = widget.isSeen()
        if (now != seen) {
            seen = now
            select(widget, restart = false)
        }
        true
    }

    fun select(restart: Boolean) {
        if (holders.isNotEmpty()) seen = widget.isSeen()
        select(widget, restart)
    }

    // As the widget comes into the window and leaves it.
    fun watch(on: Boolean) {
        watched?.takeIf { it.isAlive }?.removeOnPreDrawListener(look)
        watched = null
        if (on && holders.isNotEmpty()) watched = widget.viewTreeObserver.also { it.addOnPreDrawListener(look) }
    }

    private fun select(view: View, restart: Boolean) {
        if (view is TextView) {
            if (view in holders && view.ellipsize == TextUtils.TruncateAt.MARQUEE) {
                if (restart && view.isSelected) view.isSelected = false
                view.isSelected = seen
            }
            return
        }
        if (view !is ViewGroup) return
        for (i in 0 until view.childCount) select(view.getChildAt(i), restart)
    }
}
