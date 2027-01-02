package com.jwlei.nebula.ui

import com.jwlei.nebula.data.BlankIcon
import com.jwlei.nebula.data.ownMargins
import android.animation.Animator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.ImageView
import android.widget.PopupWindow
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.children
import androidx.core.view.drawToBitmap
import androidx.core.view.isVisible
import androidx.viewpager2.widget.ViewPager2
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.theme.WidgetRoom
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DropOutcome
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LauncherRepository
import com.jwlei.nebula.data.SystemApps
import com.jwlei.nebula.data.WidgetUnits
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.data.isLargeIcon
import com.jwlei.nebula.data.uninstallIntent
import com.jwlei.nebula.databinding.ActivityLauncherBinding
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.widget.NebulaWidgetHostView
import com.jwlei.nebula.widget.WidgetResizeFrame
import com.jwlei.nebula.widget.WidgetSizing
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

// The launcher's own drag engine, menu first. An item long-pressed
// shows its menu at once, non-touch-modal, and arms the gesture (arm); the
// first real movement lifts the item into DragLayer as a picture
// (routeGesture, then beginLiveDrag, inside the same touch stream), the
// menu goes, and every drop target is found by hit-testing the views under
// the finger: the drop-zone bar, the dock slots, the workspace page. The
// drop itself (the model write, the reorder preview, the folder merge) is
// the host's; this class moves the picture, finds the target, previews the
// grid, flips pages from an edge hover, and settles or flies the picture
// back.
//
// Touches reach it from the activity's window and from any window an item
// can be long-pressed in besides it (a drawer folder's card), through
// routeGesture; see its comment.
class LiveDragController(
    private val binding: ActivityLauncherBinding,
    private val viewModel: LauncherViewModel,
    private val host: Host,
    private val drops: DropTarget
) {

    // The pages' side of a drag: what a hover previews and what a drop
    // does (WorkspaceDrops).
    interface DropTarget {
        // The hover's reorder preview and the drop itself.
        fun hoverTargetRect(
            payload: DragPayload,
            cellX: Int,
            cellY: Int,
            rawCellX: Float,
            rawCellY: Float
        ): Pair<WorkspaceGeometry.CellRect, Set<String>>?

        fun onDragOverWorkspace(
            payload: DragPayload,
            page: Int,
            canvas: ViewGroup,
            cellWidth: Int,
            cellHeight: Int,
            cellX: Int,
            cellY: Int,
            rawCellX: Float,
            rawCellY: Float
        )

        fun cancelReorderPreview(animate: Boolean)

        // False when the drop can't be taken: the picture then flies back.
        fun onDropToWorkspace(
            payload: DragPayload,
            page: Int,
            cellX: Int,
            cellY: Int,
            workspaceX: Float,
            workspaceY: Float,
            rawCellX: Float,
            rawCellY: Float
        ): Boolean

        // Nebula: the centre of the icon a drop here would join into a
        // folder, in the page's 0..1 coordinates; null when it lands on its own.
        fun mergeCentre(payload: DragPayload, page: Int, rawCellX: Float, rawCellY: Float): PointF?

        // Nebula: what a drop here would do, for the frame; null for none.
        fun hoverOutcome(payload: DragPayload, page: Int, cell: HoverCell): DropOutcome?

        // Nebula: what the page shows moved aside, and called when a preview
        // starts under a finger held still.
        val previewMoves: List<WorkspaceGeometry.ReorderMove>
        var onPreview: () -> Unit
    }

    // A hover's cell, and its exact place in cells (workspacePlacement).
    class HoverCell(val x: Int, val y: Int, val rawX: Float, val rawY: Float)

    // Nebula: it shows the padlock too, for what a lock keeps in place.
    interface Host : LockPad.Host {
        val workspaceAdapter: WorkspacePagerAdapter
        val activeResizeFrame: WidgetResizeFrame?
        val drawerExpanded: Boolean

        // The press that may become a menu or a drag has landed; the item
        // menus open at that finger.
        fun onGestureDown(ev: MotionEvent)

        // Nebula: a press has been held for an item's menu.
        fun onItemHeld()

        // Nebula: a held item moves about in this window, whose keyboard is
        // in its way.
        fun onMovesInWindow()

        // Sends the cancel to everything under a drag that has just begun.
        fun cancelTouchesBelow(cancel: MotionEvent)
        fun animateWallpaperZoom(target: Float)

        // A new item leaves what it was picked from (drawer, search, a card).
        fun closeItemSources()
        fun exitEditMode()

        // Nebula: a drawer item was held where it goes home, with Lock home
        // on: the padlock, and once that is off the item is added.
        fun addHomeOnceUnlocked(payload: DragPayload)

        // Nebula: a drawer item was let go there before the hold was up: it is
        // added to the home screen, and the drawer stays open.
        fun addHomeFromPlate(payload: DragPayload)

        // Nebula: held there until it went on to the home screen with the icon.
        fun heldOnPlate()

        // Geometry the settle needs: cell size, icon boxes, the dock icon's
        // top inset, the desktop icon base and the pixel padding of an item.
        fun currentCellSizePx(): Pair<Int, Int>
        // The box an icon is asked to draw at, before a cell too small for
        // it shrinks it (fittedIconPx).
        fun desktopIconBoxPx(prefs: LauncherPrefs): Int
        fun dockIconBoxPx(prefs: LauncherPrefs): Int
        fun dockIconTopInsetPx(): Int
        fun desktopIconBasePx(): Int

        fun installedApp(packageName: String, userSerial: Long): LaunchableApp?
        fun removeItemWithUndo(item: LauncherItem)
        // A drag is over, its picture landed or gone. sourcePage: the
        // desktop page the dragged item came from, if it came from one.
        // Nebula: addedPage, the page it had added, which goes as nothing was dropped.
        fun onDragFinished(sourcePage: Int?, addedPage: DragPages.Added?)

        // False when the drop can't be taken: the picture then flies back.
        // merge: the drop was on the middle of the slot's icon, so it joins
        // or makes a folder there rather than trading places.
        fun handleDropToDock(payload: DragPayload, rank: Int, merge: Boolean): Boolean

        // Whether the payload could go into a folder with the dock slot's item.
        fun canMergeIntoDock(payload: DragPayload, rank: Int): Boolean

        // Nebula: whether the dock takes the payload at all, and the dock
        // cells (ranks) a widget dropped on `rank` would be on: empty for
        // anything else, and when the dock has no room (DockWidgetDrops).
        fun docks(payload: DragPayload): Boolean
        fun dockWidgetCells(payload: DragPayload, rank: Int): List<Int>

        // Nebula: for the dock that folds (DockFold). Each move of a drag
        // says whether it is aimed at the dock, and null that the drag is
        // over; and an item's menu came up or went.
        fun onDragOverDock(over: Boolean?)
        fun onItemMenu(up: Boolean)

    }

    // A drag that stays in the window its item was pressed in for as long as
    // the finger does: an open folder's apps move about inside its card
    // (FolderReorderDrag). The finger leaving that area for
    // WINDOW_EXIT_DELAY_MS, or
    // letting go outside it, carries the drag on to the home screen from
    // where the window's picture was last seen.
    interface WindowDrag {
        // Nebula: how far the finger moves before it is a drag.
        val startsAfterDp: Int get() = DRAG_DP

        // Past that; the picture is held at the grab point.
        // False: nothing to move here, and the home drag starts at once.
        fun begin(anchor: View, grabRawX: Float, grabRawY: Float, rawX: Float, rawY: Float): Boolean

        // The finger moved: true while it is over the window's own area.
        fun move(rawX: Float, rawY: Float): Boolean

        // Let go over the window's own area.
        fun drop()

        // Called off (the window closed, the gesture cancelled): everything
        // as it was before the pickup.
        fun cancel()

        // Where the window's picture is seen on screen, for the home drag's
        // to take over from; then handOff, which drops it.
        fun pictureRect(): RectF?
        fun handOff()

        // How long the finger stays out of the window's area before the
        // home screen takes the drag.
        val exitDelayMs: Long get() = HoldDelay.wait(WINDOW_EXIT_DELAY_MS)

        // Let go out of the window's area before that delay is up: true, the
        // home screen takes it there and then; false, it goes back as it was
        // and the home screen gets one in its first free cell
        // (Host.addHomeFromPlate).
        val leavesOnRelease: Boolean get() = true

        // Nebula: false, the drag stays in its window wherever the finger
        // goes: an immersive folder's card is the whole screen, with no
        // edge to be taken past.
        val leavesWindow: Boolean get() = true

        // Nebula: true, the hold that would take it to the home screen asks to
        // unlock that instead (Host.addHomeOnceUnlocked).
        val homeLocked: Boolean get() = false

        // Nebula: true, what it moves is none of the home screen's: it starts
        // under Lock home too, which is asked for on the way out alone.
        val besideHomeLock: Boolean get() = false
    }

    private val context: Context get() = binding.root.context

    private val desktopLocked: Boolean
        get() = viewModel.state.value.prefs.home.desktopLocked

    // A press is armed (menu up, finger still down); a drag is in flight.
    val isArmed: Boolean get() = pendingDrag != null
    val isActive: Boolean get() = activeDragPayload != null || windowDrag != null
    val isDragging: Boolean get() = dragLayer.isDragging

    // The window an armed press or its drag was taken from has closed under
    // it (a home press, Back, a rotation): the rest of that gesture would
    // only ever have come through that window, so it ends here.
    fun onWindowDismissed(window: PopupWindow?) {
        if (pendingDragWindow === window) {
            pendingDrag = null
            pendingDragWindow = null
            pendingWindowDrag = null
        }
        windowDrag?.takeIf { it.window === window }?.let(::callOffWindowDrag)
        if (dragWindow === window) {
            dragWindow = null
            cancel()
        }
    }

    // A drag hovering past the last page asked for a new one; once the model
    // carries it (the host's state observer), the drag is carried over to it.
    fun carryOverToNewPage() {
        carryOverToFrontPage()
        if (pendingDragPageFlip in 0 until host.workspaceAdapter.realPageCount) {
            val page = pendingDragPageFlip
            pendingDragPageFlip = -1
            if (dragLayer.isDragging) {
                // With infinite scroll every copy grew by a page, so the
                // position the pager kept now shows another page: back onto
                // the last old page first (before any frame), then slide on.
                val adapter = host.workspaceAdapter
                val pager = binding.workspacePager
                if (adapter.realPage(pager.currentItem) != page) {
                    pager.turnTo(adapter.centerPosition(page - 1), false)
                }
                pager.turnTo(adapter.centerPosition(page), Animations.scrollPages(viewModel.state.value.prefs))
            }
        }
    }

    // The same before the first page (#376). The pages moved one along, so
    // the pager's position shows the page that followed: back onto the old
    // first page, now the second, then slide on to the new one.
    private fun carryOverToFrontPage() {
        val adapter = host.workspaceAdapter
        if (pendingFrontPageCount < 0 || adapter.realPageCount < pendingFrontPageCount) return
        pendingFrontPageCount = -1
        if (!dragLayer.isDragging) return
        val pager = binding.workspacePager
        pager.turnTo(adapter.centerPosition(1), false)
        pager.turnTo(adapter.centerPosition(0), Animations.scrollPages(viewModel.state.value.prefs))
        pager.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
    }

    // Where that press landed on screen: a drag's picture is held at the
    // point the finger pressed, not at wherever it had moved to by the time
    // the drag threshold was crossed.
    private var pressRawX = 0f
    private var pressRawY = 0f

    // Long-press drag state, menu first. CRITICAL (do not reorder): the
    // item menu appears AT long-press but non-touch-modal, so the still-down
    // gesture keeps streaming to this window; the system drag is NOT started
    // yet - dispatchTouchEvent watches the armed gesture (pendingDrag) and
    // starts the drag lazily on the first real movement (beginLiveDrag, which
    // must still run inside the touch stream), dismissing the menu. A finger
    // lift instead upgrades the menu to a normal modal popup (makeModal).
    var activeItemPopup: NebulaPopupMenu? = null
        set(value) {
            val changed = (field == null) != (value == null)
            field = value
            if (changed) host.onItemMenu(value != null)
        }
    // The windows (null: the activity's) with a finger on them now, as
    // routeGesture saw the presses and lifts. A menu opened in one with none
    // came from an accessibility service's long-press, which no lift or move
    // will ever follow (arm).
    private val fingersIn = HashSet<android.widget.PopupWindow?>()
    private var pendingDrag: Pair<View, DragPayload>? = null
    // Nebula: where a finger last went down, for the padlock to come up under it.
    internal val lastPress = LastPress()

    // A long-press on a locked layout that would have picked the item up: the
    // first move off it says why nothing follows the finger. NaN when none.
    private var lockedProbeX = Float.NaN
    private var lockedProbeY = Float.NaN
    private var pendingDragStartX = Float.NaN
    private var pendingDragStartY = Float.NaN
    private var dragSourceView: View? = null
    // Nebula: the widget an icon was lifted out of (an open folder's). Let go
    // over it, the icon goes back to its place there.
    private var dragOrigin: NebulaWidgetHostView? = null
    // The desktop page the dragged item was picked up from: emptied by the
    // drag, it goes even while in view.
    private var dragSourcePage: Int? = null
    private var dragFromDrawer = false
    // The window an armed press, or the live drag it became, takes its
    // touches from when that isn't this activity's: a drawer folder's card
    // is a window of its own, and the activity never sees its touches (see
    // routeItemGesture). Null for the activity's own window.
    private var pendingDragWindow: android.widget.PopupWindow? = null
    private var dragWindow: android.widget.PopupWindow? = null
    // The armed press's own drag in its window, if it has one (arm), and
    // that drag once under way. The last move it saw is kept for a hand-off
    // the exit delay makes with no touch event of its own.
    private var pendingWindowDrag: WindowDrag? = null
    private class WindowDragState(
        val drag: WindowDrag,
        val anchor: View,
        val payload: DragPayload,
        // Null for one in this activity's own window (the drawer's list).
        val window: PopupWindow?
    ) {
        // Nebula: it ends in its window, never on the home screen (a locked
        // desktop: armInPlaceDrag; an immersive folder: leavesWindow).
        var stays = false
    }

    // Nebula: the item pressed while the desktop is locked, kept for a drag
    // that stays in its own window (armInPlaceDrag), and whether the drag
    // armed is such a one. The lock is the home screen's: the drawer's own
    // order and its dock aren't on it.
    private class LockedArm(val held: Pair<View, DragPayload>, val window: PopupWindow?)

    private var lockedArm: LockedArm? = null
    private var pendingStays = false
    private var windowDrag: WindowDragState? = null
    private var windowDragEvent: MotionEvent? = null
    private var windowExitPending = false
    private val windowExit = Runnable {
        if (windowDrag?.drag?.homeLocked == true) askHome() else handOffWindowDrag(null)
    }
    // Payload of the in-flight drag session, for the drop-target bar.
    private var activeDragPayload: DragPayload? = null

    // Own drag layer state (see beginLiveDrag). The pointer that picked the
    // item up, what the picture is over right now, the edge-hover page flip,
    // and the dropped item whose settle animation is still flying - rebinds
    // add that item hidden so it isn't seen twice (WorkspacePagerAdapter
    // asks through isSettling), and finishDrag reveals it.
    private var dragPointerId = -1
    // The finger holding an armed long-press, found on its first move (-1
    // until then), and the first finger of the gesture.
    private var pendingDragPointerId = -1
    private var downPointerId = -1
    // Nebula: how far into the press an armed one may become a drag
    // (HoldDelay.dragMs), whether its finger moved off before that, and the
    // tick that says the time has come.
    private var pressedAt = 0L
    private var pendingDragAfter = 0L
    private var pendingStrayed = false
    private val dragReady = Runnable {
        if (pendingDrag != null) binding.root.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
    }
    private var menuAlone = false
    private var dragTarget: DragTarget = DragTarget.None
    var settlingItemId: String? = null
        private set
    // The drag grid on the hovered page: its dots and step lines, and a frame
    // showing what the drop would do.
    private val dragGrid = DragGridOverlay { viewModel.state.value }
    // Nebula: the ring and the nudge of a landing, and the outline in the
    // place an item is dragged from.
    private val softLanding = SoftLanding(dragLayer)
    private val dragOriginOutline = DragOrigin()
    // The finger's last position, and where the hovered page sat on screen
    // when it was last hovered (see dragPageWatch).
    private var lastDragRawX = 0f
    private var lastDragRawY = 0f
    private val hoveredPageLocation = IntArray(2)
    private val pageLocationNow = IntArray(2)
    // Nebula: and the layout the hover read, for one changed under it.
    private var hoveredModel: LauncherModel? = null
    private val edgeFlipHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var edgeFlipDirection = 0
    private var edgeFlipPending: Runnable? = null
    // A page addPage just opened for a drag past the last page; the pager
    // moves there once the adapter has it.
    private var pendingDragPageFlip = -1

    // The page count that shows a page asked for before the first, or -1.
    private var pendingFrontPageCount = -1
    private val dragPages = DragPages()
    private val dropZoneActions = linkedMapOf<View, (DragPayload) -> Unit>()
    private val hitLocation = IntArray(2)

    private sealed interface DragTarget {
        data object None : DragTarget
        data class Zone(val view: View) : DragTarget
        data class Dock(val slot: View, val rank: Int) : DragTarget
        data class Workspace(val canvas: ViewGroup, val page: Int) : DragTarget
    }


    // The item part of touch handling: the press that opens an item menu,
    // the long-press armed by it, the live drag that becomes, and the press
    // that closes a modal menu. Fed by this activity's window and by any
    // window an item can be long-pressed in besides it - a drawer folder's
    // card, whose touches never reach dispatchTouchEvent and arrive through
    // its touch interceptor instead. window: where the event came from, null
    // for the activity's own. An armed press and a live drag each belong to
    // the window their finger went down in, and only its events move them
    // on. True when the event was taken.
    fun routeGesture(ev: MotionEvent, window: android.widget.PopupWindow?): Boolean {
        lastPress.note(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> fingersIn.add(window)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> fingersIn.remove(window)
            else -> Unit
        }
        // A second finger in another window (split touch) while one window's
        // item is held or dragged: that window's gesture keeps its press point.
        val otherWindowsGesture = (pendingDrag != null && pendingDragWindow !== window) ||
            (dragLayer.isDragging && dragWindow !== window) ||
            (windowDrag != null && windowDrag?.window !== window)
        // Where the press that is about to open a menu landed. Item menus are
        // opened from a long-press callback that is handed the view but not
        // the touch, and a drawer row in list style is as wide as the screen,
        // so the menu needs this to open at the finger rather than at the far
        // edge of whatever was pressed.
        if (ev.actionMasked == MotionEvent.ACTION_DOWN && !otherWindowsGesture) {
            host.onGestureDown(ev)
            pressRawX = ev.rawX
            pressRawY = ev.rawY
            pressedAt = ev.eventTime
            edgeFlipHandler.removeCallbacks(dragReady)
            downPointerId = ev.getPointerId(0)
            // A press armed with no finger on the screen (TalkBack's or a
            // keyboard's long-press) never sees its lift. A new press is past
            // it: left armed, the first move of this one would pick up that
            // item, and until then the drawer and feed pulls stayed refused.
            if (pendingDrag != null) {
                pendingDrag = null
                pendingDragWindow = null
                activeItemPopup?.makeModal()
            }
        }
        // A drag still inside its own window owns the stream the same way.
        windowDrag?.let { state ->
            if (state.window === window) routeWindowDrag(state, ev)
            return true
        }
        // A live drag owns the whole stream: the picture follows the finger
        // and nothing underneath sees the gesture (the hierarchy was sent a
        // cancel when the drag began).
        if (dragLayer.isDragging) {
            // Another window's drag: this one stays out of it.
            if (dragWindow !== window) return true
            val index = ev.findPointerIndex(dragPointerId).takeIf { it >= 0 } ?: 0
            // Per-pointer raw coordinates are API 29; the window offset is
            // the same for every pointer.
            val rawX = ev.getX(index) + (ev.rawX - ev.x)
            val rawY = ev.getY(index) + (ev.rawY - ev.y)
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    trackFlipFinger(ev)
                    onLiveDragMove(rawX, rawY)
                }
                MotionEvent.ACTION_UP -> onLiveDragRelease(rawX, rawY)
                MotionEvent.ACTION_POINTER_DOWN -> {
                    val id = ev.getPointerId(ev.actionIndex)
                    if (id != dragPointerId && flipPointerId < 0) {
                        flipPointerId = id
                        flipStartX = ev.getX(ev.actionIndex)
                    }
                }
                MotionEvent.ACTION_POINTER_UP -> {
                    val id = ev.getPointerId(ev.actionIndex)
                    if (id == dragPointerId) onLiveDragRelease(rawX, rawY)
                    if (id == flipPointerId) flipPointerId = -1
                }
                MotionEvent.ACTION_CANCEL -> cancel()
                else -> Unit
            }
            // The drag has let go of the window it came from; that window's
            // card has been hidden since the pickup, and goes now.
            if (!dragLayer.isDragging) releaseDragWindow()
            return true
        }
        // A press reaching the activity while an item menu is open and modal
        // landed outside it - presses inside go to the menu's own window.
        // Close the menu and stop there: the window cannot be made touch-modal
        // once shown (see makeModal), so without this the same tap also
        // presses whatever is underneath, which in the drawer means an app
        // launches as the menu closes.
        //
        // Only the press is swallowed, not the rest of the stream. No view
        // ever starts a press, so the later move and lift reach a hierarchy
        // with no touch target and do nothing - while a locked desktop, which
        // makes its menu modal with the finger still down, keeps the lift that
        // ends that long-press.
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            activeItemPopup?.takeIf { it.isModal }?.let { menu ->
                menu.dismiss()
                activeItemPopup = null
                return true
            }
        }
        if (!lockedProbeX.isNaN()) watchLockedDrag(ev)
        // An armed long-press gesture (menu already showing): movement past
        // the threshold turns it into the live drag; a lift keeps the menu
        // and makes it modal. Runs before every early return - drawer items
        // arm while the drawer is expanded.
        pendingDrag?.takeIf { pendingDragWindow === window }?.let { (pressed, payload) ->
            // Nebula: a redraw with the menu up (an app installed or updated)
            // puts a new view in the pressed one's place. Lifted off the old
            // one, the picture hung off the finger, and the icon stayed too.
            val anchor = shownView(pressed, payload)
            // Measured by the finger that long-pressed the item. With a palm
            // or another finger already on the screen that isn't pointer 0,
            // and reading pointer 0 the drag never started, or jumped over
            // to the other finger and followed it.
            if (pendingDragPointerId < 0) pendingDragPointerId = pointerOn(anchor, ev)
            val index = ev.findPointerIndex(pendingDragPointerId).takeIf { it >= 0 } ?: 0
            val rawX = ev.getX(index) + (ev.rawX - ev.x)
            val rawY = ev.getY(index) + (ev.rawY - ev.y)
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    if (pendingDragStartX.isNaN()) {
                        pendingDragStartX = rawX
                        pendingDragStartY = rawY
                    } else if (kotlin.math.hypot(
                            (rawX - pendingDragStartX).toDouble(),
                            (rawY - pendingDragStartY).toDouble()
                        ) > context.dp(pendingWindowDrag?.startsAfterDp ?: DRAG_DP)
                    ) {
                        if (ev.eventTime - pressedAt < pendingDragAfter) {
                            stray(ev, window)
                            return true
                        }
                        pendingDrag = null
                        pendingDragWindow = null
                        val inWindow = pendingWindowDrag
                        pendingWindowDrag = null
                        // Nebula: one that stays in its window never
                        // becomes the home drag.
                        val stays = pendingStays
                        pendingStays = false
                        val inPlace = beginWindowDrag(inWindow, anchor, payload, ev, window)
                        windowDrag?.stays = stays
                        val goesHome = !stays && !desktopLocked
                        // No picture to lift (an icon not found in the
                        // view): the menu stays, as after a lift.
                        if (inPlace || (goesHome && beginLiveDrag(anchor, payload, ev, window))) {
                            // Not a menu the drag came out of: its window
                            // carries the rest of the gesture, and closes
                            // with the drop (releaseDragWindow).
                            activeItemPopup?.takeIf { it.window !== window }?.dismiss()
                            activeItemPopup = null
                        } else {
                            activeItemPopup?.makeModal()
                        }
                        return true
                    }
                }
                // That finger lifting is the lift, whatever else is down.
                MotionEvent.ACTION_POINTER_UP -> {
                    if (ev.getPointerId(ev.actionIndex) == pendingDragPointerId) {
                        pendingDrag = null
                        pendingDragWindow = null
                        activeItemPopup?.makeModal()
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    pendingDrag = null
                    pendingDragWindow = null
                    activeItemPopup?.makeModal()
                }
                else -> Unit
            }
            return pendingStrayed
        }
        return false
    }

    // Nebula: the finger moved off before the item may come along (Hold to
    // drag). The menu stays, and nothing under it reads the move as a swipe,
    // to the lift or to the drag, should the finger stay down that long.
    private fun stray(ev: MotionEvent, window: PopupWindow?) {
        if (pendingStrayed) return
        pendingStrayed = true
        cancelBelow(ev, window)
    }

    private fun cancelBelow(ev: MotionEvent, window: PopupWindow?) {
        val cancel = MotionEvent.obtain(ev)
        cancel.action = MotionEvent.ACTION_CANCEL
        if (window != null) window.contentView?.dispatchTouchEvent(cancel) else host.cancelTouchesBelow(cancel)
        cancel.recycle()
    }

    // The picture is held where the finger that lifted it pressed: the
    // gesture's own press point when it is the gesture's first finger, else
    // where it was as it started to move. dragPointerId must be set.
    private fun grabPoint(): Pair<Float, Float> =
        if (dragPointerId == downPointerId || pendingDragStartX.isNaN()) {
            pressRawX to pressRawY
        } else {
            pendingDragStartX to pendingDragStartY
        }

    // The dragging finger's screen position in this event.
    private fun fingerAt(ev: MotionEvent): Pair<Float, Float> {
        val index = ev.findPointerIndex(dragPointerId).takeIf { it >= 0 } ?: 0
        return ev.getX(index) + (ev.rawX - ev.x) to ev.getY(index) + (ev.rawY - ev.y)
    }

    private fun roundedRect(rect: RectF): Rect =
        Rect(rect.left.roundToInt(), rect.top.roundToInt(), rect.right.roundToInt(), rect.bottom.roundToInt())

    // The window's own drag takes the gesture past the threshold (see
    // WindowDrag). Its hierarchy lets go of the press, as for a home drag.
    private fun beginWindowDrag(
        drag: WindowDrag?,
        anchor: View,
        payload: DragPayload,
        ev: MotionEvent,
        window: PopupWindow?
    ): Boolean {
        if (drag == null) return false
        dragPointerId = pendingDragPointerId.takeIf { ev.findPointerIndex(it) >= 0 } ?: ev.getPointerId(0)
        val (grabX, grabY) = grabPoint()
        val (rawX, rawY) = fingerAt(ev)
        val began = drag.begin(anchor, grabX, grabY, rawX, rawY)
        if (began) {
            if (window == null) host.onMovesInWindow()
            windowDrag = WindowDragState(drag, anchor, payload, window)
            keepWindowDragEvent(ev)
            cancelBelow(ev, window)
        }
        return began
    }

    private fun routeWindowDrag(state: WindowDragState, ev: MotionEvent) {
        val (rawX, rawY) = fingerAt(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                keepWindowDragEvent(ev)
                if (state.drag.move(rawX, rawY)) {
                    edgeFlipHandler.removeCallbacks(windowExit)
                    windowExitPending = false
                } else if (!windowExitPending && !state.stays) {
                    windowExitPending = true
                    edgeFlipHandler.postDelayed(windowExit, state.drag.exitDelayMs)
                }
            }
            MotionEvent.ACTION_UP -> releaseWindowDrag(state, ev, rawX, rawY)
            MotionEvent.ACTION_POINTER_UP ->
                if (ev.getPointerId(ev.actionIndex) == dragPointerId) releaseWindowDrag(state, ev, rawX, rawY)
            MotionEvent.ACTION_CANCEL -> callOffWindowDrag(state)
            else -> Unit
        }
    }

    // Let go over the window's own area, the drop is the window's; outside
    // it, the home screen takes it there and then.
    private fun releaseWindowDrag(state: WindowDragState, ev: MotionEvent, rawX: Float, rawY: Float) {
        val inside = state.drag.move(rawX, rawY)
        if (inside || state.stays) {
            endWindowDrag()
            state.drag.drop()
            return
        }
        // Nebula: let go on the drawer's way home before the hold is up: it
        // goes on the home screen from here, the drawer as it was.
        if (!state.drag.leavesOnRelease) {
            dropHaptic(landed = !state.drag.homeLocked)
            callOffWindowDrag(state)
            host.addHomeFromPlate(state.payload)
            return
        }
        // Nebula: a folder's over the home screen itself, which may be locked.
        if (state.drag.homeLocked) askHome() else handOffWindowDrag(ev)
        if (dragLayer.isDragging) onLiveDragRelease(rawX, rawY)
        if (!dragLayer.isDragging) releaseDragWindow()
    }

    // The window's drag becomes the home drag, its picture taking over from
    // where the window's was seen. ev: the touch that does it, or null for
    // the exit delay running out, which uses the last move seen.
    private fun handOffWindowDrag(ev: MotionEvent?) {
        val state = windowDrag ?: return
        val event = ev ?: windowDragEvent?.let { MotionEvent.obtain(it) }
        endWindowDrag()
        if (event == null) return state.drag.cancel()
        val seen = state.drag.pictureRect()
        if (beginLiveDrag(state.anchor, state.payload, event, state.window, seen)) {
            state.drag.handOff()
            if (ev == null && !state.drag.leavesOnRelease) host.heldOnPlate()
        } else {
            state.drag.cancel()
        }
        if (ev == null) event.recycle()
    }

    // Nebula: held long enough on the way to a locked home screen: the item
    // goes back, and the padlock comes up.
    private fun askHome() {
        val state = windowDrag ?: return
        callOffWindowDrag(state)
        host.addHomeOnceUnlocked(state.payload)
    }

    private fun callOffWindowDrag(state: WindowDragState) {
        endWindowDrag()
        state.drag.cancel()
    }

    private fun endWindowDrag() {
        windowDrag = null
        edgeFlipHandler.removeCallbacks(windowExit)
        windowExitPending = false
        keepWindowDragEvent(null)
    }

    private fun keepWindowDragEvent(ev: MotionEvent?) {
        windowDragEvent?.recycle()
        windowDragEvent = ev?.let { MotionEvent.obtain(it) }
    }

    // A drag taken from another window is over (or cancelled): that window,
    // hidden since the pickup, closes.
    private fun releaseDragWindow() {
        val window = dragWindow ?: return
        dragWindow = null
        window.dismissForAction()
    }

    // Whether a gesture in this window is the engine's: an item armed in it,
    // or a drag lifted out of it. A menu's own window hands its touches over
    // only then, so taps on its rows stay its own.
    fun ownsGestureIn(window: android.widget.PopupWindow): Boolean =
        (pendingDrag != null && pendingDragWindow === window) || (dragLayer.isDragging && dragWindow === window) ||
            windowDrag?.window === window

    // Menu first: show the menu now (non-touch-modal - see the popup), arm
    // the gesture, and let dispatchTouchEvent start the real drag only when
    // the finger actually moves. Picking up here would float a copy under a
    // resting finger. window: the window the item was pressed in, when it
    // isn't this activity's (a drawer folder's card); that window hands its
    // touches to routeItemGesture.
    fun arm(
        anchor: View,
        payload: DragPayload,
        window: android.widget.PopupWindow? = null,
        // False: the menu alone, as under a locked desktop (a drawer folder
        // with none of its apps showing has nothing to put down).
        draggable: Boolean = true,
        menu: (() -> NebulaPopupMenu)?
    ) {
        pendingWindowDrag = null
        lockedArm = null
        pendingStays = false
        pendingStrayed = false
        // With no menu there is nothing to hold longer for.
        pendingDragAfter = if (menu == null) 0L else HoldDelay.dragMs
        host.onItemHeld()
        // An accessibility service's Long press (TalkBack's actions, Switch
        // Access, Voice Access): no finger is down, so nothing can be
        // dragged, and the menu is an ordinary one from the start (#604).
        // Only a menu's own window misses presses here (ownsGestureIn), and
        // its shortcuts arm with no menu.
        val serviceLongPress = menu != null && window !in fingersIn &&
            context.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isEnabled == true
        if (!opensForDrag(anchor, menu)) return
        // Ancestors (workspace pager, drawer list, the drawer sheet's own
        // drag-to-close) must not steal the held gesture for a scroll: before
        // the drag threshold is crossed, or at all under a locked desktop's
        // menu, which the finger would otherwise drag the drawer shut under.
        anchor.parent?.requestDisallowInterceptTouchEvent(true)
        // A locked desktop long-press is menu-only, so nothing can be moved
        // by accident.
        if (desktopLocked || !draggable || serviceLongPress) {
            activeItemPopup?.makeModal()
            if (desktopLocked && draggable && !serviceLongPress) {
                lockedProbeX = pressRawX
                lockedProbeY = pressRawY
                lockedArm = LockedArm(anchor to payload, window)
            }
            return
        }
        pendingDrag = anchor to payload
        pendingDragWindow = window
        pendingDragStartX = Float.NaN
        pendingDragStartY = Float.NaN
        pendingDragPointerId = -1
        tickWhenReady()
    }

    // Nebula: opens the menu; whether the item can lift after it. Not with the
    // menu alone, nor where a lock left it no row and its padlock came up in its
    // place (showLockPad), which stays the one the next press closes.
    private fun opensForDrag(anchor: View, menu: (() -> NebulaPopupMenu)?): Boolean {
        val opened = menu?.invoke()
        if (opened?.isShowing == false && activeItemPopup?.isShowing == true) {
            anchor.parent?.requestDisallowInterceptTouchEvent(true)
            return false
        }
        // One that isn't up would take the next press as the one that closes it.
        activeItemPopup = opened?.takeIf { it.isShowing }
        if (menuAlone) activeItemPopup?.makeModal()
        return !menuAlone
    }

    // Nebula: only where the drag comes later than the menu, whose own tick
    // says it otherwise.
    private fun tickWhenReady() {
        edgeFlipHandler.removeCallbacks(dragReady)
        val left = pressedAt + pendingDragAfter - android.os.SystemClock.uptimeMillis()
        if (pendingDragAfter > HoldDelay.menuMs && left > 0) edgeFlipHandler.postDelayed(dragReady, left)
    }

    // Nebula: what a hold on the view opens, without the hold: a gesture's
    // Perform long press. No finger holds the item, so nothing is armed.
    fun openMenuOf(view: View) {
        menuAlone = true
        view.performLongClick()
        menuAlone = false
    }

    // Nebula: right after arm, for a shortcut held in an item's menu: its own
    // menu opens once it is armed, and its drag waits as one armed with a menu
    // does. pressed: when the press began, which that window doesn't tell here.
    fun waitFrom(pressed: Long) {
        if (pendingDrag == null) return
        pressedAt = pressed
        pendingDragAfter = HoldDelay.dragMs
        tickWhenReady()
    }

    // The window's own drag for the press just armed in it (WindowDrag),
    // offered right after arm: it has the gesture first once the finger
    // moves. Nothing for a press that is menu-only, or not in a window.
    fun armWindowDrag(drag: WindowDrag) {
        if (drag.besideHomeLock) armUnderLock(drag)
        if (pendingDrag == null || pendingDragWindow == null) return
        pendingWindowDrag = drag
        pendingStays = !drag.leavesWindow
    }

    // Nebula: the same for a press armed in this activity's own window: the
    // drawer's list rearranges under a held item (DrawerReorderDrag) until
    // it is held at the drawer's top, which carries it on to the home screen.
    fun armInPlaceDrag(drag: WindowDrag) {
        // Nebula: under a locked desktop arm left the press to its menu. Armed
        // here after all: its drag stays in its window, or asks for the lock
        // itself where it would leave it (homeLocked).
        armUnderLock(drag)
        if (pendingDrag == null || pendingDragWindow != null) return
        pendingWindowDrag = drag
        // A drawer dock widget has no way to the home screen.
        if (!drag.leavesWindow) pendingStays = true
    }

    private fun armUnderLock(drag: WindowDrag) {
        val locked = lockedArm ?: return
        lockedArm = null
        lockedProbeX = Float.NaN
        lockedProbeY = Float.NaN
        pendingDrag = locked.held
        pendingDragWindow = locked.window
        pendingDragStartX = Float.NaN
        pendingDragStartY = Float.NaN
        pendingDragPointerId = -1
        pendingStays = !drag.homeLocked
    }

    // The pointer on the view, or the one nearest it: the finger that
    // pressed it, whatever order the fingers came down in.
    private fun pointerOn(view: View, ev: MotionEvent): Int {
        val rect = view.screenRect()
        val offsetX = ev.rawX - ev.x
        val offsetY = ev.rawY - ev.y
        var best = ev.getPointerId(0)
        var bestDistance = Float.MAX_VALUE
        for (i in 0 until ev.pointerCount) {
            val x = ev.getX(i) + offsetX
            val y = ev.getY(i) + offsetY
            if (rect.contains(x.toInt(), y.toInt())) return ev.getPointerId(i)
            val distance = kotlin.math.hypot(x - rect.exactCenterX(), y - rect.exactCenterY())
            if (distance < bestDistance) {
                bestDistance = distance
                best = ev.getPointerId(i)
            }
        }
        return best
    }

    // A drop that landed confirms; one that didn't rejects (Haptics.drop).
    private fun dropHaptic(landed: Boolean) = Haptics.drop(binding.root, landed)

    // Nebula: pulled away on a locked layout, an item stays and the padlock
    // comes up in its menu's place. A finger that only shifts while the menu
    // is read does nothing.
    private fun watchLockedDrag(ev: MotionEvent) {
        val moved = ev.actionMasked == MotionEvent.ACTION_MOVE &&
            kotlin.math.hypot((ev.rawX - lockedProbeX).toDouble(), (ev.rawY - lockedProbeY).toDouble()) >
            context.dp(LOCKED_PULL_DP)
        if (moved) {
            activeItemPopup?.dismiss()
            activeItemPopup = null
            if (lockedArm != null) DesktopLock.refused(context, viewModel)
        }
        if (moved || ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            lockedProbeX = Float.NaN
            lockedProbeY = Float.NaN
        }
    }

    // A widget long-pressed in the add sheet: arm it like an item, with the
    // preview as the picture. Its spans are the provider's defaults, the same
    // ones a tap-to-add would use.
    fun armWidget(info: AppWidgetProviderInfo, preview: View): Boolean {
        if (DesktopLock.refused(context, viewModel)) return false
        val prefs = viewModel.state.value.prefs
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        val spans = WidgetSizing.defaultSpans(
            context, info, cellWidth, cellHeight, prefs.home.gridCols, prefs.home.gridRows
        )
        arm(preview, DragPayload.NewWidget(info, spans.first, spans.second), menu = null)
        return true
    }

    // A shortcut row long-pressed in the add sheet: lifted as its icon, an
    // icon-sized drop. What it becomes is only known once its flow has run.
    fun armShortcut(target: ShortcutTarget, icon: View): Boolean {
        if (DesktopLock.refused(context, viewModel)) return false
        arm(icon, DragPayload.NewShortcut(target), menu = null)
        return true
    }

    // ---- Own drag layer. The picked-up item is a picture in DragLayer,
    // moved by the touch stream dispatchTouchEvent hands over, and every drop
    // target is found by hit-testing the views under the finger: the
    // drop-zone bar, the dock slots, the workspace page. Compared with the
    // system drag this gives a pickup and a settle that animate, page flips
    // from an edge hover, and drags out of the in-activity add sheet.

    private val dragLayer: DragLayer get() = binding.dragLayer

    // `outset`: room round an icon's picture for its shadow (iconPictureWithRoom).
    private class DragPicture(val bitmap: Bitmap, val source: Rect?, val outset: Int = 0)

    // Runs inside the still-active long-press touch stream, of this window or
    // of the window the item was pressed in (routeItemGesture). False when
    // there is no picture to lift, and nothing started.
    private fun beginLiveDrag(
        anchor: View,
        payload: DragPayload,
        ev: MotionEvent,
        window: android.widget.PopupWindow? = null,
        // Where a window's own drag last showed its picture (handOffWindowDrag):
        // this drag's starts there, held at the finger as it is now.
        lifted: RectF? = null
    ): Boolean {
        // The picture is measured off the icon, which is still pressed in.
        PressScale.release(anchor)
        // Nebula: a transparent icon is lifted as it is shown from here on.
        BlankIcon.Marks.duringDrag(true, binding.root)
        val picture = dragPicture(anchor, payload)
        if (picture == null) {
            BlankIcon.Marks.duringDrag(false, binding.root)
            return false
        }
        // The last drop may still be settling: it finishes first, on its own
        // state, before this drag's takes over (its end, run later, ended
        // this drag instead, which then had no payload to drop).
        dragLayer.cancel()
        softLanding.stop()
        val prefs = viewModel.state.value.prefs
        dragSourceView = anchor
        dragOrigin = generateSequence(anchor.parent) { it.parent }
            .firstNotNullOfOrNull { it as? NebulaWidgetHostView }
        dragSourcePage = (payload as? DragPayload.ExistingItem)?.itemId?.let(::itemById)
            ?.takeIf { it.container == ContainerType.WORKSPACE }?.page
        dragFromDrawer = payload.isNew
        dragWindow = window
        activeDragPayload = payload
        BlankIcon.Marks.duringDrag(true, binding.root)
        dragPointerId = pendingDragPointerId.takeIf { ev.findPointerIndex(it) >= 0 } ?: ev.getPointerId(0)
        dragTarget = DragTarget.None
        val (grabX, grabY) = if (lifted != null) fingerAt(ev) else grabPoint()
        // Release the hierarchy: the anchor drops its press, and the pager or
        // list under it never reads the movement as a scroll. The gesture
        // detector saw the same down, so it lets go too.
        val cancel = MotionEvent.obtain(ev)
        cancel.action = MotionEvent.ACTION_CANCEL
        if (window != null) {
            // The gesture is that window's; this one never saw it. Its card
            // goes invisible at once but stays open, as the rest of the
            // stream only ever arrives there: the drag picture, drawn in this
            // window, shows through it.
            window.contentView?.let { content ->
                content.dispatchTouchEvent(cancel)
                content.animate().cancel()
                content.alpha = 0f
            }
            // Nebula: and what a folder darkens and blurs, a window of its own
            // that would lie over the home screen for the whole drag.
            (window as? FolderWindow)?.aside(true)
            // A home folder's card is as good as closed, and its wallpaper
            // zoom goes with it. Under a drawer folder's the drawer holds
            // the zoom, and lets it go as it closes below.
            if (!host.drawerExpanded) host.animateWallpaperZoom(0f)
        } else {
            host.cancelTouchesBelow(cancel)
        }
        cancel.recycle()

        dragLayer.begin(
            picture.bitmap, grabX, grabY, lifted?.let(::roundedRect) ?: picture.source,
            if (isWidgetPayload(payload)) 1f else DRAG_PICKUP_SCALE,
            Animations.duration(prefs, DRAG_PICKUP_MS),
            picture.outset
        )
        // The picture is what is seen now; the source can vanish.
        anchor.alpha = 0f
        outlineOrigin(anchor, payload, prefs)
        // A resize frame around it goes too, rather than stand empty on the
        // old cells until the drop. It is back once the drag is over
        // (onDragEnded), around the widget's new cells if the drop's rebind
        // has landed by then (onPageBound re-anchors it).
        if (payload is DragPayload.ExistingItem && host.activeResizeFrame?.itemId == payload.itemId) {
            host.activeResizeFrame?.visibility = View.INVISIBLE
        }
        showDropTargetBar()
        watchDragPage(true)
        // A new item leaves what it was picked from for the home screen.
        if (dragFromDrawer) host.closeItemSources()
        // Edit mode ends with any drag, as it did for a widget from its add
        // sheet: the sheet slides away and the page zooms back to full size
        // under the drag. Kept open, the zoomed page took drops a couple of
        // cells from where they were aimed, and the dock, faded out, still
        // took them too.
        host.exitEditMode()
        val index = ev.findPointerIndex(dragPointerId).takeIf { it >= 0 } ?: 0
        onLiveDragMove(ev.getX(index) + (ev.rawX - ev.x), ev.getY(index) + (ev.rawY - ev.y))
        return true
    }

    // Nebula: an item of a home page leaves its outline there (DragOrigin).
    private fun outlineOrigin(anchor: View, payload: DragPayload, prefs: LauncherPrefs) {
        dragOriginOutline.clear()
        val page = anchor.parent as? WorkspaceCanvas ?: return
        if (dragSourcePage == null) return
        // The whole of one that takes its cells, else its icon.
        val cells = ItemRing.leavesCells((payload as? DragPayload.ExistingItem)?.let { itemById(it.itemId) })
        val seen = anchor.findViewById<View>(R.id.icon)?.takeIf { anchor is IconTileLayout && !cells }
            ?: anchor
        val place = Rect(0, 0, seen.width, seen.height)
        page.offsetDescendantRectToMyCoords(seen, place)
        val density = context.resources.displayMetrics.density
        val ink = GridInk.on(context, prefs)
        dragOriginOutline.show(Animations.duration(prefs, DRAG_PICKUP_MS)) {
            val ring = if (cells) {
                ItemRing.ofCells(prefs, RectF(place), density)
            } else {
                ItemRing.of(payload, viewModel.state.value.model, prefs, RectF(place), density)
            }
            ring.also { it.ink = ink }
        }
        followOrigin()
    }

    // Its page as the model has it: one can be added before it mid-drag.
    private fun followOrigin() {
        val dragged = activeDragPayload as? DragPayload.ExistingItem ?: return
        val page = itemById(dragged.itemId)?.takeIf { it.container == ContainerType.WORKSPACE }?.page
        dragOriginOutline.follow(if (page == null) emptyList() else canvasesOf(page))
    }

    // The views a home page is drawn in: two with infinite scroll.
    private fun canvasesOf(page: Int): List<ViewGroup> {
        val pages = binding.workspacePager.getChildAt(0) as? ViewGroup ?: return emptyList()
        return pages.children.mapNotNull { it.findViewById<ViewGroup>(R.id.workspaceCanvas) }
            .filter { it.getTag(R.id.tag_page) == page }.toList()
    }

    // Nebula: the ring round what has just landed at rect, and the nudge of
    // the icons beside it. A widget or shortcut still to be set up can be
    // called off, and one that joined a folder has the folder's own swell.
    private fun landSoftly(
        payload: DragPayload,
        page: Int,
        rect: RectF,
        cells: WorkspaceGeometry.CellRect?,
        before: Set<View>
    ) {
        val prefs = viewModel.state.value.prefs
        if (!Animations.enabled(prefs) || payload is DragPayload.NewWidget || payload is DragPayload.NewShortcut) return
        val spot = IntArray(2)
        dragLayer.getLocationOnScreen(spot)
        val box = RectF(rect).apply { offset(-spot[0].toFloat(), -spot[1].toFloat()) }
        val density = context.resources.displayMetrics.density
        val pages = canvasesOf(page)
        softLanding.land(
            ItemRing.of(payload, viewModel.state.value.model, prefs, box, density),
            pages.firstOrNull(::isOnScreen) ?: pages.firstOrNull(), cells, before,
            Animations.duration(prefs, LandingMotion.MS)
        )
    }

    private fun itemById(id: String): LauncherItem? =
        viewModel.state.value.model.items.firstOrNull { it.id == id }

    // Nebula: what the drag grid shows of a hover that would end in `outcome`.
    private fun sceneOf(payload: DragPayload, outcome: DropOutcome?, prefs: LauncherPrefs): DragScene {
        val item = (payload as? DragPayload.ExistingItem)?.let { itemById(it.itemId) }
        val newWidget = payload is DragPayload.NewWidget
        val (cellWidth, cellHeight) = host.currentCellSizePx()
        val steps = WidgetDrag.landingSteps(item, newWidget, prefs, cellWidth.toFloat(), cellHeight.toFloat())
        val guides = if (newWidget) AlignmentGuides.Rule.Moved else AlignmentGuides.moving(item)
        // A plain icon has the lines, and nothing else of a finer move.
        val plain = guides == AlignmentGuides.Rule.None
        val itemId = (payload as? DragPayload.ExistingItem)?.itemId
        return DragScene(itemId, outcome, drops.previewMoves, if (plain) WidgetUnits.WHOLES else steps, guides)
            .also { it.lines = steps }
    }

    // A widget from the add sheet or one already placed: carried at full
    // size, and aimed by its top-left cell on a page.
    private fun isWidgetPayload(payload: DragPayload): Boolean =
        payload is DragPayload.NewWidget ||
            (payload is DragPayload.ExistingItem && itemById(payload.itemId)?.itemType == ItemType.WIDGET)

    // A shortcut row from the add sheet goes to the home screen only.
    // Nebula: a widget docks, on cells of its own (DockSpans), but for a
    // piece of the home screen, which a page keeps (DockWidgetDrops.takes).
    private fun dockable(payload: DragPayload): Boolean = host.docks(payload)

    // What the drag layer carries: an icon drawn at the size it is seen (the
    // picture starts exactly over it), a widget's own frame, or a picker
    // preview scaled to the cells it will take.
    private fun dragPicture(anchor: View, payload: DragPayload): DragPicture? = when (payload) {
        // Drawn at least at the desktop's icon size, where it is going: a
        // pill's 22dp icon, lifted at its own size, was blown up about twice
        // over, blurred, as it settled into its cell.
        is DragPayload.DrawerApp, is DragPayload.DrawerShortcut, is DragPayload.DrawerFolder,
        is DragPayload.NewShortcut -> {
            val minSize = host.desktopIconBoxPx(viewModel.state.value.prefs)
            iconPicture(LaunchIcon.viewIn(anchor), minSize)
                // A shortcut published without an icon shows none; it is
                // lifted as its app's icon, centred on the finger.
                ?: (payload as? DragPayload.DrawerShortcut)
                    ?.let { host.installedApp(it.packageName, it.userSerial) }
                    ?.let { viewModel.appCatalog().iconFor(it) }
                    ?.let { icon ->
                        val (bitmap, outset) = iconPictureWithRoom(icon, minSize, minSize)
                        DragPicture(bitmap, null, outset)
                    }
        }
        is DragPayload.ExistingItem -> {
            val item = itemById(payload.itemId)
            if (item?.itemType == ItemType.WIDGET) {
                if (anchor.width > 0 && anchor.height > 0) {
                    // A snapshot ignores the host view's outline clip, so the
                    // corner radius is cut into the picture by hand.
                    val radius = context.dp(viewModel.state.value.prefs.widgets.widgetCornerRadius).toFloat()
                    runLogged("draw drag picture") {
                        DragPicture(roundedCorners(anchor.drawToBitmap(), radius), anchor.screenRect())
                    }
                        .getOrNull()
                } else {
                    null
                }
            } else {
                // A folder's app is on its way out to the desktop, so it is
                // drawn at least at the desktop's icon size, as a drawer
                // icon is: a smaller folder icon blurred as it settled.
                val minSize = if (item?.container == ContainerType.FOLDER) {
                    host.desktopIconBoxPx(viewModel.state.value.prefs)
                } else {
                    0
                }
                iconPicture(anchor.findViewById(R.id.icon), minSize)
            }
        }
        is DragPayload.NewWidget -> {
            val prefs = viewModel.state.value.prefs
            val (cellWidth, cellHeight) = host.currentCellSizePx()
            val room = WidgetRoom.margin(prefs)
            val boxW = (cellWidth * payload.spanX - context.dp(room.side) * 2).coerceAtLeast(context.dp(48))
            val boxH = (cellHeight * payload.spanY - context.dp(room.top + room.bottom)).coerceAtLeast(context.dp(48))
            val drawable = (anchor as? android.widget.ImageView)?.drawable
                ?: runCatching { context.packageManager.getApplicationIcon(payload.info.provider.packageName) }.getOrNull()
                ?: AppCompatResources.getDrawable(context, R.drawable.ic_widget)
            drawable?.let { d ->
                // Fit the preview inside the widget's cells, keeping its shape.
                val iw = d.intrinsicWidth.takeIf { it > 0 } ?: boxW
                val ih = d.intrinsicHeight.takeIf { it > 0 } ?: boxH
                val fit = minOf(boxW.toFloat() / iw, boxH.toFloat() / ih)
                val w = (iw * fit).toInt().coerceAtLeast(1)
                val h = (ih * fit).toInt().coerceAtLeast(1)
                DragPicture(d.toBitmap(w, h), null)
            }
        }
    }

    private fun roundedCorners(bitmap: Bitmap, radiusPx: Float): Bitmap {
        if (radiusPx <= 0f) return bitmap
        val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
        canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
        paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return out
    }

    private fun iconPicture(image: android.widget.ImageView?, minSize: Int = 0): DragPicture? {
        val drawable = image?.drawable ?: return null
        val rect = image.screenRect()
        val w = rect.width().coerceAtLeast(1)
        val h = rect.height().coerceAtLeast(1)
        val grow = (minSize.toFloat() / max(w, h)).coerceAtLeast(1f)
        val (bitmap, outset) = iconPictureWithRoom(drawable, (w * grow).toInt(), (h * grow).toInt())
        return DragPicture(bitmap, rect, outset)
    }

    // Nebula: neighbours that move aside under a finger held still are
    // elsewhere for the grid's guides too.
    init {
        drops.onPreview = {
            if (dragTarget is DragTarget.Workspace && dragLayer.isDragging) onLiveDragMove(lastDragRawX, lastDragRawY)
        }
    }

    // The page can move under a finger that holds still: the desktop drifts
    // back into place as the drawer closes behind a drag out of it, and edit
    // mode zooms out behind a widget from the add sheet. The hover reads the
    // page where it is at that moment, so without this the target (and the
    // drag grid's outline) stayed wherever the page had been mid-drift until
    // the finger moved again. Each frame, a page that moved is re-hovered.
    private val dragPageWatch = ViewTreeObserver.OnPreDrawListener {
        val target = dragTarget as? DragTarget.Workspace
        if (target != null && dragLayer.isDragging) {
            target.canvas.getLocationOnScreen(pageLocationNow)
            val moved = !pageLocationNow.contentEquals(hoveredPageLocation)
            if (moved || viewModel.state.value.model !== hoveredModel) onLiveDragMove(lastDragRawX, lastDragRawY)
        }
        followOrigin()
        true
    }

    private fun watchDragPage(watch: Boolean) {
        val observer = binding.root.viewTreeObserver
        if (!observer.isAlive) return
        observer.removeOnPreDrawListener(dragPageWatch)
        if (watch) observer.addOnPreDrawListener(dragPageWatch)
    }

    private fun onLiveDragMove(rawX: Float, rawY: Float) {
        lastDragRawX = rawX
        lastDragRawY = rawY
        dragLayer.moveTo(rawX, rawY)
        val target = findDragTarget(rawX, rawY)
        if (target != dragTarget) {
            leaveDragTarget(dragTarget)
            dragTarget = target
            enterDragTarget(target)
        }
        if (target is DragTarget.Workspace) hoverWorkspace(target, rawX, rawY)
        showDockMerge(if (target is DragTarget.Dock && dockMerge(target)) target.slot else null)
        host.onDragOverDock(target is DragTarget.Dock)
        trackEdgeFlip(rawX, rawY)
    }

    // A dock icon the picture's centre sits in the middle of: a drop there
    // makes a folder with it (or joins its folder). The same centre rule
    // the pages use, measured against the slot's width.
    private fun dockMerge(target: DragTarget.Dock): Boolean {
        val payload = activeDragPayload
        val visual = dragLayer.visualRect()
        val icon = dockIconRect(target.slot, viewModel.state.value.prefs)
        val zone = target.slot.width * DOCK_MERGE_ZONE
        return payload != null && visual != null && host.canMergeIntoDock(payload, target.rank) &&
            abs(visual.centerX() - icon.centerX()) <= zone && abs(visual.centerY() - icon.centerY()) <= zone
    }

    // The icon a dock drop would merge with grows a little until the hover
    // leaves it.
    private val dockMergeHover = MergeHover()

    private fun showDockMerge(slot: View?) =
        dockMergeHover.show((slot as? ViewGroup)?.getChildAt(0), viewModel.state.value.prefs)

    private fun overOrigin(x: Int, y: Int): Boolean =
        dragOrigin?.takeIf { it.isShown }?.screenRect()?.contains(x, y) == true

    private fun findDragTarget(rawX: Float, rawY: Float): DragTarget {
        val x = rawX.toInt()
        val y = rawY.toInt()
        if (binding.dropTargetBar.alpha > 0f) {
            for (zone in dropZoneActions.keys) {
                if (zone.isVisible && zone.screenRect().contains(x, y)) return DragTarget.Zone(zone)
            }
        }
        if (overOrigin(x, y)) return DragTarget.None
        // For what never docks (a shortcut row from the add sheet, a piece
        // of the home screen) the dock is no target: a release over it counts as a release
        // over nothing, and a placed widget flies back.
        val dockable = activeDragPayload?.let(::dockable) != false
        if (dockable) dockHit(x, y)?.let { return it }
        binding.workspacePager.currentWorkspaceCanvas()?.let { canvas ->
            val page = canvas.getTag(R.id.tag_page) as? Int ?: return@let
            val rect = canvas.screenRect().apply { offset(-pageSlideX(canvas), 0) }
            // With no dock under the grid, what is below it - the page
            // indicator, the navigation bar - is the grid's: an icon carried
            // down into the bottom row has its finger under it, and a finger
            // let go there was a drop on nothing, so the icon flew back
            // (#492). The drop point is held to the grid (workspacePlacement).
            if (!binding.dockBar.isVisible) rect.bottom = Int.MAX_VALUE
            if (rect.contains(x, y)) return DragTarget.Workspace(canvas, page)
        }
        return DragTarget.None
    }

    // Whether a drop here is aimed at the dock. Two things count: the picture
    // the finger is carrying - the icon as the user sees it, which is what
    // every other drop is measured by - and the finger itself, which used to
    // be the only one. The picture is lifted around wherever it was pressed,
    // so an icon let go squarely inside the dock can have its finger a few
    // pixels under the bar, on the navigation bar, and the drop was refused
    // with nothing said (#382).
    private fun aimedAtDock(fingerX: Int, fingerY: Int): Boolean {
        if (!binding.dockBar.isVisible) return false
        val bar = binding.dockBar.screenRect()
        val visual = dragLayer.visualRect()
        return bar.contains(fingerX, fingerY) ||
            (visual != null && bar.contains(visual.centerX().toInt(), visual.centerY().toInt()))
    }

    // The dock slot a drop lands in. The bar itself is the drop area, not the
    // slot boxes inside it: the bar's vertical padding is a setting, and at
    // its widest it leaves those boxes a few pixels tall in the middle of a
    // dock that still looks its full size, so drops aimed straight at it were
    // refused with nothing said (#382). Which slot is then a question of x
    // alone - the nearest one when the aim falls in the bar's side padding.
    private fun dockHit(fingerX: Int, fingerY: Int): DragTarget.Dock? {
        if (!aimedAtDock(fingerX, fingerY)) return null
        val bar = binding.dockBar
        // The finger picks the slot while it is on the bar, as it always
        // has; it is only when the drop was aimed by the picture that the
        // picture picks the column too.
        val visual = dragLayer.visualRect()
        val picture = visual?.takeIf { !bar.screenRect().contains(fingerX, fingerY) }
        // Nebula: a widget is as wide as several slots and held anywhere
        // along it, so its picture's middle picks the column, and it lands
        // with its own middle there (DockSpans).
        val wide = visual?.takeIf { activeDragPayload?.let(::isWidgetPayload) == true }
        val aimX = (picture ?: wide)?.centerX()?.toInt() ?: fingerX
        // Nebula: a dock of several rows (DockRows) picks the row the same
        // way; in one row every slot is as far from it, so x alone decides.
        val aimY = picture?.centerY()?.toInt() ?: fingerY
        var nearest: DragTarget.Dock? = null
        var nearestGap = Int.MAX_VALUE
        for (i in 0 until bar.childCount) {
            val slot = bar.getChildAt(i)
            // Nebula: not a slot above the fold of a folded dock (DockFold).
            val rank = (slot.getTag(R.id.tag_dock_rank) as? Int)?.takeIf { slot.isVisible } ?: continue
            // Nebula: its own cell, where a widget lays it over several.
            val box = bar.cellOnScreen(slot)
            // Zero for the column the aim is in, so it wins outright; the
            // rest compete on how far outside it they are.
            fun outside(aim: Int, start: Int, end: Int) =
                if (aim >= start && aim < end) 0 else minOf(abs(aim - start), abs(aim - end))
            val gap = outside(aimX, box.left, box.right) + outside(aimY, box.top, box.bottom)
            if (gap < nearestGap) {
                nearestGap = gap
                nearest = DragTarget.Dock(slot, rank)
            }
        }
        return nearest
    }

    // How far the page holding this canvas is from where it will come to
    // rest: zero once the pager is still, and mid-flip the distance it has
    // yet to slide. A drop let go while an edge flip is still sliding the
    // next page in is aimed at where that page is about to be, not at
    // wherever it happens to be that frame.
    private fun pageSlideX(canvas: View): Int {
        val pager = binding.workspacePager
        if (pager.scrollState == androidx.viewpager2.widget.ViewPager2.SCROLL_STATE_IDLE) return 0
        val recycler = pager.getChildAt(0) as? ViewGroup ?: return 0
        var pageView: View = canvas
        while (pageView.parent !== recycler) pageView = pageView.parent as? View ?: return 0
        val pagerLocation = IntArray(2)
        pager.getLocationOnScreen(pagerLocation)
        pageView.getLocationOnScreen(hitLocation)
        return hitLocation[0] - pagerLocation[0]
    }

    private fun enterDragTarget(target: DragTarget) {
        if (target is DragTarget.Zone) target.view.setBackgroundColor(DROP_ZONE_HIGHLIGHT)
    }

    private fun leaveDragTarget(target: DragTarget) {
        when (target) {
            is DragTarget.Zone -> target.view.setBackgroundColor(0)
            is DragTarget.Workspace -> {
                drops.cancelReorderPreview(animate = true)
                dragGrid.hide(animate = true)
            }
            else -> Unit
        }
    }

    // Where on the canvas the drop is aimed: the picture's centre for an
    // icon, its top-left cell for a widget - what is seen is what lands.
    // In the canvas's own pixels, whatever it is scaled by on screen - the
    // edit-mode zoom is still easing back as a drag starts.
    private fun dropPointOnCanvas(canvas: View, payload: DragPayload): PointF? {
        val visual = dragLayer.visualRect() ?: return null
        val slide = pageSlideX(canvas)
        canvas.getLocationOnScreen(hitLocation)
        hitLocation[0] -= slide
        val scale = canvas.screenScale()
        return if (isWidgetPayload(payload)) {
            val prefs = viewModel.state.value.prefs
            val cellW = canvas.width / max(1, prefs.home.gridCols)
            val cellH = canvas.height / max(1, prefs.home.gridRows)
            PointF(
                (visual.left - hitLocation[0]) / scale.x + cellW / 2f,
                (visual.top - hitLocation[1]) / scale.y + cellH / 2f
            )
        } else {
            PointF((visual.centerX() - hitLocation[0]) / scale.x, (visual.centerY() - hitLocation[1]) / scale.y)
        }
    }

    private fun hoverWorkspace(target: DragTarget.Workspace, rawX: Float, rawY: Float) {
        // A page mid-flip has no stable cells; the next move after it settles
        // previews again.
        if (binding.workspacePager.scrollState != androidx.viewpager2.widget.ViewPager2.SCROLL_STATE_IDLE) {
            // Nebula: so does a finger held still. The page watch re-hovers a
            // page that moved since its last hover, and the new page settles
            // where the old one was hovered, so it never counted as moved and
            // showed no outline. Forgotten, and a frame asked for, the watch
            // hovers it again until the flip is done.
            hoveredPageLocation.fill(Int.MIN_VALUE)
            target.canvas.postInvalidateOnAnimation()
            return
        }
        val (payload, point) = activeDragPayload
            ?.let { payload -> dropPointOnCanvas(target.canvas, payload)?.let { payload to it } } ?: return
        target.canvas.getLocationOnScreen(hoveredPageLocation)
        hoveredModel = viewModel.state.value.model
        val prefs = viewModel.state.value.prefs
        val p = workspacePlacement(target.canvas, prefs, point.x, point.y)
        drops.onDragOverWorkspace(
            payload, target.page, target.canvas,
            max(1, target.canvas.width / max(1, prefs.home.gridCols)),
            max(1, target.canvas.height / max(1, prefs.home.gridRows)),
            p[0].toInt(), p[1].toInt(), p[4], p[5]
        )
        val scale = target.canvas.screenScale()
        // After the preview: the guides go by where the neighbours moved to.
        dragGrid.show(
            target.canvas,
            sceneOf(
                payload,
                drops.hoverOutcome(payload, target.page, HoverCell(p[0].toInt(), p[1].toInt(), p[4], p[5])),
                prefs
            ),
            PointF((rawX - hoveredPageLocation[0]) / scale.x, (rawY - hoveredPageLocation[1]) / scale.y)
        )
    }

    // Edge hover: a finger held in the band along either side of the
    // workspace flips a page after a short pause, and keeps flipping while it
    // stays. Past the last page a fresh page opens, infinite scroll or not.
    // A second finger swiping across the screen while the first holds the
    // picture turns the page, one page per swipe: left for the next page,
    // right for the one before, as a swipe on the pages does.
    private var flipPointerId = -1
    private var flipStartX = 0f

    private fun trackFlipFinger(ev: MotionEvent) {
        val index = if (flipPointerId < 0 || flipStartX.isNaN()) -1 else ev.findPointerIndex(flipPointerId)
        val dx = if (index < 0) 0f else ev.getX(index) - flipStartX
        if (abs(dx) < context.dp(FLIP_SWIPE_DP)) return
        // Spent: the next page takes another swipe.
        flipStartX = Float.NaN
        cancelEdgeFlip()
        flipPageForDrag(if (dx < 0) 1 else -1)
    }

    private fun trackEdgeFlip(rawX: Float, rawY: Float) {
        val pagerRect = binding.workspacePager.screenRect()
        val edge = context.dp(EDGE_FLIP_DP)
        val direction = when {
            rawY < pagerRect.top || rawY > pagerRect.bottom -> 0
            rawX <= pagerRect.left + edge -> -1
            rawX >= pagerRect.right - edge -> 1
            else -> 0
        }
        if (direction == edgeFlipDirection) return
        cancelEdgeFlip()
        edgeFlipDirection = direction
        if (direction != 0) scheduleEdgeFlip(HoldDelay.wait(EDGE_FLIP_DELAY_MS))
    }

    private fun scheduleEdgeFlip(delayMs: Long) {
        val run = object : Runnable {
            override fun run() {
                edgeFlipPending = null
                if (flipPageForDrag(edgeFlipDirection)) {
                    edgeFlipPending = this
                    edgeFlipHandler.postDelayed(this, HoldDelay.wait(EDGE_FLIP_REPEAT_MS))
                }
            }
        }
        edgeFlipPending = run
        edgeFlipHandler.postDelayed(run, delayMs)
    }

    private fun cancelEdgeFlip() {
        edgeFlipPending?.let(edgeFlipHandler::removeCallbacks)
        edgeFlipPending = null
        edgeFlipDirection = 0
    }

    private fun flipPageForDrag(direction: Int): Boolean {
        if (direction == 0) return false
        val pager = binding.workspacePager
        val adapter = host.workspaceAdapter
        val next = pager.currentItem + direction
        // A drag never wraps round, infinite scroll or not: past the last
        // page is where a new page opens (#120), and with infinite scroll so
        // is before the first (#376); without it, that is the end. Edit
        // mode's add-page slot is not a page to flip onto either.
        val page = adapter.realPage(pager.currentItem)
        val wraps = page + direction !in 0 until adapter.realPageCount
        if (!wraps && next in 0 until adapter.itemCount && !adapter.isAddPage(next)) {
            drops.cancelReorderPreview(animate = false)
            dragGrid.hide(animate = true)
            pager.turnTo(next, Animations.scrollPages(viewModel.state.value.prefs))
            pager.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            return true
        }
        // Off the end. The new page is asked for once; the model emission
        // carries the drag over (observeState) and the hover then stops.
        // At the page limit addPage adds nothing, and the request, never
        // answered, used to block every later one until a restart.
        val forward = direction > 0
        val opens = forward || (page == 0 && viewModel.state.value.prefs.home.infiniteScroll)
        if (!opens || activeDragPayload == null) return false
        val added = dragPages.ask(viewModel.state.value.model, page, adapter.realPageCount, forward) ?: return false
        if (forward) {
            pendingDragPageFlip = added.page
            viewModel.addPage()
        } else {
            pendingFrontPageCount = added.count
            viewModel.addPageFirst()
        }
        return false
    }

    private fun onLiveDragRelease(rawX: Float, rawY: Float) {
        // Before the bar goes: with animations off it hides at once, and the
        // zones, hit-tested only while it shows, never took a drop.
        val target = findDragTarget(rawX, rawY)
        cancelEdgeFlip()
        watchDragPage(false)
        hideDropTargetBar()
        dragGrid.hide(animate = true)
        val payload = activeDragPayload ?: return cancel()
        val prefs = viewModel.state.value.prefs
        val settleMs = Animations.duration(prefs, DRAG_SETTLE_MS)
        dragOriginOutline.leave(settleMs)
        val merge = target is DragTarget.Dock && dockMerge(target)
        showDockMerge(null)
        // Leaving a workspace target here would wipe the reorder preview the
        // drop is about to commit; onDropToWorkspace clears it itself.
        if (dragTarget is DragTarget.Zone) leaveDragTarget(dragTarget)
        dragTarget = DragTarget.None

        when (target) {
            is DragTarget.Zone -> {
                // A preview the drag had started on the page must not go on
                // to shift the neighbours once the item is gone.
                drops.cancelReorderPreview(animate = true)
                target.view.setBackgroundColor(0)
                dropZoneActions[target.view]?.invoke(payload)
                dropHaptic(landed = true)
                val rect = target.view.screenRect()
                // Nebula: only Remove took the item off its page. The others,
                // Cancel for a new one among them, put it on none.
                val removed = target.view === binding.dropRemove && payload is DragPayload.ExistingItem
                dragLayer.consume(rect.exactCenterX(), rect.exactCenterY(), settleMs) {
                    finishDrag(accepted = true, dropped = removed)
                }
                return
            }
            // What never docks: findDragTarget already keeps it off the dock.
            is DragTarget.Dock -> if (dockable(payload) && !desktopLocked) {
                drops.cancelReorderPreview(animate = false)
                // Nebula: a widget's cells, read before the drop changes the dock.
                val cells = dockCellsRect(host.dockWidgetCells(payload, target.rank))
                if (host.handleDropToDock(payload, target.rank, merge)) {
                    dropHaptic(landed = true)
                    markSettling(payload)
                    dragLayer.settle(cells ?: dockIconRect(target.slot, prefs), settleMs) {
                        finishDrag(accepted = true)
                    }
                    return
                }
            }
            is DragTarget.Workspace -> if (!desktopLocked) {
                val point = dropPointOnCanvas(target.canvas, payload)
                if (point != null) {
                    val p = workspacePlacement(target.canvas, prefs, point.x, point.y)
                    // Nebula: a drop that joins a folder lands on the icon it
                    // joins. On the subgrid the drop point snaps to a half
                    // cell, which is beside that icon. Asked before the drop
                    // changes the page.
                    val joined = drops.mergeCentre(payload, target.page, p[4], p[5])
                    val settleAt = joined?.let { centre ->
                        p.copyOf().apply {
                            this[2] = centre.x
                            this[3] = centre.y
                        }
                    } ?: p
                    val before = target.canvas.children.toSet()
                    val accepted = drops.onDropToWorkspace(
                        payload, target.page, p[0].toInt(), p[1].toInt(), p[2], p[3], p[4], p[5]
                    )
                    if (accepted) {
                        dropHaptic(landed = true)
                        markSettling(payload)
                        val rect = workspaceSettleRect(target.canvas, payload, settleAt, prefs)
                        val cells = drops.hoverTargetRect(payload, p[0].toInt(), p[1].toInt(), p[4], p[5])?.first
                        dragLayer.settle(rect, settleMs) {
                            if (joined == null) landSoftly(payload, target.page, rect, cells, before)
                            finishDrag(accepted = true)
                        }
                        return
                    }
                }
            }
            DragTarget.None -> Unit
        }
        drops.cancelReorderPreview(animate = true)
        dropHaptic(landed = false)
        // What never docks let go over the dock: findDragTarget keeps it off
        // the dock, and the fly-back alone didn't say why.
        val overDock = aimedAtDock(rawX.toInt(), rawY.toInt())
        if (overDock && !dockable(payload)) {
            val why = if (isWidgetPayload(payload)) R.string.widget_not_in_dock else R.string.shortcut_not_in_dock
            PillToast.makeText(context, why, android.widget.Toast.LENGTH_SHORT).show()
        }
        // Nowhere to land: an item flies back to where it came from; a drawer
        // app or a picker widget has no home on screen and just fades. An app
        // taken out of a folder goes back into the folder's icon, the card it
        // was lifted from having gone at the pickup, and fades if that icon
        // isn't in view.
        dragSourceView = currentDragSource(payload)
        // From a folder inside a folder (#369), the nearest of them whose
        // icon is in view.
        // Nebula: one lifted out of a widget goes back to the widget.
        val holders = (payload as? DragPayload.ExistingItem)?.takeIf { dragOrigin == null }
            ?.let { com.jwlei.nebula.data.NestedFolders.holders(viewModel.state.value.model.items, it.itemId) }
            .orEmpty()
        val source = if (holders.isNotEmpty()) {
            holders.firstNotNullOfOrNull { holder -> viewsOfItem(holder.id).firstOrNull(::isOnScreen) }
        } else {
            dragSourceView
        }
        // Nebula: and in view. After a page flip the source is still shown,
        // on the page left behind, and the picture flew off the screen's edge
        // to it; it fades at the finger instead.
        val fromPicker = dragFromDrawer && dragOrigin == null
        val home = source?.takeIf {
            it.isShown && isOnScreen(it) && !fromPicker &&
                payload !is DragPayload.NewWidget && payload !is DragPayload.NewShortcut
        }
            ?.let { sourceRect(it, payload) }
        if (home != null) {
            dragLayer.settle(RectF(home), settleMs) { finishDrag(accepted = false, flewBack = true) }
        } else {
            dragLayer.consume(rawX, rawY, settleMs) { finishDrag(accepted = false) }
        }
    }

    // The rect the picture was lifted from, for the fly-back.
    private fun sourceRect(anchor: View, payload: DragPayload): Rect = when {
        payload is DragPayload.ExistingItem && itemById(payload.itemId)?.itemType == ItemType.WIDGET -> anchor.screenRect()
        else -> anchor.findViewById<View>(R.id.icon)?.let { it.screenRect() } ?: anchor.screenRect()
    }

    private fun markSettling(payload: DragPayload) {
        settlingItemId = (payload as? DragPayload.ExistingItem)?.itemId
        settleRebound = false
    }

    // Whether a rebind has placed the settling item since its drop.
    private var settleRebound = false

    // An item still settling from its drop, or still being dragged: a
    // rebind that lands meanwhile adds its view hidden. Mid-drag one does
    // land when edit mode closes with infinite scroll on (every page is
    // rebuilt), and it put a copy of the dragged item back at its origin.
    fun isSettling(itemId: String): Boolean {
        if (itemId == settlingItemId) {
            settleRebound = true
            return true
        }
        return (activeDragPayload as? DragPayload.ExistingItem)?.itemId == itemId
    }

    // The dragged item's view as it is now. A rebind mid-drag replaces it,
    // and the old view, detached, never shows again: a missed drop faded at
    // the finger instead of flying home, and the new view, added hidden,
    // stayed hidden.
    private fun currentDragSource(payload: DragPayload?): View? = dragSourceView?.let { shownView(it, payload) }

    // The item's view as it is now, for one a rebind may have replaced.
    private fun shownView(view: View, payload: DragPayload?): View {
        if (view.isAttachedToWindow) return view
        val matches = (payload as? DragPayload.ExistingItem)?.let { viewsOfItem(it.itemId) }.orEmpty()
        return matches.firstOrNull(::isOnScreen) ?: matches.firstOrNull() ?: view
    }

    // The views an item is drawn in, on the pager's live pages and in the
    // dock. With infinite scroll a page is bound more than once, so there
    // can be two; isOnScreen tells the one in view.
    private fun viewsOfItem(itemId: String): List<View> {
        val matches = mutableListOf<View>()
        forEachWorkspaceIcon { _, view -> if (view.getTag(R.id.tag_item_id) == itemId) matches += view }
        for (i in 0 until binding.dockBar.childCount) {
            val slot = binding.dockBar.getChildAt(i) as? ViewGroup ?: continue
            for (c in 0 until slot.childCount) {
                val child = slot.getChildAt(c)
                if (child.getTag(R.id.tag_item_id) == itemId) matches += child
            }
        }
        return matches
    }

    private val onScreenRect = Rect()

    private fun isOnScreen(view: View): Boolean = view.getGlobalVisibleRect(onScreenRect)

    // Where the dropped item will sit, on screen: worked out in the canvas's
    // own pixels, then placed through the canvas's zoom and any page slide
    // still to come, as the drop point was.
    private fun workspaceSettleRect(canvas: View, payload: DragPayload, p: FloatArray, prefs: LauncherPrefs): RectF {
        val local = settleRectOnCanvas(canvas, payload, p, prefs)
        val slide = pageSlideX(canvas)
        canvas.getLocationOnScreen(hitLocation)
        val scale = canvas.screenScale()
        val originX = (hitLocation[0] - slide).toFloat()
        val originY = hitLocation[1].toFloat()
        return RectF(
            originX + local.left * scale.x, originY + local.top * scale.y,
            originX + local.right * scale.x, originY + local.bottom * scale.y
        )
    }

    // Where the settle flies to: the icon's box where the canvas will lay it
    // out, or the widget's cells inset by the widget padding.
    private fun settleRectOnCanvas(canvas: View, payload: DragPayload, p: FloatArray, prefs: LauncherPrefs): RectF {
        val cellW = canvas.width / max(1, prefs.home.gridCols).toFloat()
        val cellH = canvas.height / max(1, prefs.home.gridRows).toFloat()
        val widget = when (payload) {
            is DragPayload.NewWidget -> payload.spanX to payload.spanY
            is DragPayload.ExistingItem -> itemById(payload.itemId)
                ?.takeIf { it.itemType == ItemType.WIDGET }?.let { it.spanX to it.spanY }
            is DragPayload.DrawerApp, is DragPayload.DrawerShortcut, is DragPayload.DrawerFolder,
            is DragPayload.NewShortcut -> null
        }
        if (widget != null) {
            // A placed widget keeps its own padding; a new one has the setting's.
            val room = WidgetRoom.margin(
                prefs, (payload as? DragPayload.ExistingItem)?.let { itemById(it.itemId) }?.ownMargins
            )
            val inset = context.dp(room.side)
            // The cells the drop takes, as the hover outlined them: a placed
            // widget may sit on half cells.
            val cells = drops.hoverTargetRect(payload, p[0].toInt(), p[1].toInt(), p[4], p[5])?.first
                ?: WorkspaceGeometry.cellRect(
                    clampAnchor(p[0].toInt(), widget.first, prefs.home.gridCols),
                    clampAnchor(p[1].toInt(), widget.second, prefs.home.gridRows),
                    widget.first, widget.second
                )
            return RectF(
                cells.left * cellW + inset, cells.top * cellH + context.dp(room.top),
                cells.right * cellW - inset, cells.bottom * cellH - context.dp(room.bottom)
            )
        }
        // The canvas centres the item on its snapped point and pulls it back
        // in where it would hang over an edge (WorkspaceCanvas), which a big
        // icon's item, taller or wider than a cell, does in the outer rows
        // and columns; the icon sits at the top of the item. In a cell too
        // small for it the icon is shrunk to fit, and lands at that size.
        // A large icon lands on the cells the hover outlined, at its own
        // size: it brings its own view.
        return largeIconRect(canvas, payload, p, prefs) ?: iconRect(canvas, p, prefs)
    }

    private fun iconRect(canvas: View, p: FloatArray, prefs: LauncherPrefs): RectF {
        val iconCellW = cellSize(canvas.width, prefs.home.gridCols)
        val iconCellH = cellSize(canvas.height, prefs.home.gridRows)
        val padPx = context.dp(ICON_ITEM_PADDING_DP)
        val box = fittedIconPx(iconCellW, iconCellH, host.desktopIconBoxPx(prefs), padPx)
        val item = desktopItemFrame(prefs, box)
        val left = iconOrigin(p[2], canvas.width, item.width) + item.iconLeft
        val top = iconOrigin(p[3], canvas.height, item.height, item.anchor) + item.iconTop
        return RectF(left.toFloat(), top.toFloat(), (left + box).toFloat(), (top + box).toFloat())
    }

    // Where a dragged large icon's picture lands: its icon's place in its own
    // tile, on the cells the drop takes. Null for anything else.
    private fun largeIconRect(canvas: View, payload: DragPayload, p: FloatArray, prefs: LauncherPrefs): RectF? {
        val item = (payload as? DragPayload.ExistingItem)?.let { itemById(it.itemId) }
        val tile = (dragSourceView as? IconTileLayout)?.takeIf { item?.isLargeIcon == true }
        val room = tile?.layoutParams as? WorkspaceCanvas.WidgetParams
        val icon = tile?.findViewById<View>(R.id.icon)
        val cells = drops.hoverTargetRect(payload, p[0].toInt(), p[1].toInt(), p[4], p[5])?.first
        if (room == null || icon == null || cells == null) return null
        val left = widgetOrigin(cells.left, prefs.home.gridCols, canvas.width, room.inset) + icon.left.toFloat()
        val top = widgetOrigin(cells.top, prefs.home.gridRows, canvas.height, room.insetTop) + icon.top.toFloat()
        return RectF(left, top, left + icon.width, top + icon.height)
    }

    // A desktop item's size, and where its icon box sits inside it.
    // `anchor`: the part centred on the point, as the canvas centres it
    // (iconAnchorHeight).
    private class ItemFrame(
        val width: Int,
        val height: Int,
        val iconLeft: Int,
        val iconTop: Int,
        val anchor: Int = height
    )

    // The frame of the item a drop is about to lay out. An item moved on the
    // desktop brings its own view, laid out as the drop will lay it out
    // again, label and all. Anything else is built from the parts: the icon
    // box over the gap and one line of label (about 16dp at the default
    // size), padded all round, so the icon sits half of those above the
    // item's centre.
    private fun desktopItemFrame(prefs: LauncherPrefs, box: Int): ItemFrame {
        val source = dragSourceView?.takeIf { it.parent is WorkspaceCanvas && it.height > 0 }
        val icon = source?.findViewById<View>(R.id.icon)
        if (source != null && icon != null) {
            return ItemFrame(
                source.width, source.height, icon.left, icon.top, iconAnchorHeight(source, source.height)
            )
        }
        val pad = context.dp(ICON_ITEM_PADDING_DP)
        val gap = context.resources.getDimensionPixelSize(R.dimen.icon_label_gap)
        val labelHeight = if (prefs.labels.showLabels) gap + context.dp(LABEL_LINE_DP) else 0
        val content = max(box, host.desktopIconBasePx())
        return ItemFrame(content + pad * 2, box + labelHeight + pad * 2, pad + (content - box) / 2, pad)
    }

    // Nebula: a widget's place on the dock cells of these ranks, on screen;
    // null for none.
    private fun dockCellsRect(ranks: List<Int>): RectF? {
        val bar = binding.dockBar
        val boxes = bar.children.filter { it.getTag(R.id.tag_dock_rank) in ranks }.map(bar::cellOnScreen).toList()
        if (boxes.isEmpty()) return null
        val cells = Rect(boxes.first()).apply { boxes.forEach(::union) }
        return RectF(bar.widgetOnScreen(cells, tall = boxes.distinctBy { it.top }.size))
    }

    private fun dockIconRect(slot: View, prefs: LauncherPrefs): RectF {
        val rect = slot.screenRect()
        val box = host.dockIconBoxPx(prefs).toFloat()
        val left = rect.exactCenterX() - box / 2f
        val top = rect.top + host.dockIconTopInsetPx().toFloat()
        return RectF(left, top, left + box, top + box)
    }

    // Home button, an incoming call, onStop: the picture disappears and the
    // source comes back where it was.
    fun cancel() {
        windowDrag?.let(::callOffWindowDrag)
        // A card the drag came from, invisible since the pickup, would stand
        // over everything, taking every touch.
        releaseDragWindow()
        showDockMerge(null)
        cancelEdgeFlip()
        watchDragPage(false)
        hideDropTargetBar()
        dragGrid.hide(animate = false)
        leaveDragTarget(dragTarget)
        dragTarget = DragTarget.None
        dragLayer.cancel()
        softLanding.stop()
        dragOriginOutline.clear()
        finishDrag(accepted = false)
    }

    private fun finishDrag(accepted: Boolean, flewBack: Boolean = false, dropped: Boolean = accepted) {
        val dragged = activeDragPayload != null
        val sourcePage = dragSourcePage
        dragSourcePage = null
        val addedPage = dragPages.ended(dropped)
        val source = currentDragSource(activeDragPayload)
        onDragEnded(accepted, flewBack)
        revealSettled(source)
        host.onDragOverDock(null)
        if (dragged) host.onDragFinished(sourcePage, addedPage)
    }

    // The settled item's rebound view (workspace child or dock slot child)
    // was added hidden; show it now that the picture has arrived.
    // The view the item was picked up from stays hidden while the drop's
    // rebind hasn't landed: it still stands at the old spot. With
    // animations off the settle ends at once, before the model write, and
    // showing it flashed the icon at its old cell (#297). The rebind then
    // adds the item visible, settlingItemId being clear.
    private fun revealSettled(source: View?) {
        val id = settlingItemId ?: return
        settlingItemId = null
        fun reveal(view: View) {
            if (view.getTag(R.id.tag_item_id) == id && (view !== source || settleRebound)) view.alpha = 1f
        }
        forEachWorkspaceIcon { _, view -> reveal(view) }
        for (i in 0 until binding.dockBar.childCount) {
            val slot = binding.dockBar.getChildAt(i) as? ViewGroup ?: continue
            for (c in 0 until slot.childCount) reveal(slot.getChildAt(c))
        }
    }

    // Walks the pager's live pages; the dragged item is already alpha 0, and a
    // page recycled mid-drag simply never joins in. A widget resize frame is
    // not an item and is left out.
    fun forEachWorkspaceIcon(action: (Int, View) -> Unit) {
        val pagerList = binding.workspacePager.getChildAt(0) as? ViewGroup ?: return
        var index = 0
        for (p in 0 until pagerList.childCount) {
            val canvas = pagerList.getChildAt(p)
                .findViewById<ViewGroup>(R.id.workspaceCanvas) ?: continue
            for (c in 0 until canvas.childCount) {
                val child = canvas.getChildAt(c)
                if (child !is WidgetResizeFrame) action(index++, child)
            }
        }
    }

    // Runs once the picture has settled (or been cancelled). flewBack: it had
    // nowhere to land and has settled back over its source.
    private fun onDragEnded(accepted: Boolean, flewBack: Boolean) {
        val source = currentDragSource(activeDragPayload)
        activeDragPayload = null
        BlankIcon.Marks.duringDrag(false, binding.root)
        dragPointerId = -1
        flipPointerId = -1
        // A page asked for during the drag no longer has a drag to carry.
        pendingDragPageFlip = -1
        pendingFrontPageCount = -1
        val prefs = viewModel.state.value.prefs
        dragSourceView = null
        dragOrigin = null
        dragFromDrawer = false
        // A fly-back's picture lands exactly over the source, so the source is
        // simply there as the picture goes: fading in from nothing would leave
        // its cells empty for a frame. Wherever else the picture went (a cancel
        // drops it where the finger is), the source fades in.
        fun restore(view: View) {
            if (Animations.enabled(prefs) && !flewBack) {
                view.animate().alpha(1f).setDuration(Animations.duration(prefs, Motion.SHORT_MS))
                    .setInterpolator(Motion.OUT).start()
            } else {
                view.alpha = 1f
            }
        }
        // A resize frame hidden with its widget (beginLiveDrag) comes back as
        // the widget does: at once after a drop, whose settle reveals the
        // widget (revealSettled), else from nothing through the widget's own
        // restore, so the two stay in step (at once after a fly-back, fading
        // after a cancel). If the widget has left the page, the frame is down
        // already (a page flip, Remove) or comes down with the drop's rebind.
        host.activeResizeFrame?.takeIf { it.visibility != View.VISIBLE }?.let { frame ->
            frame.visibility = View.VISIBLE
            if (!accepted) {
                frame.alpha = 0f
                restore(frame)
            }
        }
        source ?: return
        if (accepted) {
            // An accepted drop's model write lands a beat after the settle, so
            // restoring now would flash the icon at its old cell first. The
            // rebind re-adds views at full alpha; this delayed restore only
            // matters for drops the repository ends up bouncing.
            // Not under a drag that has picked the same view up again since.
            source.postDelayed({ if (dragSourceView !== source) restore(source) }, 250)
        } else {
            restore(source)
        }
    }

    // --- Drop-target bar (D5, restored from ef4b918 behind an opt-in
    // toggle). The bar lives in the layout VISIBLE at alpha 0 and fades in
    // once a drag is live; the drag layer hit-tests its zones while it shows.

    private fun setupDropTargets() {
        dropZoneActions[binding.dropRemove] = { payload ->
            if (payload is DragPayload.ExistingItem && !desktopLocked) {
                itemById(payload.itemId)?.let(host::removeItemWithUndo)
            }
        }
        dropZoneActions[binding.dropAppInfo] = { payload ->
            dragPayloadApp(payload)?.let { app ->
                // Nebula: a locked app's info opens only after the unlock, as its icon does.
                val open = { viewModel.appCatalog().openAppInfo(app.packageName, app.className, app.userSerial) }
                val activity = binding.root.context as? android.app.Activity
                val guarded = activity != null &&
                    PackageLock.guard(activity, viewModel, app.userSerial, app.packageName, open)
                if (!guarded) open()
            }
        }
        dropZoneActions[binding.dropUninstall] = { payload ->
            dragPayloadApp(payload)?.let { app ->
                context.startActivity(viewModel.appCatalog().uninstallIntent(app.packageName, app.userSerial))
            }
        }
    }

    // The app behind a drag payload, when there is one (APP/SHORTCUT items,
    // drawer apps and shortcuts; folders and widgets resolve to null).
    private fun dragPayloadApp(payload: DragPayload): LaunchableApp? = when (payload) {
        is DragPayload.DrawerApp -> payload.app
        is DragPayload.DrawerShortcut -> host.installedApp(payload.packageName, payload.userSerial)
        is DragPayload.DrawerFolder -> null
        is DragPayload.ExistingItem -> viewModel.state.value.model.items
            .firstOrNull { it.id == payload.itemId }
            ?.takeIf { it.itemType == ItemType.APP || it.itemType == ItemType.SHORTCUT }
            ?.toLaunchableApp()
        is DragPayload.NewWidget, is DragPayload.NewShortcut -> null
    }

    private fun isUninstallable(app: LaunchableApp): Boolean =
        SystemApps.isSystem(
            context, app.packageName, viewModel.appCatalog().userForSerial(app.userSerial)
        ) == false

    private fun showDropTargetBar() {
        val prefs = viewModel.state.value.prefs
        if (!prefs.home.dropTargets) return
        val payload = activeDragPayload ?: return
        val app = dragPayloadApp(payload)
        // What isn't on the home screen yet has nothing to remove: the same
        // zone drops it, and nothing comes of the drag.
        val placed = payload is DragPayload.ExistingItem
        binding.dropRemove.setText(if (placed) R.string.remove else R.string.cancel)
        binding.dropRemove.setCompoundDrawablesWithIntrinsicBounds(
            0, if (placed) R.drawable.ic_menu_remove_item else R.drawable.ic_menu_remove, 0, 0
        )
        binding.dropAppInfo.visibility = if (app != null) View.VISIBLE else View.GONE
        binding.dropUninstall.visibility =
            if (app != null && isUninstallable(app)) View.VISIBLE else View.GONE
        binding.dropTargetBar.animate().cancel()
        if (Animations.enabled(prefs)) {
            binding.dropTargetBar.animate().alpha(1f).setInterpolator(Motion.OUT)
                .setDuration(Animations.duration(prefs, DROP_BAR_FADE_MS)).start()
        } else {
            binding.dropTargetBar.alpha = 1f
        }
    }

    private fun hideDropTargetBar() {
        if (binding.dropTargetBar.alpha == 0f) return
        binding.dropTargetBar.animate().cancel()
        val prefs = viewModel.state.value.prefs
        if (Animations.enabled(prefs)) {
            binding.dropTargetBar.animate().alpha(0f).setInterpolator(Motion.OUT)
                .setDuration(Animations.duration(prefs, DROP_BAR_FADE_MS)).start()
        } else {
            binding.dropTargetBar.alpha = 0f
        }
    }

    // Last, after every field above has its value: the class body runs in
    // textual order, and the drop-zone map is filled here.
    init {
        setupDropTargets()
    }

    companion object {
        // Drop-zone hover tint (accent-free so it reads on any wallpaper).
        private const val DROP_ZONE_HIGHLIGHT = 0x33FFFFFF

        // Own drag layer: how much an icon grows in the hand, how long the
        // pickup and the settle take, and the edge band that flips pages
        // after a short hover (then keeps flipping while the finger stays).
        private const val DRAG_PICKUP_SCALE = 1.15f
        private const val DRAG_PICKUP_MS = Motion.DRAG_LIFT_MS
        // How far a finger moves to drag an item, and to ask for it on a locked
        // layout, whose menu is to be read with an unsteady finger: an icon's width.
        private const val DRAG_DP = 12
        const val LOCKED_PULL_DP = 48
        private const val DRAG_SETTLE_MS = Motion.DRAG_SETTLE_MS
        private const val DROP_BAR_FADE_MS = 150L
        // Half-width of a dock icon's merge zone, as a share of its slot.
        private const val DOCK_MERGE_ZONE = 0.3f
        // How far a second finger travels sideways to turn the page.
        private const val FLIP_SWIPE_DP = 48
        private const val EDGE_FLIP_DP = 22
        private const val EDGE_FLIP_DELAY_MS = 450L
        private const val EDGE_FLIP_REPEAT_MS = 750L
        // How long a drag inside a window (an open folder) may stay past its
        // edge before it leaves for the home screen.
        internal const val WINDOW_EXIT_DELAY_MS = 400L

        private const val ICON_ITEM_PADDING_DP = 4
        // One line of label at the default size.
        private const val LABEL_LINE_DP = 16
    }
}

internal fun clampAnchor(cell: Int, span: Int, count: Int): Int =
        cell.coerceIn(0, (count - span).coerceAtLeast(0))

