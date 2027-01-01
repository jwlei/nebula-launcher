package com.jwlei.nebula.ui

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import com.jwlei.nebula.R
import com.jwlei.nebula.data.AccessibleMoves
import com.jwlei.nebula.data.AccessibleMoves.Move
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DockRows
import com.jwlei.nebula.data.DockSpans
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.WorkspaceGeometry

// Moving a home screen icon is a long-press and a drag, which a screen
// reader or a switch can't perform. Each dock and desktop item offers Move
// item instead (among the host's quickActions), which lets it pick the spot
// (MoveItemMode), as the reference launcher's does (#607). Widgets also
// offer resize actions. Only build the list when a service asks for it.
// Nebula: beside Move item, a dock icon goes a slot along, trading places
// with the one there, and a widget a page over (AccessibleMoves).
class ItemMoveActions(private val host: Host) {

    interface Host {
        fun state(): LauncherUiState
        fun moveToDock(itemId: String, rank: Int)
        fun moveWidget(itemId: String, target: AccessibleMoves.Target.Area)
        // A widget's new cells on its page; done says whether there was room.
        fun placeWidget(itemId: String, rect: WorkspaceGeometry.CellRect, done: (Boolean) -> Unit)
        // Nebula: a docked widget's new size, in the dock's cells (DockSpans).
        fun resizeDocked(itemId: String, spanX: Int, spanY: Int, done: (Boolean) -> Unit)
        fun announce(text: CharSequence)
        // Runs then, on a locked desktop once its padlock is held (DesktopLock).
        // what: the action's name, for the padlock to say.
        fun onceUnlocked(what: Int, then: () -> Unit)
        // The item's everyday menu rows (IconActionPlan), Move item first.
        fun quickActions(itemId: String): List<IconAction>
    }

    // Move item leads the icon's actions (the host's quickActions), as it
    // leads its menu's everyday rows (#615).
    fun attach(view: View, itemId: String) = IconActions.attach(view) { actions(view.context, itemId) }

