package com.jwlei.nebula.ui

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.PointF
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.children
import com.jwlei.nebula.R
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DropAim
import com.jwlei.nebula.data.DropOutcome
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LargeIcons
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.NestedFolders
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.data.isLargeIcon
import kotlin.math.abs

// A drawer shortcut as the item it becomes on the home screen: the app it
// belongs to, and its own icon to keep with the item.
class ShortcutItem(val owner: LaunchableApp, val iconBase64: String?)

// What a drag does to a page of the home screen: the preview while it
// hovers (the icons in the way sliding aside, a folder target left still),
// and the drop itself - a move, a new icon or widget, or a merge into a
// folder. The drag engine (LiveDragController) finds the page and the cell
// and asks here what happens there.
class WorkspaceDrops(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val host: Host
) : LiveDragController.DropTarget {

    interface Host {
        fun forEachWorkspaceIcon(action: (Int, View) -> Unit)

        // A desktop cell's size: its shape sets widget precision's step down.
        fun cellSizePx(): Pair<Int, Int>

        // Pinned to this launcher on the way.
        fun shortcutItem(shortcut: DragPayload.DrawerShortcut): ShortcutItem

        fun bindWidget(info: AppWidgetProviderInfo, target: WidgetController.Target)

        // Runs a shortcut row's flow, its result bound for this cell.
        fun placeShortcut(target: ShortcutTarget, cell: ShortcutPlacer.DropCell)
    }

    // Reorder preview ("make space"): while a drag hovers over an
    // occupied spot, the blocking items animate aside after a short pause to
    // show the layout a drop would produce, and animate back if the drag
    // moves on. The drop makes the moves of the same answer (outcomeOf).
    private val reorderHandler = Handler(Looper.getMainLooper())
    private var pendingReorder: Runnable? = null
    private var reorderHoverKey: ReorderHoverKey? = null
    private var reorderCanvas: ViewGroup? = null
    private var reorderCellW = 1
    private var reorderCellH = 1

    // Nebula: the icon or folder a drop would join, marked as the dock's is.
    private val mergeHover = MergeHover()

    // joins: the item a drop would make a folder with, or null.
    private data class ReorderHoverKey(
        val canvas: ViewGroup,
        val page: Int,
        val targetLeft: Float,
        val targetTop: Float,
        val joins: String?
    )

    // Commits a drop; false means nothing was written (the picture flies
    // back instead of settling).
    override fun onDropToWorkspace(
        payload: DragPayload,
        page: Int,
        cellX: Int,
        cellY: Int,
        workspaceX: Float,
        workspaceY: Float,
        rawCellX: Float,
        rawCellY: Float
    ): Boolean {
        // Nebula: neighbours the preview moved aside for this spot stay there:
        // reverted before an accepted drop's rebind, they snapped back and then
        // jumped. The controller reverts a refused drop (cancelReorderPreview).
        // Still reverted here: a preview not yet shown for this spot, and a new
        // widget or shortcut, whose flow may still be cancelled.
        val keepPreview = pendingReorder == null &&
            payload !is DragPayload.NewWidget && payload !is DragPayload.NewShortcut
        mergeHover.show(null, viewModel.state.value.prefs)
        if (keepPreview) reorderHoverKey = null else cancelReorderPreview(animate = false)
        previewMoves = emptyList()
        if (viewModel.state.value.prefs.home.desktopLocked) return false
        val middle = workspaceX to workspaceY
        val aim = dropAim(payload, page, LiveDragController.HoverCell(cellX, cellY, rawCellX, rawCellY), middle)
            ?: return false
        val outcome = outcomeOf(payload, aim)
        return commit(payload, aim, outcome, middle, cellX to cellY)
            .also { taken -> if (taken) tellOverlap(payload, outcome) }
    }

    // Nebula: let go on another item, which stepped aside or sent it
    // elsewhere. A new widget's or shortcut's own setup may cover the tip.
    private fun tellOverlap(payload: DragPayload, outcome: DropOutcome?) {
        val met = outcome is DropOutcome.Elsewhere || (outcome as? DropOutcome.Place)?.moves?.isNotEmpty() == true
        if (met && payload !is DragPayload.NewWidget && payload !is DragPayload.NewShortcut) {
            OverlapHint.tell(context, viewModel)
        }
    }

    private fun commit(
        payload: DragPayload, aim: DropAim, outcome: DropOutcome?, middle: Pair<Float, Float>, cell: Pair<Int, Int>
    ): Boolean {
        val page = aim.page
        return when (outcome) {
            null, DropOutcome.GoesBack -> false
            is DropOutcome.Refused -> {
                if (!OverlapHint.tell(context, viewModel)) {
                    PillToast.makeText(context, R.string.no_room_on_page, Toast.LENGTH_SHORT).show()
                }
                false
            }
            is DropOutcome.Join -> {
                // The icon the hover showed, not whatever is stored at the
                // drop cell.
                val landing = Landing(page, cell, middle, mergeTargetId = outcome.itemId)
                put(payload, landing, null).also { if (it) pulseFolderTarget(outcome.itemId) }
            }
            is DropOutcome.Place ->
                put(payload, Landing(page, cell, middle, outcome.moves), outcome.rect)
            is DropOutcome.Elsewhere -> {
                // An item of parts of a cell, whole ones there, is sized as
                // it is put on them (LauncherRepository.resolvePlacement).
                val cells = if (sameSize(outcome.rect, aim.target)) outcome.rect else aim.target
                put(payload, landingOn(page, cells), cells)
            }
        }
    }

    // Where an accepted drop is written: its cell, its middle as a part of the
    // page, and what steps aside or is joined.
    private class Landing(
        val page: Int,
        cell: Pair<Int, Int>,
        middle: Pair<Float, Float>,
        val moves: List<WorkspaceGeometry.ReorderMove> = emptyList(),
        val mergeTargetId: String? = null
    ) {
        val cellX = cell.first
        val cellY = cell.second
        val workspaceX = middle.first
        val workspaceY = middle.second
        val merges: Boolean get() = mergeTargetId != null
    }

    private fun sameSize(a: WorkspaceGeometry.CellRect, b: WorkspaceGeometry.CellRect): Boolean =
        abs((a.right - a.left) - (b.right - b.left)) < SAME_SIZE &&
            abs((a.bottom - a.top) - (b.bottom - b.top)) < SAME_SIZE

    private fun landingOn(page: Int, rect: WorkspaceGeometry.CellRect): Landing {
        val prefs = viewModel.state.value.prefs
        return Landing(
            page, rect.left.toInt() to rect.top.toInt(),
            (rect.left + rect.right) / 2f / prefs.home.gridCols to (rect.top + rect.bottom) / 2f / prefs.home.gridRows
        )
    }

    // Writes the drop. rect: the cells it takes; null when it joins a folder.
    private fun put(payload: DragPayload, at: Landing, rect: WorkspaceGeometry.CellRect?): Boolean {
        when (payload) {
            is DragPayload.ExistingItem -> putExisting(payload.itemId, at, rect)
            is DragPayload.DrawerApp -> viewModel.addAppToWorkspace(
                payload.app, at.page, at.cellX, at.cellY, at.workspaceX, at.workspaceY,
                at.moves, mergeFolders = at.merges, mergeTargetId = at.mergeTargetId
            )
            is DragPayload.DrawerShortcut -> {
                val item = host.shortcutItem(payload)
                viewModel.addShortcutToWorkspace(
                    item.owner, payload.shortcutId, payload.label, at.page, at.cellX, at.cellY,
                    at.workspaceX, at.workspaceY, item.iconBase64,
                    at.moves, mergeFolders = at.merges, mergeTargetId = at.mergeTargetId
                )
            }
            is DragPayload.DrawerFolder -> viewModel.addFolderToWorkspace(
                payload.group, payload.apps, at.page, at.cellX, at.cellY, at.workspaceX, at.workspaceY, at.moves
            )
            is DragPayload.NewWidget -> {
                val cells = rect ?: return false
                host.bindWidget(
                    payload.info,
                    WidgetController.Target.Workspace(at.page, cells.left.toInt(), cells.top.toInt(), at.moves)
                )
            }
            // As a widget from the sheet: the neighbours in the way move
            // aside once the row's result lands, nothing is added if its
            // flow is cancelled, and with no room the flow never starts.
            is DragPayload.NewShortcut -> host.placeShortcut(
                payload.target,
                ShortcutPlacer.DropCell(at.page, at.cellX, at.cellY, at.workspaceX, at.workspaceY, at.moves)
            )
        }
        return true
    }

    private fun putExisting(itemId: String, at: Landing, rect: WorkspaceGeometry.CellRect?) {
        val prefs = viewModel.state.value.prefs
        val item = viewModel.state.value.model.items.firstOrNull { it.id == itemId } ?: return
        if (rect != null && item.itemType == ItemType.WIDGET) {
            viewModel.moveWidget(itemId, at.page, rect, at.moves)
        } else if (rect != null && item.isLargeIcon) {
            // On the cells the hover framed, centred on them.
            val (firstX, firstY) = LargeIcons.cellOf(rect)
            viewModel.moveItemToWorkspace(
                itemId, at.page, firstX, firstY,
                (rect.left + rect.right) / 2f / prefs.home.gridCols,
                (rect.top + rect.bottom) / 2f / prefs.home.gridRows, at.moves, mergeFolders = false
            )
        } else {
            viewModel.moveItemToWorkspace(
                itemId, at.page, at.cellX, at.cellY, at.workspaceX, at.workspaceY,
                at.moves, mergeFolders = at.merges, mergeTargetId = at.mergeTargetId
            )
        }
    }

    // A drop's aim: an icon's by its middle on the page, which the settling
    // picture flies to, and the rest as the hover has it (hoverTargetRect).
    private fun dropAim(
        payload: DragPayload,
        page: Int,
        cell: LiveDragController.HoverCell,
        middle: Pair<Float, Float>
    ): DropAim? {
        val prefs = viewModel.state.value.prefs
        val aim = hoverAim(payload, page, cell)
        val moving = viewModel.state.value.model.items.firstOrNull { it.id == aim?.movingId }
        val byCells = payload is DragPayload.NewWidget || moving?.itemType == ItemType.WIDGET ||
            moving?.isLargeIcon == true
        val target = iconRectAt(middle.first, middle.second, prefs.home.gridCols, prefs.home.gridRows)
        return if (byCells) aim else aim?.copy(target = target)
    }

    private fun hoverAim(payload: DragPayload, page: Int, cell: LiveDragController.HoverCell): DropAim? {
        val (target, _) = hoverTargetRect(payload, cell.x, cell.y, cell.rawX, cell.rawY) ?: return null
        return DropAim(
            page, target, (payload as? DragPayload.ExistingItem)?.itemId, joinedId(payload, page, cell.rawX, cell.rawY),
            onlyThere = payload is DragPayload.NewWidget || payload is DragPayload.NewShortcut
        )
    }

    // The last answer, kept while the drag stays over one target: the hover
    // asks at every move, and a full page takes a search to say no.
    private class Reckoned(
        val state: LauncherUiState,
        val payload: DragPayload,
        val aim: DropAim,
        val outcome: DropOutcome
    ) {
        fun answers(state: LauncherUiState, payload: DragPayload, aim: DropAim): Boolean =
            this.state.model === state.model && this.state.prefs === state.prefs &&
                this.payload == payload && this.aim == aim
    }

    private var reckoned: Reckoned? = null

    private fun outcomeOf(payload: DragPayload, aim: DropAim?): DropOutcome? {
        val state = viewModel.state.value
        if (aim == null || state.prefs.home.desktopLocked) return null
        val known = reckoned?.takeIf { it.answers(state, payload, aim) }
            ?: Reckoned(state, payload, aim, reckon(state, payload, aim)).also { reckoned = it }
        return known.outcome
    }

    private fun reckon(state: LauncherUiState, payload: DragPayload, aim: DropAim): DropOutcome =
        if (payload is DragPayload.DrawerFolder && !viewModel.drawerFolderHasContent(payload.group)) {
            DropOutcome.GoesBack
        } else {
            DropOutcome.of(state.model, aim, state.prefs.home.gridCols to state.prefs.home.gridRows)
        }

    override fun hoverOutcome(payload: DragPayload, page: Int, cell: LiveDragController.HoverCell): DropOutcome? =
        outcomeOf(payload, hoverAim(payload, page, cell))

    // Where a placed widget dropped here lands, in cells, keeping its size:
    // its top-left on the hovered cell, or with a widget precision finer
    // than whole cells on the nearest step of it (WidgetUnits). rawCellX is
    // the drop point, half a cell in from the picture's top-left.
    // Nebula: the steps count from where the widget is, so a finely placed
    // one keeps its offset (Fine positioning). It lands on the grid, or no
    // further past its edge than it already hung, and on a fine grid is
    // pulled onto the page's middle when let go right by it (WidgetDrag).
    private fun widgetDropRect(item: LauncherItem, rawCellX: Float, rawCellY: Float): WorkspaceGeometry.CellRect {
        val prefs = viewModel.state.value.prefs
        val rect = WorkspaceGeometry.itemRect(item, prefs.home.gridCols, prefs.home.gridRows)
        val steps = widgetSteps(item)
        // Nebula: no larger than the page: one out of a dock with more
        // columns than the page has (DockSpans) would find no room on it.
        val width = (rect.right - rect.left).coerceAtMost(prefs.home.gridCols.toFloat())
        val height = (rect.bottom - rect.top).coerceAtMost(prefs.home.gridRows.toFloat())
        val (cellWidth, cellHeight) = host.cellSizePx()
        val snap = context.resources.displayMetrics.density * WidgetDrag.SNAP_DP
        val left = WidgetDrag.Axis(rect.left, width, prefs.home.gridCols, steps.x)
            .start(rawCellX - HALF_CELL, snap / cellWidth.coerceAtLeast(1))
        val top = WidgetDrag.Axis(rect.top, height, prefs.home.gridRows, steps.y)
            .start(rawCellY - HALF_CELL, snap / cellHeight.coerceAtLeast(1))
        return WorkspaceGeometry.CellRect(left, top, left + width, top + height)
    }

    // The steps a widget, or an icon larger than a cell, moves in, on the cells as they are now. Nebula:
    // its precision's, not Fine positioning's (WidgetDrag.steps).
    fun widgetSteps(item: LauncherItem): com.jwlei.nebula.data.WidgetUnits.Steps {
        val (cellWidth, cellHeight) = host.cellSizePx()
        return WidgetDrag.steps(item, viewModel.state.value.prefs, cellWidth.toFloat(), cellHeight.toFloat())
    }

    // Nebula: the item a drop here joins, as folderHover and folderTargetId
    // pick it for onDropToWorkspace; null when it lands on its own.
    private fun joinedId(payload: DragPayload, page: Int, rawCellX: Float, rawCellY: Float): String? =
        if (folderHover(payload, page, rawCellX, rawCellY)) {
            folderTargetId(page, rawCellX, rawCellY, (payload as? DragPayload.ExistingItem)?.itemId)
        } else {
            null
        }

    // Nebula: the icon in the tile and not the tile, whose own animations are
    // the preview's slide and the drop's pulse. Not for an app over the
    // folder it came from: dropped there it only goes back.
    private fun markJoined(canvas: ViewGroup, payload: DragPayload, joins: String?) {
        val state = viewModel.state.value
        val dragged = (payload as? DragPayload.ExistingItem)?.itemId
        val from = state.model.items.firstOrNull { it.id == dragged }?.folderId
        val tile = joins?.takeIf { it != from }?.let { id ->
            canvas.children.firstOrNull { it.getTag(R.id.tag_item_id) == id }
        }
        mergeHover.show(tile?.findViewById<View>(R.id.icon), state.prefs)
    }

    // Nebula: that item's centre.
    override fun mergeCentre(payload: DragPayload, page: Int, rawCellX: Float, rawCellY: Float): PointF? {
        val targetId = joinedId(payload, page, rawCellX, rawCellY) ?: return null
        val prefs = viewModel.state.value.prefs
        return viewModel.state.value.model.items.firstOrNull { it.id == targetId }?.let { item ->
            val r = WorkspaceGeometry.itemRect(item, prefs.home.gridCols, prefs.home.gridRows)
            PointF((r.left + r.right) / 2f / prefs.home.gridCols, (r.top + r.bottom) / 2f / prefs.home.gridRows)
        }
    }

    // Folder merge feedback: the icon the drop landed on swells for a beat.
    private fun pulseFolderTarget(targetId: String) {
        val prefs = viewModel.state.value.prefs
        if (!Animations.enabled(prefs)) return
        host.forEachWorkspaceIcon { _, view ->
            if (view.getTag(R.id.tag_item_id) != targetId) return@forEachWorkspaceIcon
            val duration = Animations.duration(prefs, FOLDER_PULSE_MS)
            view.animate().scaleX(FOLDER_PULSE_SCALE).scaleY(FOLDER_PULSE_SCALE).setDuration(duration)
                .withEndAction {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(duration).start()
                }
                .start()
        }
    }

    // The cells a large icon dropped here takes, by the picture's centre
    // (`rawCellX`, `rawCellY`): on Grid precision's steps, as a widget.
    private fun largeIconRect(item: LauncherItem, rawCellX: Float, rawCellY: Float): WorkspaceGeometry.CellRect {
        val prefs = viewModel.state.value.prefs
        val grid = LargeIcons.Grid(prefs.home.gridCols, prefs.home.gridRows, steps = widgetSteps(item))
        return LargeIcons.dropRect(item, rawCellX, rawCellY, grid)
    }

    // The one-cell square an icon occupies when dropped at a normalized
    // position - the same rect WorkspaceGeometry.itemRect derives for it.
    private fun iconRectAt(workspaceX: Float, workspaceY: Float, cols: Int, rows: Int): WorkspaceGeometry.CellRect {
        val cx = workspaceX * cols
        val cy = workspaceY * rows
        return WorkspaceGeometry.CellRect(cx - HALF_CELL, cy - HALF_CELL, cx + HALF_CELL, cy + HALF_CELL)
    }

    // The centre-zone rule: hovering the middle of a folder-eligible item
    // still means "merge into a folder"; anywhere else means "make space".
    private fun folderHover(payload: DragPayload, page: Int, rawCellX: Float, rawCellY: Float): Boolean {
        val excludeId: String?
        when (payload) {
            is DragPayload.DrawerApp, is DragPayload.DrawerShortcut -> excludeId = null
            // A drawer folder makes a new home folder where it lands.
            is DragPayload.DrawerFolder -> return false
            is DragPayload.ExistingItem -> {
                val item = viewModel.state.value.model.items.firstOrNull { it.id == payload.itemId } ?: return false
                // A folder goes into another folder (#369), and makes none
                // with an icon.
                if (item.itemType != ItemType.APP && item.itemType != ItemType.SHORTCUT &&
                    item.itemType != ItemType.FOLDER
                ) {
                    return false
                }
                // A large icon makes room where it lands rather than a folder.
                if (item.isLargeIcon) return false
                excludeId = item.id
            }
            // Nor does a sheet's widget or shortcut row, still to be made.
            is DragPayload.NewWidget, is DragPayload.NewShortcut -> return false
        }
        return folderTargetId(page, rawCellX, rawCellY, excludeId) != null
    }

    // The item whose centre zone the hover is in, if the dragged one (by
    // excludeId) can go into a folder with it: any icon for an app or a
    // shortcut, a folder that isn't inside it for a folder.
    private fun folderTargetId(page: Int, rawCellX: Float, rawCellY: Float, excludeId: String?): String? {
        val prefs = viewModel.state.value.prefs
        val items = viewModel.state.value.model.items
        val moving = excludeId?.let { id -> items.firstOrNull { it.id == id } }
        fun joinable(other: LauncherItem) = moving?.itemType != ItemType.FOLDER ||
            other.itemType == ItemType.FOLDER && NestedFolders.canHold(items, other.id, moving)
        return items.firstOrNull { other ->
            other.container == ContainerType.WORKSPACE && other.page == page && other.id != excludeId &&
                other.itemType in FOLDER_TARGETS && joinable(other) &&
                run {
                    val r = WorkspaceGeometry.itemRect(other, prefs.home.gridCols, prefs.home.gridRows)
                    abs((r.left + r.right) / 2f - rawCellX) <= FOLDER_CENTER_ZONE &&
                        abs((r.top + r.bottom) / 2f - rawCellY) <= FOLDER_CENTER_ZONE
                }
        }?.id
    }

    // The rect a drop at this hover position would occupy, plus the dragged
    // item to exclude from collision - null when the payload can't reorder.
    override fun hoverTargetRect(
        payload: DragPayload,
        cellX: Int,
        cellY: Int,
        rawCellX: Float,
        rawCellY: Float
    ): Pair<WorkspaceGeometry.CellRect, Set<String>>? {
        val prefs = viewModel.state.value.prefs
        val cols = prefs.home.gridCols
        val rows = prefs.home.gridRows
        fun snappedIconRect(): WorkspaceGeometry.CellRect {
            // Mirrors the adapter's placement(): subgrid snaps to half-cell
            // centres, otherwise the drop centres on the hovered cell.
            fun snapped(raw: Float, cell: Int, count: Int): Float =
                if (prefs.home.subgrid) snapToHalfCell(
                    (raw / count).coerceIn(0f, 1f), count
                ) else (cell + HALF_CELL) / count
            val wx = snapped(rawCellX, cellX, cols)
            val wy = snapped(rawCellY, cellY, rows)
            return iconRectAt(wx, wy, cols, rows)
        }
        fun widgetRect(spanX: Int, spanY: Int) = WorkspaceGeometry.cellRect(
            clampAnchor(cellX, spanX, cols), clampAnchor(cellY, spanY, rows), spanX, spanY
        )
        return when (payload) {
            is DragPayload.DrawerApp, is DragPayload.DrawerShortcut, is DragPayload.DrawerFolder,
            is DragPayload.NewShortcut -> snappedIconRect() to emptySet()
            is DragPayload.ExistingItem -> {
                val item = viewModel.state.value.model.items.firstOrNull { it.id == payload.itemId } ?: return null
                if (item.itemType == ItemType.WIDGET) {
                    widgetDropRect(item, rawCellX, rawCellY) to setOf(item.id)
                } else if (item.isLargeIcon) {
                    largeIconRect(item, rawCellX, rawCellY) to setOf(item.id)
                } else {
                    snappedIconRect() to setOf(item.id)
                }
            }
            is DragPayload.NewWidget -> widgetRect(payload.spanX, payload.spanY) to emptySet()
        }
    }

    override fun onDragOverWorkspace(
        payload: DragPayload,
        page: Int,
        canvas: ViewGroup,
        cellWidth: Int,
        cellHeight: Int,
        cellX: Int,
        cellY: Int,
        rawCellX: Float,
        rawCellY: Float
    ) {
        if (viewModel.state.value.prefs.home.desktopLocked) return
        val aim = hoverAim(payload, page, LiveDragController.HoverCell(cellX, cellY, rawCellX, rawCellY)) ?: return
        val (target, joins) = aim.target to aim.joins
        val key = ReorderHoverKey(canvas, page, target.left, target.top, joins)
        if (key == reorderHoverKey) return
        markJoined(canvas, payload, joins)
        pendingReorder?.let(reorderHandler::removeCallbacks)
        pendingReorder = null
        if (reorderCanvas !== canvas) previewReorder(emptyList())
        reorderHoverKey = key
        reorderCanvas = canvas
        reorderCellW = cellWidth
        reorderCellH = cellHeight
        if (joins != null) {
            previewReorder(emptyList())
            return
        }
        val run = Runnable {
            // Left set, the drop took the preview for one still to come and put
            // the neighbours back before moving them (keepPreview).
            pendingReorder = null
            val outcome = outcomeOf(payload, aim)
            previewReorder((outcome as? DropOutcome.Place)?.moves.orEmpty())
            onPreview()
        }
        pendingReorder = run
        reorderHandler.postDelayed(run, HoldDelay.wait(REORDER_HOVER_DELAY_MS))
    }

    override fun cancelReorderPreview(animate: Boolean) {
        pendingReorder?.let(reorderHandler::removeCallbacks)
        pendingReorder = null
        reorderHoverKey = null
        mergeHover.show(null, viewModel.state.value.prefs.takeIf { animate })
        previewReorder(emptyList(), animate)
        reorderCanvas = null
    }

    // Nebula: the same for an icon whose edge is dragged (WidgetResizeFrame),
    // at each step: what is in the way of its new cells slides aside, as the
    // resize will move it.
    // Returns what slid aside, for the grid's free cells.
    fun previewResize(
        canvas: ViewGroup,
        itemId: String,
        rect: WorkspaceGeometry.CellRect?
    ): List<WorkspaceGeometry.ReorderMove> {
        val (model, prefs) = viewModel.state.value.let { it.model to it.prefs }
        val item = model.items.firstOrNull { it.id == itemId } ?: return emptyList()
        reorderCanvas = canvas
        reorderCellW = cellSize(canvas.width, prefs.home.gridCols)
        reorderCellH = cellSize(canvas.height, prefs.home.gridRows)
        val moves = rect?.let {
            LargeIcons.moves(model, item, it, LargeIcons.Grid(prefs.home.gridCols, prefs.home.gridRows))
        }
        return moves.orEmpty().also { previewReorder(offsets(it), animate = true) }
    }

    // What the hovered page shows moved aside, and who is told as that comes
    // after a pause, with no move of the finger (LiveDragController's grid).
    override var previewMoves: List<WorkspaceGeometry.ReorderMove> = emptyList()
        private set
    override var onPreview: () -> Unit = {}

    private fun previewReorder(moves: List<WorkspaceGeometry.ReorderMove>, animate: Boolean = true) {
        previewMoves = moves
        previewReorder(offsets(moves), animate)
    }

    private fun offsets(moves: List<WorkspaceGeometry.ReorderMove>): Map<String, Pair<Int, Int>> =
        moves.associate { it.itemId to (it.dCellX to it.dCellY) }

    // Shifts the hovered page's children by cell deltas (empty map reverts).
    // Only the translation moves; the model stays untouched until the drop.
    // Deltas are applied RELATIVE to each child's resting translation, the
    // base captured the first time the preview moves it. The canvas lays
    // icons out on their point and widgets on their cells, so that rest is
    // zero after a bind - but the base, not zero, is what a revert returns to.
    private fun previewReorder(offsets: Map<String, Pair<Int, Int>>, animate: Boolean = true) {
        val canvas = reorderCanvas ?: return
        val useAnim = animate && Animations.enabled(viewModel.state.value.prefs)
        for (i in 0 until canvas.childCount) {
            val child = canvas.getChildAt(i)
            val id = child.getTag(R.id.tag_item_id) as? String ?: continue
            val delta = offsets[id]
            val storedBase = child.getTag(R.id.tag_preview_base) as? PointF
            // Never touched by the preview and not shifting now: leave it
            // alone rather than trusting translation zero to be its home.
            if (delta == null && storedBase == null) continue
            val base = storedBase
                ?: PointF(child.translationX, child.translationY).also { child.setTag(R.id.tag_preview_base, it) }
            val tx = base.x + (delta?.first ?: 0) * reorderCellW.toFloat()
            val ty = base.y + (delta?.second ?: 0) * reorderCellH.toFloat()
            if (child.translationX == tx && child.translationY == ty) continue
            if (useAnim) {
                child.animate().translationX(tx).translationY(ty)
                    .setDuration(Animations.duration(viewModel.state.value.prefs, REORDER_ANIM_MS))
                    // Already on screen and only moving aside.
                    .setInterpolator(Motion.MOVE)
                    .start()
            } else {
                child.animate().cancel()
                child.translationX = tx
                child.translationY = ty
            }
        }
    }

    private companion object {
        // Reorder: how long a drag must hover one spot before items move
        // aside, how fast they slide, and how large the folder-merge centre
        // zone of an icon is (in cells, each side of the centre).
        const val REORDER_HOVER_DELAY_MS = 250L
        const val REORDER_ANIM_MS = Motion.REORDER_SHIFT_MS
        const val FOLDER_CENTER_ZONE = 0.35f
        const val FOLDER_PULSE_SCALE = 1.18f
        const val FOLDER_PULSE_MS = 90L

        // An icon's point is its centre, half a cell in from its cell's edge.
        const val HALF_CELL = 0.5f

        // In cells, far below a step.
        const val SAME_SIZE = 0.01f

        // What an icon dropped on its middle joins, or makes a folder with.
        val FOLDER_TARGETS = setOf(ItemType.APP, ItemType.SHORTCUT, ItemType.FOLDER)
    }
}
