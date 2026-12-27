package com.supernova.launcher.widget

import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.core.view.children
import com.supernova.launcher.modes.HomePieceFrame
import com.supernova.launcher.ui.IconTileLayout
import com.supernova.launcher.ui.WorkspaceCanvas
import com.supernova.launcher.ui.screenRect

// Nebula: whether something in a widget answers a tap at a point on the screen:
// a part with a tap of its own, or a list, whose rows have them. Where nothing
// does, two taps are the home screen's Double tap, as on empty space. The
// widget's own frame, and a stack's, don't count: they only take the hold.
// Nebula's own pieces (the List launcher, the letters) take every tap: they
// answer touches with no click listener, and a tap on their gaps is theirs too.
internal object WidgetTaps {

    // A widget of the page is there, and nothing in it takes the tap.
    fun bareAt(page: ViewGroup?, x: Int, y: Int): Boolean = page?.children.orEmpty().any {
        it.layoutParams is WorkspaceCanvas.WidgetParams && it !is WidgetResizeFrame && it !is IconTileLayout &&
            it.isShown &&
            it.screenRect().contains(x, y) && !takes(it, x, y)
    }

    fun takes(widget: View, x: Int, y: Int): Boolean =
        widget is HomePieceFrame || (widget as? ViewGroup)?.children.orEmpty().any { takesHere(it, x, y) }

    private fun takesHere(view: View, x: Int, y: Int): Boolean {
        if (view.visibility != View.VISIBLE || !view.screenRect().contains(x, y)) return false
        val frame = view is SupernovaWidgetHostView
        return !frame && (view.isClickable || view is AdapterView<*>) || takes(view, x, y)
    }
}