    // Resize from the right and bottom edges, one cell at a time. Nebula: for
    // the home screen's icons and folders as for its widgets.
    fun attachSized(view: View, itemId: String) {
        ViewCompat.setAccessibilityDelegate(view, object : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                IconActions.addTo(host, info, actions(host.context, itemId))
                widgetChanges(itemId).forEach { change ->
                    info.addAction(AccessibilityActionCompat(change.action, host.context.getString(change.label)))
                }
            }

            override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
                val change = widgetChanges(itemId).firstOrNull { it.action == action }
                    ?: return IconActions.perform(actions(host.context, itemId), action) ||
                        super.performAccessibilityAction(host, action, args)
                val said = { placed: Boolean ->
                    val message = if (placed) R.string.a11y_resized else R.string.a11y_no_room
                    this@ItemMoveActions.host.announce(host.context.getString(message))
                }
                this@ItemMoveActions.host.onceUnlocked(change.label) {
                    val docked = change.dockSpan
                    if (docked != null) {
                        this@ItemMoveActions.host.resizeDocked(itemId, docked.first, docked.second, said)
                    } else {
                        this@ItemMoveActions.host.placeWidget(itemId, change.rect, said)
                    }
                }
                return true
            }
        })
    }

    // dockSpan: a docked widget's new size instead, in the dock's cells.
    private class WidgetChange(
        val action: Int,
        val label: Int,
        val rect: WorkspaceGeometry.CellRect,
        val dockSpan: Pair<Int, Int>? = null
    )

    // Nebula: a docked widget's sizes, a cell at a time as on a page.
    private fun dockChanges(state: LauncherUiState, widget: LauncherItem): List<WidgetChange> {
        val grid = DockSpans.Grid.of(state.prefs)
        val block = DockSpans.shown(state.model.items, grid).firstOrNull { it.item.id == widget.id && it.isWidget }
        return block?.resizes(grid).orEmpty().map { (resize, span) ->
            val (action, label) = DOCK_SIZES.getValue(resize)
            WidgetChange(action, label, WorkspaceGeometry.cellRect(0, 0, span.first, span.second), span)
        }
    }

    private fun widgetChanges(itemId: String): List<WidgetChange> {
        val state = host.state()
        val item = itemOf(state, itemId)
        return when (item?.container) {
            ContainerType.DOCK -> dockChanges(state, item)
            ContainerType.WORKSPACE -> pageChanges(state, item)
            else -> emptyList()
        }
    }

    private fun pageChanges(state: LauncherUiState, widget: LauncherItem): List<WidgetChange> {
        val cols = state.prefs.home.gridCols
        val rows = state.prefs.home.gridRows
        val r = WorkspaceGeometry.itemRect(widget, cols, rows)
        val width = r.right - r.left
        val height = r.bottom - r.top
        return listOfNotNull(
            WidgetChange(R.id.a11y_wider, R.string.a11y_wider, r.copy(right = r.right + 1f))
                .takeIf { r.right <= cols - 1f },
            WidgetChange(R.id.a11y_narrower, R.string.a11y_narrower, r.copy(right = r.right - 1f))
                .takeIf { width >= 2f },
            WidgetChange(R.id.a11y_taller, R.string.a11y_taller, r.copy(bottom = r.bottom + 1f))
                .takeIf { r.bottom <= rows - 1f },
            WidgetChange(R.id.a11y_shorter, R.string.a11y_shorter, r.copy(bottom = r.bottom - 1f))
                .takeIf { height >= 2f }
        )
    }

    private fun itemOf(state: LauncherUiState, itemId: String): LauncherItem? =
        state.model.items.firstOrNull { it.id == itemId }

    // Nebula: the host's everyday rows, then the moves of its own.
    private fun actions(context: Context, itemId: String): List<IconAction> =
        host.quickActions(itemId) + offered(itemId).map { move ->
            val (id, label) = ACTIONS.getValue(move)
            IconAction(id, label) { host.onceUnlocked(label) { perform(context, itemId, move) } }
        }

    private fun grid(state: LauncherUiState) = AccessibleMoves.Grid(
        state.prefs.home.gridCols,
        state.prefs.home.gridRows,
        if (state.prefs.dock.dockEnabled) DockRows.slots(state.prefs) else 0,
        DockRows.rows(state.prefs),
        state.prefs.dock.dockPages.coerceAtLeast(1)
    )

    // A desktop icon's steps are Move item's to make: of AccessibleMoves,
    // only a dock icon's along the dock and a widget's to another page.
    private fun offered(itemId: String): List<Move> {
        val state = host.state()
        val item = itemOf(state, itemId) ?: return emptyList()
        val kept = if (item.itemType == ItemType.WIDGET) WIDGET_MOVES else DOCK_MOVES
        return AccessibleMoves.offered(state.model, item, grid(state)).filter { it in kept }
    }

    private fun perform(context: Context, itemId: String, move: Move) {
        val state = host.state()
        val item = itemOf(state, itemId) ?: return
        val target = AccessibleMoves.target(state.model, item, move, grid(state), state.currentPage)
        // Said first: a move to another dock page then says that page.
        host.announce(context.getString(if (target == null) R.string.a11y_no_room else R.string.a11y_moved))
        when (target) {
            is AccessibleMoves.Target.Area -> host.moveWidget(itemId, target)
            is AccessibleMoves.Target.Dock -> host.moveToDock(itemId, target.rank)
            // No kept move ends on an icon's cell.
            is AccessibleMoves.Target.Cell, null -> Unit
        }
    }

    companion object {
        // Nebula: a docked widget's sizes, as an action's id and its name;
        // its menu offers the same (LauncherActivity).
        val DOCK_SIZES: Map<DockSpans.Resize, Pair<Int, Int>> = mapOf(
            DockSpans.Resize.WIDER to (R.id.a11y_wider to R.string.a11y_wider),
            DockSpans.Resize.NARROWER to (R.id.a11y_narrower to R.string.a11y_narrower),
            DockSpans.Resize.TALLER to (R.id.a11y_taller to R.string.a11y_taller),
            DockSpans.Resize.SHORTER to (R.id.a11y_shorter to R.string.a11y_shorter)
        )

        private val DOCK_MOVES = setOf(Move.EARLIER, Move.LATER)
        private val WIDGET_MOVES = setOf(Move.PREVIOUS_PAGE, Move.NEXT_PAGE)
        private val ACTIONS: Map<Move, Pair<Int, Int>> = mapOf(
            Move.PREVIOUS_PAGE to (R.id.a11y_move_previous_page to R.string.a11y_move_previous_page),
            Move.NEXT_PAGE to (R.id.a11y_move_next_page to R.string.a11y_move_next_page),
            Move.EARLIER to (R.id.a11y_move_earlier to R.string.a11y_move_earlier),
            Move.LATER to (R.id.a11y_move_later to R.string.a11y_move_later)
        )
    }
}
