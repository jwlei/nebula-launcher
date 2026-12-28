package com.supernova.launcher.ui

import android.app.Activity
import android.graphics.PointF
import android.graphics.Rect
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import androidx.core.view.doOnLayout
import com.supernova.launcher.R
import com.supernova.launcher.data.DropOutcome
import com.supernova.launcher.data.FinePlacement
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.WidgetUnits
import com.supernova.launcher.data.WorkspaceGeometry

// Nebula: Fine positioning, from a widget's long-press menu. The panel
// (FinePositionPanel) nudges the widget in hundredths of a cell, past the
// grid's edge if asked, as far as FinePlacement allows. It moves live, by its
// layout params, and is saved once, as the panel closes: a write per step
// would rebuild the page many times a second while an arrow is held.
class FinePositioning(
    private val activity: Activity,
    private val viewModel: LauncherViewModel,
    // The page holding the widget is built again, for a save that was
    // refused (the spot was taken meanwhile): the widget goes back.
    private val rebuild: (itemId: String) -> Unit
) {

    private class Session(
        val itemId: String,
        var view: View,
        val from: WorkspaceGeometry.CellRect,
        var rect: WorkspaceGeometry.CellRect,
        val panel: FinePositionPanel
    ) {
        // Whether another item stopped it (OverlapHint).
        var met = false
    }

    private var session: Session? = null
    private val grid = DragGridOverlay { viewModel.state.value }
    private val windowRect = Rect()

    fun show(item: LauncherItem, anchor: View) {
        dismiss()
        val view = canvasChild(anchor) ?: return
        val state = viewModel.state.value
        val (cols, rows) = state.prefs.gridCols to state.prefs.gridRows
        val shown = WorkspaceGeometry.fitted(state.model, cols, rows).items.firstOrNull { it.id == item.id } ?: return
        val rect = WorkspaceGeometry.itemRect(shown, cols, rows)
        val panel = FinePositionPanel(
            activity,
            com.supernova.launcher.ui.theme.Styles.resolve(activity, state.prefs)
                .of(com.supernova.launcher.ui.theme.SurfaceId.POPUP),
            state.prefs.popupStyle,
            Animations.factor(state.prefs),
            ::nudge
        )
        val open = Session(item.id, view, rect, rect, panel)
        session = open
        panel.setOnDismissListener { close(open) }
        panel.showAt(rect.left, rect.top)
        showGrid(open)
        panel.show(view, rectOf(view))
    }

    // Closes the panel, saving where the widget was put. Whether one was open.
    fun dismiss(): Boolean {
        val open = session ?: return false
        open.panel.dismiss()
        return true
    }

    // Every bind of a page ends here. A rebind while the panel is open puts
    // the widget back on its saved cells: it is put on the ones picked again.
    fun onPageBound(canvas: ViewGroup) {
        val open = session ?: return
        val view = canvas.children.firstOrNull { it.getTag(R.id.tag_item_id) == open.itemId } ?: return
        open.view = view
        place(open)
    }

    private fun nudge(dx: Int, dy: Int) {
        val open = session ?: return
        val next = nudged(open, dx, dy)
        if (next != open.rect) {
            open.rect = next
            // A tick for each step it takes, as a resize's snaps have.
            open.view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            place(open)
        }
    }

    // Where (dx, dy) steps take the widget, clear of the rest of the page.
    private fun nudged(open: Session, dx: Int, dy: Int): WorkspaceGeometry.CellRect {
        val state = viewModel.state.value
        val grid = state.prefs.gridCols to state.prefs.gridRows
        val model = WorkspaceGeometry.fitted(state.model, grid.first, grid.second)
        val item = model.items.firstOrNull { it.id == open.itemId } ?: return open.rect
        val bounds = FinePlacement.Bounds(grid.first, grid.second, screenAbove(open.view, grid.second))
        val next = FinePlacement.nudge(model, item, open.rect, dx to dy, bounds)
        // Kept from going where the page's edge lets it go.
        if (next == open.rect && FinePlacement.nudged(open.rect, dx, dy, bounds) != next) open.met = true
        return next
    }

    // The widget onto the session's cells, live; the readout, the grid and
    // the panel follow it.
    private fun place(open: Session) {
        val params = open.view.layoutParams as? WorkspaceCanvas.WidgetParams ?: return
        params.cellX = open.rect.left
        params.cellY = open.rect.top
        open.view.layoutParams = params
        open.panel.showAt(open.rect.left, open.rect.top)
        open.view.doOnLayout {
            if (session === open) {
                showGrid(open)
                open.panel.keepClear(it, rectOf(it))
            }
        }
    }

    private fun showGrid(open: Session) {
        val canvas = open.view.parent as? ViewGroup ?: return
        val outcome = DropOutcome.Place(open.rect)
        val view = open.view
        grid.show(
            canvas,
            DragScene(
                open.itemId, outcome, steps = FINE, guides = AlignmentGuides.Rule.Moved,
                frame = DragScene.Frame.OUTLINED
            ).also { it.lines = precision(viewModel.state.value, open.itemId, canvas) },
            PointF(view.left + view.width / 2f, view.top + view.height / 2f)
        )
    }

    private fun close(open: Session) {
        if (session !== open) return
        session = null
        grid.hide(animate = true)
        if (open.met) OverlapHint.tell(open.view.context, viewModel)
        if (open.rect == open.from) return
        viewModel.placeWidgetFinely(open.itemId, open.rect) { rebuild(open.itemId) }
    }

    // The widget's own view on its page: the anchor, or what holds it there.
    private fun canvasChild(anchor: View): View? {
        var view: View? = anchor
        while (view != null && view.parent !is WorkspaceCanvas) view = view.parent as? View
        return view
    }

    // A view's rect in the window, the panel's coordinates.
    private fun rectOf(view: View): Rect {
        val location = IntArray(2).also(view::getLocationInWindow)
        windowRect.set(location[0], location[1], location[0] + view.width, location[1] + view.height)
        return windowRect
    }

    private companion object {
        // Fine positioning's steps, for the grid, which marks the even room by
        // them; too fine to draw as lines (precision).
        val FINE = WidgetUnits.Steps(WidgetUnits.FINE, WidgetUnits.FINE)
    }
}

// Nebula: how far over the first row the screen's top is, in cells. The
// widget's own top margin counts, so what is seen of it can touch the top.
private fun screenAbove(widget: View, rows: Int): Float {
    val canvas = widget.parent as? ViewGroup
    val cell = (canvas?.height ?: 0) / rows.coerceAtLeast(1).toFloat()
    if (canvas == null || cell <= 0f) return 0f
    val top = IntArray(2).also(canvas::getLocationOnScreen)[1]
    val margin = (widget.layoutParams as? WorkspaceCanvas.WidgetParams)?.insetTop ?: 0
    return ((top + margin) / cell).coerceAtLeast(0f)
}

// Nebula: what the grid's lines mark: the steps the widget is dragged in, the
// cells themselves where those are whole.
private fun precision(state: LauncherUiState, itemId: String, canvas: View): WidgetUnits.Steps {
    val item = state.model.items.firstOrNull { it.id == itemId } ?: return WidgetUnits.WHOLES
    val (cols, rows) = state.prefs.gridCols.toFloat() to state.prefs.gridRows.toFloat()
    return WidgetDrag.steps(item, state.prefs, canvas.width / cols, canvas.height / rows)
}
