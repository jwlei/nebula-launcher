package com.supernova.launcher.ui

import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import androidx.core.graphics.drawable.toDrawable
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.drawToBitmap
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.appGraph
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LaunchableApp
import kotlin.math.abs

// Nebula: an app or folder held in the drawer's list and moved there
// (LiveDragController.WindowDrag). The rows make room under the finger. Held
// over the middle of an app, the two make a folder; over a folder, the app
// goes in; let go over the drawer dock, the item goes on it. Held at the
// drawer's top (HomeDropMark), the drag leaves for the home screen; held as
// long over another tab, an app goes to that tab's list (TabMove). What a drop
// does is the drawer's (onDrop).
// Under letters (AppDrawerAdapter.headed) every row has its place already:
// none makes room, and the held one goes everywhere else it otherwise could.
@Suppress("TooManyFunctions")
class DrawerReorderDrag(
    private val list: RecyclerView,
    private val adapter: AppDrawerAdapter,
    // Where the picture is drawn: the drawer's root, over everything in it.
    private val host: ViewGroup,
    ways: Ways,
    private val onDrop: (Drop) -> Unit
) : LiveDragController.WindowDrag {

    // Where a held item goes besides along the list: the drawer dock, the home
    // screen (at the drawer's top), or another tab; tabs is null where it can't.
    class Ways(val dock: Dock, val home: HomeDropMark, val tabs: Tabs?)

    // view: the dock while it shows. cellFor: the cell a drop on it takes,
    // on the screen; null with no room for it.
    class Dock(val view: () -> View?, val cellFor: (Drop.ToDock) -> Rect?)

    private val dock = ways.dock
    private val home = ways.home
    private val tabs = ways.tabs

    // A tab an app can be moved to or from: All (group null) or a group's.
    class TabSpot(val view: View, val index: Int, val group: DrawerGroup?)

    interface Tabs {
        // The tab under a point on the screen; null off the bar, or on a
        // tab an app is not moved to (Work, Private).
        fun at(rawX: Float, rawY: Float): TabSpot?
        // Whether any tab is under that point, those too.
        fun covers(rawX: Float, rawY: Float): Boolean
        // The tab showing, if it is one an app moves from.
        fun shown(): TabSpot?
        // Whether the tab showing lists folders: Work and Private don't.
        fun listsFolders(): Boolean
        fun select(spot: TabSpot)
    }

    sealed class Drop {
        // The rows' keys in their new order.
        class Reordered(val keys: List<String>) : Drop()
        class NewFolder(val held: LaunchableApp, val onto: LaunchableApp) : Drop()
        class IntoFolder(val held: LaunchableApp, val folder: DrawerGroup) : Drop()
        // The app held, or else the folder.
        class ToDock(val app: LaunchableApp?, val folder: DrawerGroup?) : Drop()
        // Taken to another tab: from and to are groups, null for All; keys
        // are the rows of the tab it went to, in their order with it.
        class ToTab(val app: LaunchableApp, val from: DrawerGroup?, val to: DrawerGroup?, val keys: List<String>) :
            Drop()
    }

    private val context get() = list.context
    private val handler = Handler(Looper.getMainLooper())
    private var picture: BitmapDrawable? = null
    private var grabX = 0f
    private var grabY = 0f
    private var start = RecyclerView.NO_POSITION
    private var key: String? = null

    // What a let-go now would do besides the move. Rows are held by their
    // keys: an app installed mid-drag resubmits the list and moves them.
    private var merge: String? = null
    private var mergeAim: String? = null
    private var ownMove = false
    private var over = DrawerDragLanding.Over.LIST
    // What a let-go on the dock drops, and round the cell it would take.
    private var toDock: Drop.ToDock? = null
    private val outline = DropOutline(host)
    private var scrollBy = 0
    private var lastX = 0f
    private var lastY = 0f
    // The app held, the tab it was held in (null when it can't change tabs),
    // the tab it is held over, and whether the drag put its row in this list.
    private var heldApp: LaunchableApp? = null
    private var origin: TabSpot? = null
    private var hovering: TabSpot? = null
    private var inserted = false

    // Held over another tab long enough: that tab shows.
    private val switchTab = Runnable {
        val spot = hovering ?: return@Runnable
        spot.view.isPressed = false
        hovering = null
        tabs?.select(spot)
    }

    // Held over an item's middle long enough: it is a merge target.
    private val armMerge = Runnable {
        merge = mergeAim
        markMerge(on = true)
    }

    // As the dock marks one (MergeMark).
    private fun markMerge(on: Boolean) {
        val row = list.findViewHolderForAdapterPosition(positionOf(merge))?.itemView ?: return
        MergeMark.show(row, on, list.context.appGraph.preferences.latest)
    }

    // Near the list's top or foot, the list scrolls while the finger stays.
    private val scroll = object : Runnable {
        override fun run() {
            if (scrollBy == 0) return
            list.scrollBy(0, scrollBy)
            follow(lastX, lastY)
            handler.postDelayed(this, SCROLL_FRAME_MS)
        }
    }

    private val hideHeld = object : RecyclerView.OnChildAttachStateChangeListener {
        override fun onChildViewAttachedToWindow(view: View) = hideIfHeld(view)
        override fun onChildViewDetachedFromWindow(view: View) {
            view.alpha = 1f
        }
    }

    // A list resubmitted mid-drag (an app installed or updated) undoes the
    // drag's moves: it starts again from where the held row now is.
    private val resubmitted = object : RecyclerView.AdapterDataObserver() {
        override fun onChanged() = changed()
        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) = changed()
        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) = changed()
        override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) = changed()

        private fun changed() {
            if (!ownMove) restart()
        }
    }

    override fun begin(anchor: View, grabRawX: Float, grabRawY: Float, rawX: Float, rawY: Float): Boolean {
        PressScale.release(anchor)
        val row = rowOf(anchor)
        val held = row?.let { adapter.itemKeyAt(list.getChildAdapterPosition(it)) }
        if (row == null || held == null) return false
        start = list.getChildAdapterPosition(row)
        key = held
        heldApp = adapter.appAt(start)
        toDock = Drop.ToDock(heldApp, adapter.folderAt(start))
        origin = tabs?.shown()?.takeIf { heldApp != null }
        adapter.registerAdapterDataObserver(resubmitted)
        val onScreen = IntArray(2).also(row::getLocationOnScreen)
        grabX = grabRawX - onScreen[0]
        grabY = grabRawY - onScreen[1]
        picture = row.drawToBitmap().toDrawable(context.resources).also { host.overlay.add(it) }
        list.addOnChildAttachStateChangeListener(hideHeld)
        row.alpha = 0f
        place(rawX, rawY)
        home.show()
        return true
    }

    override fun move(rawX: Float, rawY: Float): Boolean {
        place(rawX, rawY)
        // A tab the held item can't go to (a folder's, or Work) is no way
        // home either: a tab bar at the top can lie where a hold counts.
        val overTab = overTab(rawX, rawY) || tabs?.covers(rawX, rawY) == true
        val listAt = IntArray(2).also(list::getLocationOnScreen)
        // At the drawer's top: once held there, it leaves for the home screen.
        val atTop = !overTab && home.holds(rawY)
        over = overNow(overTab, onDock = !atTop && dockHit(rawX, rawY))
        home.armed(atTop)
        if (atTop || over != DrawerDragLanding.Over.LIST) {
            stopScroll()
            clearMerge()
            return !atTop
        }
        lastX = rawX - listAt[0]
        // Over a search bar at the top, as at the list's top edge.
        lastY = (rawY - listAt[1]).coerceAtLeast(0f)
        val edge = context.dp(SCROLL_EDGE_DP)
        val wanted = when {
            lastY > list.height - cut() - edge -> context.dp(SCROLL_STEP_DP)
            rawY < maxOf(home.bottom(), listAt[1]) + edge -> -context.dp(SCROLL_STEP_DP)
            else -> 0
        }
        if (wanted != scrollBy) {
            scrollBy = wanted
            handler.removeCallbacks(scroll)
            if (wanted != 0) handler.post(scroll)
        }
        follow(lastX, lastY)
        return true
    }

    private fun overNow(overTab: Boolean, onDock: Boolean): DrawerDragLanding.Over {
        if (onDock && !overTab) return overDock()
        outline.hide()
        return if (overTab) DrawerDragLanding.Over.TAB else DrawerDragLanding.Over.LIST
    }

    // Over the dock: the cell the item would take is outlined. With none for
    // it that is said, once each time the finger comes over the dock.
    private fun overDock(): DrawerDragLanding.Over {
        val cell = toDock?.let(dock.cellFor)
        if (cell != null) {
            outline.show(cell, picture)
            return DrawerDragLanding.Over.DOCK
        }
        outline.hide()
        if (over != DrawerDragLanding.Over.FULL_DOCK) {
            Toast.makeText(context, R.string.drawer_dock_full, Toast.LENGTH_SHORT).show()
        }
        return DrawerDragLanding.Over.FULL_DOCK
    }

    // The row under the finger: its middle holds for a merge, its edges
    // take the held row's place.
    private fun follow(x: Float, y: Float) {
        val under = list.findChildViewUnder(x, y)
        val position = under?.let(list::getChildAdapterPosition) ?: RecyclerView.NO_POSITION
        val at = heldAt()
        when {
            adapter.isLetterAt(position) -> clearMerge()
            under == null || at == RecyclerView.NO_POSITION || adapter.itemKeyAt(position) == null -> Unit
            position == at -> clearMerge()
            isMiddle(under, x, y) && joins(at, position) && !changedTab() -> aimMerge(position)
            else -> {
                clearMerge()
                if (takesPlaceOf(at, position)) moveHeld(at, position)
            }
        }
    }

    // The private space's apps stay in their section, and the others out of it.
    private fun takesPlaceOf(at: Int, position: Int): Boolean {
        val scrolling = scrollBy.takeIf(list::canScrollVertically) ?: 0
        return !adapter.headed && isPrivate(at) == isPrivate(position) &&
            DrawerDragLanding.follows(at, position, scrolling)
    }

    private fun joins(at: Int, position: Int): Boolean =
        DrawerDragLanding.joins(tabs?.listsFolders() != false, adapter.appAt(at), adapter.appAt(position))

    private fun isPrivate(position: Int): Boolean = adapter.appAt(position)?.privateSpace == true

    private fun moveHeld(from: Int, to: Int) {
        ownMove = true
        adapter.moveShown(from, to)
        ownMove = false
    }

    // A tab shown mid-drag lists its own apps: one the held app is not in
    // takes it where the finger is. Under letters it waits at the end, where
    // its gap is out of the way: its letter places it once it is let go.
    private fun restart() {
        val app = heldApp
        inserted = heldAt() == RecyclerView.NO_POSITION && app != null && changedTab()
        if (inserted && app != null) {
            val under = list.findChildViewUnder(lastX, lastY).takeUnless { adapter.headed }
                ?.let(list::getChildAdapterPosition)
            ownMove = true
            adapter.insertShown(app, under?.takeIf { it >= 0 } ?: adapter.itemCount)
            ownMove = false
        }
        start = heldAt()
        clearMerge()
    }

    private fun changedTab(): Boolean = origin != null && tabs?.shown()?.index != origin?.index

    // Over a tab the held app can go to: held there, it shows.
    private fun overTab(rawX: Float, rawY: Float): Boolean {
        val tab = origin?.let { tabs?.at(rawX, rawY) }
        if (tab == null) leaveTab() else hoverTab(tab)
        return tab != null
    }

    private fun hoverTab(spot: TabSpot) {
        if (hovering?.index == spot.index) return
        leaveTab()
        if (spot.index == tabs?.shown()?.index) return
        hovering = spot
        spot.view.isPressed = true
        handler.postDelayed(switchTab, HomeDropMark.HOLD_MS)
    }

    private fun leaveTab() {
        handler.removeCallbacks(switchTab)
        hovering?.view?.isPressed = false
        hovering = null
    }

    // Where the held row is now, or NO_POSITION once it has left the list.
    private fun heldAt(): Int = positionOf(key)

    private fun positionOf(rowKey: String?): Int =
        if (rowKey == null) RecyclerView.NO_POSITION
        else (0 until adapter.itemCount).firstOrNull { adapter.itemKeyAt(it) == rowKey } ?: RecyclerView.NO_POSITION

    private fun isMiddle(under: View, x: Float, y: Float): Boolean =
        abs(x - (under.left + under.width / 2f)) < under.width * MIDDLE &&
            abs(y - (under.top + under.height / 2f)) < under.height * MIDDLE

    // Held there long enough, the row under the finger takes the held app.
    private fun aimMerge(position: Int) {
        val aim = adapter.itemKeyAt(position)
        if (mergeAim == aim) return
        clearMerge()
        mergeAim = aim
        handler.postDelayed(armMerge, MERGE_HOLD_MS)
    }

    private fun clearMerge() {
        handler.removeCallbacks(armMerge)
        if (merge != null) markMerge(on = false)
        merge = null
        mergeAim = null
    }

    override fun drop() {
        val at = heldAt()
        val drop = if (at == RecyclerView.NO_POSITION) null else dropAt(at)
        // A merge or the dock leaves the list as it was; the new folder or
        // dock rebuilds it. A tab the app went to keeps its row until the
        // move lists it there. Let go on a tab too soon, the row goes back.
        if (drop !is Drop.Reordered && drop !is Drop.ToTab) moveBack()
        // Let go where it started, it still landed: only a drop off the
        // list's rows rejects, or one on a tab or dock that didn't take it.
        val inRows = at != RecyclerView.NO_POSITION && over == DrawerDragLanding.Over.LIST
        Haptics.drop(list, landed = drop != null || inRows)
        end(keepRow = drop is Drop.ToTab)
        drop?.let(onDrop)
    }

    private fun dropAt(at: Int): Drop? =
        when (DrawerDragLanding.of(over, changedTab(), merging = merge != null, moved = at != start)) {
            DrawerDragLanding.BACK -> null
            DrawerDragLanding.DOCK -> toDock
            DrawerDragLanding.TAB ->
                heldApp?.let { Drop.ToTab(it, origin?.group, tabs?.shown()?.group, adapter.shownKeys()) }
            DrawerDragLanding.MERGE -> mergeDrop(at)
            DrawerDragLanding.ORDER -> Drop.Reordered(adapter.shownKeys())
        }

    private fun mergeDrop(at: Int): Drop? {
        val held = adapter.appAt(at) ?: return null
        val onto = positionOf(merge)
        return adapter.folderAt(onto)?.let { Drop.IntoFolder(held, it) }
            ?: adapter.appAt(onto)?.let { Drop.NewFolder(held, it) }
    }

    override fun cancel() {
        moveBack()
        end()
    }

    // Home only after a hold on the plate (HomeDropMark).
    override val exitDelayMs: Long get() = HomeDropMark.HOLD_MS
    override val leavesOnRelease: Boolean get() = false

    override fun pictureRect(): RectF? {
        val bounds = picture?.bounds ?: return null
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        return RectF(bounds).apply { offset(hostAt[0].toFloat(), hostAt[1].toFloat()) }
    }

    // The home screen's drag takes over: the list goes back as it was.
    override fun handOff() = cancel()

    private fun moveBack() {
        val at = heldAt()
        if (at != start && at != RecyclerView.NO_POSITION && start != RecyclerView.NO_POSITION) moveHeld(at, start)
    }

    private fun end(keepRow: Boolean = false) {
        stopScroll()
        clearMerge()
        leaveTab()
        if (inserted && !keepRow) key?.let { held ->
            ownMove = true
            adapter.removeShown(held)
            ownMove = false
        }
        inserted = false
        heldApp = null
        origin = null
        picture?.let(host.overlay::remove)
        picture = null
        outline.hide()
        home.hide()
        list.removeOnChildAttachStateChangeListener(hideHeld)
        adapter.unregisterAdapterDataObserver(resubmitted)
        key = null
        for (i in 0 until list.childCount) list.getChildAt(i).alpha = 1f
    }

    private fun stopScroll() {
        scrollBy = 0
        handler.removeCallbacks(scroll)
    }

    private fun hideIfHeld(view: View) {
        val position = list.getChildAdapterPosition(view)
        view.alpha = if (key != null && adapter.itemKeyAt(position) == key) 0f else 1f
    }

    // The picture at the finger, held where it was grabbed, a touch larger.
    private fun place(rawX: Float, rawY: Float) {
        val drawable = picture ?: return
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        val w = drawable.bitmap.width
        val h = drawable.bitmap.height
        val left = (rawX - hostAt[0] - grabX * LIFT).toInt()
        val top = (rawY - hostAt[1] - grabY * LIFT).toInt()
        drawable.bounds = Rect(left, top, left + (w * LIFT).toInt(), top + (h * LIFT).toInt())
        host.invalidate()
        // The held row may have been rebound since: keep it out of sight.
        for (i in 0 until list.childCount) hideIfHeld(list.getChildAt(i))
    }

    private fun dockHit(rawX: Float, rawY: Float): Boolean {
        val view = dock.view()?.takeIf { it.isShown && it.width > 0 } ?: return false
        val at = IntArray(2).also(view::getLocationOnScreen)
        return rawX >= at[0] && rawX <= at[0] + view.width && rawY >= at[1] && rawY <= at[1] + view.height
    }

    private fun rowOf(view: View): View? {
        var child: View = view
        while (true) {
            val parent = child.parent as? View ?: return null
            if (parent === list) return child
            child = parent
        }
    }

    private fun cut(): Int = (list as? EdgeFadeRecyclerView)?.bottomCut ?: 0

    private companion object {
        const val LIFT = 1.08f
        const val MERGE_HOLD_MS = 450L
        // The share of a row, out from its middle, that holds for a merge.
        const val MIDDLE = 0.22f
        const val SCROLL_EDGE_DP = 56
        const val SCROLL_STEP_DP = 10
        const val SCROLL_FRAME_MS = 16L
    }
}
