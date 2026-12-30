package com.jwlei.nebula.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.withClip
import androidx.core.view.children
import androidx.core.view.isNotEmpty
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockRows
import kotlin.math.roundToInt

// Nebula: the dock bar, its slots in rows once the dock has more than one
// (DockRows); with one it is a plain horizontal LinearLayout. The slots stay
// direct children in rank order, so everything that walks them (the drop
// lookup, the drag's reveal, the settle) keeps working; the first `columns`
// are the bottom row, the next ones the row above it. A settings preview has
// every slot the dock can have, hidden past its size: those take no place.
// A widget is not in a slot but on a layer of its own, added after them all
// (tag_dock_span, a Span) and laid out over the cells it takes, to the right
// of its own and up from it, so each rank keeps its slot (DockSpans). So is
// an icon whose slot has another in it. What lies over what, slots with an
// icon and layers alike, is their tag_dock_layer (DockBar.inDrawnOrder); a
// slot with none is under them all.
// A dock that folds (DockRows.shown) has all its rows here, the grid's; the
// ones from foldRows up show as far as `reveal` says, the bar growing upward
// over them from the height of the folded dock (foldedHeight), and with
// none of them showing they are not drawn or touched.
class DockGridLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : DockBar(context, attrs) {

    var columns: Int = 1
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    var rows: Int = 1
        set(value) {
            val held = value.coerceIn(1, DockRows.MAX)
            if (field == held) return
            field = held
            requestLayout()
        }

    // The most rows laid out, the bottom ones: a settings preview with too
    // little room leaves the others out (DockPreviewColumn), setting this
    // while it measures. How tall the rows are, as last measured, each with
    // the gap under it.
    var mostRows: Int = DockRows.MAX
    val rowsTall: List<Int> get() = List(rows, stack::tall)

    // The room between two rows, in px.
    var rowGap: Int
        get() = stack.gap
        set(value) {
            if (stack.gap == value) return
            stack.gap = value
            requestLayout()
        }

    // The rows' heights; kept, as measuring runs often.
    private val stack = DockRowStack(DockRows.MAX)

    // The rows of the folded dock, the bottom ones: all of them in a dock
    // that doesn't fold.
    var foldRows: Int = DockRows.MAX
        set(value) {
            val held = value.coerceIn(1, DockRows.MAX)
            if (field == held) return
            field = held
            syncFold()
            requestLayout()
        }

    // How much of the rows above the fold shows, 0 folded to 1 expanded.
    var reveal: Float = 1f
        set(value) {
            val held = value.coerceIn(0f, 1f)
            if (field == held) return
            val crossed = (field == 0f) != (held == 0f)
            field = held
            if (crossed) syncFold()
            requestLayout()
            invalidate()
        }

    private val folds: Boolean get() = foldRows < rows

    // The bar's height with only the folded dock's rows, which the home
    // screen keeps room for whatever shows above them.
    val foldedHeight: Int get() = if (gridded && folds && foldedTall > 0) foldedTall else height
    private var foldedTall = 0
    // The height the rows above the fold lack of their own while they are
    // only partly shown.
    private var tucked = 0

    // The children above the fold are there to see and touch only while
    // some of their rows show. Called again after the bar's views are
    // built (renderDock).
    fun syncFold() {
        if (!folds) return
        val cols = columns.coerceAtLeast(1)
        val wanted = if (reveal > 0f) VISIBLE else INVISIBLE
        forEachPlaced { i, child, _ ->
            if (i / cols >= foldRows && child.visibility != wanted) child.visibility = wanted
        }
    }

    // Rows on their way in or out are cut at the bar's top edge, where they
    // come from; what pokes out of the dock's sides and bottom still does.
    override fun dispatchDraw(canvas: android.graphics.Canvas) {
        if (folds && reveal > 0f && reveal < 1f) {
            canvas.withClip(-width, 0, 2 * width, height + width) { super.dispatchDraw(canvas) }
        } else {
            super.dispatchDraw(canvas)
        }
    }

    // The cells a layer is laid out over: from the page's slot `slot`, `x`
    // across and `y` up. A widget's reaches past them (widgetReach).
    class Span(val slot: Int, val x: Int, val y: Int, val widget: Boolean = false)

    // How far a widget as tall as the dock goes over and under its cells,
    // into the room Height and the paddings add (DockFrame.widgetReach): its
    // rows alone are only as tall as the icons, too low for many. Not in a
    // dock that folds, whose rows are not all there at once.
    var widgetReach: DockFrame.Reach = DockFrame.Reach.NONE
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    // The one it has now.
    val reachNow: DockFrame.Reach get() = if (folds) DockFrame.Reach.NONE else widgetReach

