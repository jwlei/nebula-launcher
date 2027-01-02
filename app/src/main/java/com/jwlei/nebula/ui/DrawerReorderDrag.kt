package com.jwlei.nebula.ui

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
import com.jwlei.nebula.R
import com.jwlei.nebula.appGraph
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.LaunchableApp
import kotlin.math.abs

// Nebula: an app or folder held in the drawer's list, or on one of its pages,
// and moved there (LiveDragController.WindowDrag). The rows, wherever they are
// (DrawerDragRows), make room under the finger. Held
// over the middle of an app, the two make a folder; over a folder, the app
// goes in; let go over the drawer dock, the item goes on it. Held at the
// drawer's top (HomeDropMark), the drag leaves for the home screen; held as
// long over another tab, an app goes to that tab's list (TabMove). What a drop
// does is the drawer's (onDrop).
// An app taken out of an open folder (DrawerFolderDrag) comes into the list the
// same way, and leaves the folder for the tab it is let go in (enter).
// Under letters (AppDrawerAdapter.headed) every row has its place already, and
// with Custom order by dragging off (Ways.arranges) each keeps it: none makes
// room, and the held one goes everywhere else it otherwise could.
@Suppress("TooManyFunctions")
class DrawerReorderDrag(
    private val rows: DrawerDragRows,
    // The drawer's whole list, which pages are cut from.
    private val adapter: AppDrawerAdapter,
    // Where the picture is drawn: the drawer's root, over everything in it.
    private val host: ViewGroup,
    ways: Ways,
    private val onDrop: (Drop) -> Unit
) : LiveDragController.WindowDrag {

    // Where a held item goes besides along the list: the drawer dock, the home
    // screen (at the drawer's top), or another tab; tabs is null where it can't.
    // arranges: whether the rows make room for it, for an order of the
    // person's own (DrawerExtras.dragOrder).
    class Ways(val dock: Dock, val home: HomeDropMark, val tabs: Tabs?, val arranges: () -> Boolean)

    // view: the dock while it shows. cellFor: the cell a drop on it takes,
    // on the screen; null with no room for it.
    class Dock(val view: () -> View?, val cellFor: (Drop.ToDock) -> Rect?)

    private val dock = ways.dock
    private val home = ways.home
    private val tabs = ways.tabs
    private val arranges = ways.arranges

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
        // The app held, or else the folder; rawX: where on the screen.
        class ToDock(val app: LaunchableApp?, val folder: DrawerGroup?, val rawX: Float = 0f) : Drop() {
            fun at(rawX: Float) = ToDock(app, folder, rawX)
        }
        // Taken to another tab: from and to are groups, null for All; keys
        // are the rows of the tab it went to, in their order with it.
        class ToTab(val app: LaunchableApp, val from: DrawerGroup?, val to: DrawerGroup?, val keys: List<String>) :
            Drop()
        // Out of an open folder, into the tab showing: to and keys as above.
        class OutOfFolder(val app: LaunchableApp, val from: DrawerGroup, val to: DrawerGroup?, val keys: List<String>) :
            Drop()
    }

    private val context get() = rows.area.context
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
    private var lastX = 0f
    private var lastY = 0f
    // The app held, the tab it was held in (null when it can't change tabs),
    // the tab it is held over, and whether the drag put its row in this list.
    private var heldApp: LaunchableApp? = null
    private var origin: TabSpot? = null
    private var hovering: TabSpot? = null
    private var inserted = false
    // The open folder the app came out of; null for the list's own.
    private var source: DrawerGroup? = null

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
        val row = rows.shown().firstOrNull { rows.keyOf(it) == merge } ?: return
        MergeMark.show(row, on, context.appGraph.preferences.latest)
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
        val row = rows.rowOf(anchor)
        val held = row?.let(rows::keyOf)
        if (row == null || held == null) return false
        key = held
        start = heldAt()
        heldApp = adapter.appAt(start)
        toDock = Drop.ToDock(heldApp, adapter.folderAt(start))
        origin = tabs?.shown()?.takeIf { heldApp != null }
        adapter.registerAdapterDataObserver(resubmitted)
        val onScreen = IntArray(2).also(row::getLocationOnScreen)
        grabX = grabRawX - onScreen[0]
        grabY = grabRawY - onScreen[1]
        picture = row.drawToBitmap().toDrawable(context.resources).also { host.overlay.add(it) }
        rows.begin(moved = { follow(lastX, lastY) }) { view, on -> if (on) hideIfHeld(view) else view.alpha = 1f }
        row.alpha = 0f
        place(rawX, rawY)
        home.show()
        return true
    }

    // An app on its way out of a folder's card: a row for it comes into the list
    // under the finger, and the drag goes on from there. Its picture stays the card's.
    fun enter(app: LaunchableApp, from: DrawerGroup, rawX: Float, rawY: Float) {
        source = from
        heldApp = app
        key = adapter.keyOf(app)
        toDock = Drop.ToDock(app, folder = null)
        origin = tabs?.shown()
        adapter.registerAdapterDataObserver(resubmitted)
        rows.begin(moved = { follow(lastX, lastY) }) { view, on -> if (on) hideIfHeld(view) else view.alpha = 1f }
        val areaAt = IntArray(2).also(rows.area::getLocationOnScreen)
        lastX = rawX - areaAt[0]
        lastY = (rawY - areaAt[1]).coerceAtLeast(0f)
        restart()
        home.show()
        move(rawX, rawY)
    }

    override fun move(rawX: Float, rawY: Float): Boolean {
        place(rawX, rawY)
        // A tab the held item can't go to (a folder's, or Work) is no way
        // home either: a tab bar at the top can lie where a hold counts.
        val overTab = overTab(rawX, rawY) || tabs?.covers(rawX, rawY) == true
        val areaAt = IntArray(2).also(rows.area::getLocationOnScreen)
        // At the drawer's top: once held there, it leaves for the home screen.
        val atTop = !overTab && home.holds(rawY)
        home.armed(atTop)
        over = overNow(overTab, onDock = !atTop && dockHit(rawX, rawY), rawX)
        if (atTop || over != DrawerDragLanding.Over.LIST) {
            rows.still()
            clearMerge()
            return !atTop
        }
        lastX = rawX - areaAt[0]
        // Over a search bar at the top, as at the list's top edge.
        lastY = (rawY - areaAt[1]).coerceAtLeast(0f)
        rows.near(lastX, lastY, top = (home.bottom() - areaAt[1]).coerceAtLeast(0))
        follow(lastX, lastY)
        return true
    }

    private fun overNow(overTab: Boolean, onDock: Boolean, rawX: Float): DrawerDragLanding.Over {
        if (onDock && !overTab) return overDock(rawX)
        outline.hide()
        return if (overTab) DrawerDragLanding.Over.TAB else DrawerDragLanding.Over.LIST
    }

    // Over the dock: the cell the item would take is outlined. With none for
    // it that is said, once each time the finger comes over the dock.
    private fun overDock(rawX: Float): DrawerDragLanding.Over {
        toDock = toDock?.at(rawX)
        val cell = toDock?.let(dock.cellFor)
        if (cell != null) {
            outline.show(cell, picture)
            return DrawerDragLanding.Over.DOCK
        }
        outline.hide()
        if (over != DrawerDragLanding.Over.FULL_DOCK) {
            PillToast.makeText(context, R.string.drawer_dock_full, Toast.LENGTH_SHORT).show()
        }
        return DrawerDragLanding.Over.FULL_DOCK
    }

    // The row under the finger: its middle holds for a merge, its edges
    // take the held row's place.
    private fun follow(x: Float, y: Float) {
        val under = rows.under(x, y)
        val position = positionOf(under?.let(rows::keyOf))
        val at = heldAt()
        when {
            at == RecyclerView.NO_POSITION -> Unit
            under == null ->
                positionOf(key?.let(rows::placeWithout)).let { if (makesRoom() && it >= 0) moveHeld(at, it) }
            // A letter, a header or itself.
            position == RecyclerView.NO_POSITION || position == at -> clearMerge()
            isMiddle(under, x, y) && joins(at, position) && !comesIn() -> aimMerge(position)
            else -> {
                clearMerge()
                if (takesPlaceOf(at, position)) moveHeld(at, position)
            }
        }
    }

    // The private space's apps stay in their section, and the others out of it.
    private fun takesPlaceOf(at: Int, position: Int): Boolean =
        makesRoom() && isPrivate(at) == isPrivate(position) &&
            DrawerDragLanding.follows(at, position, rows.going)

    private fun makesRoom(): Boolean = arranges() && !adapter.headed

    private fun joins(at: Int, position: Int): Boolean =
        DrawerDragLanding.joins(tabs?.listsFolders() != false, adapter.appAt(at), adapter.appAt(position))

    private fun isPrivate(position: Int): Boolean = adapter.appAt(position)?.privateSpace == true

    private fun moveHeld(from: Int, to: Int) {
        ownMove = true
        adapter.moveShown(from, to)
        ownMove = false
        rows.reordered()
    }

    // A tab shown mid-drag lists its own apps: one the held app is not in
    // takes it where the finger is. Where no row makes room it waits at the
    // end, its gap out of the way: the tab's order places it once it is let go.
    private fun restart() {
        val app = heldApp
        inserted = heldAt() == RecyclerView.NO_POSITION && app != null && comesIn()
        if (inserted && app != null) {
            val under = rows.under(lastX, lastY).takeIf { makesRoom() }?.let(rows::keyOf)
            ownMove = true
            adapter.insertShown(app, positionOf(under).takeIf { it >= 0 } ?: adapter.itemCount)
            ownMove = false
            rows.reordered()
        }
        start = heldAt()
        clearMerge()
    }

    // Whether it is new to the tab showing: from another tab, or a folder.
    private fun comesIn(): Boolean = source != null || changedTab()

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
        handler.postDelayed(switchTab, HomeDropMark.holdMs)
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

    private fun isMiddle(under: View, x: Float, y: Float): Boolean {
        val at = Rect(0, 0, under.width, under.height)
        rows.area.offsetDescendantRectToMyCoords(under, at)
        return abs(x - at.exactCenterX()) < under.width * MIDDLE &&
            abs(y - at.exactCenterY()) < under.height * MIDDLE
    }

    // Held there long enough, the row under the finger takes the held app.
    private fun aimMerge(position: Int) {
        val aim = adapter.itemKeyAt(position)
        if (mergeAim == aim) return
        clearMerge()
        mergeAim = aim
        handler.postDelayed(armMerge, HoldDelay.wait(MERGE_HOLD_MS))
    }

    private fun clearMerge() {
        handler.removeCallbacks(armMerge)
        if (merge != null) markMerge(on = false)
        merge = null
        mergeAim = null
    }

    override fun drop() {
        letGo()
    }

    // False: nothing took it there, and it is back where it came from.
    fun letGo(): Boolean {
        val at = heldAt()
        val drop = if (at == RecyclerView.NO_POSITION) null else dropAt(at)
        // A merge or the dock leaves the list as it was; the new folder or
        // dock rebuilds it. A tab the app went to keeps its row until the
        // move lists it there. Let go on a tab too soon, the row goes back.
        val joinsTab = drop is Drop.ToTab || drop is Drop.OutOfFolder
        if (drop !is Drop.Reordered && !joinsTab) moveBack()
        // Let go where it started, it still landed: only a drop off the
        // list's rows rejects, or one on a tab or dock that didn't take it.
        val inRows = source == null && at != RecyclerView.NO_POSITION && over == DrawerDragLanding.Over.LIST
        Haptics.drop(rows.area, landed = drop != null || inRows)
        end(keepRow = joinsTab)
        drop?.let(onDrop)
        return drop != null
    }

    private fun dropAt(at: Int): Drop? =
        when (DrawerDragLanding.of(over, movesIn(), merging = merge != null, moved = at != start)) {
            DrawerDragLanding.BACK -> null
            DrawerDragLanding.DOCK -> toDock
            DrawerDragLanding.TAB -> heldApp?.let(::tabDrop)
            DrawerDragLanding.MERGE -> mergeDrop(at)
            DrawerDragLanding.ORDER -> Drop.Reordered(adapter.shownKeys())
        }

    // Let go on a tab too soon, an app out of a folder goes back to it.
    private fun movesIn(): Boolean = changedTab() || source != null && over != DrawerDragLanding.Over.TAB

    private fun tabDrop(app: LaunchableApp): Drop {
        val to = tabs?.shown()?.group
        val keys = adapter.shownKeys()
        return source?.let { Drop.OutOfFolder(app, it, to, keys) } ?: Drop.ToTab(app, origin?.group, to, keys)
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

    // On to the home screen after a hold on the plate (HomeDropMark).
    override val exitDelayMs: Long get() = HomeDropMark.holdMs
    override val leavesOnRelease: Boolean get() = false
    override val homeLocked: Boolean get() = home.locked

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
        rows.end()
        clearMerge()
        leaveTab()
        if (inserted && !keepRow) key?.let { held ->
            ownMove = true
            adapter.removeShown(held)
            ownMove = false
            rows.reordered()
        }
        inserted = false
        source = null
        heldApp = null
        origin = null
        picture?.let(host.overlay::remove)
        picture = null
        outline.hide()
        home.hide()
        adapter.unregisterAdapterDataObserver(resubmitted)
        key = null
        rows.shown().forEach { it.alpha = 1f }
    }

    private fun hideIfHeld(view: View) {
        view.alpha = if (key != null && rows.keyOf(view) == key) 0f else 1f
    }

    // The picture at the finger, held where it was grabbed, a touch larger.
    private fun place(rawX: Float, rawY: Float) {
        // The held row may have been rebound since: keep it out of sight.
        rows.shown().forEach(::hideIfHeld)
        val drawable = picture ?: return
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        val w = drawable.bitmap.width
        val h = drawable.bitmap.height
        val left = (rawX - hostAt[0] - grabX * LIFT).toInt()
        val top = (rawY - hostAt[1] - grabY * LIFT).toInt()
        drawable.bounds = Rect(left, top, left + (w * LIFT).toInt(), top + (h * LIFT).toInt())
        host.invalidate()
    }

    private fun dockHit(rawX: Float, rawY: Float): Boolean {
        val view = dock.view()?.takeIf { it.isShown && it.width > 0 } ?: return false
        val at = IntArray(2).also(view::getLocationOnScreen)
        return rawX >= at[0] && rawX <= at[0] + view.width && rawY >= at[1] && rawY <= at[1] + view.height
    }

    private companion object {
        const val LIFT = 1.08f
        const val MERGE_HOLD_MS = 450L
        // The share of a row, out from its middle, that holds for a merge.
        const val MIDDLE = 0.22f
    }
}
