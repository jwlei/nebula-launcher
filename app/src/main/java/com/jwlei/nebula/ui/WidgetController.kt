package com.jwlei.nebula.ui

import com.jwlei.nebula.data.adding
import android.app.Activity
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.PointF
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.children
import androidx.lifecycle.lifecycleScope
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockWidgetRestore
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DropOutcome
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LargeIcons
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.feed.FeaturedType
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.StackedWidget
import com.jwlei.nebula.data.WidgetIdSources
import com.jwlei.nebula.data.WidgetPlace
import com.jwlei.nebula.data.WidgetScale
import com.jwlei.nebula.data.WidgetStacks
import com.jwlei.nebula.data.WidgetUnits
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.databinding.ActivityLauncherBinding
import com.jwlei.nebula.modes.FavoriteStore
import com.jwlei.nebula.modes.FavoriteWidget
import com.jwlei.nebula.modes.FavoriteWidgets
import com.jwlei.nebula.modes.HomePieces
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.homePiece
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.widget.KeptLooks
import com.jwlei.nebula.widget.NebulaWidgetHost
import com.jwlei.nebula.widget.NebulaWidgetHostView
import com.jwlei.nebula.widget.WidgetFeatures
import com.jwlei.nebula.widget.WidgetHostRestore
import com.jwlei.nebula.widget.WidgetResizeFrame
import com.jwlei.nebula.widget.WidgetSizing
import com.jwlei.nebula.widget.WidgetTaps
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.hypot