    private val Span?.reach: DockFrame.Reach
        get() = if (this?.widget == true && y >= rows) reachNow else DockFrame.Reach.NONE

    private fun spanOf(child: View): Span? = child.getTag(R.id.tag_dock_span) as? Span

    private val gridded: Boolean get() = isNotEmpty() && (rows > 1 || children.any { spanOf(it) != null })

    // A slot's cell on screen.
    fun cellOnScreen(slot: View): android.graphics.Rect {
        val at = IntArray(2).also(slot::getLocationOnScreen)
        return android.graphics.Rect(at[0], at[1], at[0] + slot.width, at[1] + slot.height)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (!gridded) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            return
        }
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val cols = columns.coerceAtLeast(1)
        val unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        stack.clear()
        // Each row as tall as its tallest slot, then every slot made exactly
        // its row's height, as the single row's MATCH_PARENT slots are.
        // A layer asks for no height of its own: it takes what its rows
        // come to.
        forEachShown { i, child ->
            val row = rowOf(i, cols)
            val wide = cellLeft(i % cols + 1, width) - cellLeft(i % cols, width)
            child.measure(MeasureSpec.makeMeasureSpec(wide, MeasureSpec.EXACTLY), unspecified)
            stack.fit(row, maxOf(child.measuredHeight, child.minimumHeight))
        }
        forEachPlaced { i, child, span ->
            val column = i % cols
            val row = rowOf(i, cols)
            val across = cellLeft((column + (span?.x ?: 1)).coerceAtMost(cols), width) - cellLeft(column, width)
            val up = stack.span(row, span?.y ?: 1) + span.reach.run { over + under }
            child.measure(
                MeasureSpec.makeMeasureSpec(across, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(up, MeasureSpec.EXACTLY)
            )
        }
        val all = stack.lowest(DockRows.MAX)
        val below = if (folds) stack.lowest(foldRows) else all
        val above = all - below
        tucked = above - (above * reveal).roundToInt()
        foldedTall = below + paddingTop + paddingBottom
        val height = foldedTall + above - tucked
        setMeasuredDimension(
            resolveSize(width, widthMeasureSpec),
            resolveSize(maxOf(height, suggestedMinimumHeight), heightMeasureSpec)
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        if (!gridded) {
            super.onLayout(changed, l, t, r, b)
            return
        }
        val cols = columns.coerceAtLeast(1)
        val width = r - l
        forEachPlaced { i, child, span ->
            // Row 0 at the bottom: the rows above it come first from the top.
            // A layer over several rows starts at the top of the highest.
            val row = (rowOf(i, cols) + (span?.y ?: 1) - 1).coerceAtMost(DockRows.MAX - 1)
            val top = paddingTop - tucked + stack.over(row) - span.reach.over
            val left = cellLeft(i % cols, width)
            child.layout(left, top, left + child.measuredWidth, top + child.measuredHeight)
        }
    }

    // The slots drawn, numbered among themselves.
    private inline fun forEachShown(action: (Int, View) -> Unit) {
        val most = columns.coerceAtLeast(1) * mostRows
        var shown = 0
        for (c in 0 until childCount) {
            val child = getChildAt(c)
            if (child.visibility != GONE && spanOf(child) == null && shown < most) action(shown++, child)
        }
    }

    // The slots drawn, then the layers with the slot each stands on.
    private inline fun forEachPlaced(action: (Int, View, Span?) -> Unit) {
        forEachShown { i, child -> action(i, child, null) }
        for (c in 0 until childCount) {
            val child = getChildAt(c)
            if (child.visibility != GONE) spanOf(child)?.let { action(it.slot, child, it) }
        }
    }

    private fun rowOf(index: Int, cols: Int): Int = (index / cols).coerceAtMost(DockRows.MAX - 1)

    // The columns split the width as equal weights would, the leftover
    // pixels spread across them.
    private fun cellLeft(column: Int, width: Int): Int {
        val inner = width - paddingLeft - paddingRight
        return paddingLeft + inner * column / columns.coerceAtLeast(1)
    }
}

// Where a widget on cells that come to `box` on screen, `tall` rows, is.
fun DockGridLayout.widgetOnScreen(box: android.graphics.Rect, tall: Int): android.graphics.Rect {
    if (tall < rows) return box
    val reach = reachNow
    return android.graphics.Rect(box.left, box.top - reach.over, box.right, box.bottom + reach.under)
}
