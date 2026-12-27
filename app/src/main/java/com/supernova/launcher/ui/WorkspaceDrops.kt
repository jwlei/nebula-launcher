package com.supernova.launcher.ui

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.PointF
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.children
import com.supernova.launcher.R
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.FinePlacement
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LargeIcons
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.NestedFolders
import com.supernova.launcher.data.WorkspaceGeometry
import com.supernova.launcher.data.isLargeIcon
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
    // moves on. The solved arrangement itself is recomputed at drop time.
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
        if (viewModel.state.value.prefs.desktopLocked) return false
        val model = viewModel.state.value.model
        val prefs = viewModel.state.value.prefs
        when (payload) {
            is DragPayload.ExistingItem -> {
                val movingItem = model.items.firstOrNull { it.id == payload.itemId } ?: return false
                val widget = movingItem.itemType == ItemType.WIDGET
                if (folderHover(payload, page, rawCellX, rawCellY)) {
                    // Centre-of-icon drop: the classic merge path, with the
                    // icon the hover showed, not whatever is stored at the
                    // drop cell.
                    val mergeTarget = folderTargetId(page, rawCellX, rawCellY, movingItem.id)
                    // A folder's app dropped back on its folder stays where
                    // it was, and flies back in.
                    if (mergeTarget != null && mergeTarget == movingItem.folderId) return false
                    viewModel.moveItemToWorkspace(
                        payload.itemId, page, cellX, cellY, workspaceX, workspaceY, mergeTargetId = mergeTarget
                    )
                    pulseFolderTarget(page, rawCellX, rawCellY, movingItem.id)
                    return true
                }
                val large = movingItem.isLargeIcon
                val target = when {
                    widget -> widgetDropRect(movingItem, rawCellX, rawCellY)
                    large -> largeIconRect(movingItem, rawCellX, rawCellY)
                    else -> iconRectAt(workspaceX, workspaceY, prefs.gridCols, prefs.gridRows)
                }
                val (spanX, spanY) = if (widget || large) WorkspaceGeometry.wholeSpans(target) else 1 to 1
                // Nebula: on its part on the grid, for a widget let go where
                // it hangs over the edge (FinePlacement).
                val moves = WorkspaceGeometry.solveReorder(
                    model, page, FinePlacement.onGrid(target, prefs.gridCols, prefs.gridRows),
                    prefs.gridCols, prefs.gridRows, setOf(movingItem.id)
                )
                if (moves == null && !pageHasRoom(model, page, target, spanX, spanY, setOf(movingItem.id))) {
                    Toast.makeText(context, R.string.no_room_on_page, Toast.LENGTH_SHORT).show()
                    return false
                }
                if (widget) {
                    viewModel.moveWidget(payload.itemId, page, target, moves.orEmpty())
                } else if (large) {
                    // On the 2x2 the hover outlined, centred on it.
                    val (firstX, firstY) = LargeIcons.cellOf(target)
                    viewModel.moveItemToWorkspace(
                        payload.itemId, page, firstX, firstY,
                        (target.left + target.right) / 2f / prefs.gridCols,
                        (target.top + target.bottom) / 2f / prefs.gridRows,
                        moves.orEmpty(), mergeFolders = false
                    )
                } else {
                    viewModel.moveItemToWorkspace(
                        payload.itemId, page, cellX, cellY, workspaceX, workspaceY,
                        moves.orEmpty(), mergeFolders = false
                    )
                }
                return true
            }
            is DragPayload.DrawerApp, is DragPayload.DrawerShortcut, is DragPayload.DrawerFolder -> {
                if (payload is DragPayload.DrawerFolder && !viewModel.drawerFolderHasContent(payload.group)) {
                    return false
                }
                // Only an app or a shortcut merges; folderHover is false for
                // a folder.
                if (folderHover(payload, page, rawCellX, rawCellY)) {
                    val mergeTargetId = folderTargetId(page, rawCellX, rawCellY, excludeId = null)
                    when (payload) {
                        is DragPayload.DrawerApp -> viewModel.addAppToWorkspace(
                            payload.app, page, cellX, cellY, workspaceX, workspaceY, mergeTargetId = mergeTargetId
                        )
                        is DragPayload.DrawerShortcut -> {
                            val item = host.shortcutItem(payload)
                            viewModel.addShortcutToWorkspace(
                                item.owner, payload.shortcutId, payload.label, page, cellX, cellY,
                                workspaceX, workspaceY, item.iconBase64, mergeTargetId = mergeTargetId
                            )
                        }
                        else -> return false
                    }
                    pulseFolderTarget(page, rawCellX, rawCellY, excludeId = null)
                    return true
                }
                val target = iconRectAt(workspaceX, workspaceY, prefs.gridCols, prefs.gridRows)
                val moves = WorkspaceGeometry.solveReorder(
                    model, page, target, prefs.gridCols, prefs.gridRows, emptySet()
                )
                if (moves == null && !pageHasRoom(model, page, target, 1, 1, emptySet())) {
                    Toast.makeText(context, R.string.no_room_on_page, Toast.LENGTH_SHORT).show()
                    return false
                }
                val displace = moves.orEmpty()
                when (payload) {
                    is DragPayload.DrawerApp -> viewModel.addAppToWorkspace(
                        payload.app, page, cellX, cellY, workspaceX, workspaceY, displace, mergeFolders = false
                    )
                    is DragPayload.DrawerShortcut -> {
                        val item = host.shortcutItem(payload)
                        viewModel.addShortcutToWorkspace(
                            item.owner, payload.shortcutId, payload.label, page, cellX, cellY,
                            workspaceX, workspaceY, item.iconBase64, displace, mergeFolders = false
                        )
                    }
                    is DragPayload.DrawerFolder -> viewModel.addFolderToWorkspace(
                        payload.group, payload.apps, page, cellX, cellY, workspaceX, workspaceY, displace
                    )
                    else -> Unit
                }
                return true
            }
            is DragPayload.NewWidget -> {
                val anchorX = clampAnchor(cellX, payload.spanX, prefs.gridCols)
                val anchorY = clampAnchor(cellY, payload.spanY, prefs.gridRows)
                val target = WorkspaceGeometry.cellRect(anchorX, anchorY, payload.spanX, payload.spanY)
                // No arrangement makes room: the drop is refused before any
                // widget id is allocated, so cancelling costs nothing.
                val moves = WorkspaceGeometry.solveReorder(
                    model, page, target, prefs.gridCols, prefs.gridRows, emptySet()
                ) ?: run {
                    Toast.makeText(context, R.string.no_room_on_page, Toast.LENGTH_SHORT).show()
                    return false
                }
                host.bindWidget(payload.info, WidgetController.Target.Workspace(page, anchorX, anchorY, moves))
                return true
            }
            is DragPayload.NewShortcut -> {
                // As a widget from the sheet: the neighbours in the way move
                // aside once the row's result lands, nothing is added if its
                // flow is cancelled, and with no room the flow never starts.
                val target = iconRectAt(workspaceX, workspaceY, prefs.gridCols, prefs.gridRows)
                val moves = WorkspaceGeometry.solveReorder(
                    model, page, target, prefs.gridCols, prefs.gridRows, emptySet()
                ) ?: run {
                    Toast.makeText(context, R.string.no_room_on_page, Toast.LENGTH_SHORT).show()
                    return false
                }
                host.placeShortcut(
                    payload.target, ShortcutPlacer.DropCell(page, cellX, cellY, workspaceX, workspaceY, moves)
                )
                return true
            }
        }
    }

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
        val rect = WorkspaceGeometry.itemRect(item, prefs.gridCols, prefs.gridRows)
        val steps = widgetSteps(item)
        val width = rect.right - rect.left
        val height = rect.bottom - rect.top
        val (cellWidth, cellHeight) = host.cellSizePx()
        val snap = context.resources.displayMetrics.density * WidgetDrag.SNAP_DP
        val left = WidgetDrag.Axis(rect.left, width, prefs.gridCols, steps.x)
            .start(rawCellX - HALF_CELL, snap / cellWidth.coerceAtLeast(1))
        val top = WidgetDrag.Axis(rect.top, height, prefs.gridRows, steps.y)
            .start(rawCellY - HALF_CELL, snap / cellHeight.coerceAtLeast(1))
        return WorkspaceGeometry.CellRect(left, top, left + width, top + height)
    }

    // The steps a widget, or an icon larger than a cell, moves in, on the cells as they are now. Nebula:
    // its precision's, not Fine positioning's (WidgetDrag.steps).
    fun widgetSteps(item: LauncherItem): com.supernova.launcher.data.WidgetUnits.Steps {
        val (cellWidth, cellHeight) = host.cellSizePx()
        return WidgetDrag.steps(item, viewModel.state.value.prefs, cellWidth.toFloat(), cellHeight.toFloat())
    }

    // Whether a drop that can't push its neighbours aside still has a free
    // spot on the page: the repository then places it at the nearest one,
    // and refuses it only when there is none. Refused, the picture used to
    // settle into the occupied cell and vanish - a drawer app never added,
    // a moved icon popping back to where it was.
    private fun pageHasRoom(
        model: LauncherModel,
        page: Int,
        target: WorkspaceGeometry.CellRect,
        spanX: Int,
        spanY: Int,
        excludeIds: Set<String>
    ): Boolean {
        if (WorkspaceGeometry.allowPlacementOverlap) return true
        val prefs = viewModel.state.value.prefs
        return WorkspaceGeometry.nearestFreeCell(
            model, page, (target.left + target.right) / 2f, (target.top + target.bottom) / 2f,
            spanX, spanY, prefs.gridCols, prefs.gridRows, excludeIds
        ) != null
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
            val r = WorkspaceGeometry.itemRect(item, prefs.gridCols, prefs.gridRows)
            PointF((r.left + r.right) / 2f / prefs.gridCols, (r.top + r.bottom) / 2f / prefs.gridRows)
        }
    }

    // Folder merge feedback: the icon the drop landed on swells for a beat.
    private fun pulseFolderTarget(page: Int, rawCellX: Float, rawCellY: Float, excludeId: String?) {
        val prefs = viewModel.state.value.prefs
        if (!Animations.enabled(prefs)) return
        val targetId = folderTargetId(page, rawCellX, rawCellY, excludeId) ?: return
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
        val grid = LargeIcons.Grid(prefs.gridCols, prefs.gridRows, steps = widgetSteps(item))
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
                    val r = WorkspaceGeometry.itemRect(other, prefs.gridCols, prefs.gridRows)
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
        val cols = prefs.gridCols
        val rows = prefs.gridRows
        fun snappedIconRect(): WorkspaceGeometry.CellRect {
            // Mirrors the adapter's placement(): subgrid snaps to half-cell
            // centres, otherwise the drop centres on the hovered cell.
            fun snapped(raw: Float, cell: Int, count: Int): Float =
                if (prefs.subgrid) snapToHalfCell((raw / count).coerceIn(0f, 1f), count) else (cell + HALF_CELL) / count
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
        if (viewModel.state.value.prefs.desktopLocked) return
        val (target, exclude) = hoverTargetRect(payload, cellX, cellY, rawCellX, rawCellY) ?: return
        val joins = joinedId(payload, page, rawCellX, rawCellY)
        val key = ReorderHoverKey(canvas, page, target.left, target.top, joins)
        if (key == reorderHoverKey) return
        markJoined(canvas, payload, joins)
        pendingReorder?.let(reorderHandler::removeCallbacks)
        pendingReorder = null
        if (reorderCanvas !== canvas) previewReorder(emptyMap())
        reorderHoverKey = key
        reorderCanvas = canvas
        reorderCellW = cellWidth
        reorderCellH = cellHeight
        if (joins != null) {
            previewReorder(emptyMap())
            return
        }
        val run = Runnable {
            // Left set, the drop took the preview for one still to come and put
            // the neighbours back before moving them (keepPreview).
            pendingReorder = null
            val prefs = viewModel.state.value.prefs
            // Nebula: a widget hanging over the grid's edge makes room on its
            // part on the grid, as the drop does (FinePlacement).
            val moves = WorkspaceGeometry.solveReorder(
                viewModel.state.value.model, page, FinePlacement.onGrid(target, prefs.gridCols, prefs.gridRows),
                prefs.gridCols, prefs.gridRows, exclude
            )
            previewReorder(moves.orEmpty().associate { it.itemId to (it.dCellX to it.dCellY) })
        }
        pendingReorder = run
        reorderHandler.postDelayed(run, REORDER_HOVER_DELAY_MS)
    }

    override fun cancelReorderPreview(animate: Boolean) {
        pendingReorder?.let(reorderHandler::removeCallbacks)
        pendingReorder = null
        reorderHoverKey = null
        mergeHover.show(null, viewModel.state.value.prefs.takeIf { animate })
        previewReorder(emptyMap(), animate)
        reorderCanvas = null
    }

    // Nebula: the same for an icon whose edge is dragged (WidgetResizeFrame),
    // at each step: what is in the way of its new cells slides aside, as the
    // resize will move it.
    fun previewResize(canvas: ViewGroup, itemId: String, rect: WorkspaceGeometry.CellRect?) {
        val (model, prefs) = viewModel.state.value.let { it.model to it.prefs }
        val item = model.items.firstOrNull { it.id == itemId } ?: return
        reorderCanvas = canvas
        reorderCellW = cellSize(canvas.width, prefs.gridCols)
        reorderCellH = cellSize(canvas.height, prefs.gridRows)
        val moves = rect?.let { LargeIcons.moves(model, item, it, LargeIcons.Grid(prefs.gridCols, prefs.gridRows)) }
        previewReorder(moves.orEmpty().associate { it.itemId to (it.dCellX to it.dCellY) })
    }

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

        // What an icon dropped on its middle joins, or makes a folder with.
        val FOLDER_TARGETS = setOf(ItemType.APP, ItemType.SHORTCUT, ItemType.FOLDER)
    }
}
