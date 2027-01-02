package com.jwlei.nebula.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.view.children
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockSpans
import com.jwlei.nebula.widget.ResizeFrameLook
import com.jwlei.nebula.widget.edgeOf
import com.jwlei.nebula.widget.within
import kotlin.math.hypot
import kotlin.math.roundToInt

// Nebula: the resize frame of a widget in the home screen's dock, drawn and
// held as a page widget's is (WidgetResizeFrame, whose look and edge bands it
// shares): an outline with four handles, an edge dragged from anywhere along
// it, snapping to whole dock cells. A page's frame counts its canvas's cells
// and moves the widget's own layout; the dock's cells are its slots, so this
// one is drawn over the bar and writes each step it snaps to
// (DockSpans.placed): the dock is drawn again with the widget on its new
// cells and the icons in the way moved aside, and they come back as it is
// made smaller in the same drag. An edge stops where the dock has no room,
// and goes over what may be lain over (Let icons and widgets overlap).
// The activity hands it every touch first (track), as it does the page's.
// holdsDock: the frame is up round a widget above the fold of a dock that
// folds, which stays expanded meanwhile (DockFold.Hold.RESIZE), or it went.
class DockResize(
    private val bar: DockGridLayout,
    private val viewModel: LauncherViewModel,
    private val holdsDock: (Boolean) -> Unit = {}
) {

    private var frame: Frame? = null
    private var dragging = false
    // A press on the framed widget, until it moves or lifts.
    private var pressOnWidget = false
    private var pressX = 0f
    private var pressY = 0f
    private val touchSlop = ViewConfiguration.get(bar.context).scaledTouchSlop

    val isUp: Boolean get() = frame != null

    fun show(itemId: String) {
        dismiss()
        val cells = cellsOf(itemId) ?: return
        frame = Frame(itemId, cells).also {
            it.look.ink = GridInk.on(bar.context, viewModel.state.value.prefs)
            bar.overlay.add(it)
            bar.invalidate()
        }
        // Around a widget at the side of the screen the frame's handle is on
        // that side, where a press would run the system's Back.
        HomeEdgeSwipes.keepSides(bar, true)
        holdsDock(grid().let { it.row(cells.anchor) >= it.fold })
    }

    // Takes the frame down. Returns whether one was up.
    fun dismiss(): Boolean {
        val up = frame ?: return false
        frame = null
        dragging = false
        pressOnWidget = false
        HomeEdgeSwipes.keepSides(bar, false)
        bar.overlay.remove(up)
        bar.invalidate()
        holdsDock(false)
        return true
    }

    // The dock was built again: the frame follows its widget's cells, and
    // goes when the widget is not on the page of the dock that shows (it was
    // removed or dragged off, the page was turned, the layout was locked).
    fun onDockBuilt() {
        val up = frame ?: return
        val cells = cellsOf(up.itemId)
        val locked = viewModel.state.value.prefs.home.desktopLocked
        if (cells == null || locked || slotOf(cells.anchor) == null) {
            dismiss()
            return
        }
        // Mid-drag the frame leads: this build is catching up with it.
        if (!dragging) up.cells = cells
        bar.invalidate()
    }

    // Every touch, before anything else reads it. A press on an edge's band
    // starts that edge's drag, which is the frame's alone to the lift: true
    // for its whole stream. A press anywhere else takes the frame down and
    // goes on as it would have, except on the widget itself, where a tap
    // keeps it up and a move (the widget's own drag) does not.
    fun track(ev: MotionEvent): Boolean {
        val up = frame
        val wasDragging = dragging
        when (ev.actionMasked.takeIf { up != null }) {
            MotionEvent.ACTION_DOWN -> up?.let { onPress(it, ev) }
            MotionEvent.ACTION_MOVE ->
                if (dragging) {
                    up?.dragTo(ev.rawX, ev.rawY)
                } else if (pressOnWidget && hypot(ev.rawX - pressX, ev.rawY - pressY) > touchSlop) {
                    dismiss()
                }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging && up?.met == true) OverlapHint.tell(bar.context, viewModel)
                dragging = false
                pressOnWidget = false
            }
        }
        // The lift that ends a drag is the frame's too.
        return up != null && (dragging || wasDragging)
    }

    private fun onPress(up: Frame, ev: MotionEvent) {
        dragging = false
        pressOnWidget = false
        when (up.press(ev.rawX, ev.rawY)) {
            Press.EDGE -> dragging = true
            Press.WIDGET -> {
                pressOnWidget = true
                pressX = ev.rawX
                pressY = ev.rawY
            }
            Press.OUTSIDE -> dismiss()
        }
    }

    private enum class Press { EDGE, WIDGET, OUTSIDE }

    private fun grid(): DockSpans.Grid = DockSpans.Grid.of(viewModel.state.value.prefs)

    // The cells the widget is drawn on now; null when the dock draws none.
    private fun cellsOf(itemId: String): DockSpans.Cells? =
        DockSpans.shown(viewModel.state.value.model.items, grid())
            .firstOrNull { it.item.id == itemId && it.isWidget }
            ?.let { DockSpans.Cells(it.rank, it.spanX, it.spanY) }

    private fun slotOf(rank: Int): View? = bar.children.firstOrNull { it.getTag(R.id.tag_dock_rank) == rank }

    // The cells on screen, from the slots at their two far corners; null
    // while the dock shows another page or is not laid out.
    private fun onScreen(cells: DockSpans.Cells): Rect? {
        val first = slotOf(cells.anchor)?.takeIf { it.width > 0 && it.height > 0 }
        val last = slotOf(cells.anchor + (cells.spanY - 1) * grid().columns + cells.spanX - 1)
        if (first == null || last == null) return null
        return bar.widgetOnScreen(bar.cellOnScreen(first).apply { union(bar.cellOnScreen(last)) }, cells.spanY)
    }

    // The frame: its cells, by their edges while one is dragged (left and
    // right in columns, bottom and top in rows up from the bottom one).
    private inner class Frame(val itemId: String, var cells: DockSpans.Cells) : Drawable() {
        val look = ResizeFrameLook(bar.resources.displayMetrics.density)
        private val grabBand = GRAB_BAND_DP * bar.resources.displayMetrics.density

        private var edgeX = 0
        private var edgeY = 0
        private var startX = 0f
        private var startY = 0f
        private var start = Edges(0, 1, 0, 1)
        private var cellWidth = 1
        private var cellHeight = 1
        // The dock's other items as the drag began (DockSpans.placed).
        private var others = DockSpans.DragStart()
        // Whether the drag came up against another of them (OverlapHint).
        var met = false
            private set

        fun press(rawX: Float, rawY: Float): Press {
            val box = onScreen(cells)?.takeIf { bar.isShown } ?: return Press.OUTSIDE
            val x = rawX - box.left
            val y = rawY - box.top
            val inBand = within(x, box.width(), grabBand) && within(y, box.height(), grabBand)
            edgeX = if (inBand) edgeOf(x, box.width(), grabBand) else 0
            edgeY = if (inBand) edgeOf(y, box.height(), grabBand) else 0
            if (edgeX != 0 || edgeY != 0) beginDrag(rawX, rawY, box)
            return when {
                edgeX != 0 || edgeY != 0 -> Press.EDGE
                within(x, box.width(), 0f) && within(y, box.height(), 0f) -> Press.WIDGET
                else -> Press.OUTSIDE
            }
        }

        private fun beginDrag(rawX: Float, rawY: Float, box: Rect) {
            met = false
            startX = rawX
            startY = rawY
            start = Edges.of(cells, grid())
            cellWidth = (box.width() / cells.spanX).coerceAtLeast(1)
            cellHeight = (box.height() / cells.spanY).coerceAtLeast(1)
            others = DockSpans.DragStart.of(viewModel.state.value.model, itemId, grid())
        }

        // The dragged edges go with the finger, a cell at a time, as far as
        // the dock's edge and the room the dock has: with none for the cells
        // asked for, the nearest ones back towards where the frame is.
        fun dragTo(rawX: Float, rawY: Float) {
            val grid = grid()
            val across = ((rawX - startX) / cellWidth).roundToInt()
            // Rows count up from the bottom, the screen down from the top.
            val up = -((rawY - startY) / cellHeight).roundToInt()
            val now = Edges.of(cells, grid)
            var asked = start.dragged(edgeX, edgeY, across, up, grid)
            val page = grid.page(cells.anchor)
            while (asked != now && !fits(asked.cells(page, grid))) asked = asked.towards(now)
            if (asked == now) return
            cells = asked.cells(page, grid)
            viewModel.placeDockWidget(itemId, cells, others)
            // A tick for each step it snaps to, as the page's frame has.
            bar.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            bar.invalidate()
        }

        private fun fits(asked: DockSpans.Cells): Boolean {
            val model = viewModel.state.value.model
            val placed = DockSpans.placed(model, itemId, asked, grid(), others)
            if (placed === model || placed.items.any { others.home[it.id]?.equals(it.rank) == false }) met = true
            return placed !== model
        }

        override fun draw(canvas: Canvas) {
            val box = onScreen(cells) ?: return
            val at = IntArray(2).also(bar::getLocationOnScreen)
            val inset = look.inset
            val left = box.left - at[0] + inset
            val top = box.top - at[1] + inset
            val right = box.right - at[0] - inset
            val bottom = box.bottom - at[1] - inset
            look.drawOutline(canvas, left, top, right, bottom)
            look.drawHandle(canvas, left, (top + bottom) / 2f)
            look.drawHandle(canvas, right, (top + bottom) / 2f)
            look.drawHandle(canvas, (left + right) / 2f, top)
            look.drawHandle(canvas, (left + right) / 2f, bottom)
        }

        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    // A block of dock cells by its edges: columns from `left` to before
    // `right`, rows from `bottom` to before `top`.
    internal data class Edges(val left: Int, val right: Int, val bottom: Int, val top: Int) {

        fun cells(page: Int, grid: DockSpans.Grid): DockSpans.Cells =
            DockSpans.Cells(grid.rank(page, bottom, left), right - left, top - bottom)

        // With the edges held (edgeX -1 the left one, 1 the right; edgeY -1
        // the top one on screen, 1 the bottom) moved `across` columns and
        // `up` rows, never past the dock's edge nor the edge opposite, nor
        // over the fold of a dock that folds: the frame stops there as at
        // the dock's edge, with nothing in its way to tell of (OverlapHint).
        fun dragged(edgeX: Int, edgeY: Int, across: Int, up: Int, grid: DockSpans.Grid): Edges = copy(
            left = if (edgeX < 0) (left + across).coerceIn(0, right - 1) else left,
            right = if (edgeX > 0) (right + across).coerceIn(left + 1, grid.columns) else right,
            top = if (edgeY < 0) (top + up).coerceIn(bottom + 1, grid.bandTop(bottom)) else top,
            bottom = if (edgeY > 0) (bottom + up).coerceIn(grid.bandBottom(bottom), top - 1) else bottom
        )

        // One cell nearer `other` at every edge that differs.
        fun towards(other: Edges): Edges {
            fun step(from: Int, to: Int) = from + to.compareTo(from)
            return Edges(
                step(left, other.left), step(right, other.right), step(bottom, other.bottom), step(top, other.top)
            )
        }

        companion object {
            fun of(cells: DockSpans.Cells, grid: DockSpans.Grid): Edges {
                val left = grid.column(cells.anchor)
                val bottom = grid.row(cells.anchor)
                return Edges(left, left + cells.spanX, bottom, bottom + cells.spanY)
            }
        }
    }

    private companion object {
        // How far either side of an edge a press still takes it, as on a page.
        const val GRAB_BAND_DP = 24f
    }
}
