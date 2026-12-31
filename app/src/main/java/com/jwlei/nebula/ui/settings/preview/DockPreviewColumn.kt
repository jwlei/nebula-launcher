package com.jwlei.nebula.ui.settings.preview

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.widget.LinearLayout
import androidx.core.view.children
import com.jwlei.nebula.data.DockRows
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DockBehind
import com.jwlei.nebula.ui.DockGridLayout
import com.jwlei.nebula.ui.DockRowStack

// Nebula: the dock page's preview at the screen's width: the dock, with the
// search bar beside it. In a card with less room than the dock takes it keeps
// its size and shows as many of its rows as fit, the bottom one first, as the
// dock sits there. The whole dock, which the card then draws smaller, only
// where its rows are what is being looked at (rowsChanged) or a tap enlarged
// it (enlarged).
// spare: how much of the wallpaper over the dock may go first.
@SuppressLint("ViewConstructor") // Only ever made in code.
internal class DockPreviewColumn(
    context: Context,
    private val bar: DockGridLayout,
    private val spare: Int
) : LinearLayout(context) {

    init {
        orientation = VERTICAL
        // Short of its height it is cut off at the top.
        gravity = Gravity.BOTTOM
        clipChildren = false
    }

    var rowsChanged = false
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    var enlarged = false
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    // While its card grows or shrinks its rows come and go at the card's top.
    var resizing = false
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    // How much taller it is with all its rows.
    var cutOff = 0
        private set

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        show(DockRows.MAX)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        cutOff = 0
        val whole = measuredHeight
        val most = PreviewRoom.inSpec(heightMeasureSpec) ?: return
        val showsWhole = rowsChanged || (enlarged && !resizing)
        if (whole <= most || showsWhole) return
        if (!resizing) {
            val rows = bar.rowsTall
            val shown = DockRowsFit.rows(rows, around = whole - rows.sum() - spare, most)
            if (shown < rows.size) {
                show(shown)
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            }
        }
        val least = if (resizing) 0 else measuredHeight - spare
        setMeasuredDimension(measuredWidth, minOf(measuredHeight, maxOf(most, least)))
        cutOff = whole - measuredHeight
    }

    // So many of the dock's rows from the next measure on. The others are only
    // unseen: hiding their slots would ask for another layout from within one.
    private fun show(rows: Int) {
        bar.mostRows = rows
        bar.forceLayout()
        val shown = bar.columns * rows
        bar.children.forEachIndexed { at, slot -> slot.alpha = if (at < shown) 1f else 0f }
    }
}

// Nebula: how many of a dock's rows its preview shows at their real size.
internal object DockRowsFit {

    // heights: the rows', the bottom one first. around: what else is as tall
    // as it is. The bottom row always shows.
    fun rows(heights: List<Int>, around: Int, most: Int): Int {
        var tall = around
        return heights.takeWhile { row ->
            tall += row
            tall <= most
        }.size.coerceAtLeast(1)
    }
}

// Nebula: whether the dock's rows are what was changed last on the dock's
// page: its preview then shows the whole of the dock it draws. That is the
// folded dock, the rows always showing (Dock rows), and the expanded one
// while Expandable dock turned on, Rows when expanded, Row spacing or Behind the expanded
// dock (its choice or either bar, DockBehind) is what was changed, on a dock
// that expands: the preview's home screen is then darkened and blurred
// behind it as the real one is. Another change, folding the preview or
// leaving the page brings the folded dock at its real size back.
internal class DockRowsChange {
    private var last: LauncherPrefs? = null

    var shown = false
        private set

    var expanded = false
        private set

    fun fold() {
        shown = false
        expanded = false
    }

    // The rows the preview draws.
    fun rows(prefs: LauncherPrefs): Int = if (expanded) DockRows.rows(prefs) else DockRows.shown(prefs)

    // prefs: what the preview is to draw now, null for another page's.
    fun follow(prefs: LauncherPrefs?) {
        val before = last
        last = prefs
        when {
            before == null || prefs == null -> fold()
            before != prefs -> {
                val folded = DockRows.shown(before) != DockRows.shown(prefs)
                val whole = DockRows.rows(before) != DockRows.rows(prefs)
                val behind = DockBehind.dim(before) != DockBehind.dim(prefs) ||
                    DockBehind.blur(before) != DockBehind.blur(prefs)
                val spaced = DockRowStack.gapDp(before) != DockRowStack.gapDp(prefs)
                shown = folded || whole || behind || spaced
                expanded = (whole || behind || spaced) && !folded && DockRows.expandable(prefs)
            }
        }
    }
}