// Everything that hosts an app widget: the AppWidgetHost and its host views
// (workspace items, feed cards, the search bar's stand-in), the add flow
// (picker, bind, configure, finalize, and the pending widget that survives a
// recreate), the resize frame, per-widget padding, and the two touch
// trackers that keep a resize handle drag and a widget's own scrolling out
// of the home gestures. The activity keeps the menus and the model writes it
// already had; Host is what this class asks of it.
class WidgetController(
    private val activity: AppCompatActivity,
    private val binding: ActivityLauncherBinding,
    private val viewModel: LauncherViewModel,
    private val host: Host
) {

    interface Host {
        val workspaceAdapter: WorkspacePagerAdapter

        // An open feed pane covers the resize frame; a press there is the pane's.
        val feedOpen: Boolean
        fun currentCellSizePx(): Pair<Int, Int>

        // The home gesture detector saw a down that a widget has now claimed.
        fun cancelGesture(cancel: MotionEvent)

        // A workspace widget's long-press: the item menu, armed for a drag.
        fun onWidgetLongPress(view: View, item: LauncherItem)
        fun onSearchBarWidgetLongPress(anchor: View)

        // Nebula: what a Folder widget's view holds, and the question which
        // folder it is to show.
        fun folderContent(widget: NebulaWidgetHostView): com.jwlei.nebula.widget.HostedContent
        fun chooseFolder(widgetId: Int)

        // Nebula: what is in the way of an icon being resized to these cells
        // slides aside, as it does under a drag; null slides it back. Returns
        // what slid aside.
        fun previewResize(
            canvas: ViewGroup,
            itemId: String,
            rect: WorkspaceGeometry.CellRect?
        ): List<WorkspaceGeometry.ReorderMove>

        // The picker's shortcut rows (create, action, activities).
        fun pickShortcutTarget(target: ShortcutTarget)
    }

    private val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(activity)
    private val appWidgetHost = NebulaWidgetHost(activity, NebulaWidgetHost.HOST_ID).also {
        it.folderContent = host::folderContent
        it.heldIds = { viewModel.state.value.run { WidgetIdSources.referenced(model, prefs) } }
    }

    fun startListening() {
        // The system hands back every widget's pending update in one reply,
        // which a big collection widget can push past the binder's limit;
        // the host rethrows that as a RuntimeException, a crash on every
        // return home. Listening is set up before the reply fails, and each
        // widget fills in on bind anyway, so it is let slide, as Launcher3
        // does.
        runLogged("start widget host") { appWidgetHost.startListening() }
    }

    fun stopListening() = appWidgetHost.stopListening()

    // A configuration change relays every widget its size again.
    fun clearReportedSizes() = lastReportedSizes.clear()

    // A widget's provider label, for the export-PNG row.
    fun label(widgetId: Int): String? =
        runCatching { appWidgetManager.getAppWidgetInfo(widgetId)?.loadLabel(activity.packageManager)?.toString() }.getOrNull()

    // A widget item is leaving the model. Its host id and cached view stay
    // until releaseWidget, so Undo can put the same widget back as it was.
    fun onWidgetItemRemoved(item: LauncherItem) {
        // Its resize frame goes now rather than at the rebind: after a drop
        // on Remove the widget stays hidden, and a write landing after the
        // drag's end would bring the frame back around nothing.
        if (activeResizeFrame?.itemId == item.id) dismissResizeFrame()
    }

    // The removal is final (no Undo, or the Undo bar went): the host id goes,
    // and so do its cached view and size. One left behind by a recreate or a
    // process death in between is reclaimed by the start-up sweep.
    fun releaseWidget(item: LauncherItem) {
        WidgetStacks.ids(item).forEach(::releaseId)
        stackViews.remove(item.id)
        shownInStack.remove(item.id)
    }

    fun releaseId(id: Int?) {
        id ?: return
        appWidgetHost.deleteAppWidgetId(id)
        lastReportedSizes.remove(id)
        widgetHostViews.remove(id)
        // Nebula: its look goes with it (another app's widget tells no one).
        KeptLooks.forget(activity, listOf(id))
    }

    // One host view per card widget, reused on every bind. The feed rebinds
    // its cards as it opens and on every media, calendar or contacts change,
    // and a fresh view each time blanked and reloaded the widget, scrolling
    // a list widget back to its top on every track change.
    fun cardWidgetView(appWidgetId: Int): View? {
        val info = appWidgetManager.getAppWidgetInfo(appWidgetId)
        return if (info == null) {
            cardWidgetViews.remove(appWidgetId)
            null
        } else {
            cardWidgetViews[appWidgetId]
                ?: createWidgetHostView(appWidgetId, info)?.also { hostView ->
                    cardWidgetViews[appWidgetId] = hostView
                    // The card sets the height (its stepper, or the whole
                    // feed page): the provider is told each new size, so it
                    // lays out for it rather than for its default cells.
                    // Nebula: not while its height is dragged (FeedWidgetResize).
                    hostView.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
                        if (view.getTag(R.id.tag_size_held) == null) {
                            reportCardWidgetSize(appWidgetId, view as AppWidgetHostView)
                        }
                    }
                }
        }
    }

    // Nebula: a widget among the A-Z list's favorites. Kept with the
    // workspace's, so a scroll inside it is its own there too.
    fun favoriteWidgetView(widgetId: Int): View? =
        widgetHostViews[widgetId]?.also(::applyWidgetCornerRadius)
            ?: appWidgetManager.getAppWidgetInfo(widgetId)?.let { info ->
                createWidgetHostView(widgetId, info)
            }?.also { hostView ->
                widgetHostViews[widgetId] = hostView
                hostView.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
                    reportCardWidgetSize(widgetId, view as AppWidgetHostView)
                }
            }

    // Nebula: one more favorite widget, or missing bound again in its place.
    fun addFavorite(missing: FavoriteWidget?) {
        val target = Target.Favorite(missing?.id ?: 0)
        val info = missing?.let { installedProvider(it.provider) }
        if (info != null) bind(info, target) else showPickerForCard { bind(it, target) }
    }

    private fun reportCardWidgetSize(widgetId: Int, hostView: AppWidgetHostView) {
        if (hostView.width <= 0 || hostView.height <= 0) return
        val size = WidgetSizing.laidOutSize(hostView, hostView.width, hostView.height)
        if (lastReportedSizes[widgetId] == size) return
        lastReportedSizes[widgetId] = size
        WidgetSizing.reportSize(hostView, hostView.width, hostView.height, activity.resources.displayMetrics.density)
    }

    // A pending widget is bound for one of these destinations: a workspace
    // cell, a custom feed card, the search bar, or a restored widget's own item.
    sealed interface Target {
        data class Workspace(
            val page: Int,
            val cellX: Int,
            val cellY: Int,
            // Neighbours the drop previewed aside (a drag from the add sheet);
            // applied when the widget finally lands.
            val displace: List<WorkspaceGeometry.ReorderMove> = emptyList(),
            // Nebula: the first widget of a Widget stack placed from the picker.
            val asStack: Boolean = false
        ) : Target
        data class Card(val cardId: String) : Target
        // A widget restored without a live id, on its placeholder's tap. index:
        // its place in the item's stack.
        data class Restored(val itemId: String, val index: Int) : Target
        // Nebula: one more in a widget's stack.
        data class Stack(val itemId: String) : Target
        // Nebula: among the A-Z list's favorites, in the place of the one with
        // that id (0: a new one).
        data class Favorite(val replaces: Int) : Target
        // Replace: the widget stands in for the desktop search bar.
        data object SearchBar : Target

        // Nebula: on the drawer dock of the tab with that key (null: the
        // main list), whose drawer has that many columns.
        data class DrawerDock(val tab: String?, val columns: Int) : Target

        // Nebula: on the home screen's dock, dropped on the cell of rank
        // `hit` at the size the picker showed it (DockSpans.added).
        // asStack: the first widget of a Widget stack placed from the picker.
        data class Dock(val hit: Int, val spanX: Int, val spanY: Int, val asStack: Boolean = false) : Target
    }

    // Kept in the view model: a dark-mode, font-size or language change
    // recreates the activity while a widget's bind or setup screen is up,
    // and the answer then reached a new activity that had lost the widget -
    // it said the add was interrupted and deleted the id.
    private var pendingWidget: PendingWidget?
        get() = viewModel.pendingWidgetAdd as? PendingWidget
        set(value) {
            viewModel.pendingWidgetAdd = value
        }

    private val lastReportedSizes = mutableMapOf<Int, SizeF>()
    // Feed and search cards' featured widgets, by widget id.
    private val cardWidgetViews = mutableMapOf<Int, View>()

    // Live workspace widget views, reused across page rebinds: recreating an
    // AppWidgetHostView leaves it blank until the provider redelivers its
    // RemoteViews, which flashed the whole screen after every drop.
    private val widgetHostViews = mutableMapOf<Int, AppWidgetHostView>()

    // Nebula: the stacks' views and which widget each shows, by item id.
    private val stackViews = mutableMapOf<String, WidgetStackView>()
    private val shownInStack = mutableMapOf<String, Int>()

    // Touch stream currently owned by a widget's own scrolling content, plus
    // the widget the finger went down on while it is still undecided.
    private var scrollingWidget: NebulaWidgetHostView? = null
    private var touchedWidget: NebulaWidgetHostView? = null
    private val widgetHitRect = Rect()
    private val widgetHitLocation = IntArray(2)


    // The widget resize frame that is up, always on the canvas holding its
    // widget (onPageBound), and hidden while that widget is being dragged
    // (beginLiveDrag); every way down goes through dismissResizeFrame.
    var activeResizeFrame: WidgetResizeFrame? = null
        private set
    // Items and cards rebindRestoredWidgets has seen.
    private val rebindsTried = HashSet<String>()
    // Ids handed to the model this session (rebinds and finished adds), kept
    // from the orphan sweep: the model write lands a moment later, and a
    // sweep already reading the old layout would delete them.
    private val reboundIds = HashSet<Int>()

    // From a press on that frame's edge to its lift. See trackResizeDrag.
    private var resizeDragActive = false
    // The placement grid while a handle is dragged (#377): the same free
    // cells and frame a live drag shows, on the framed widget's page, with
    // the frame on the cells the resize has snapped to.
    private val resizeGrid = DragGridOverlay { viewModel.state.value }
    // Nebula: what a resized icon has pushed aside so far (previewResize).
    private var resizeMoves: List<WorkspaceGeometry.ReorderMove> = emptyList()
    // Nebula: the sizes at a tap, beside a framed icon or folder.
    private val iconSizes = IconSizeChoice(activity, viewModel)
    // A press on the framed widget, until it moves or lifts.
    private var pressOnFramedWidget = false
    private var pressStartX = 0f
    private var pressStartY = 0f
    private val touchSlop = android.view.ViewConfiguration.get(activity).scaledTouchSlop
    private var hostedSearchWidgetId: Int = 0
    // Nebula: the search bar's widget is one Android restored, and its app is
    // not installed yet (bindSearchBarWidget).
    var searchBarWidgetWaits = false
        private set

    // For the crash log when an add fails (WidgetAddTrail): this screen's
    // age, where its pending add came from, and when a setup screen opened.
    private val createdAt = SystemClock.elapsedRealtime()
    private var pendingFrom = "add kept in view model"
    private var setupOpenedAt = 0L

    private val bindWidgetLauncher = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val pending = pendingWidget
        WidgetAddTrail.step("allow screen answered ${WidgetAddTrail.answer(result.resultCode)}")
        if (pending == null) {
            // Process was recreated mid-flow: abort deterministically.
            WidgetAddTrail.fail("interrupted at the allow screen", launcherState(result.resultCode, result.data))
            deleteWidgetIdFromResult(result.data)
            Toast.makeText(activity, R.string.widget_add_interrupted, Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        if (result.resultCode == Activity.RESULT_OK) {
            val info = appWidgetManager.getAppWidgetInfo(pending.widgetId)
            if (info == null) {
                WidgetAddTrail.fail("provider gone after the allow screen", launcherState(result.resultCode))
                abortPendingWidget()
                Toast.makeText(activity, R.string.widget_provider_missing, Toast.LENGTH_SHORT).show()
            } else {
                waitingPlace(pending.target)?.let(::retryRestoredBinds)
                proceedToConfigure(info)
            }
        } else {
            abortPendingWidget()
        }
    }

    // After a reinstall and a restore the bind permission is gone, so no
    // restored widget could be bound silently (#373). Allowed on one
    // widget's tap ("Always allow"), the rest without a setup screen are
    // bound now rather than each on its own tap or at the next start.
    // Without that tick each try is refused and its id dropped, as before.
    // tapped: its place (WidgetPlace).
    private fun retryRestoredBinds(tapped: String) {
        rebindsTried.clear()
        rebindsTried += tapped
        settingsRebound = null
        rebindRestoredWidgets(viewModel.state.value.model)
    }

    // Nebula: where the widget being bound again waited, null for a new one.
    private fun waitingPlace(target: Target): String? = when (target) {
        is Target.Restored -> WidgetPlace.item(target.itemId, target.index)
        is Target.Card -> WidgetPlace.card(target.cardId)
        is Target.Favorite -> WidgetPlace.favorite(target.replaces).takeIf { target.replaces < 0 }
        else -> null
    }

    private val configureWidgetLauncher = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        handleConfigureResult(result.resultCode, result.data)
    }

    // Also kept in the saved state: a phone short on memory can kill the
    // launcher while a widget's setup screen (a photo picker, say) is up,
    // and its answer then reached a new process that had lost the widget.
    init {
        val registry = activity.savedStateRegistry
        if (pendingWidget == null) {
            val restored = registry.consumeRestoredStateForKey(PENDING_WIDGET_STATE)
            val fromState = restored?.let(PendingWidget::fromBundle)
            fromState?.let { pendingWidget = it }
            pendingFrom = when {
                fromState != null -> "add restored from saved state"
                restored != null -> "saved state, no add in it"
                else -> "no saved state"
            }
        }
        registry.registerSavedStateProvider(PENDING_WIDGET_STATE) { pendingWidget?.toBundle() ?: Bundle() }
    }

    // Start-up widget bookkeeping, in this order because the first step is
    // what makes the second safe.
    //
    // 1. Ids Android's own restore re-bound for us are adopted into the
    //    layout (see WidgetHostRestore): widgets a new-phone transfer or a
    //    cloud restore brought back are already bound and still hold their
    //    settings, and nothing in the layout points at them yet.
    // 2. Host ids leaked by an interrupted add flow or by uninstall-driven
    //    item removal are reclaimed. Deleting an already-deleted id is a
    //    no-op. Run before step 1 this would delete the restored widgets.
    fun adoptRestoredIdsAndSweep() {
        activity.lifecycleScope.launch {
            adoptHostRestoredIds()
            val referenced = viewModel.persistedWidgetIds() ?: return@launch
            appWidgetHost.appWidgetIds
                .filter {
                    it !in referenced && it != pendingWidget?.widgetId && it !in reboundIds &&
                        it !in com.jwlei.nebula.widget.PinnedWidgetIds &&
                        !viewModel.isSearchBarWidgetCommittedHere(it)
                }
                // Nebula: with the looks they had (KeptLooks), unless the
                // looks are still under another phone's ids, waiting to move.
                .also { gone ->
                    if (WidgetHostRestore.pending(activity).isEmpty()) {
                        KeptLooks.forget(activity, gone)
                    }
                }
                .forEach {
                    appWidgetHost.deleteAppWidgetId(it)
                    widgetHostViews.remove(it)
                    cardWidgetViews.remove(it)
                }
            // Nebula: only a widget the host still has can blur anything.
            com.jwlei.nebula.widget.BlurPanels.live = appWidgetHost.appWidgetIds.toSet()
        }
    }

    private suspend fun adoptHostRestoredIds() {
        val oldToNew = WidgetHostRestore.pending(activity)
        if (oldToNew.isEmpty()) return
        if (viewModel.adoptRestoredWidgetIds(oldToNew)) {
            // Nebula: the looks and Clock styles follow their widgets' new ids.
            KeptLooks.moved(activity, oldToNew)
            WidgetHostRestore.clear(activity)
        }
    }

    // The resize frame's share of a touch, ahead of the swipe trackers. A press
    // on an edge's band starts the frame's drag, which is the frame's alone, as
    // a live drag is the drag layer's: true for its whole stream. A press
    // anywhere else takes the frame down and goes on as it would have, except
    // on the widget itself, where a tap keeps it up and a move does not. In
    // edit mode that press keeps it up too (keepOnPress): a tap would otherwise
    // close the frame and edit mode together. An open feed pane covers the
    // frame, and a press there is the pane's.
    fun trackResizeDrag(ev: MotionEvent, keepOnPress: Boolean = false): Boolean {
        val frame = activeResizeFrame
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                resizeDragActive = false
                pressOnFramedWidget = false
                if (frame != null && !host.feedOpen) onFramePress(frame, ev, keepOnPress)
                if (resizeDragActive && frame != null) showResizeGrid(frame)
            }
            MotionEvent.ACTION_MOVE ->
                if (resizeDragActive) {
                    frame?.dragTo(ev.rawX, ev.rawY)
                    frame?.let { showResizeGrid(it) }
                } else if (pressOnFramedWidget && hypot(ev.rawX - pressStartX, ev.rawY - pressStartY) > touchSlop) {
                    pressOnFramedWidget = false
                    dismissResizeFrame()
                }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                pressOnFramedWidget = false
                val ended = resizeDragActive
                resizeDragActive = false
                resizeGrid.hide(animate = true)
                frame?.even = LandingHints()
                if (ended) frame?.endDrag()
                return ended
            }
        }
        return resizeDragActive
    }

    private fun onFramePress(frame: WidgetResizeFrame, ev: MotionEvent, keepOnPress: Boolean) {
        when (frame.press(ev.rawX, ev.rawY)) {
            WidgetResizeFrame.Press.EDGE -> {
                resizeDragActive = true
                resizeMoves = emptyList()
                iconSizes.dismiss()
            }
            WidgetResizeFrame.Press.WIDGET -> {
                pressOnFramedWidget = true
                pressStartX = ev.rawX
                pressStartY = ev.rawY
            }
            WidgetResizeFrame.Press.OUTSIDE -> if (!keepOnPress) dismissResizeFrame()
        }
    }

    // The grid on the page under the framed widget, around its canvas's
    // cells: its dots, strongest by the dragged edge's handle, its step
    // lines, and what that edge is in line with. The resize frame is the
    // drop's too, and its sides show the even room.
    private fun showResizeGrid(frame: WidgetResizeFrame) {
        val canvas = frame.parent as? ViewGroup ?: return resizeGrid.hide(animate = true)
        val outcome = DropOutcome.Place(frame.cellRect)
        val guides = AlignmentGuides.Rule.Resized(frame.draggedEdges)
        val prefs = viewModel.state.value.prefs
        val (heldX, heldY) = GridShape.handle(frame.cellRect, frame.draggedEdges)
        resizeGrid.show(
            canvas, DragScene(frame.itemId, outcome, resizeMoves, resizeSteps, guides, DragScene.Frame.OWN),
            PointF(heldX * canvas.width / prefs.home.gridCols, heldY * canvas.height / prefs.home.gridRows)
        )
        frame.even = resizeGrid.hints
        frame.ink = resizeGrid.ink
    }

    // True while the widget under the finger is handling this gesture itself:
    // from the move on which its content claimed the stream.
    // Nebula: not from the press, or a swipe left or right over a list is
    // never seen: from the press on, content that scrolls up and down keeps
    // only those swipes (swipeClaims).
    fun trackWidgetScroll(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touchedWidget = widgetHostUnder(ev.rawX, ev.rawY)
                scrollingWidget = null
            }
            MotionEvent.ACTION_MOVE -> noteContentClaim(ev)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                // In a short flick the last move may be the one it claimed.
                noteContentClaim(ev)
                val owned = scrollingWidget != null
                scrollingWidget = null
                touchedWidget = null
                return owned
            }
        }
        return scrollingWidget != null
    }

    private fun noteContentClaim(ev: MotionEvent) {
        if (scrollingWidget != null) return
        scrollingWidget = touchedWidget?.takeIf { it.contentOwnsTouch } ?: return
        // The detector already saw the down and the moves before the
        // takeover; cancel so that half-read swipe can't fire.
        val cancel = MotionEvent.obtain(ev)
        cancel.action = MotionEvent.ACTION_CANCEL
        host.cancelGesture(cancel)
        cancel.recycle()
    }

    // For a second finger on a widget handling the stream (#523): the
    // launcher's two-finger gestures take it from the widget. Returns null
    // when no widget had it, else whether trackWidgetScroll had been keeping
    // the stream from the gesture detector.
    fun releaseWidgetScroll(): Boolean? {
        val owned = scrollingWidget != null ||
            touchedWidget?.let { it.contentOwnsTouch || it.hasScrollableContent() } == true
        if (!owned) return null
        val keptFromDetector = scrollingWidget != null
        scrollingWidget = null
        touchedWidget = null
        return keptFromDetector
    }

    // Widget host views are laid out inside the pager pages, so a plain
    // screen-rect test is enough - and it skips the pages parked off-screen.
    private fun widgetHostUnder(rawX: Float, rawY: Float): NebulaWidgetHostView? {
        val x = rawX.toInt()
        val y = rawY.toInt()
        for (host in widgetHostViews.values) {
            if (host !is NebulaWidgetHostView || !host.isShown) continue
            host.getLocationOnScreen(widgetHitLocation)
            widgetHitRect.set(
                widgetHitLocation[0],
                widgetHitLocation[1],
                widgetHitLocation[0] + host.width,
                widgetHitLocation[1] + host.height
            )
            if (widgetHitRect.contains(x, y)) return host
        }
        return null
    }

    // Inflates the Replace widget into the bar's slot, or clears it. Returns
    // the hosted view, or null when the built-in bar should show.
    fun bindSearchBarWidget(prefs: LauncherPrefs): View? {
        val slot = binding.desktopSearchWidget
        val id = prefs.search.searchBarWidgetId
        searchBarWidgetWaits = false
        if (id == 0) {
            if (slot.childCount > 0) slot.removeAllViews()
            hostedSearchWidgetId = 0
            return null
        }
        if (hostedSearchWidgetId == id && slot.childCount > 0) return slot.getChildAt(0)
        val info = appWidgetManager.getAppWidgetInfo(id)
        if (info == null) {
            // The provider went away with an uninstall; fall back rather than
            // leaving an empty slot.
            slot.removeAllViews()
            hostedSearchWidgetId = 0
            // Nebula: an uninstall takes the id from the host too. One the
            // host still has, or whose new id is still to be taken over,
            // waits for its app: the built-in bar stands in until then.
            searchBarWidgetWaits = id in appWidgetHost.appWidgetIds || id in WidgetHostRestore.pending(activity)
            if (searchBarWidgetWaits) return null
            viewModel.setSearchBarWidget(0, "", expectedId = id)
            Toast.makeText(activity, R.string.search_bar_widget_gone, Toast.LENGTH_SHORT).show()
            return null
        }
        slot.removeAllViews()
        // Guarded like every other widget view: a binder failure shows the
        // built-in bar this time rather than crashing.
        val view = newHostView("search bar widget view", id, info)
        if (view == null) {
            hostedSearchWidgetId = 0
            return null
        }
        view.setOnLongClickListener { host.onSearchBarWidgetLongPress(slot); true }
        reportSizeOnLayout(id, view)
        slot.addView(
            view,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        hostedSearchWidgetId = id
        return view
    }

    // Only widgets that declare themselves search boxes are listed;
    // anything else in that slot would be the wrong shape.
    fun showSearchWidgetPicker() {
        val prefs = viewModel.state.value.prefs
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        WidgetPickerSheet.show(
            activity, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows,
            // Nebula: search widgets that don't declare the category too.
            filter = { info ->
                val label = info.loadLabel(activity.packageManager)
                SearchWidgets.offers(info.widgetCategory, info.provider.className, label)
            },
            prefs = prefs,
            onPicked = { info -> bind(info, Target.SearchBar) },
            icons = WidgetPickerIcons.of(viewModel.appCatalog())
        )
    }

    fun restoreBuiltInSearchBar() {
        val id = viewModel.state.value.prefs.search.searchBarWidgetId
        viewModel.setSearchBarWidget(0, "", expectedId = id)
    }

    // The open frame's steps, for the grid's lines.
    private var resizeSteps: WidgetUnits.Steps = WidgetUnits.WHOLES

    // Overlays a draggable resize frame on top of the widget's host view; the
    // frame snaps to whole cells and commits the span on release. It stays up
    // for the next drag, through the commit's rebind (onPageBound), until a
    // tap on the page's empty space (onCanvasTap), a page change or a home
    // press takes it down.
    fun showResizeFrame(item: LauncherItem, widgetView: View) {
        dismissResizeFrame()
        // The frame counts in the widget's precision steps, never coarser
        // than the ones it sits on (WidgetResizeUnits, #536).
        val shown = viewModel.state.value
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        val saved = shown.model.items.firstOrNull { it.id == item.id } ?: item
        // Nebula: and snaps to coarser steps on a finely placed widget.
        val steps = WidgetResizeUnits.frame(saved, shown.prefs, cellWidth.toFloat(), cellHeight.toFloat())
        val units = steps.units
        fun rect(cellX: Int, cellY: Int, spanX: Int, spanY: Int) = WorkspaceGeometry.CellRect(
            cellX / units.x.toFloat(), cellY / units.y.toFloat(),
            (cellX + spanX) / units.x.toFloat(), (cellY + spanY) / units.y.toFloat()
        )
        val isWidget = saved.itemType == ItemType.WIDGET
        resizeSteps = if (isWidget) units else steps.snaps
        val frame = WidgetResizeFrame(
            context = activity,
            itemId = item.id,
            // Growth stops at the first neighbouring item, not just the grid edge.
            // Nebula: an icon's moves its neighbours aside (LargeIcons.room).
            roomProvider = { cellX, cellY, spanX, spanY ->
                val state = viewModel.state.value
                if (!isWidget) {
                    val grid = LargeIcons.Grid(
                        state.prefs.home.gridCols, state.prefs.home.gridRows, steps = steps.snaps
                    )
                    LargeIcons.room(state.model, saved, rect(cellX, cellY, spanX, spanY), grid)
                } else WorkspaceGeometry.resizeRoom(
                    state.model, item.page, item.id, rect(cellX, cellY, spanX, spanY), steps.snaps,
                    state.prefs.home.gridCols, state.prefs.home.gridRows
                )
            },
            snapDurationMs = Animations.duration(viewModel.state.value.prefs, RESIZE_SNAP_MS),
            steps = steps,
            onCommit = { cellX, cellY, spanX, spanY ->
                val state = viewModel.state.value
                val current = state.model.items.firstOrNull { it.id == item.id }
                val resized = rect(cellX, cellY, spanX, spanY)
                if (current != null &&
                    resized != WorkspaceGeometry.itemRect(current, state.prefs.home.gridCols, state.prefs.home.gridRows)
                ) {
                    viewModel.resizeWidget(item.id, resized, onRefused = {
                        // Nothing was saved, so no rebind is coming: the page
                        // is rebuilt to put the widget, and the frame with it
                        // (onPageBound), back at the size it has.
                        frameCanvas()?.takeIf { !isWidget }?.let { host.previewResize(it, item.id, null) }
                        host.workspaceAdapter.invalidatePagesWith { it.id == item.id }
                    })
                }
            }
        )
        frame.ink = GridInk.on(activity, shown.prefs)
        frame.onMet = { OverlapHint.tell(activity, viewModel) }
        // By the frame's own canvas: a resize binds the page, and with it a
        // new view for the icon.
        if (!isWidget) {
            frame.onSnap = { cells ->
                resizeMoves = (frame.parent as? ViewGroup)?.let { host.previewResize(it, item.id, cells) }.orEmpty()
            }
        }
        if (anchorResizeFrame(frame, widgetView)) {
            activeResizeFrame = frame
            if (!isWidget) iconSizes.show(saved, frame)
        }
    }

    private fun frameCanvas(): ViewGroup? = activeResizeFrame?.parent as? ViewGroup

    // Puts the frame around the widget's host view, on top of its canvas.
    private fun anchorResizeFrame(frame: WidgetResizeFrame, widgetView: View): Boolean {
        val canvas = widgetView.parent as? ViewGroup
        if (canvas == null || !frame.anchor(widgetView)) return false
        if (frame.parent === canvas) {
            // The bind has just added the page's items over it.
            frame.bringToFront()
        } else {
            (frame.parent as? ViewGroup)?.removeView(frame)
            canvas.addView(frame)
        }
        return true
    }

    // Every bind of a page ends here. The open resize frame follows its
    // widget: re-anchored to the widget's new view and cells when they are on
    // this canvas, and taken down when the canvas it stood on shows no widget
    // of its own any more (the widget was removed or moved off the page, or
    // the canvas now holds another page).
    fun onPageBound(canvas: ViewGroup) {
        val frame = activeResizeFrame ?: return
        val widgetView = canvas.children.firstOrNull {
            it !is WidgetResizeFrame && it.getTag(R.id.tag_item_id) == frame.itemId
        }
        val item = viewModel.state.value.model.items.firstOrNull { it.id == frame.itemId }
        if (widgetView != null && item != null && anchorResizeFrame(frame, widgetView)) {
            return iconSizes.follow(frame)
        }
        if (frame.parent === canvas) dismissResizeFrame()
    }

    // Takes the resize frame down. Returns whether one was up.
    fun dismissResizeFrame(): Boolean {
        val frame = activeResizeFrame ?: return false
        activeResizeFrame = null
        iconSizes.dismiss()
        resizeGrid.hide(animate = true)
        (frame.parent as? ViewGroup)?.removeView(frame)
        return true
    }

    fun reportWidgetSize(item: LauncherItem, view: View) {
        if (view is WidgetStackView) return reportStackSizes(item, view)
        val widgetId = item.appWidgetId ?: return
        val hostView = view as? AppWidgetHostView ?: return
        if (view.width <= 0 || view.height <= 0) return
        val size = WidgetSizing.laidOutSize(hostView, view.width, view.height)
        if (lastReportedSizes[widgetId] == size) return
        lastReportedSizes[widgetId] = size
        WidgetSizing.reportSize(hostView, view.width, view.height, activity.resources.displayMetrics.density)
    }

    private fun reportStackSizes(item: LauncherItem, stack: WidgetStackView) =
        stack.pages.zip(WidgetStacks.of(item)).forEach { (page, widget) ->
            val id = widget.appWidgetId
            if (id != null && page is AppWidgetHostView) reportCardWidgetSize(id, page)
        }

    // The one AppWidgetHostView factory: workspace items and feed cards both
    // host through it so the activity.applicationContext inflation constraint and the
    // corner clip apply everywhere.
    private fun createWidgetHostView(widgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView? =
        newHostView("widget view", widgetId, info)?.also(::applyWidgetCornerRadius)

    // Nebula: the view alone, for the search bar's and the drawer dock's
    // widgets too, which have no corners of the launcher's.
    private fun newHostView(what: String, widgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView? {
        val hostView: AppWidgetHostView = runLogged("create $what") {
            // Never the activity context: AppCompat installs an inflater
            // factory that rewrites ImageView into AppCompatImageView, and
            // RemoteViews then refuses reflected calls on the substituted
            // class ("can't use method with RemoteViews") - which broke every
            // Glance-based widget. The application context has no factory.
            appWidgetHost.createView(activity.applicationContext, widgetId, info)
        }.getOrNull() ?: return null
        // Each update's layout inflates off the main thread and is then
        // applied on it, as Launcher3 hosts them. Without an executor every
        // update inflated on the main thread, and the updates queued while
        // away all landed in onStart, on the Home press.
        hostView.setExecutor(WIDGET_INFLATION)
        return hostView
    }

    fun buildWidgetView(item: LauncherItem): View {
        val size = WidgetStacks.of(item).size
        if (!WidgetStacks.isStack(item)) {
            stackViews.remove(item.id)?.removeAllViews()
            // Out of a stack, it may have been one of those not showing.
            return buildStackedView(item, 0) { host.onWidgetLongPress(it, item) }.also {
                it.visibility = View.VISIBLE
                scrollSideways(listOf(it), false)
            }
        }
        val stack = stackViews.getOrPut(item.id) {
            WidgetStackView(activity) { shownInStack[item.id] = it }
        }
        val pages = List(size) { index ->
            buildStackedView(item, index) {
                stack.onHeld()
                host.onWidgetLongPress(stack, item)
            }
        }
        stack.show(pages) { shownIn(item) }
        styleStack(stack, WidgetStacks.style(item))
        scrollSideways(pages, stack.turns && stack.vertical)
        return stack
    }

    // Nebula: an open folder scrolls the way its stack doesn't turn.
    private fun scrollSideways(views: List<View>, sideways: Boolean) =
        views.forEach { (it as? NebulaWidgetHostView)?.hosted?.sideways = sideways }

    // Nebula: a stack's look, from its settings or their preview.
    fun styleStack(stack: WidgetStackView, style: com.jwlei.nebula.data.StackStyle) {
        val corner = activity.dp(viewModel.state.value.prefs.widgets.widgetCornerRadius).toFloat()
        stack.apply(style, com.jwlei.nebula.widget.WidgetTheme.panelColor(activity), corner)
        stack.speed = { Animations.factor(viewModel.state.value.prefs) }
    }

    fun stackView(item: LauncherItem): WidgetStackView? = stackViews[item.id]

    // Nebula: the view this item is on its page, a stack's or a widget's.
    fun viewOf(item: LauncherItem): View? = stackView(item) ?: item.appWidgetId?.let { widgetHostViews[it] }

    // The place in its stack of the widget showing.
    fun shownIn(item: LauncherItem): Int = (shownInStack[item.id] ?: 0).coerceIn(0, item.stacked.size)

    // Whether a press there, in the screen's coordinates, is on a stack that
    // turns sideways: a sideways swipe is then its own. Nebula: or on an open
    // folder with a page before the one it shows, which a swipe to the right
    // (the feed's) brings back.
    fun stackAt(x: Float, y: Float): Boolean =
        stackClaims(x, y).sideways || widgetHostUnder(x, y)?.hosted?.turns(1f) == true

    // Nebula: the swipes a press there leaves to a stack, the ones along
    // its axis: up and down for one that turns that way, kept from the
    // drawer pull and the shade, else sideways. None for a stack of one,
    // which has nothing to turn to.
    private fun stackClaims(x: Float, y: Float): HomePieces.Claims {
        val stack = stackViews.values.firstOrNull {
            it.turns && it.isShown && it.screenRect().contains(x.toInt(), y.toInt())
        }
        return when {
            stack == null -> HomePieces.Claims()
            stack.vertical -> HomePieces.Claims(up = true, down = true)
            else -> HomePieces.Claims(sideways = true)
        }
    }

    // Nebula: the swipes a press there leaves to the widget under it, alone
    // or in a stack (WidgetSwipes).
    fun swipeClaims(x: Float, y: Float): HomePieces.Claims =
        WidgetSwipes.kept(widgetHostUnder(x, y)?.hasScrollableContent() == true, stackClaims(x, y))

    fun addToStack(item: LauncherItem) = showPickerForCard { bind(it, Target.Stack(item.id)) }

    private fun buildStackedView(item: LauncherItem, index: Int, onHold: (View) -> Unit): View {
        val widgetId = WidgetStacks.of(item).getOrNull(index)?.appWidgetId
        val hostView = widgetId?.let { id ->
            widgetHostViews[id]?.also(::applyWidgetCornerRadius)
                ?: appWidgetManager.getAppWidgetInfo(id)?.let { createWidgetHostView(id, it) }
                    ?.also { widgetHostViews[id] = it }
        } ?: fallbackWidgetView(item, index)
        // Rebound every bind: the closure must see the item's current cell
        // and spans, not the ones from when the view was first created.
        hostView.setOnLongClickListener { v ->
            onHold(v)
            true
        }
        if (hostView is com.jwlei.nebula.widget.NebulaWidgetHostView && widgetId != null) {
            setScale(hostView, widgetId, WidgetScale.percent(item))
            hostView.holdTaps { x, y -> doubleTapBound() && WidgetTaps.emptyThough(hostView, x, y) }
        }
        return hostView
    }

    // Nebula: two taps on the home screen do something, or a swipe after them.
    private fun doubleTapBound(): Boolean {
        val bound = GestureDefaults.decode(HomeScreens.onHome(viewModel.state.value.prefs).gestures.gestureBindings)
        return DOUBLE_TAPS.any { (bound[it]?.action ?: GestureAction.NONE) != GestureAction.NONE }
    }

    // Nebula: the widget's zoom, and its new box told to it.
    private fun setScale(
        hostView: com.jwlei.nebula.widget.NebulaWidgetHostView, widgetId: Int, percent: Int
    ) {
        val scale = percent / WidgetScale.NONE.toFloat()
        if (hostView.contentScale == scale) return
        hostView.contentScale = scale
        hostView.post { reportCardWidgetSize(widgetId, hostView) }
    }

    // Changes propagate like widgetPadding: the pref is part of the page
    // signature, so bound widgets rebuild through here on the next emission.
    // Our host-view subclass re-asserts the clip after every RemoteViews
    // update, because API 31+ replaces a one-time outline with the
    // framework's own rounded-corner enforcement.
    private fun applyWidgetCornerRadius(hostView: View) {
        // A Blur panel rounds itself, inside its margins.
        val info = (hostView as? AppWidgetHostView)?.appWidgetInfo
        val panel = com.jwlei.nebula.widget.BlurPanels.isPanel(info)
        val radiusDp = if (panel) 0 else viewModel.state.value.prefs.widgets.widgetCornerRadius
        if (hostView is com.jwlei.nebula.widget.NebulaWidgetHostView) {
            hostView.cornerRadiusPx = if (radiusDp > 0) activity.dp(radiusDp).toFloat() else 0f
            return
        }
        if (radiusDp > 0) {
            hostView.outlineProvider = RoundedOutlineProvider(activity.dp(radiusDp).toFloat())
            hostView.clipToOutline = true
        } else {
            hostView.outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
            hostView.clipToOutline = false
        }
    }

    private class RoundedOutlineProvider(private val radiusPx: Float) : android.view.ViewOutlineProvider() {
        override fun getOutline(view: View, outline: android.graphics.Outline) {
            outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
        }
    }

    // A widget with no live id: its name, and if its provider is installed, a
    // tap to bind it again through the normal add flow, which asks for the
    // bind permission and runs the widget's own setup where it needs them.
    private fun fallbackWidgetView(stack: LauncherItem, index: Int): View {
        val item = WidgetStacks.only(stack, index)
        val info = installedProvider(item.widgetProvider, item.userSerial)
        return TextView(activity).apply {
            setBackgroundResource(R.drawable.bg_widget_fallback)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            val padding = activity.dp(FALLBACK_PADDING_DP)
            setPadding(padding, padding, padding, padding)
            text = if (info != null) {
                activity.getString(R.string.widget_finish_setup, item.label)
            } else {
                item.label
            }
            info?.let { provider ->
                // No press scale: a widget keeps the size of its cells.
                foreground = PressScale.ripple(Color.WHITE, activity.dp(FALLBACK_CORNER_DP).toFloat())
                setOnClickListener { bind(provider, Target.Restored(item.id, index)) }
            }
        }
    }

    // Looked up in the widget's own profile: a work widget's provider isn't
    // among the personal ones.
    private fun installedProvider(provider: String?, userSerial: Long = 0L): AppWidgetProviderInfo? {
        val component = provider?.let(ComponentName::unflattenFromString) ?: return null
        val user = viewModel.appCatalog().userForSerial(userSerial) ?: android.os.Process.myUserHandle()
        return providersOf(user).firstOrNull { it.provider == component }
    }

    // Nebula: the providers installed in a profile, asked of the system once
    // for every placeholder a bind builds, not once each. Kept only until
    // the main thread is done with the work it is on (a bind of pages, a
    // pass of rebinds), so the next one sees an app installed meanwhile.
    private val providersNow = HashMap<android.os.UserHandle, List<AppWidgetProviderInfo>>()
    private val mainThread = android.os.Handler(android.os.Looper.getMainLooper())

    private fun providersOf(user: android.os.UserHandle): List<AppWidgetProviderInfo> {
        if (providersNow.isEmpty()) mainThread.post { providersNow.clear() }
        return providersNow.getOrPut(user) {
            runCatching { appWidgetManager.getInstalledProvidersForProfile(user) }.getOrNull().orEmpty()
        }
    }

    private fun serialOf(user: android.os.UserHandle?): Long =
        user?.let { activity.getSystemService(android.os.UserManager::class.java)?.getSerialNumberForUser(it) } ?: 0L

    // Widgets and cards a restore left without a live id get a new one where
    // that takes no asking: the bind permission held, no setup screen needed.
    // The rest wait on their placeholder's tap. Once per item a session, as a
    // refused bind stays refused (Nebula: one whose app was missing, again
    // when the apps change).
    fun rebindRestoredWidgets(model: LauncherModel) {
        retryWhereAppsChanged()
        model.items.forEach { item ->
            WidgetStacks.of(item).forEachIndexed { index, widget ->
                if (widget.appWidgetId == null) {
                    rebindSilently(WidgetPlace.item(item.id, index), widget.provider, widget.userSerial) {
                        boundAgain(item.id, index, it)
                    }
                }
            }
        }
        model.feedCards
            .filter { FeaturedType.fromName(it.featuredType) == FeaturedType.WIDGET && it.appWidgetId == null }
            .forEach { card ->
                val provider = card.widgetProvider.orEmpty()
                val place = WidgetPlace.card(card.id)
                rebindSilently(place, provider) {
                    viewModel.setCardWidget(card.id, it, provider)
                    KeptLooks.adopt(activity, place, it)
                }
            }
        rebindInSettings(viewModel.state.value.prefs)
    }

    // Nebula: and the widgets the settings hold, not the layout: a list's
    // favorites with no live id, and the drawer dock's that say their
    // provider, as those do that lost their id to the rename (LostWidgets).
    private var settingsRebound: LauncherPrefs? = null

    private fun rebindInSettings(prefs: LauncherPrefs) {
        if (prefs === settingsRebound) return
        settingsRebound = prefs
        FavoriteWidgets.of(prefs).filter { it.id < 0 }.forEach { waiting ->
            val place = WidgetPlace.favorite(waiting.id)
            rebindSilently(place, waiting.provider) { id ->
                FavoriteStore.edit(viewModel) { FavoriteWidgets.boundAgain(it, waiting.id, id) }
                KeptLooks.adopt(activity, place, id)
            }
        }
        DrawerExtras.of(prefs).dock.providers.forEach { (key, provider) ->
            val dead = DrawerDock.widgetOf(key) ?: return@forEach
            val place = WidgetPlace.dock(dead)
            rebindSilently(place, provider) { id ->
                viewModel.editDrawerDock { DockWidgetRestore.boundAgain(this, dead, id) }
                KeptLooks.adopt(activity, place, id)
            }
        }
    }

    // Nebula: a restored widget has an id again, and with it the look its
    // backup kept for it (KeptLooks).
    private fun boundAgain(itemId: String, index: Int, widgetId: Int) {
        viewModel.setWidgetId(itemId, index, widgetId)
        KeptLooks.adopt(activity, WidgetPlace.item(itemId, index), widgetId)
    }

    private fun rebindSilently(key: String, provider: String?, userSerial: Long = 0L, onBound: (Int) -> Unit) {
        val info = if (rebindsTried.add(key)) providerOrMissing(key, provider, userSerial) else null
        if (info == null || WidgetFeatures.needsSetup(info)) return
        val widgetId = appWidgetHost.allocateAppWidgetId()
        // Not swept away before the model has it.
        reboundIds += widgetId
        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, info.profile, info.provider, null)
        }.getOrDefault(false)
        if (bound) onBound(widgetId) else appWidgetHost.deleteAppWidgetId(widgetId)
    }

    // Nebula: tries made while the widget's app was not installed, and the
    // app list they were made against. A new list (an app installed since)
    // has them tried again, rather than only at the next start.
    private val triedWithoutApp = HashSet<String>()
    private var appsTriedAgainst: List<com.jwlei.nebula.data.LaunchableApp>? = null

    private fun retryWhereAppsChanged() {
        val apps = viewModel.state.value.apps
        if (apps !== appsTriedAgainst) {
            rebindsTried -= triedWithoutApp
            settingsRebound = null
        }
        appsTriedAgainst = apps
    }

    // The provider, or null with the key kept for the next app list. One
    // whose app has come since has its page drawn again: its placeholder
    // then offers the tap that finishes a widget with a setup screen.
    private fun providerOrMissing(key: String, provider: String?, userSerial: Long): AppWidgetProviderInfo? {
        val info = installedProvider(provider, userSerial)
        if (info == null) {
            triedWithoutApp += key
        } else if (triedWithoutApp.remove(key)) {
            val itemId = key.substringBefore('#')
            host.workspaceAdapter.invalidatePagesWith { it.id == itemId }
        }
        return info
    }


    // The popup-menu "Widgets" row: the same picker narrowed to one app.
    // Nebula: a private app's widgets are behind its lock, as its App info
    // is (PackageLock): the picker opens after the unlock.
    fun showPickerFor(packageName: String?, userSerial: Long = viewModel.appCatalog().ownSerial) {
        packageName ?: return
        val again = { showPickerFor(packageName, userSerial) }
        if (PackageLock.guard(activity, viewModel, userSerial, packageName, again)) return
        val prefs = viewModel.state.value.prefs
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        WidgetPickerSheet.show(
            activity, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows,
            filterPackage = packageName, prefs = prefs, onPicked = ::onWidgetPicked,
            onPickShortcut = host::pickShortcutTarget,
            icons = WidgetPickerIcons.of(viewModel.appCatalog())
        )
    }

    // A widget picked for the current page: bound at its first free area.
    fun onWidgetPicked(info: AppWidgetProviderInfo) {
        val prefs = viewModel.state.value.prefs
        val page = viewModel.state.value.currentPage
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        val spans = WidgetSizing.defaultSpans(
            activity, info, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows
        )

        // Widgets need a free area of their real span, found before any id is
        // allocated so cancelling costs nothing: this page, else the next
        // with room, else a new one.
        TappedPlacement.place(viewModel, page, spans.first, spans.second) { spot ->
            bind(info, Target.Workspace(spot.page, spot.cellX, spot.cellY))
        }
    }

    // Nebula: what the picker offers that is no widget of its own. The
    // Widget stack is never placed itself: its first widget is asked for,
    // and placed as a stack where the stack was dropped. The List launcher
    // is the List style's piece, with no id bound. False for any other.
    private fun placedAsOwn(info: AppWidgetProviderInfo, target: Target): Boolean {
        val stack = com.jwlei.nebula.widget.WidgetStackProvider.isStack(activity, info)
        val list = com.jwlei.nebula.widget.ListLauncherProvider.isList(activity, info)
        val workspace = target as? Target.Workspace
        val dock = target as? Target.Dock
        when {
            // Nebula: a stack dropped on the dock, placed there the same way.
            stack && dock != null && !dock.asStack -> {
                Toast.makeText(activity, R.string.widget_stack_pick_first, Toast.LENGTH_SHORT).show()
                showPickerForCard { bind(it, dock.copy(asStack = true)) }
            }
            stack && workspace != null && !workspace.asStack -> {
                Toast.makeText(activity, R.string.widget_stack_pick_first, Toast.LENGTH_SHORT).show()
                showPickerForCard { bind(it, workspace.copy(asStack = true)) }
            }
            list && workspace != null -> placeListLauncher(info, workspace)
        }
        return stack || list
    }

    // Once on a home screen: its views are one of each.
    private fun placeListLauncher(info: AppWidgetProviderInfo, target: Target.Workspace) {
        val list = com.jwlei.nebula.modes.HomePiece.LIST
        if (viewModel.state.value.model.items.any { it.homePiece == list }) {
            Toast.makeText(activity, R.string.list_launcher_there, Toast.LENGTH_SHORT).show()
            return
        }
        val prefs = viewModel.state.value.prefs
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        val spans = WidgetSizing.defaultSpans(
            activity, info, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows
        )
        viewModel.addListLauncher(target.page, target.cellX to target.cellY, spans, target.displace)
    }

    // Widget-featured custom card: bind into the card instead of a cell.
    fun bindToCard(info: AppWidgetProviderInfo, cardId: String) {
        bind(info, Target.Card(cardId))
    }

    // Nebula: a card whose widget is gone gets it back where its app is
    // installed, else one picked.
    fun bindCardAgain(card: com.jwlei.nebula.feed.FeedCard) {
        val info = installedProvider(card.widgetProvider)
        if (info != null) bindToCard(info, card.id) else showPickerForCard { bindToCard(it, card.id) }
    }

    fun bind(info: AppWidgetProviderInfo, target: Target) {
        if (placedAsOwn(info, target)) return
        val prefs = viewModel.state.value.prefs
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        val spans = WidgetSizing.defaultSpans(
            activity, info, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows
        )
        val widgetId = appWidgetHost.allocateAppWidgetId()
        pendingWidget = PendingWidget(widgetId, info.provider, target)
        WidgetAddTrail.start(widgetId, info.provider.flattenToShortString())

        val options = WidgetSizing.initialBindOptions(
            spans.first, spans.second, cellWidth, cellHeight, activity.resources.displayMetrics.density
        )
        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, info.profile, info.provider, options)
        }.getOrDefault(false)

        if (bound) {
            WidgetAddTrail.step("bound")
            proceedToConfigure(info)
            return
        }
        WidgetAddTrail.step("asking to allow")
        // Some builds ship without the system's "allow widgets" screen.
        val asked = runCatching {
            bindWidgetLauncher.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
                }
            )
        }
        if (asked.isFailure) {
            WidgetAddTrail.step("no allow screen: ${asked.exceptionOrNull()}")
            WidgetAddTrail.fail("allow screen would not open", launcherState())
            abortPendingWidget()
            Toast.makeText(activity, R.string.widget_bind_failed, Toast.LENGTH_SHORT).show()
        }
    }

    // The picker over a card's editor: the pick goes back to the editor, which
    // saves the card and then binds (bindToCard).
    // Nebula: a widget one row tall for the drawer dock (DrawerDock): the
    // picker lists only those.
    fun pickDrawerDockWidget(tab: String?, columns: Int) {
        val prefs = viewModel.state.value.prefs
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        WidgetPickerSheet.show(
            activity, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows,
            filter = { info -> oneRowTall(info, cellWidth, cellHeight) },
            prefs = prefs,
            onPicked = { info -> bind(info, Target.DrawerDock(tab, columns)) },
            icons = WidgetPickerIcons.of(viewModel.appCatalog())
        )
    }

    private fun oneRowTall(info: AppWidgetProviderInfo, cellWidth: Int, cellHeight: Int): Boolean {
        val prefs = viewModel.state.value.prefs
        val spans = WidgetSizing.defaultSpans(
            activity, info, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows
        )
        val resizesTall = info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0
        val shrinks = resizesTall && info.minResizeHeight <= cellHeight
        return spans.second == 1 || shrinks
    }

    // As wide as it asks, in the drawer's columns; one that doesn't fit
    // beside what the dock has is given back.
    private fun placeOnDrawerDock(widgetId: Int, info: AppWidgetProviderInfo, target: Target.DrawerDock) {
        val prefs = viewModel.state.value.prefs
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        val span = WidgetSizing.defaultSpans(
            activity, info, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows
        )
            .first.coerceIn(1, target.columns.coerceAtLeast(1))
        val extras = com.jwlei.nebula.data.DrawerExtras.of(prefs)
        val key = com.jwlei.nebula.data.DrawerDock.widgetKey(widgetId)
        val rules = DrawerDockPanels.rules(activity, prefs, adding = widgetId)
        if (extras.dock.adding(target.tab, key, target.columns, rules, span) == null) {
            appWidgetHost.deleteAppWidgetId(widgetId)
            Toast.makeText(activity, R.string.drawer_dock_full, Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.editDrawerDock { adding(target.tab, key, target.columns, rules, span) ?: this }
    }

    // Nebula: a drawer dock widget's view, made once and kept.
    private val dockWidgetViews = HashMap<Int, View>()

    fun drawerDockWidget(appWidgetId: Int): View? = dockWidgetViews[appWidgetId] ?: run {
        val info = appWidgetManager.getAppWidgetInfo(appWidgetId) ?: return null
        newHostView("drawer dock widget view", appWidgetId, info)?.also {
            dockWidgetViews[appWidgetId] = it
            reportSizeOnLayout(appWidgetId, it)
        }
    }

    // Nebula: the widget told each size its view is laid out at, as a
    // workspace widget is. A drawer dock's or the search bar's is told by
    // nothing else, so it laid itself out for its default cells.
    private fun reportSizeOnLayout(widgetId: Int, hostView: AppWidgetHostView) =
        hostView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> reportCardWidgetSize(widgetId, hostView) }

    // Taken off the dock: its id goes back to the system.
    fun removeDrawerDockWidget(appWidgetId: Int) {
        dockWidgetViews.remove(appWidgetId)
        runLogged("delete drawer dock widget") { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    // Nebula: for a place that holds one widget (a feed card, a favorite, a
    // stack and its first widget), so widgets alone: no shortcuts, and not
    // the Widget stack or the List launcher, which are placed as pieces of
    // their own.
    fun showPickerForCard(onPicked: (AppWidgetProviderInfo) -> Unit) {
        val prefs = viewModel.state.value.prefs
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        WidgetPickerSheet.show(
            activity, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows,
            prefs = prefs, onPicked = onPicked,
            icons = WidgetPickerIcons.of(viewModel.appCatalog()),
            widgetsOnly = { info ->
                !com.jwlei.nebula.widget.WidgetStackProvider.isStack(activity, info) &&
                    !com.jwlei.nebula.widget.ListLauncherProvider.isList(activity, info)
            }
        )
    }

    private fun proceedToConfigure(info: AppWidgetProviderInfo) {
        val pending = pendingWidget ?: return
        if (!WidgetFeatures.needsSetup(info)) {
            WidgetAddTrail.step("no setup screen")
            finalizeWidget()
            return
        }
        setupOpenedAt = SystemClock.elapsedRealtime()

        // Preferred path: the host launches configure with a system permission
        // token, which also works for non-exported configure activities. Its
        // result arrives in onActivityResult (the host API predates contracts).
        val tokenLaunch = runCatching {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity, pending.widgetId, 0, REQUEST_CONFIGURE_WIDGET, PendingStarts.options()
            )
        }
        if (tokenLaunch.isSuccess) {
            WidgetAddTrail.step("setup screen opened")
            return
        }
        WidgetAddTrail.step("setup screen refused the system launch: ${tokenLaunch.exceptionOrNull()}")

        val plainLaunch = runCatching {
            configureWidgetLauncher.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.widgetId)
                }
            )
        }
        if (plainLaunch.isSuccess) {
            WidgetAddTrail.step("setup screen opened directly")
            return
        }
        WidgetAddTrail.step("setup screen refused a direct launch: ${plainLaunch.exceptionOrNull()}")

        WidgetAddTrail.fail("setup screen would not open", launcherState())
        abortPendingWidget()
        Toast.makeText(activity, R.string.widget_configure_failed, Toast.LENGTH_SHORT).show()
    }

    // The configure screen launched with the host's token answers through the
    // activity's onActivityResult (the host API predates contracts). True
    // when the result was this flow's.
    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean = when (requestCode) {
        REQUEST_CONFIGURE_WIDGET -> {
            handleConfigureResult(resultCode, data)
            true
        }
        // A placed widget's settings change only the widget itself: it
        // stays whatever the screen answers.
        REQUEST_RECONFIGURE_WIDGET -> true
        else -> false
    }

    // Takes the widget id, so a feed widget card's menu offers it too (#417).
    fun isReconfigurable(widgetId: Int?): Boolean =
        widgetId?.let(appWidgetManager::getAppWidgetInfo)?.let(WidgetFeatures::reconfigurable) == true

    fun openWidgetSettings(widgetId: Int?) {
        widgetId ?: return
        // Nebula: the settings screen is the widget's app's own, so a private
        // app's asks for the unlock as the app does.
        if (lockedProvider(widgetId) { openWidgetSettings(widgetId) }) return
        val opened = runCatching {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity, widgetId, 0, REQUEST_RECONFIGURE_WIDGET, PendingStarts.options()
            )
        }.isSuccess
        if (!opened) Toast.makeText(activity, R.string.widget_configure_failed, Toast.LENGTH_SHORT).show()
    }

    // Nebula: PackageLock.guard for the widget's provider, by its package
    // and the profile it is in.
    private fun lockedProvider(widgetId: Int, open: () -> Unit): Boolean {
        val info = runCatching { appWidgetManager.getAppWidgetInfo(widgetId) }.getOrNull()
        val serial = info?.profile?.let {
            activity.getSystemService(android.os.UserManager::class.java)?.getSerialNumberForUser(it)
        }
        return info != null && serial != null &&
            PackageLock.guard(activity, viewModel, serial, info.provider?.packageName, open)
    }

    private fun handleConfigureResult(resultCode: Int, data: Intent?) {
        WidgetAddTrail.step("setup screen answered ${WidgetAddTrail.answer(resultCode)}")
        if (pendingWidget == null) {
            WidgetAddTrail.fail("interrupted at the setup screen", launcherState(resultCode, data))
            deleteWidgetIdFromResult(data)
            Toast.makeText(activity, R.string.widget_add_interrupted, Toast.LENGTH_SHORT).show()
            return
        }
        if (resultCode == Activity.RESULT_OK) {
            finalizeWidget()
        } else {
            // Closing it is the user's call; closing on its own before anyone
            // could have touched it is a setup screen (or a system) refusing.
            val openFor = SystemClock.elapsedRealtime() - setupOpenedAt
            if (setupOpenedAt != 0L && openFor < QUICK_SETUP_CANCEL_MS) {
                WidgetAddTrail.fail("setup screen closed at once", launcherState(resultCode, data))
            }
            abortPendingWidget()
        }
    }

    // This screen's side of a failed add, plus the answer that found it.
    private fun launcherState(resultCode: Int? = null, data: Intent? = null): String = buildString {
        append("screen ").append((SystemClock.elapsedRealtime() - createdAt) / MS_PER_S).append("s old, ")
        append(pendingFrom)
        pendingWidget?.let { append(", waiting for id ").append(it.widgetId) }
        if (resultCode != null) append(", answer ").append(WidgetAddTrail.answer(resultCode))
        data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)?.takeIf { it > 0 }?.let { id ->
            append(" for id ").append(id)
            append(" (").append(appWidgetManager.getAppWidgetInfo(id)?.provider?.flattenToShortString() ?: "unbound")
            append(')')
        }
    }

    // A process started for the answer has not decoded the layout yet, and
    // its grid and free cells would be the defaults.
    private fun finalizeWidget() {
        val pending = pendingWidget ?: return
        if (viewModel.state.value.loaded) {
            finalizeLoaded(pending)
        } else {
            activity.lifecycleScope.launch {
                viewModel.state.first { it.loaded }
                if (pendingWidget === pending) finalizeLoaded(pending)
            }
        }
    }

    private fun finalizeLoaded(pending: PendingWidget) {
        val info = appWidgetManager.getAppWidgetInfo(pending.widgetId)
        if (info == null) {
            WidgetAddTrail.fail("provider gone before placing", launcherState())
            abortPendingWidget()
            Toast.makeText(activity, R.string.widget_provider_missing, Toast.LENGTH_SHORT).show()
            return
        }
        WidgetAddTrail.step("placed")
        when (val target = pending.target) {
            is Target.Workspace -> {
                val prefs = viewModel.state.value.prefs
                val (cellWidth, cellHeight) = host.currentCellSizePx()
                val spans = WidgetSizing.defaultSpans(
                    activity, info, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows
                )
                viewModel.addWidget(
                    page = target.page,
                    cellX = target.cellX,
                    cellY = target.cellY,
                    appWidgetId = pending.widgetId,
                    provider = info.provider?.flattenToString().orEmpty(),
                    label = info.loadLabel(activity.packageManager)?.toString().orEmpty().ifBlank { activity.getString(R.string.widget) },
                    spanX = spans.first,
                    spanY = spans.second,
                    displace = target.displace,
                    userSerial = serialOf(info.profile),
                    stackStyle = if (target.asStack) com.jwlei.nebula.data.StackStyle() else null
                )
            }
            is Target.Restored -> viewModel.setWidgetId(target.itemId, target.index, pending.widgetId)
            is Target.Stack -> {
                val added = StackedWidget(
                    pending.widgetId, info.provider.flattenToString(),
                    info.loadLabel(activity.packageManager).orEmpty().ifBlank { activity.getString(R.string.widget) },
                    serialOf(info.profile)
                )
                // The one just added is the one to see.
                shownInStack[target.itemId] = WidgetStacks.MAX - 1
                viewModel.editStack(target.itemId) { it + added }
            }
            is Target.Favorite -> FavoriteWidgets.place(
                activity, viewModel, pending.widgetId to info, host.currentCellSizePx(), target.replaces
            )
            is Target.Card -> {
                viewModel.setCardWidget(
                    target.cardId, pending.widgetId, info.provider?.flattenToString().orEmpty()
                )
            }
            Target.SearchBar -> {
                viewModel.setSearchBarWidget(
                    pending.widgetId, info.provider?.flattenToString().orEmpty()
                )
            }
            is Target.DrawerDock -> placeOnDrawerDock(pending.widgetId, info, target)
            is Target.Dock -> placeOnDock(pending.widgetId, info, target)
        }
        waitingPlace(pending.target)?.let { KeptLooks.adopt(activity, it, pending.widgetId) }
        reboundIds += pending.widgetId
        pendingWidget = null
        askForFolder(pending, info)
    }

    // Nebula: on the home screen's dock. The dock may have filled up while
    // the widget's allow or setup screen was open: it then gets its id back.
    private fun placeOnDock(widgetId: Int, info: AppWidgetProviderInfo, target: Target.Dock) {
        val widget = LauncherItem(
            id = "",
            itemType = ItemType.WIDGET,
            spanX = target.spanX,
            spanY = target.spanY,
            appWidgetId = widgetId,
            widgetProvider = info.provider?.flattenToString().orEmpty(),
            label = info.loadLabel(activity.packageManager)?.toString().orEmpty()
                .ifBlank { activity.getString(R.string.widget) },
            userSerial = serialOf(info.profile),
            stackStyle = if (target.asStack) com.jwlei.nebula.data.StackStyle() else null
        )
        viewModel.addWidgetToDock(widget, target.hit) {
            releaseId(widgetId)
            Toast.makeText(activity, R.string.no_room_in_dock, Toast.LENGTH_SHORT).show()
        }
    }

    // Nebula: a Folder widget just placed has no folder yet; one a restore
    // brought back has the one it had.
    private fun askForFolder(placed: PendingWidget, info: AppWidgetProviderInfo) {
        if (placed.target is Target.Restored) return
        if (com.jwlei.nebula.widget.FolderWidgetProvider.isFolder(info)) host.chooseFolder(placed.widgetId)
    }

    private fun abortPendingWidget() {
        pendingWidget?.widgetId?.let(appWidgetHost::deleteAppWidgetId)
        pendingWidget = null
    }

    private fun deleteWidgetIdFromResult(data: Intent?) {
        data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
            ?.takeIf { it > 0 }
            ?.let(appWidgetHost::deleteAppWidgetId)
    }

    companion object {
        private val DOUBLE_TAPS =
            listOf(Gesture.DOUBLE_TAP, Gesture.DOUBLE_TAP_SWIPE_UP, Gesture.DOUBLE_TAP_SWIPE_DOWN)
        private const val REQUEST_CONFIGURE_WIDGET = 4001
        private const val REQUEST_RECONFIGURE_WIDGET = 4002
        private const val PENDING_WIDGET_STATE = "nebula:pending_widget"
        // A setup screen that answers "cancel" sooner than this closed itself.
        private const val QUICK_SETUP_CANCEL_MS = 1500L
        private const val MS_PER_S = 1000
        // Widget resize: each snap to a new cell edge eases there.
        private const val RESIZE_SNAP_MS = 120L
        // The dim behind the padding dialog, which previews on the home screen.
        private const val FALLBACK_PADDING_DP = 8
        // bg_widget_fallback's.
        private const val FALLBACK_CORNER_DP = 12

        // One thread for every host view's inflation, shared by the activity
        // instances a recreate makes.
        private val WIDGET_INFLATION: java.util.concurrent.Executor =
            java.util.concurrent.Executors.newSingleThreadExecutor { task ->
                Thread(task, "widget-inflate").apply { isDaemon = true }
            }
    }
}
