package com.jwlei.nebula.ui

import com.jwlei.nebula.data.ownMargins
import android.content.res.Configuration
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import androidx.core.view.doOnLayout
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.jwlei.nebula.modes.HomePiece
import com.jwlei.nebula.modes.homePiece
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.theme.WidgetRoom
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.gestureKey
import com.jwlei.nebula.data.isBlurPanel
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LauncherRepository
import com.jwlei.nebula.data.FinePlacement
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.data.isLargeIcon
import com.jwlei.nebula.databinding.ViewWorkspaceAddPageBinding
import com.jwlei.nebula.databinding.ViewWorkspacePageBinding
import com.jwlei.nebula.widget.WidgetResizeFrame
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

// How much of the desktop's vertical padding survives in landscape. The pref
// is a portrait number of dp; the same value against a landscape window is a
// far larger share of a much shorter height.
// Nebula: the gaps under the grid shrink by it as well (BottomChrome).
internal const val LANDSCAPE_PADDING_V_SCALE = 0.45f

// The page padding above and below the grid, in pixels. The dock chrome
// spaces the page indicator and the swipe arrow in the one under it.
internal fun pagePaddingVPx(paddingDp: Int, density: Float, landscape: Boolean): Int =
    (paddingDp * density * if (landscape) LANDSCAPE_PADDING_V_SCALE else 1f).toInt()

// Snaps a normalized coordinate to the nearest half-cell step, e.g. on a
// 4-column grid: 0.125, 0.25, 0.375, ... - subgrid positioning, where
// an icon centres on a cell or on the line between two. The outermost steps
// are left out so the icon's one-cell footprint stays on the grid.
internal fun snapToHalfCell(normalized: Float, cellCount: Int): Float {
    val steps = max(1, cellCount) * 2
    val step = (normalized * steps).roundToInt().coerceIn(1, steps - 1)
    return step.toFloat() / steps
}

// Converts a raw canvas position into the cell + snapped float coordinates a
// drop produces, plus the unsnapped position in cell units (for the folder
// centre test): [cellX, cellY, workspaceX, workspaceY, rawCellX, rawCellY].
// Nebula: the unsnapped position is not held to the canvas: a widget placed
// past its edge with Fine positioning is aimed from there when it is dragged
// (WorkspaceDrops.widgetDropRect). No folder's centre is that far out.
// Shared by the page's tap path and the drag layer's hover/drop path so both
// agree on where a point lands.
internal fun workspacePlacement(
    canvasWidth: Int,
    canvasHeight: Int,
    cols: Int,
    rows: Int,
    subgrid: Boolean,
    rawX: Float,
    rawY: Float
): FloatArray {
    val cellWidth = max(1, canvasWidth / max(1, cols))
    val cellHeight = max(1, canvasHeight / max(1, rows))
    val x = rawX.coerceIn(0f, canvasWidth.toFloat())
    val y = rawY.coerceIn(0f, canvasHeight.toFloat())
    val cellX = (x / cellWidth).toInt().coerceIn(0, cols - 1)
    val cellY = (y / cellHeight).toInt().coerceIn(0, rows - 1)
    val normX = (x / max(1f, canvasWidth.toFloat())).coerceIn(0f, 1f)
    val normY = (y / max(1f, canvasHeight.toFloat())).coerceIn(0f, 1f)
    val wx: Float
    val wy: Float
    if (subgrid) {
        wx = snapToHalfCell(normX, cols)
        wy = snapToHalfCell(normY, rows)
    } else {
        wx = (cellX + 0.5f) / cols
        wy = (cellY + 0.5f) / rows
    }
    return floatArrayOf(cellX.toFloat(), cellY.toFloat(), wx, wy, rawX / cellWidth, rawY / cellHeight)
}

// The same placement from a live canvas and the current prefs.
internal fun workspacePlacement(canvas: View, prefs: LauncherPrefs, rawX: Float, rawY: Float): FloatArray {
    val width = canvas.width.takeIf { it > 0 } ?: canvas.resources.displayMetrics.widthPixels
    val height = canvas.height.takeIf { it > 0 } ?: canvas.resources.displayMetrics.heightPixels
    return workspacePlacement(width, height, prefs.home.gridCols, prefs.home.gridRows, prefs.home.subgrid, rawX, rawY)
}

