package com.supernova.launcher.widget

import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.core.view.children
import androidx.core.view.isVisible
import com.supernova.launcher.modes.HomePieceFrame
import com.supernova.launcher.ui.IconTileLayout
import com.supernova.launcher.ui.WorkspaceCanvas
import com.supernova.launcher.ui.screenRect

// Nebula: whether something in a widget answers a tap at a point on the screen:
// a part with a tap of its own, or a list, whose rows have them. Where nothing
// does, or the widget shows nothing there (EmptySpot), two taps are the home
// screen's Double tap, as on empty space; a single one there still is the
// widget's, once no second can follow (WidgetTapHold). The
// widget's own frame, and a stack's, don't count: they only take the hold.
// Nebula's own pieces (the List launcher, the letters) take every tap: they
// answer touches with no click listener, and a tap on their gaps is theirs too.
internal object WidgetTaps {

    // A widget of the page is there, and nothing in it takes the tap.
    fun bareAt(page: ViewGroup?, x: Int, y: Int): Boolean = page?.children.orEmpty().any {
        it.layoutParams is WorkspaceCanvas.WidgetParams && it !is WidgetResizeFrame && it !is IconTileLayout &&
            it.isShown &&
            it.screenRect().contains(x, y) && (!takes(it, x, y) || emptyThough(it, x, y))
    }

    // Something takes the tap, though the widget shows nothing there. Not a
    // list, whose rows can be as empty: a tap on one is on that row.
    fun emptyThough(widget: View, x: Int, y: Int): Boolean {
        val taker = takerAt(widget, x, y)?.takeIf { widget !is HomePieceFrame && it !is AdapterView<*> }
        val host = generateSequence(taker) { it.parent as? View }.firstOrNull { it is SupernovaWidgetHostView }
        return taker != null && host is SupernovaWidgetHostView &&
            EmptySpot.at(host, x, y, whole = area(taker) >= area(host) * MOST)
    }

    private fun area(view: View): Float = view.screenRect().run { width().toFloat() * height() }

    fun takes(widget: View, x: Int, y: Int): Boolean =
        widget is HomePieceFrame || takerAt(widget, x, y) != null

    // The part a tap at the point is for: the innermost of the topmost.
    private fun takerAt(widget: View, x: Int, y: Int): View? =
        (widget as? ViewGroup)?.children.orEmpty().toList().asReversed().firstNotNullOfOrNull { part ->
            part.takeIf { it.isVisible && it.screenRect().contains(x, y) }?.let { takerIn(it, x, y) }
        }

    private fun takerIn(view: View, x: Int, y: Int): View? {
        val own = view !is SupernovaWidgetHostView && (view.isClickable || view is AdapterView<*>)
        return if (view is HomePieceFrame) view else takerAt(view, x, y) ?: view.takeIf { own }
    }

    // A tap that is this much of the widget's is all of it's.
    private const val MOST = 0.5f
}