// Nebula: where the items missing from a page's canvas go back in, lowest
// first, so its order, which is its stacking, is whole again. order: the
// page's items; drawn: what is on the canvas, by id. Null where that isn't the
// page's own in its order (a resize frame among it): then it is built anew.
internal fun missingPlaces(order: List<String>, drawn: List<String?>): Map<String, Int>? {
    val there = drawn.toSet()
    if (order.filter { it in there } != drawn) return null
    return order.withIndex().filter { it.value !in there }.associate { it.value to it.index }
}

class WorkspacePagerAdapter(private val host: Host) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    interface Host {
        fun state(): LauncherUiState
        fun viewForItem(item: LauncherItem): View
        fun reportWidgetSize(item: LauncherItem, view: View)
        fun onCanvasLongPress()
        fun onCanvasTap(page: Int, cellX: Int, cellY: Int, workspaceX: Float, workspaceY: Float)

        // Edit mode's add-page slot: its "+" asks for a real page; a tap on
        // the rest of the slot is a tap on empty page space.
        fun onAddPageTap()
        fun onAddPageBackgroundTap()

        // Short-and-wide window. Part of a page's signature because it moves
        // the padding and the cell arithmetic while nothing in the prefs
        // changes at all.
        fun landscape(): Boolean

        // The item whose drop is still settling in the drag layer: a rebind
        // that lands mid-flight adds its view hidden, so the item is not seen
        // twice, and the layer shows it once the picture has arrived.
        fun isSettling(itemId: String): Boolean

        // The page has been built into this canvas. A widget resize frame the
        // bind left standing goes back around its widget here, or comes down
        // if its widget isn't on this canvas.
        fun onPageBound(canvas: ViewGroup)
    }

    private var pageCount: Int = 1
    // Infinite scroll: expose the pages three times over and keep the pager in
    // the middle copy (recenterIfNeeded), so a neighbour always exists on both
    // sides and the invisible jump lands on identical content.
    private var looping = false
    // Edit mode's add-page slot: one position past the last real
    // page, in every copy while looping, drawn as a "+" instead of a canvas.
    private var addSlot = false
    // Edit mode left while the pager sat on the slot: the pager slides back
    // onto the last page first and the slot goes once it has settled
    // (onPagerIdle), so the exit doesn't cut.
    private var slotRemovalPending = false
    // Signature of what each page is currently displaying, so untouched pages
    // are left alone instead of being torn down on every state emission.
    private val renderedPages = mutableMapOf<Int, String>()

    val realPageCount: Int get() = pageCount

    // Positions per copy: the real pages plus the slot while it is up.
    private val span: Int get() = pageCount + if (addSlot) 1 else 0

    // The slot reports as the page past the last one.
    fun realPage(position: Int): Int = if (looping) position % span else position

    fun isAddPage(position: Int): Boolean = addSlot && realPage(position) == pageCount

    // While looping, the last position of each copy scrolls onto the next
    // copy's first page: the wrap from the last page round to the first.
    fun wrapsAfter(position: Int): Boolean = looping && realPage(position) == span - 1

    // Target position for a programmatic jump to a real page: the middle copy
    // while looping, the page itself otherwise.
    fun centerPosition(realPage: Int): Int {
        val page = realPage.coerceIn(0, span - 1)
        return if (looping) span + page else page
    }

    fun recenterIfNeeded(pager: ViewPager2) {
        if (!looping) return
        val position = pager.currentItem
        if (position < span || position >= span * 2) {
            pager.turnTo(centerPosition(realPage(position)), false)
        }
    }

    // The pager came to rest: a slot removal that waited for the slide back
    // onto the last page runs now, then the loop recentres as usual.
    fun onPagerIdle(pager: ViewPager2) {
        if (slotRemovalPending) {
            slotRemovalPending = false
            removeSlot(pager)
        }
        recenterIfNeeded(pager)
    }

    // Edit mode opening and closing. Nothing to add past the page limit.
    fun setAddPageSlot(show: Boolean, pager: ViewPager2) {
        if (show) {
            slotRemovalPending = false
            if (addSlot || pageCount >= LauncherRepository.MAX_PAGES) return
            val current = realPage(pager.currentItem)
            addSlot = true
            if (looping) rebuildAround(pager, current) else notifyItemInserted(pageCount)
        } else {
            if (!addSlot || slotRemovalPending) return
            if (isAddPage(pager.currentItem) && Animations.scrollPages(host.state().prefs)) {
                slotRemovalPending = true
                pager.turnTo(pager.currentItem - 1, true)
            } else {
                // With animations off the pager lands on the last page at
                // once and never settles, so the slot goes now.
                if (isAddPage(pager.currentItem)) pager.turnTo(pager.currentItem - 1, false)
                removeSlot(pager)
            }
        }
    }

    private fun removeSlot(pager: ViewPager2) {
        val current = realPage(pager.currentItem).coerceAtMost(pageCount - 1)
        addSlot = false
        if (looping) {
            rebuildAround(pager, current)
        } else {
            notifyItemRemoved(pageCount)
            if (pager.currentItem >= pageCount) pager.turnTo(current, false)
        }
    }

    // Every copy changes length: rebuild, and put the pager back on the page
    // it was showing (identical content, so the jump is invisible).
    private fun rebuildAround(pager: ViewPager2, realPage: Int) {
        renderedPages.clear()
        notifyDataSetChanged()
        pager.turnTo(centerPosition(realPage), false)
    }

    // refresh() with the pager kept on the page it shows. With infinite scroll
    // a page added or taken away changes the length of every copy, so the
    // position the pager held stands for another page. Whoever wants another
    // page (a drag, a removal) sets it after this.
    fun refresh(pager: ViewPager2) {
        val wasLooping = looping
        val count = pageCount
        val shown = realPage(pager.currentItem)
        refresh()
        val changed = count != pageCount || wasLooping != looping
        val loops = wasLooping || looping
        if (changed && loops && realPage(pager.currentItem) != shown) {
            pager.turnTo(centerPosition(shown), false)
        }
    }

    fun refresh() {
        val state = host.state()
        val model = state.model
        val itemMax = model.items
            .filter { it.container == ContainerType.WORKSPACE }
            .maxOfOrNull { it.page + 1 } ?: 1
        val newCount = max(1, max(model.pageCount, itemMax))
        val newLooping = state.prefs.home.infiniteScroll && newCount > 1

        // First bindable refresh: the item count goes 0 -> N, so this needs
        // the wholesale notify below rather than the per-page diff.
        val becameBindable = !bindable
        bindable = true

        if (becameBindable || newCount != pageCount || newLooping != looping) {
            pageCount = newCount
            looping = newLooping
            if (addSlot && pageCount >= LauncherRepository.MAX_PAGES) {
                addSlot = false
                slotRemovalPending = false
            }
            renderedPages.clear()
            notifyDataSetChanged()
            return
        }

        (0 until pageCount).forEach { page ->
            if (renderedPages[page] != pageSignature(state, page)) notifyRealPageChanged(page)
        }
    }

    // A real page renders at up to three positions while looping, a copy
    // apart - the add-page slot included, which is one more than the page
    // count: counted without it, edit mode rebound the page beside the one
    // that changed, and an icon removed there stayed on screen.
    private fun notifyRealPageChanged(page: Int) {
        notifyItemChanged(page)
        if (looping) {
            notifyItemChanged(page + span)
            notifyItemChanged(page + span * 2)
        }
    }

    // A widget has one host view, but infinite scroll binds a page at up to
    // three positions, so only the copy bound last holds the page's widgets.
    // With two pages both neighbours of the page in view are copies of the
    // other page, and the one bound first came into view with every widget
    // gone. The copies on screen take their widgets back: on every scroll
    // frame, and after any bind (a rebind of another copy can take them).
    private var list: RecyclerView? = null

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        list = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        list = null
    }

    fun claimWidgetsInView() {
        if (looping) reclaimWidgetsOnResume()
    }

    // Returning from another activity may not produce a scroll callback.
    // Check even a single page, leaving fully attached widgets untouched.
    fun reclaimWidgetsOnResume() {
        val list = list ?: return
        for (i in 0 until list.childCount) {
            val child = list.getChildAt(i)
            val holder = list.getChildViewHolder(child) as? PageViewHolder
            val position = holder?.bindingAdapterPosition ?: RecyclerView.NO_POSITION
            val onScreen = child.right > 0 && child.left < list.width
            if (onScreen && position != RecyclerView.NO_POSITION && holder?.lostWidgets() == true) {
                // Nebula: the widgets alone, as it is a frame of a swipe:
                // building every icon anew held the finger up.
                val page = realPage(position)
                if (!holder.claimWidgets(page)) holder.bind(page)
            }
        }
    }

    // Whether this attached copy of its page still has the page's widgets.
    fun hasWidgets(page: View): Boolean =
        (list?.getChildViewHolder(page) as? PageViewHolder)?.lostWidgets() != true

    fun invalidateAll() {
        renderedPages.clear()
        notifyDataSetChanged()
    }

    // Rebind only the pages holding an item the caller cares about - a badge
    // count moving for one app should not tear down and re-inflate the whole
    // workspace, which is what invalidateAll does.
    //
    // Page-level rather than per-icon on purpose: ViewPager2's RecyclerView
    // re-attaches cached page holders without rebinding them, so swapping a
    // drawable in place would miss any page that is currently detached.
    //
    // Folder expansion is the caller's job: it knows whether folder badges
    // are on, and a folder's icon is drawn from its members.
    fun invalidatePagesWith(matches: (LauncherItem) -> Boolean) {
        if (!bindable) return
        val items = host.state().model.items
        (0 until pageCount).forEach { page ->
            val hit = items.any {
                it.container == ContainerType.WORKSPACE && it.page == page && matches(it)
            }
            if (hit) {
                renderedPages.remove(page)
                notifyRealPageChanged(page)
            }
        }
    }

    // A badge moved: the icons of matching items on the pages in view are
    // redrawn in place by `redraw`, and only the copies not attached (cached,
    // or never bound) are marked to rebind as they come back. Rebinding the
    // attached page re-inflated every icon on it per notification, and a
    // press on one of them was cancelled as its view went.
    fun redrawItemsWith(
        recycler: RecyclerView,
        matches: (LauncherItem) -> Boolean,
        redraw: (View, LauncherItem) -> Unit
    ) {
        if (!bindable) return
        val hits = host.state().model.items
            .filter { it.container == ContainerType.WORKSPACE && it.itemType != ItemType.WIDGET && matches(it) }
        if (hits.isEmpty()) return
        val byId = hits.associateBy { it.id }
        val attached = HashSet<Int>()
        for (index in 0 until recycler.childCount) {
            val page = recycler.getChildAt(index)
            val position = recycler.getChildAdapterPosition(page)
            val canvas = page.findViewById<ViewGroup>(R.id.workspaceCanvas)
            if (position == RecyclerView.NO_POSITION || canvas == null) continue
            attached += position
            for (child in 0 until canvas.childCount) {
                val view = canvas.getChildAt(child)
                byId[view.getTag(R.id.tag_item_id)]?.let { redraw(view, it) }
            }
        }
        hits.map { it.page }.distinct().forEach { page ->
            val copies = if (looping) listOf(page, page + span, page + span * 2) else listOf(page)
            copies.filterNot { it in attached }.forEach(::notifyItemChanged)
        }
    }

    private fun pageSignature(state: LauncherUiState, page: Int): String {
        val pageItems = WorkspaceGeometry.fitted(
            state.model, state.prefs.home.gridCols, state.prefs.home.gridRows
        ).items
            .filter { it.container == ContainerType.WORKSPACE && it.page == page }
        // The page adds its items in list order, which is their stacking where
        // they overlap, so a Bring to front or Send to back rebinds it.
        val stack = pageItems.joinToString(",") { it.id }
        val items = pageItems
            .sortedBy { it.id }
            .joinToString(";") {
                "${it.id}:${it.cellX},${it.cellY},${it.spanX},${it.spanY},${it.unitsX}/${it.unitsY}," +
                    "${it.workspaceX},${it.workspaceY},${it.label},${it.hideLabel}," +
                    // An app that switched its launcher activity draws another icon (#433).
                    "${it.packageName}/${it.className}," +
                    "${it.gestureKey},${it.widgetPadding},${it.widgetMargins}," +
                    "${it.tileBackground},${it.tileStyle.hashCode()}," +
                    // Nebula: what a tap opens. A Jump to page named by hand
                    // keeps its name as its page gets another number
                    // (PageTargets), and the icon went on opening the old one.
                    "${it.intentUri}," +
                    // A restored widget's new id swaps its placeholder for the real view.
                    "${it.appWidgetId},${it.stacked},${it.stackStyle},${it.widgetScale}" +
                    // Pausing an app greys its icon.
                    PausedIcon.mark(state, it) +
                    FolderIconDrawable.customIconKey(it) +
                    // A folder's icon is drawn from its members, which live
                    // in the FOLDER container: an app dropped in from the
                    // dock or the drawer changes nothing else on this page,
                    // and the icon stayed a member short without this.
                    if (it.itemType == ItemType.FOLDER) {
                        folderSignature(state, it.id)
                    } else {
                        ""
                    }
            }
        val prefs = state.prefs
        return "$items|$stack|${prefs.home.gridRows}x${prefs.home.gridCols}|${prefs.icons.iconScale}|" +
            "${prefs.labels.showLabels}|${prefs.home.subgrid}|" +
            "${prefs.home.desktopPaddingH},${prefs.home.desktopPaddingV},${GridRoom.pageBottom(prefs)}|" +
            "${WidgetRoom.margin(prefs)},${prefs.widgets.widgetCornerRadius}|" +
            "${prefs.labels.labelSize},${prefs.labels.labelColor},${prefs.labels.labelShadow}," +
            "${prefs.labels.labelFont},${prefs.labels.labelSingleLine}|" +
            "${prefs.labels.labelShadowColor},${prefs.labels.labelShadowStrength}," +
            "${LabelConfig.decode(prefs.labels.labelConfig).home}|" +
            "${prefs.icons.iconSwipeIndicator}|" +
            // A rotation changes the padding and the cell arithmetic below,
            // and nothing in the prefs announces it.
            "${host.landscape()}|" +
            "${prefs.folders.folderPreviewStyle}|" +
            "${prefs.badge.badgeColor},${prefs.badge.badgePosition},${prefs.badge.badgeScale}|" +
            // Folder icon appearance: the dock's signature takes every pref,
            // and without these a page kept its old plates until a restart.
            "${prefs.folders.folderIconShape},${prefs.folders.folderIconOutline}," +
            "${prefs.folders.folderMatchWindowColor},${prefs.folders.folderPlateColor}," +
            "${prefs.folders.folderPrioritizeFirst},${FolderAppSize.of(prefs)},${FolderPlate.shown(prefs, null)}," +
            // Nebula: what a swipe-to-open folder's icon shows; a folder's
            // own choice is in its key (FolderPreviewKey).
            "${FolderLooks.swipeIcon(prefs, null)}," +
            // The window's order and columns pick the preview's members.
            "${prefs.folders.folderColumns},${prefs.folders.folderMode}," +
            "${prefs.folders.folderIconScale},${prefs.folders.folderMatchDesktop}," +
            "${prefs.colors.styleConfig}|" +
            "${prefs.badge.badgeTextColor},${prefs.badge.badgeCornerRadius}," +
            "${prefs.badge.badgeOutline},${prefs.badge.badgeOnCorner}|" +
            // The rest of the badge settings belong here too. They were
            // missing, and the only thing that applied them was the badge
            // collector rebuilding the world on every return to home - so
            // once that collector started diffing, a toggle flipped in
            // Settings stopped showing up at all.
            "${prefs.badge.badges},${BadgeStyle.effective(prefs)},${prefs.folders.folderBadges}|" +
            "${prefs.badge.badgeApps.sorted().joinToString(",")}|" +
            "${state.iconGeneration}"
    }

    private fun folderSignature(state: LauncherUiState, folderId: String): String =
        FolderPreviewKey.of(state, folderId)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_ADD_PAGE) {
            AddPageViewHolder(ViewWorkspaceAddPageBinding.inflate(inflater, parent, false))
        } else {
            PageViewHolder(
                ViewWorkspacePageBinding.inflate(inflater, parent, false).also {
                    cutSides(it.root)
                    PageItems.give(it.root, WorkspaceItems(it.workspaceCanvas))
                }
            )
        }
    }

    // Nebula: at every size it gets (homePageSides).
    private fun cutSides(page: View) = page.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
        v.clipBounds = homePageSides(v)
    }

    // The pager is given its adapter in onCreate, and RecyclerView binds page
    // 0 the moment it has one - before the icon catalog is configured and the
    // first frame's icons are warmed, so every icon on that page rendered on
    // the main thread from a cold cache. Report no pages until the first
    // state emission that is ready to bind (refresh() flips this), so the
    // page is built once, with warm icons.
    private var bindable = false

    override fun getItemCount(): Int = when {
        !bindable -> 0
        looping -> span * 3
        else -> span
    }

    override fun getItemViewType(position: Int): Int =
        if (isAddPage(position)) TYPE_ADD_PAGE else TYPE_PAGE

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        // A wholesale rebind (a new day's calendar icons, a wallpaper color
        // change, a rotation, a page added) recycles the page views, and the
        // one landing on the page in view can be a neighbour's, still turned
        // or faded by the scroll effect. ViewPager2 re-runs the effect only on
        // a scroll, so that page stayed blank or shrunken until a swipe. At
        // rest the page in view wants no transform under any effect, and a
        // scroll re-applies the rest on its first frame.
        PageTransformers.resetTransforms(holder.itemView)
        if (holder is PageViewHolder) holder.bind(realPage(position))
        turnAgain()
        if (looping) list?.post(::claimWidgetsInView)
    }

    // Nebula: a page redrawn mid-swipe takes its effect up again before that
    // frame is drawn, not at the finger's next move.
    private fun turnAgain() {
        val pager = list?.parent as? ViewPager2 ?: return
        if (pager.scrollState == ViewPager2.SCROLL_STATE_IDLE) return
        pager.beforeDraw {
            pager.requestTransform()
            false
        }
    }

    inner class AddPageViewHolder(binding: ViewWorkspaceAddPageBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.addPageButton.setOnClickListener { host.onAddPageTap() }
            binding.root.setOnClickListener { host.onAddPageBackgroundTap() }
        }
    }

    inner class PageViewHolder(private val binding: ViewWorkspacePageBinding) : RecyclerView.ViewHolder(binding.root) {

        // The widgets the last bind put on the canvas.
        private var widgets: List<Pair<LauncherItem, View>> = emptyList()

        // Nebula: the page as that bind drew it (pageSignature).
        private var drawn: String? = null

        init {
            // The canvas resizes its widgets along with itself, and it can
            // change size after the page binds - on a cold start the dock's
            // real height shrinks it a frame after the first layout - so each
            // new size goes on to their providers. This runs once the canvas
            // has laid them out; reportWidgetSize drops repeats.
            binding.workspaceCanvas.addOnLayoutChangeListener { canvas, left, top, right, bottom,
                                                                oldLeft, oldTop, oldRight, oldBottom ->
                if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                    widgets.forEach { (item, view) ->
                        if (view.parent === canvas) host.reportWidgetSize(item, view)
                    }
                }
            }
        }

        fun lostWidgets(): Boolean = widgets.any { (_, view) -> view.parent !== binding.workspaceCanvas }

        // Nebula: the page's widgets taken back from the copy that has them,
        // with its icons left as they stand. It comes to what a bind does,
        // the icons' places and looks included. False, and nothing done,
        // where the page isn't as this copy was bound.
        fun claimWidgets(page: Int): Boolean {
            val state = host.state()
            val items = pageItems(state, page)
            val places = widgetPlaces(state, page, items) ?: return false
            val canvas = binding.workspaceCanvas
            val views = canvas.children.associateByTo(HashMap()) { it.itemId }
            items.forEach { item ->
                val place = places[item.id]
                val child = if (place == null) views.getValue(item.id) else host.viewForItem(item)
                settleOnPage(child, item)
                if (place != null) addWidget(child, item, state, place)
                views[item.id] = child
            }
            widgets = items.filter { it.itemType == ItemType.WIDGET }.map { it to views.getValue(it.id) }
            host.onPageBound(canvas)
            return true
        }

        // Where the widgets this copy has lost go, by id, or null where it
        // can't be made whole by them alone.
        private fun widgetPlaces(state: LauncherUiState, page: Int, items: List<LauncherItem>): Map<String, Int>? {
            val canvas = binding.workspaceCanvas
            val asBound = canvas.getTag(R.id.tag_page) == page && drawn == pageSignature(state, page)
            if (!asBound) return null
            return missingPlaces(items.map { it.id }, canvas.children.map { it.itemId }.toList())
                ?.takeIf { places -> items.none { it.id in places && it.itemType != ItemType.WIDGET } }
        }

        private val View.itemId: String? get() = getTag(R.id.tag_item_id) as? String

        fun bind(page: Int) {
            val state = host.state()
            renderedPages[page] = pageSignature(state, page).also { drawn = it }
            val canvas = binding.workspaceCanvas
            val rows = state.prefs.home.gridRows
            val cols = state.prefs.home.gridCols

            val density = itemView.resources.displayMetrics.density
            // The vertical padding is a portrait number: in landscape the
            // same dp eats a far larger share of the height, squeezing the
            // rows into each other. The horizontal padding is untouched -
            // landscape has width to spare.
            val landscape = itemView.resources.configuration.orientation ==
                Configuration.ORIENTATION_LANDSCAPE
            val padH = (state.prefs.home.desktopPaddingH * density).toInt()
            val padTop = pagePaddingVPx(state.prefs.home.desktopPaddingV, density, landscape)
            val padBottom = pagePaddingVPx(GridRoom.pageBottom(state.prefs), density, landscape)
            // Margins, not page padding: the drag grid's views around the
            // canvas span the whole page, so the marks on the grid's outer
            // edge are not clipped at the padding.
            val margins = canvas.layoutParams as ViewGroup.MarginLayoutParams
            if (margins.leftMargin != padH || margins.topMargin != padTop ||
                margins.rightMargin != padH || margins.bottomMargin != padBottom
            ) {
                margins.setMargins(padH, padTop, padH, padBottom)
                canvas.layoutParams = margins
            }

            // Everything but a widget resize frame. It outlives the rebind - a
            // committed resize is one - and a drag on it isn't cut off; the
            // host re-anchors it once the page is built (onPageBound).
            for (i in canvas.childCount - 1 downTo 0) {
                if (canvas.getChildAt(i) !is WidgetResizeFrame) canvas.removeViewAt(i)
            }
            val boundWidgets = mutableListOf<Pair<LauncherItem, View>>()

            pageItems(state, page).forEach { item ->
                val child = host.viewForItem(item)
                settleOnPage(child, item)

                when (item.itemType) {
                    ItemType.WIDGET -> {
                        addWidget(child, item, state)
                        boundWidgets += item to child
                    }
                    // Nebula: one of more cells fills them, as a widget does.
                    else -> if (item.isLargeIcon) {
                        addTile(child, item, state)
                    } else {
                        // The canvas lays the icon out on this centre at every
                        // layout, against the size it has then: it is on its
                        // point before the first draw, and stays on it when
                        // the canvas resizes after this bind.
                        val centerX = item.workspaceX ?: ((item.cellX + WorkspaceCanvas.HALF_CELL) / max(1, cols))
                        val centerY = item.workspaceY ?: ((item.cellY + WorkspaceCanvas.HALF_CELL) / max(1, rows))
                        val fit = child.getTag(R.id.tag_icon_fit) as? WorkspaceCanvas.IconFit
                        canvas.addView(child, WorkspaceCanvas.IconParams(centerX, centerY, cols, rows, fit))
                    }
                }
            }
            widgets = boundWidgets

            // Taps read the live canvas size like drops do, so a padding
            // change after bind can't skew where a tap-to-place lands.
            fun placement(rawX: Float, rawY: Float): FloatArray =
                workspacePlacement(canvas, state.prefs, rawX, rawY)

            var lastTouchX = 0f
            var lastTouchY = 0f
            val touchSlop = android.view.ViewConfiguration.get(canvas.context).scaledTouchSlop
            // Nebula: edit mode's hold, at the time set for it.
            val holdPress = HoldPress(canvas)
            canvas.setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        lastTouchX = event.x
                        lastTouchY = event.y
                    }
                    // A press that drifts is a swipe, not a long-press. A
                    // View's long-press timer is only cancelled by the finger
                    // LEAVING the view, so without this a slow swipe across
                    // empty space opened edit mode halfway through - which
                    // then swallowed the lift the swipe was waiting for.
                    // Launcher3 cancels on slop the same way.
                    android.view.MotionEvent.ACTION_MOVE ->
                        if (hypot(event.x - lastTouchX, event.y - lastTouchY) > touchSlop) {
                            view.cancelLongPress()
                            holdPress.stop()
                        }
                    // The lift of a stream the page took itself, before the
                    // click below runs: the wallpaper may want this tap
                    // (#379), and the page decides (onPageTap).
                    android.view.MotionEvent.ACTION_UP,
                    android.view.MotionEvent.ACTION_POINTER_UP -> if (!holdPress.held) canvas.onPageTap(event)
                }
                holdPress.onTouch(event)
            }
            canvas.setOnClickListener {
                val p = placement(lastTouchX, lastTouchY)
                host.onCanvasTap(page, p[0].toInt(), p[1].toInt(), p[2], p[3])
            }

            canvas.setOnLongClickListener {
                if (!holdPress.waiting) host.onCanvasLongPress()
                !holdPress.waiting
            }
            canvas.spokenName = { canvas.context.getString(R.string.page_desc, page + 1, realPageCount) }
            // Drops arrive through the activity's drag layer, which finds the
            // page under the finger itself; the page tags itself so it can.
            canvas.setTag(R.id.tag_page, page)
            host.onPageBound(canvas)
        }

        // As fitted to the grid in use: after a grid change, an item that
        // no longer lines up shows on a free cell (WorkspaceGeometry.fitted).
        // Background panels first, so they lie under whatever is set over them,
        // then the A-Z list, whose background goes behind its other pieces.
        private fun pageItems(state: LauncherUiState, page: Int): List<LauncherItem> =
            WorkspaceGeometry.fitted(state.model, state.prefs.home.gridCols, state.prefs.home.gridRows).items
                .filter { it.container == ContainerType.WORKSPACE && it.page == page }
                .sortedWith(compareBy({ !it.isBlurPanel }, { it.homePiece != HomePiece.LIST }))

        private fun settleOnPage(child: View, item: LauncherItem) {
            // A reused view (cached widget host) may still carry the
            // drag-source hiding or a reorder-preview offset; the rebind
            // is authoritative that the item lives here, so it always
            // lands visible and unshifted - unless its drop is still in flight, in which
            // case the drag layer reveals it.
            // Nebula: a preview still sliding stops first. An accepted
            // drop leaves it running, and it would go on to its offset
            // over the reset below, a cell or more off the widget's own.
            if (child.getTag(R.id.tag_preview_base) != null) child.animate().cancel()
            child.alpha = if (host.isSettling(item.id)) 0f else 1f
            child.translationX = 0f
            child.translationY = 0f
            child.rotation = 0f
            child.scaleX = 1f
            child.scaleY = 1f
            child.setTag(R.id.tag_item_id, item.id)
            child.setTag(R.id.tag_preview_base, null)
        }

        // Nebula: an icon or a folder of more than one cell. With a
        // background it keeps the margin the widgets beside it keep.
        private fun addTile(child: View, item: LauncherItem, state: LauncherUiState) {
            val cols = state.prefs.home.gridCols
            val rows = state.prefs.home.gridRows
            val rect = WorkspaceGeometry.itemRect(item, cols, rows)
            val params = WorkspaceCanvas.WidgetParams(0, 0, 1, 1, cols, rows, 0)
            params.cellX = rect.left
            params.cellY = rect.top
            params.spanX = rect.right - rect.left
            params.spanY = rect.bottom - rect.top
            val density = itemView.resources.displayMetrics.density
            if (item.tileBackground) TileBackground.margin(params, state.prefs, density)
            binding.workspaceCanvas.addView(child, params)
        }

        // Out of the copy that has it, onto this one. index: its place in the
        // stacking, on top by default.
        private fun addWidget(child: View, item: LauncherItem, state: LauncherUiState, index: Int = -1) {
            (child.parent as? ViewGroup)?.removeView(child)
            val canvas = binding.workspaceCanvas
            val rows = state.prefs.home.gridRows
            val cols = state.prefs.home.gridCols
            val density = itemView.resources.displayMetrics.density
            // The canvas sizes and places the widget from these
            // cells at every measure, against the size it has
            // then - not its size now, which on a cold start is
            // no size at all. The provider hears the first size
            // here, and any later one through the canvas (see
            // init).
            // In cells, parts of one included (widget precision).
            val rect = WorkspaceGeometry.itemRect(item, cols, rows)
            val spanX = (rect.right - rect.left).coerceIn(MIN_WIDGET_SPAN, cols.toFloat())
            val spanY = (rect.bottom - rect.top).coerceIn(MIN_WIDGET_SPAN, rows.toFloat())
            canvas.addView(
                child,
                index.coerceAtMost(canvas.childCount),
                WorkspaceCanvas.WidgetParams(
                    0, 0, 1, 1, cols, rows,
                    0
                ).apply {
                    val room = WidgetRoom.margin(state.prefs, item.ownMargins)
                    room(
                        (room.side * density).toInt(), (room.top * density).toInt(),
                        (room.bottom * density).toInt()
                    )
                    // Nebula: as far over the grid's edge as Fine
                    // positioning lets it hang (FinePlacement); the
                    // fitted model keeps every other widget on it.
                    this.cellX = rect.left.coerceIn(FinePlacement.range(spanX, cols))
                    val down = FinePlacement.range(spanY, rows, FinePlacement.TOP_REACH)
                    this.cellY = rect.top.coerceIn(down)
                    this.spanX = spanX
                    this.spanY = spanY
                }
            )
            child.doOnLayout { host.reportWidgetSize(item, child) }
        }
    }

    private companion object {
        const val TYPE_PAGE = 0
        const val TYPE_ADD_PAGE = 1
        const val MIN_WIDGET_SPAN = com.jwlei.nebula.data.WidgetUnits.MIN_SPAN
    }
}
