package com.jwlei.nebula

import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.gestureItem
import com.jwlei.nebula.data.gestureOf
import com.jwlei.nebula.data.withGestures
import com.jwlei.nebula.data.restacked
import com.jwlei.nebula.data.stacking
import com.jwlei.nebula.data.takesFinePositioning
import android.annotation.SuppressLint
import com.jwlei.nebula.modes.HomePiece
import com.jwlei.nebula.modes.HomePlace
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.LauncherModes
import com.jwlei.nebula.modes.BarPieceSync.Step
import com.jwlei.nebula.modes.homePiece
import com.jwlei.nebula.ui.add
import com.jwlei.nebula.ui.addRow
import com.jwlei.nebula.ui.outlinedDialog
import com.jwlei.nebula.ui.PillToast
import com.jwlei.nebula.ui.theme.AccentTheme
import android.app.WallpaperManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.doOnPreDraw
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.children
import androidx.core.view.isGone
import androidx.core.view.doOnLayout
import androidx.core.view.doOnNextLayout
import androidx.core.view.updateLayoutParams
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.jwlei.nebula.ui.ShortcutItem
import com.jwlei.nebula.ui.dialogColors
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.showTracked
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.view.drawToBitmap
import androidx.core.view.isVisible
import com.jwlei.nebula.ui.DragPayload
import com.jwlei.nebula.ui.LiveDragController
import com.jwlei.nebula.ui.dimBehind
import com.jwlei.nebula.ui.LockPad
import com.jwlei.nebula.ui.WidgetController
import com.jwlei.nebula.ui.clampAnchor
import com.jwlei.nebula.ui.currentWorkspaceCanvas
import com.jwlei.nebula.ui.dismiss
import com.jwlei.nebula.ui.dismissForAction
import com.jwlei.nebula.ui.describeIcon
import com.jwlei.nebula.ui.layerTurningPages
import com.jwlei.nebula.ui.screenRect
import com.jwlei.nebula.ui.shownFolderName
import com.jwlei.nebula.ui.toLaunchableApp
import com.jwlei.nebula.ui.turnTo
import com.jwlei.nebula.ui.withPaused
import com.jwlei.nebula.ui.WorkspaceCanvas
import com.jwlei.nebula.data.AppOverride
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.GesturePick
import com.jwlei.nebula.data.IconGesture
import com.jwlei.nebula.data.boundGestures
import com.jwlei.nebula.data.gestureKey
import com.jwlei.nebula.data.gestureLabel
import com.jwlei.nebula.data.gestureTarget
import com.jwlei.nebula.data.opensFolderOn
import com.jwlei.nebula.data.longPressesOn
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerTarget
import com.jwlei.nebula.data.FolderTarget
import com.jwlei.nebula.data.FolderToDrawer
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.ownMargins
import com.jwlei.nebula.data.isLargeIcon
import com.jwlei.nebula.data.StillLaunch
import com.jwlei.nebula.data.DrawerShortcuts
import com.jwlei.nebula.data.launchFollowing
import com.jwlei.nebula.data.LauncherRepository
import com.jwlei.nebula.data.PageNumbers
import com.jwlei.nebula.data.SystemApps
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.data.uninstallIntent
import com.jwlei.nebula.databinding.ActivityLauncherBinding
import com.jwlei.nebula.databinding.DialogMoveToDrawerBinding
import com.jwlei.nebula.databinding.ItemIconBinding
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.gesture.GestureTick
import com.jwlei.nebula.gesture.HomeButtonAction
import com.jwlei.nebula.gesture.HomeGestureDetector
import com.google.android.material.snackbar.Snackbar
import com.jwlei.nebula.notification.NebulaNotificationListener
import com.jwlei.nebula.ui.Animations
import com.jwlei.nebula.ui.AppEditSheet
import com.jwlei.nebula.ui.AppReturn
import com.jwlei.nebula.ui.DesktopPreviewsOverlay
import com.jwlei.nebula.ui.LaunchAnimation
import com.jwlei.nebula.ui.PopupExtraRow
import com.jwlei.nebula.ui.IconAction
import com.jwlei.nebula.ui.IconActionPlan.Kind as ActionKind
import com.jwlei.nebula.ui.PopupRows
import com.jwlei.nebula.ui.MenuNotifications
import com.jwlei.nebula.ui.NotificationLine
import com.jwlei.nebula.ui.MenuShortcut
import com.jwlei.nebula.ui.PopupShortcuts
import com.jwlei.nebula.ui.HomeOrientation
import com.jwlei.nebula.ui.WallpaperScrollMode
import com.jwlei.nebula.ui.MenuPlace
import com.jwlei.nebula.ui.NebulaPopupMenu
import com.jwlei.nebula.ui.isApplicationWindow
import com.jwlei.nebula.ui.snapToHalfCell
import com.jwlei.nebula.ui.BadgeDiff
import com.jwlei.nebula.ui.BadgeStyle
import com.jwlei.nebula.ui.ChangedApps
import com.jwlei.nebula.ui.FolderEditSheet
import com.jwlei.nebula.ui.LabelStyler
import com.jwlei.nebula.ui.SwipeArrowDrawable
import com.jwlei.nebula.ui.FolderIconDrawable
import com.jwlei.nebula.ui.FolderMemberAdapter
import com.jwlei.nebula.ui.FolderTileSwipeHold
import com.jwlei.nebula.ui.drawFolderTiles
import com.jwlei.nebula.ui.drawerFolderTiles
import com.jwlei.nebula.ui.addPickToDrawerDock
import com.jwlei.nebula.ui.editDrawerDock
import com.jwlei.nebula.ui.editHomeScreens
import com.jwlei.nebula.ui.IconDoubleTap
import com.jwlei.nebula.ui.FolderBack
import com.jwlei.nebula.ui.OuterFolder
import com.jwlei.nebula.ui.FolderPopup
import com.jwlei.nebula.ui.FolderSpacing
import com.jwlei.nebula.ui.FolderReorderDrag
import com.jwlei.nebula.ui.PausedIcon
import com.jwlei.nebula.ui.PendingStarts
import com.jwlei.nebula.ui.LauncherUiState
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.BottomChrome
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.PageSwipeGuard
import com.jwlei.nebula.ui.PageAnnouncements
import com.jwlei.nebula.ui.PageTransformers
import com.jwlei.nebula.ui.openForExport
import com.jwlei.nebula.ui.pagePaddingVPx
import com.jwlei.nebula.ui.CustomCardEditorSheet
import com.jwlei.nebula.ui.DesktopLock
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DockFrame
import com.jwlei.nebula.ui.DrawerController
import com.jwlei.nebula.ui.DrawerLock
import com.jwlei.nebula.ui.ExportNames
import com.jwlei.nebula.ui.FeedController
import com.jwlei.nebula.ui.FeedRightSwipe
import com.jwlei.nebula.ui.IconFitRoom
import com.jwlei.nebula.ui.IndicatorStyle
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.fixedPlace
import com.jwlei.nebula.ui.placedAt
import com.jwlei.nebula.ui.withShown
import com.jwlei.nebula.ui.SearchBack
import com.jwlei.nebula.ui.SearchController
import com.jwlei.nebula.ui.ScrollEffect
import com.jwlei.nebula.ui.WorkspacePagerAdapter
import com.jwlei.nebula.ui.reason
import com.jwlei.nebula.ui.theme.ThemeEngine
import com.jwlei.nebula.ui.allTabHidden
import com.jwlei.nebula.ui.newApps
import com.jwlei.nebula.widget.WidgetResizeFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max
import kotlin.math.roundToInt

class LauncherActivity :
    AppCompatActivity(),
    WorkspacePagerAdapter.Host,
    LiveDragController.Host,
    WidgetController.Host,
    com.jwlei.nebula.ui.VoiceSearch.Host,
    com.jwlei.nebula.ui.TargetPicker {

    private lateinit var binding: ActivityLauncherBinding
    private val viewModel: LauncherViewModel by viewModels { LauncherViewModel.Factory(appGraph, home = true) }

    override lateinit var workspaceAdapter: WorkspacePagerAdapter
    private lateinit var drawer: DrawerController
    private lateinit var drag: LiveDragController
    internal lateinit var widgets: WidgetController
        private set
    private lateinit var search: SearchController
    private lateinit var feed: FeedController
    // Swipe-up drawer pull (a finger-tracking open): armed on a down
    // that may become a swipe-up, active once it does. See trackDrawerPull.
    private var drawerPullArmed = false
    private var drawerPullActive = false
    private var drawerPullDownX = 0f
    private var drawerPullDownY = 0f
    private var drawerPullVelocity: android.view.VelocityTracker? = null
    // A drawer left open behind a launched app because drawerAutoClose is off.
    // Screen-off resets the home screen, but honours that pref: locking the
    // phone while inside the launched app must not close the drawer the user
    // is coming back to. Cleared once the launcher is resumed.
    // Nebula: Home asks it too, for Home closes the drawer.
    private val drawerBehindLaunch = com.jwlei.nebula.ui.DrawerBehindLaunch()
    // Nebula: with drawerAutoClose on, it stays until the app covers it.
    private val drawerAfterLaunch = com.jwlei.nebula.ui.DrawerAfterLaunch(
        later = { ms, check -> binding.root.postDelayed(check, ms) },
        inFront = { lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) },
        close = ::closeDrawerAfterLaunch
    )
    // Nebula: the folder left open behind an app launched from it.
    private val folderBehindLaunch = com.jwlei.nebula.ui.FolderBehindLaunch<android.widget.PopupWindow>()
    // Circle's and Adaptive icon's launcher-side part (launchWithAnimation).
    private val launchPrelude by lazy { com.jwlei.nebula.ui.LaunchPrelude(binding.root) }
    private var appReturn: AppReturn? = null
    private val unlockWatch = com.jwlei.nebula.ui.UnlockWatch(this)
    // Nebula: the home screen's own part of opening an app and coming back.
    private val homeMotion by lazy {
        com.jwlei.nebula.ui.HomeMotion(
            binding, { viewModel.state.value.prefs }, { drawer.isVisible || search.isOpen || feed.isOpen }
        )
    }
    // The wallpaper's blur behind the drawer and the feed: one per window,
    // each page holding a source of its own.
    private val windowBlur by lazy { com.jwlei.nebula.ui.WindowBlur(window) }
    // A dialog over the blur leaves it be (DialogDims).
    private val dialogDims by lazy { com.jwlei.nebula.ui.DialogDims(window) { windowBlur.isBlurring } }
    // Custom cards on every surface that shows them: one look, one way to
    // launch, edit and pin.
    private val cards by lazy {
        com.jwlei.nebula.ui.FeedCardRoutes(
            this, viewModel, { actions }, { widgets },
            requestCalendar = { requestFeedCalendarPermission.launch(android.Manifest.permission.READ_CALENDAR) },
            requestContacts = { requestFeedContactsPermission.launch(android.Manifest.permission.READ_CONTACTS) }
        ).apply {
            // A card's menu is an item menu: Back and a tap outside close it.
            menus = com.jwlei.nebula.ui.CardMenus { anchor, touchX, rows ->
                drag.activeItemPopup?.dismiss()
                newItemPopup().also { menu ->
                    rows(menu)
                    drag.activeItemPopup = menu
                    menu.show(anchor, touchX)
                    menu.makeModal()
                }
            }
        }
    }
    // A home swipe turns the page or swipes up or down, never both (#82).
    private val pageSwipeGuard by lazy {
        PageSwipeGuard(binding.workspacePager, inFront = ::homePagesInFront)
            .also { it.iconClaims = ::iconClaimsSideways }
    }
    // A press while a home page settles waits for it to land (#29).
    private val pageSettleHold by lazy {
        com.jwlei.nebula.ui.PageSettleHold(binding.workspacePager) { dispatchTouchEvent(it) }
    }
    // A tap on a page indicator dot goes to its page (#453).
    private val indicatorTaps by lazy {
        com.jwlei.nebula.ui.IndicatorTaps(
            binding.pageIndicator,
            replay = { dispatchTouchEvent(it) },
            goTo = ::showPageFromIndicator,
            onItem = ::pressOnItem
        )
    }

    // Nebula: a hold on what Fine positioning put past the page's cells, where
    // the widget itself gets no touch, opens its menu as one on the page does.
    private val overhangHold by lazy {
        com.jwlei.nebula.ui.OverhangHold(
            binding.workspacePager,
            free = {
                homePagesInFront() && !drag.isArmed && drag.activeItemPopup == null &&
                    widgets.activeResizeFrame == null
            },
            mayHold = { !desktopLocked },
            widget = { id ->
                viewModel.state.value.model.items.firstOrNull { it.id == id }
                    ?.takeIf { it.takesFinePositioning }
            },
            bars = ::barsOverPage,
            hold = ::holdOverhang
        )
    }

    private val gestureDetector by lazy {
        HomeGestureDetector(
            this,
            {
                // Nebula: a pinch does nothing while an icon is held, with its menu up or its drag armed.
                val pinch = it == Gesture.PINCH_IN || it == Gesture.PINCH_OUT
                val held = pinch && (drag.isArmed || drag.activeItemPopup != null)
                if (!held) gestureHints.used(it)
                !held && (homePieces.takes(it) || actions.runGesture(it))
            },
            ::workspaceCanScroll,
            // Nebula: nor is a bare part of a widget an item to a double tap.
            { rawX, rawY ->
                val page = binding.workspacePager.currentWorkspaceCanvas()
                pressOnItem(rawX, rawY) &&
                    !com.jwlei.nebula.widget.WidgetTaps.bareAt(page, rawX.toInt(), rawY.toInt())
            },
            pageTookSwipe = { pageSwipeGuard.pageTookStream }
        )
    }

    // Nebula: one-time tips for the home screen's swipes (GestureHints).
    private val gestureHints by lazy { com.jwlei.nebula.ui.GestureHintStore(this) }

    // What a gesture, the home button, an action shortcut or a feed card is
    // bound to, carried out on this screen's surfaces.
    private val actions by lazy {
        com.jwlei.nebula.ui.ActionRunner(
            this, viewModel,
            object : com.jwlei.nebula.ui.ActionRunner.Host {
                override val root: View get() = binding.root
                override fun openDrawer() = this@LauncherActivity.openDrawer()
                override fun expandNotificationShade() = this@LauncherActivity.expandNotificationShade()
                // Nebula: a swipe on the drawer's dock turned the page behind
                // the open drawer.
                override fun showPage(page: Int) {
                    if (drawer.isVisible && !drawer.isClosing) hideDrawer()
                    turnToPage(page, Animations.scrollPages(viewModel.state.value.prefs))
                }
                override fun openSearch(query: String?) = if (query == null) search.open() else search.open(query)
                // Nebula: in the drawer, in place of its list.
                override fun showIndexSearch() {
                    this@LauncherActivity.openDrawer(forIndex = true)
                    if (drawer.isVisible) drawer.showIndexSearch()
                }
                override fun launchApp(app: LaunchableApp) = this@LauncherActivity.launchApp(app)
                override fun launchShortcut(packageName: String, shortcutId: String, userSerial: Long) =
                    this@LauncherActivity.launchShortcut(packageName, shortcutId, userSerial)
                override fun launchIntentUri(uri: String) = this@LauncherActivity.launchIntentUri(uri, null)
                override fun toggleDock() = this@LauncherActivity.toggleDock()
                // Nebula: not a dock out of sight (Toggle dock, auto-close):
                // the page went dark for nothing. The drawer gives way to it.
                override fun toggleDockFold() {
                    if (binding.dockBar.visibility != View.VISIBLE) return
                    if (drawer.isVisible && !drawer.isClosing) hideDrawer()
                    dockFold.on(com.jwlei.nebula.ui.DockFold.Event.TOGGLE)
                }
                override fun showMainDockPage() =
                    this@LauncherActivity.showMainDockPage(Animations.scrollPages(viewModel.state.value.prefs))
                override fun showDesktopPreviews() = desktopPreviews.show()
                override fun longPressHome() = this@LauncherActivity.longPressHome()
                override fun openFeed() = feed.open()
                override fun openPrivateSpace(anchor: View?) = privateSpaceCard.open(anchor)
                override fun openFolder(target: FolderTarget, anchor: View?) =
                    this@LauncherActivity.openFolder(target, anchor)
            }
        )
    }

    private fun homeIsClear(): Boolean =
        !drawer.isVisible && !search.isOpen && !feed.isOpen && !desktopPreviews.isShowing &&
            activeFolderPopup == null && drag.activeItemPopup == null && homeMenuDialog == null &&
            !(::editMode.isInitialized && editMode.isOpen)

    // Nebula: the wallpaper's picture for blur (ui/backdrop), taken when it
    // is missing and the home screen is clear, or when the new-wallpaper
    // notification is tapped. It follows this activity's lifecycle.
    private val backdropCapture = com.jwlei.nebula.ui.backdrop.BackdropCapture(this, ::clearForPicture, ::captureMethod)

    private fun captureMethod() =
        com.jwlei.nebula.ui.backdrop.CaptureMethod.of(this, viewModel.state.value.prefs)

    // Nebula: with nothing carried over it either, from the press that may lift
    // an app to its drop's landing. One dragged out of the drawer closes it, and
    // the home screen would be hidden with the finger down.
    private fun clearForPicture(): Boolean =
        homeIsClear() && !drag.isArmed && !drag.isActive && drag.settlingItemId == null && !moveMode.isActive

    // Nebula: the new-wallpaper notification's tap: whatever is open closes,
    // and the picture is taken once the home screen is clear. Only its own,
    // signed (OwnIntents): one sent by another app is a plain return home.
    private fun takeWallpaperAction(intent: Intent?): Boolean {
        if (intent?.action != com.jwlei.nebula.ui.backdrop.WallpaperNotice.ACTION_CAPTURE) return false
        intent.action = null
        val own = com.jwlei.nebula.ui.OwnIntents.isOwn(this, intent)
        if (own) {
            com.jwlei.nebula.ui.OpenDialogs.dismissAll(this)
            resetToHome(animate = false, keepDrawer = false, keepPage = true)
            // Picked, and off since: why it is wanted, not a tap that does nothing.
            if (captureMethod() == com.jwlei.nebula.ui.backdrop.CaptureMethod.SERVICE &&
                !NebulaAccessibilityService.isEnabled(this)
            ) {
                com.jwlei.nebula.ui.PermissionPrompts.explainAccessibility(this)
            } else {
                backdropCapture.now()
            }
        }
        return own
    }

    // Nebula: a widget's Fine positioning panel, from its long-press menu.
    private val finePositioning by lazy {
        com.jwlei.nebula.ui.FinePositioning(this, viewModel) { itemId ->
            workspaceAdapter.invalidatePagesWith { it.id == itemId }
        }
    }

    // Nebula: the same, asked for on the widget's page in Settings.
    private val finePositionAsk by lazy {
        com.jwlei.nebula.ui.FinePositionAsk(
            binding.workspacePager,
            object : com.jwlei.nebula.ui.FinePositionAsk.Host {
                override fun ready(): Boolean {
                    val state = viewModel.state.value
                    return state.loaded && state.iconsReady && hasWindowFocus() && homePagesInFront()
                }
                override fun widget(itemId: String): LauncherItem? = viewModel.state.value.model.items
                    .firstOrNull { it.id == itemId }?.takeIf { it.takesFinePositioning }
                override fun showPage(page: Int) = landOnPage(page)
                override fun open(item: LauncherItem, view: View) {
                    if (DesktopLock.refused(this@LauncherActivity, viewModel) { open(item, view) }) return
                    finePositioning.show(item, view)
                }
            }
        )
    }

    // Nebula: the Private apps card (ui/AppLock), the private space's kind.
    private val lockedAppsCard by lazy {
        com.jwlei.nebula.ui.LockedAppsCard(this, viewModel, folderPopup, privateSpaceCard.host)
    }

    // Nebula: the Private apps action, menu rows and search row.
    fun openLockedApps(anchor: View?) = lockedAppsCard.open(anchor)

    // The Private space action's card (#75), a folder card of the space's
    // apps over the home screen.
    private val privateSpaceCard by lazy {
        com.jwlei.nebula.ui.PrivateSpaceCard(
            this, viewModel, folderPopup,
            object : com.jwlei.nebula.ui.PrivateSpaceCard.Host {
                override val homeAnchor: View get() = binding.workspacePager

                override fun dockTopOnScreen(): Int? = this@LauncherActivity.dockTopOnScreen()

                override val cardOver get() = folderOver()

                override fun homeIsClear(): Boolean = this@LauncherActivity.homeIsClear()

                override fun closeOtherCards() {
                    activeFolderPopup?.dismissForAction()
                    activeFolderPopup = null
                }

                override fun launchApp(app: LaunchableApp) =
                    launchTapped(app, labeled = viewModel.state.value.prefs.folders.folderLabels)

                override fun holdApp(view: View, app: LaunchableApp, card: android.widget.PopupWindow?) {
                    drag.arm(view, DragPayload.DrawerApp(app), window = card, draggable = false) {
                        showDrawerItemMenu(view, app, source = card)
                    }
                }

                override fun appActions(app: LaunchableApp, card: android.widget.PopupWindow?) =
                    drawerAppActions(app, source = card)

                override fun decorate(icon: android.graphics.drawable.Drawable?, item: LauncherItem) =
                    itemIcons.withBadge(icon, item)

                override fun showMenu(anchor: View, rows: (NebulaPopupMenu) -> Unit) {
                    drag.activeItemPopup?.dismiss()
                    val menu = newItemPopup()
                    rows(menu)
                    drag.activeItemPopup = menu
                    menu.show(anchor)
                    menu.makeModal()
                }

                // The interceptor routes the item gesture; taps still reach
                // the card's own click listeners.
                @android.annotation.SuppressLint("ClickableViewAccessibility")
                override fun onShown(card: android.widget.PopupWindow, adapter: FolderMemberAdapter) {
                    animateWallpaperZoom(1f)
                    // As in a folder: a held app and its menu go through the
                    // item gesture, the card being a window of its own.
                    cardSwipeClose.onCardShown()
                    card.setTouchInterceptor { _, ev ->
                        cardSwipeClose.onTouch(ev.actionMasked)
                        drag.routeGesture(ev, card)
                    }
                    activeFolderPopup = card
                    activeFolderAdapter = adapter
                }

                override fun onClosed(card: android.widget.PopupWindow?) {
                    cardSwipeClose.onCardClosed(
                        SystemClock.uptimeMillis(), carried = card != null && drag.ownsGestureIn(card)
                    )
                    // A menu open over the card closes with it.
                    drag.activeItemPopup?.dismiss()
                    drag.activeItemPopup = null
                    drag.onWindowDismissed(card)
                    if (activeFolderPopup === card) {
                        activeFolderPopup = null
                        activeFolderAdapter = null
                    }
                    animateWallpaperZoom(0f)
                }
            }
        )
    }

    // Nebula: the list, the index and what goes with them, in the launcher
    // modes that have them.
    private val homePieces by lazy {
        com.jwlei.nebula.modes.HomePieces(this, viewModel, itemIcons, homePiecesHost, ::onHomeBarTap)
    }

    private val homePiecesHost = object : com.jwlei.nebula.modes.HomePieces.Host {
        override fun launch(app: LaunchableApp, from: View) = launchTapped(app, from)
        override fun holdApp(view: View, app: LaunchableApp) = longPressNewApp(view, app)
        override fun openMenu(view: View, app: LaunchableApp) {
            drag.activeItemPopup = showDrawerItemMenu(view, app).also { it.makeModal() }
        }
        override fun holdPiece(view: View, item: LauncherItem) = onWidgetLongPress(view, item)
        override fun editFavorites() = showFavorites()
        override fun widgetView(id: Int): View? = widgets.favoriteWidgetView(id)
        override fun addWidget(missing: com.jwlei.nebula.modes.FavoriteWidget?) = widgets.addFavorite(missing)
        override fun openSearch() = search.open()
        override fun openDrawer() = this@LauncherActivity.openDrawer()
        override fun indexList(width: () -> Int) = drawer.IndexAppList(width)
    }

    // Nebula: the Folder widgets, each an open folder on the home screen.
    private val folderWidgets by lazy {
        com.jwlei.nebula.ui.FolderWidgets(this, viewModel, itemIcons, folderWidgetsHost)
    }

    private val folderWidgetsHost = object : com.jwlei.nebula.ui.FolderWidgets.Host {
        override fun launch(item: LauncherItem, from: View, labeled: Boolean) = launchTappedItem(item, from, labeled)
        override fun openDrawerFolder(folder: DrawerGroup, from: View) =
            showDrawerFolderPopup(from, folder, viewModel.drawerFolderApps(folder))

        override fun holdMember(
            folder: LauncherItem, member: LauncherItem, from: View, more: (NebulaPopupMenu) -> Unit
        ) = drag.arm(from, DragPayload.ExistingItem(member.id)) {
            // No card to close, and the widget follows its folder by itself.
            folderMemberMenu(folder, member, from, closeFolder = {}, applied = {}).also {
                more(it)
                it.show(from, menuTouchX)
            }
        }

        override fun holdApp(app: LaunchableApp, from: View, more: (NebulaPopupMenu) -> Unit) =
            drag.arm(from, DragPayload.DrawerApp(app)) { showDrawerItemMenu(from, app, more = more) }

        override fun holdDrawerFolder(folder: DrawerGroup, from: View, more: (NebulaPopupMenu) -> Unit) {
            val apps = viewModel.drawerFolderApps(folder)
            val draggable = viewModel.drawerFolderHasContent(folder)
            drag.arm(from, DragPayload.DrawerFolder(folder, apps), draggable = draggable) {
                showDrawerFolderMenu(from, folder, apps, more = more)
            }
        }

        override val arrangeLayer by lazy { com.jwlei.nebula.ui.reorderLayerOver(binding.root) }

        override fun arrange(drag: com.jwlei.nebula.ui.LiveDragController.WindowDrag) =
            this@LauncherActivity.drag.armInPlaceDrag(drag)

        override fun holdMovesPage(widget: LauncherItem, from: View) = liftPageFromItem(from, widget)

        override fun openWidgetMenu(widget: LauncherItem, from: View) {
            val anchor = widgets.viewOf(widget) ?: from
            drag.activeItemPopup = showWorkspaceItemMenu(anchor, widget).also { it.makeModal() }
        }

        override fun offerUndo(undo: () -> Unit) {
            val state = viewModel.state.value
            if (!com.jwlei.nebula.ui.UndoBar.afterRemove(state.prefs)) return
            showHomeUndo(getString(R.string.item_removed), emptyList(), HomePlace.of(state.model), onUndo = undo)
        }
    }

    override fun folderContent(widget: com.jwlei.nebula.widget.NebulaWidgetHostView) =
        folderWidgets.view(widget)

    override fun chooseFolder(widgetId: Int) = folderWidgets.choose(widgetId)

    private fun showFavorites() =
        com.jwlei.nebula.modes.FavoritesSheet(this, viewModel) { widgets.addFavorite(null) }.show()

    // The app drawer button of Search by index held, in the drawer or on the
    // home screen: its rows, then the page's settings.
    private fun showIndexMenu(anchor: View, rows: (NebulaPopupMenu) -> Unit) =
        privateSpaceCard.host.showMenu(anchor) { menu ->
            rows(menu)
            addPieceRows(menu, HomePiece.INDEX)
        }

    // A piece's rows in its menu, beside those every widget has.
    private fun addPieceRows(menu: NebulaPopupMenu, piece: HomePiece) {
        if (piece == HomePiece.BAR) {
            addBarPieceRows(menu)
            return
        }
        if (piece == HomePiece.LIST) {
            menu.addRow(getString(R.string.list_favorites_edit), R.drawable.ic_menu_edit) { showFavorites() }
        }
        val page = if (piece == HomePiece.INDEX) R.string.action_index_search else R.string.home_list
        menu.addRow(getString(R.string.settings), R.drawable.ic_menu_settings) {
            startActivity(
                Intent(this, SettingsActivity::class.java).putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, page)
            )
        }
    }

    // The freely placed search bar's own rows: back to the fixed place it
    // had (at the bottom when it never had one), and its settings.
    private fun addBarPieceRows(menu: NebulaPopupMenu) {
        menu.addRow(getString(R.string.search_bar_place_fixed), R.drawable.ic_menu_to_back, action = onOpenHome {
            viewModel.editDesktopBar { it.placedAt(it.fixedPlace) }
        })
        menu.addRow(getString(R.string.search_bar_settings), R.drawable.ic_menu_settings) {
            startActivity(
                Intent(this, SettingsActivity::class.java).putExtra(SettingsActivity.EXTRA_OPEN_SEARCH_BAR, true)
            )
        }
    }

    // The launcher mode last asked of the layout, until the layout has it.
    private var modeAsked: LauncherMode? = null

    // Nebula: a mode changed other than in its setting (a restored backup, a
    // reset) has its layout brought in here. True while it is on its way.
    private fun awaitsMode(state: LauncherUiState): Boolean {
        val mode = HomeScreens.mode(state.prefs)
        val waits = mode != LauncherModes.modeOf(state.model) && mode != modeAsked
        if (waits) lifecycleScope.launch { viewModel.showMode() }
        modeAsked = mode.takeIf { it != LauncherModes.modeOf(state.model) }
        return waits
    }

    // The screen whose home screen was last asked of the layout, until the
    // layout has it.
    private var screenAsked: com.jwlei.nebula.modes.ScreenKind? = null

    // Nebula: the screen the launcher is on (unfolded, or held sideways) has
    // its own home screen brought in here (ScreenLayouts). True while it is
    // on its way.
    private fun awaitsScreen(state: LauncherUiState): Boolean {
        val screens = com.jwlei.nebula.modes.ScreenLayouts
        val kind = screens.kind(state.prefs, com.jwlei.nebula.data.DeviceProfile.isWide(this), isLandscape)
        val shown = screens.screenOf(state.model)
        val waits = kind != shown && kind != screenAsked
        if (waits) lifecycleScope.launch { viewModel.showScreen(kind) }
        screenAsked = kind.takeIf { it != shown }
        return waits
    }

    private val launchStartMs = SystemClock.elapsedRealtime()

    private lateinit var editMode: com.jwlei.nebula.ui.HomeEditController

    // A screen reader's way to move an icon or a widget, in place of the
    // drag it can't perform.
    private val itemMoves = com.jwlei.nebula.ui.ItemMoveActions(
        object : com.jwlei.nebula.ui.ItemMoveActions.Host {
            override fun state(): LauncherUiState = viewModel.state.value

            override fun moveToDock(itemId: String, rank: Int) {
                viewModel.moveItemToDock(itemId, rank, trade = true)
                val perPage = com.jwlei.nebula.data.DockRows.perPage(viewModel.state.value.prefs)
                com.jwlei.nebula.ui.DockPageSpeech.follow(dockPageDragHost, rank / perPage)
                // Nebula: a step into a row above the fold shows that row.
                val grid = com.jwlei.nebula.data.DockSpans.Grid.of(viewModel.state.value.prefs)
                if (grid.row(rank) >= grid.fold) dockFold.on(com.jwlei.nebula.ui.DockFold.Event.SWIPE_UP)
            }

            override fun moveWidget(itemId: String, target: com.jwlei.nebula.data.AccessibleMoves.Target.Area) =
                viewModel.moveWidget(itemId, target.page, target.rect, displace = emptyList())

            override fun placeWidget(
                itemId: String,
                rect: com.jwlei.nebula.data.WorkspaceGeometry.CellRect,
                done: (Boolean) -> Unit
            ) = viewModel.resizeWidget(itemId, rect, onRefused = { done(false) }, onSaved = { done(true) })

            override fun resizeDocked(itemId: String, spanX: Int, spanY: Int, done: (Boolean) -> Unit) =
                viewModel.resizeDockWidget(itemId, spanX, spanY, done)

            override fun announce(text: CharSequence) = binding.root.announceForAccessibility(text)

            override fun onceUnlocked(then: () -> Unit) {
                if (!refusedHome(then)) then()
            }

            override fun quickActions(itemId: String): List<IconAction> =
                viewModel.state.value.model.items.firstOrNull { it.id == itemId }?.let(::homeItemActions).orEmpty()
        }
    )
    // Move item's spots over the home screen and the dock (#607).
    private val moveMode by lazy {
        com.jwlei.nebula.ui.MoveItemMode(
            binding.root,
            object : com.jwlei.nebula.ui.MoveItemMode.Host {
                override fun state(): LauncherUiState = viewModel.state.value

                override val shownPage: Int get() = workspaceAdapter.realPage(binding.workspacePager.currentItem)

                override val pageCount: Int get() = workspaceAdapter.realPageCount

                override fun pageCanvas(): ViewGroup? = binding.workspacePager.currentWorkspaceCanvas()

                override fun turnPage(forward: Boolean, shown: (Int) -> Unit): Boolean =
                    movePages.turn(forward, shown)

                override fun dockSlots(): List<Pair<Int, View>> = (0 until binding.dockBar.childCount).mapNotNull { i ->
                    val slot = binding.dockBar.getChildAt(i)
                    (slot.getTag(R.id.tag_dock_rank) as? Int)?.let { it to slot }
                }

                override fun canMergeIntoDock(itemId: String, rank: Int): Boolean =
                    this@LauncherActivity.canMergeIntoDock(DragPayload.ExistingItem(itemId), rank)

                override fun dropOnPage(
                    itemId: String,
                    drop: com.jwlei.nebula.ui.MoveItemMode.PageDrop
                ): Boolean {
                    val prefs = viewModel.state.value.prefs
                    return workspaceDrops.onDropToWorkspace(
                        DragPayload.ExistingItem(itemId), drop.page, drop.cellX, drop.cellY,
                        drop.rawCellX / prefs.home.gridCols, drop.rawCellY / prefs.home.gridRows, drop.rawCellX,
                        drop.rawCellY
                    )
                }

                override fun dropOnDock(itemId: String, rank: Int, merge: Boolean): Boolean =
                    handleDropToDock(DragPayload.ExistingItem(itemId), rank, merge)

                override fun labelOf(item: LauncherItem): String = shownLabel(item)

                override fun announce(text: CharSequence) = binding.root.announceForAccessibility(text)

                // As a drag's end (onDragFinished): a page it emptied goes,
                // and a page it added for nothing.
                override fun moveEnded(dropped: Boolean, fromPage: Int?) {
                    dockFold.hold(com.jwlei.nebula.ui.DockFold.Hold.EDIT_MODE, up = false)
                    movePages.ended(dropped)
                    if (dropped) binding.root.post { removeEmptyPages(emptied = fromPage) }
                }
            }
        )
    }
    // Move item's page turns, a new page past the last among them (#616).
    private val movePages = com.jwlei.nebula.ui.MovePages(
        object : com.jwlei.nebula.ui.MovePages.Host {
            override val shownPage: Int get() = workspaceAdapter.realPage(binding.workspacePager.currentItem)

            override val pageCount: Int get() = workspaceAdapter.realPageCount

            override fun model(): com.jwlei.nebula.data.LauncherModel = viewModel.state.value.model

            override fun showPage(page: Int) = landOnPage(page)

            override fun addPage() = viewModel.addPage()

            override fun removePage(page: Int, home: com.jwlei.nebula.modes.HomePlace) =
                removeAddedPage(page, count = pageCount, home)
        }
    )
    private lateinit var pageDrag: com.jwlei.nebula.ui.PageDragController
    // What a drag over a page previews and what its drop does there.
    private val workspaceDrops by lazy {
        com.jwlei.nebula.ui.WorkspaceDrops(
            this, viewModel,
            object : com.jwlei.nebula.ui.WorkspaceDrops.Host {
                override fun forEachWorkspaceIcon(action: (Int, View) -> Unit) = drag.forEachWorkspaceIcon(action)
                override fun cellSizePx(): Pair<Int, Int> = currentCellSizePx()
                override fun shortcutItem(shortcut: DragPayload.DrawerShortcut) =
                    this@LauncherActivity.shortcutItem(shortcut)
                override fun bindWidget(
                    info: android.appwidget.AppWidgetProviderInfo,
                    target: WidgetController.Target
                ) = widgets.bind(info, target)
                override fun placeShortcut(
                    target: com.jwlei.nebula.ui.ShortcutTarget,
                    cell: com.jwlei.nebula.ui.ShortcutPlacer.DropCell
                ) = shortcutPlacer.pick(target, cell)
            }
        )
    }
    private var homeMenuDialog: com.google.android.material.bottomsheet.BottomSheetDialog? = null
    private val folderPopup by lazy { FolderPopup(this) }
    // The open folder card, if any. A PopupWindow outlives a home press on its
    // own, so onNewIntent has to close it like every other overlay.
    private var activeFolderPopup: android.widget.PopupWindow? = null
    // The open folder's members, so a badge moving redraws them too.
    private var activeFolderAdapter: FolderMemberAdapter? = null
    // A home folder's card, or the private space's, closed by the press the
    // system's home swipe began with: that swipe's home press counts it.
    private val cardSwipeClose = com.jwlei.nebula.ui.CardSwipeClose()
    // True from onStart until the activity is resumed. Pressing home in
    // another app restarts the launcher, so onStart runs before the home
    // intent is delivered; pressing home on the launcher itself only pauses
    // and resumes it, with no onStart in between. That difference is the only
    // reliable read of "was the user already looking at the home screen" by
    // the time onNewIntent runs - the Lifecycle state is STARTED either way,
    // because the temporary pause has already been dispatched.
    private var startedSinceResume = false

    // A launcher action another app asked for (ExternalActions, #591), waiting
    // for the window's focus, as the search field only gets the keyboard
    // then, and for the layout when the request is what started the launcher.
    private val waitingAction = com.jwlei.nebula.gesture.WaitingAction()
    // While an action from another app runs as the launcher comes to front:
    // the drawer it opens is up at once (runExternalAction).
    private var drawerOpensInstantly = false
    // A drawer action that came with a fresh start of the home screen (the
    // launcher was not running): run once the layout is in, and no frame
    // drawn before it, so the first one is already the drawer.
    private var launchDrawerAction: com.jwlei.nebula.gesture.GestureBinding? = null
    private var launchDrawerHoldUntil = 0L
    private val launchDrawerHold = object : ViewTreeObserver.OnPreDrawListener {
        override fun onPreDraw(): Boolean {
            val waiting = launchDrawerAction != null && SystemClock.uptimeMillis() < launchDrawerHoldUntil
            if (!waiting) binding.root.viewTreeObserver.removeOnPreDrawListener(this)
            return !waiting
        }
    }

    // Coming back from another app, the first frame is drawn before
    // onNewIntent and onResume run (their message waits behind its sync
    // barrier): the home screen as it was left showed before another app's
    // action (Search by index) opened the drawer over it. So no frame is drawn
    // between restart and resume.
    private var restartHoldUntil = 0L
    private val restartHold = object : ViewTreeObserver.OnPreDrawListener {
        private var held = 0

        override fun onPreDraw(): Boolean {
            val waiting = startedSinceResume && SystemClock.uptimeMillis() < restartHoldUntil
            if (waiting) {
                held++
            } else {
                binding.root.viewTreeObserver.removeOnPreDrawListener(this)
                // How many frames would have shown the old home screen.
                if (held > 0) Log.d("Nebula", "restart_frames_held=$held")
                held = 0
            }
            return !waiting
        }
    }

    // When the launcher's window last gained focus (uptime ms): a home press
    // only counts as made on the home screen once it has held focus a moment.
    private var focusGainedAt = 0L
    private var appliedScrollEffect: ScrollEffect? = null

    // X of the last touch-down, in window coordinates - dispatchTouchEvent
    // sees every event, and the activity's own view IS the window, so ev.x
    // needs no conversion. Read by the item menus when they open. A drawer
    // folder's card, its own full-screen window, sets it too (routeItemGesture).
    private var menuTouchX = 0f
    // Edit mode's "+" page asked for a real page, maybe with a pick from the
    // sheet to land on it. Once the model carries the page, edit mode closes
    // there (or stays, for the "+" of its row); the pick waits one emission
    // more, for the current page to be the new one (observeState).
    private class PendingEditAddPage(val page: Int, val then: (() -> Unit)?, val stay: Boolean) {
        var landed = false
    }
    private var pendingEditAddPage: PendingEditAddPage? = null
    // Pages just removed from under the pager: once the adapter has the new
    // count, the pager goes to `page`, where what was in view now is.
    private class PageAfterRemoval(val pageCount: Int, val page: Int)
    private var pendingPageAfterRemoval: PageAfterRemoval? = null
    // Nebula: page edits wait while a removal is under way (PageRemovalGuard).
    private val pageRemoval = com.jwlei.nebula.ui.PageRemovalGuard()
    private val pageMoveTaps = com.jwlei.nebula.ui.PageMoveTaps()
    // A removal's Undo is waiting while it is up: empty pages stay until it
    // goes, so the item it would put back still has its page to go back to.
    private val undoBar = com.jwlei.nebula.ui.UndoBar()

    private val newFolder by lazy { com.jwlei.nebula.ui.NewFolder(this, viewModel) }

    private val widgetStacks by lazy {
        com.jwlei.nebula.ui.WidgetStackMenu(this, viewModel, widgets, binding.dockBar)
    }

    // Guard so system-chrome window calls run only when the prefs change.
    private var appliedSystemChrome: List<Any>? = null
    // The bars' icon tints as last set (applyBarIcons), and whether the
    // drawer covers the bars now: Automatic reads its surface then.
    private var appliedBarIcons: Pair<Boolean, Boolean>? = null
    private var drawerOverBars = false

    // Nebula: and whether the search window covers them, full screen on the
    // drawer's colours: the bars' icons read that, not the wallpaper.
    private var searchOverBars = false

    // Save-APK flow: the SAF launcher is registered up front; the popup row
    // parks the source path here until the document is picked.
    private data class PendingApk(val sourceDir: String, val split: Boolean)
    private var pendingApk: PendingApk? = null

    private var appliedAccent: String = ""
    private var lastRenderedState: LauncherUiState? = null
    // Where the pager first lands, once the layout can be bound; see
    // startPageRule. Null once it has.
    private var startPageFor: ((LauncherUiState) -> Int)? = null
    // What the dock currently shows; see dockSignature. Null forces a rebuild.
    private var renderedDock: List<Any?>? = null
    // The icon box the dock last drew at (#383).
    private var drawnDockIconBox = 0
    // The badge state the icons were last drawn from, so a replay of the same
    // state - which arrives on every return to the home screen - does nothing.
    private var renderedBadges: com.jwlei.nebula.notification.BadgeState? = null
    // Every icon the home screen and the drawer draw beyond an app's own:
    // folder previews, shortcut pictures, and the badges on all of them.
    private val itemIcons by lazy { com.jwlei.nebula.ui.ItemIcons(this, viewModel) }
    private var reportedFullyDrawn = false
    private var lastWallpaperPages = -1

    // Which dock page is showing (transient) and the applied dock chrome guard.
    // Page 0 is the main one, drawn in the middle (DockPages).
    private var dockPage = 0
    private val dockSlide by lazy { com.jwlei.nebula.ui.DockSlide(binding.dockBar) }
    // Nebula: the dock that folds to its rows always showing and expands to
    // all of them (DockRows): whether it is expanded, the touches that say
    // so, a drag held over it, and the bar's move from one to the other.
    private val dockFold = com.jwlei.nebula.ui.DockFold(::onDockFoldChanged)
    private val dockFoldTouch = com.jwlei.nebula.ui.DockFoldTouch(dockFold)
    private val dockFoldMotion by lazy {
        com.jwlei.nebula.ui.DockFoldMotion(
            binding.dockBar, binding.dockSwipeIndicator, binding.dockDim,
            com.jwlei.nebula.ui.DockFoldMotion.Behind(
                viewsOverDock, homeBlur.source(viewsOverDock), windowBlur.source()
            )
        )
    }
    // Nebula: the home screen's views, blurred behind the expanded dock and
    // behind the search window, there with the dock and an open drawer.
    private val homeBlur = com.jwlei.nebula.ui.SharedBlur.ofViews()
    private val viewsOverDock by lazy {
        listOf(binding.workspacePager, binding.pageIndicator, binding.desktopSearchBar, binding.desktopSearchWidget)
    }
    private val dockFoldLaunch = com.jwlei.nebula.ui.DockFoldLaunch(dockFold)
    private val dockMenu by lazy {
        com.jwlei.nebula.ui.DockMenu(this, dockFold) { anchor, rows ->
            val menu = newItemPopup()
            rows(menu)
            drag.activeItemPopup = menu
            menu.show(anchor, menuTouchX)
            menu.makeModal()
        }
    }
    private val dockFoldHover = com.jwlei.nebula.ui.DockFoldHover(dockFold) { block ->
        val run = Runnable(block)
        binding.dockBar.postDelayed(run, DOCK_HOVER_EXPAND_MS)
        val callOff: () -> Unit = { binding.dockBar.removeCallbacks(run) }
        callOff
    }
    private val dockPageDrag by lazy { com.jwlei.nebula.ui.DockPageDrag(dockSlide, dockPageDragHost) }
    private var appliedDockChrome: List<Any>? = null

    // The window shape the chrome was last laid out against. The activity
    // handles orientation and size changes itself (see the manifest's
    // configChanges), and onConfigurationChanged fires for changes that move
    // none of these - so the relayout is gated on one of them actually moving.
    private var lastConfigOrientation = 0
    private var lastConfigWidthDp = 0
    private var lastConfigHeightDp = 0
    // The dock's laid-out height. It grows with the icon scale and the label
    // line(s) rather than sitting at a constant, so everything stacked above
    // it measures off this; the layout listener in setupDock keeps it current
    // and the chrome guard carries it. 0 until the first layout, which reads
    // as the old design height so the first pass is spaced sensibly - and
    // re-spaced from the real height before it draws.
    private var dockHeightPx = 0
    // Width an icon column gets in the dock: the slot the LinearLayout hands
    // each item, which is the dock's width split dockCount ways. A dock full
    // of icons can make that narrower than the icon box, so viewForItem sizes
    // dock icons against it instead of letting them overflow the slot.
    private var dockSlotWidthPx = 0
    // System bar + cutout insets. A launcher draws its wallpaper edge to edge
    // and pads its own chrome out of the bars; this is the single source those
    // paddings read, so a bar appearing or hiding re-lays everything out.
    private var systemInsets: Insets = Insets.NONE
    // The drawer follows the top corners and the dock the bottom ones.
    private var screenCorners = com.jwlei.nebula.ui.ScreenCorners.NONE
    // Overlay auto-close: hidden after a launch until home is re-entered.
    private var dockAutoClosed = false

    // Wallpaper zoom-out while the drawer or a folder is open (API 30+).
    private var wallpaperZoomAnimator: android.animation.ValueAnimator? = null
    private var wallpaperZoomTarget = 0f
    private var wallpaperZoomValue = 0f
    // Some OEM wallpaper services throw; stop calling after the first failure.
    private var wallpaperZoomBroken = false

    // Shortcuts picked from the add sheet, placed on the page in view.
    internal val shortcutPlacer = com.jwlei.nebula.ui.ShortcutPlacer(this, ::shortcutItem) { viewModel }

    // An icon swipe waiting on an app's shortcut screen (the action picker's
    // Shortcuts tab): where its answer goes, its label and its target.
    private var pendingSwipeShortcut: ((String?, String?) -> Unit)? = null

    private val createSwipeShortcutLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val onPicked = pendingSwipeShortcut ?: return@registerForActivityResult
            pendingSwipeShortcut = null
            if (result.resultCode != RESULT_OK) return@registerForActivityResult
            val created = result.data?.let { com.jwlei.nebula.ui.CreatedShortcuts.read(this, it) }
            if (created == null) {
                PillToast.makeText(this, R.string.shortcut_unusable, Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            val target = when (created) {
                is com.jwlei.nebula.ui.CreatedShortcut.Pinned -> created.target
                is com.jwlei.nebula.ui.CreatedShortcut.Legacy -> created.intentUri
            }
            onPicked(created.label, target)
        }

    // A search bar's mic: what was said goes into the search window, over
    // whichever page the bar was on.
    private val voiceSearchLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val said = com.jwlei.nebula.ui.VoiceSearch.heard(it.data)
        if (it.resultCode != RESULT_OK || said == null) return@registerForActivityResult
        if (::drawer.isInitialized && drawer.isVisible) hideDrawer()
        if (feed.isOpen) feed.setBehindSearch(true)
        search.open(said)
    }

    override fun startVoiceSearch() {
        val listens = runCatching {
            voiceSearchLauncher.launch(com.jwlei.nebula.ui.VoiceSearch.listenIntent())
        }.isSuccess
        if (listens) return
        // No recognizer to answer: the phone's own voice search instead.
        if (viewModel.state.value.prefs.search.searchWeb) {
            com.jwlei.nebula.ui.VoiceSearch.webSearch(this)
        } else {
            com.jwlei.nebula.ui.VoiceSearch.unavailable(this)
        }
    }

    private val requestHomeRoleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Result is informational; the user may decline and we never re-prompt automatically.
    }

    // Labs' Export PNG: the image is drawn when the row is tapped and waits
    // in the view model while the picker asks where it goes, so a recreate
    // behind the picker (a theme flip at sunset) keeps it. The picker has
    // made the file by the time it answers: when the process died meanwhile
    // and the image with it, that empty file goes again.
    private val exportPngLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val bitmap = viewModel.pendingExportPng
        viewModel.pendingExportPng = null
        if (uri == null) return@registerForActivityResult
        if (bitmap == null) {
            runLogged("delete the unwritten PNG") {
                android.provider.DocumentsContract.deleteDocument(contentResolver, uri)
            }
            PillToast.makeText(this, R.string.export_png_lost, Toast.LENGTH_LONG).show()
            return@registerForActivityResult
        }
        lifecycleScope.launch {
            runLogged("export icon as PNG") {
                withContext(Dispatchers.IO) {
                    contentResolver.openForExport(uri).use {
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
            }.onSuccess {
                PillToast.makeText(this@LauncherActivity, R.string.export_png_saved, Toast.LENGTH_SHORT).show()
            }.onFailure {
                PillToast.makeText(
                    this@LauncherActivity,
                    getString(R.string.export_png_failed, it.reason(this@LauncherActivity)),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // The item as it sits on the home screen, on a transparent background.
    private fun addExportPngRow(menu: NebulaPopupMenu, view: View, name: String) {
        if (!viewModel.state.value.prefs.labs.labsExportPng) return
        menu.addRow(getString(R.string.export_png), R.drawable.ic_menu_export) {
            viewModel.pendingExportPng = runLogged("draw icon for PNG export") {
                view.drawToBitmap()
            }.getOrNull() ?: return@addRow
            val file = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifEmpty { ExportNames.PICTURE }
            exportPngLauncher.launch("$file.png")
        }
    }

    // Gallery picker for per-app custom icons. The launcher must be registered
    // up front; the sheet that wants the result parks its callback here.
    private var photoPickCallback: ((android.net.Uri?) -> Unit)? = null
    private val pickPhotoLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            photoPickCallback?.invoke(uri)
            photoPickCallback = null
        }

    // The system file picker reaches every storage provider and file manager,
    // where the photo picker shows only the media library.
    private val pickPhotoFileLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            photoPickCallback?.invoke(uri)
            photoPickCallback = null
        }

    private fun pickPhoto(fromFiles: Boolean, onPicked: (android.net.Uri?) -> Unit) {
        photoPickCallback = onPicked
        runLogged("open photo picker") {
            if (fromFiles) {
                pickPhotoFileLauncher.launch(arrayOf("image/*"))
            } else {
                pickPhotoLauncher.launch(
                    androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        }.onFailure { PillToast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show() }
    }

    // Nebula: edit mode's Wallpapers, which Settings opens too.
    private val wallpapers = com.jwlei.nebula.ui.WallpaperSources(this) { viewModel }

    private val saveApkLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        val pending = pendingApk
        pendingApk = null
        if (uri == null || pending == null) return@registerForActivityResult
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runLogged("save APK") {
                    contentResolver.openForExport(uri).use { output ->
                        java.io.File(pending.sourceDir).inputStream().use { it.copyTo(output) }
                    }
                }
            }
            val message = when {
                result.isFailure -> R.string.apk_save_failed
                // Split apps: base.apk alone is partial - say so honestly.
                pending.split -> R.string.apk_saved_base
                else -> R.string.apk_saved
            }
            PillToast.makeText(this@LauncherActivity, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Desktop previews overlay (DESKTOP_PREVIEWS action). Lazy: costs nothing
    // until the action first runs; views exist only while shown.
    private val desktopPreviews by lazy {
        val animationMs = { baseMs: Long -> Animations.duration(viewModel.state.value.prefs, baseMs) }
        // Nebula: every page bound for a moment, so each gets a picture;
        // then the pager keeps one neighbour again and the page in view
        // takes its widgets back (infinite scroll binds copies).
        val bindAllPages = bind@{ then: () -> Unit ->
            val pager = binding.workspacePager
            val list = pager.getChildAt(0) as? androidx.recyclerview.widget.RecyclerView ?: return@bind
            pager.offscreenPageLimit = workspaceAdapter.realPageCount.coerceAtLeast(1)
            list.doOnNextLayout {
                list.post {
                    // Before `then`, which may have them all bound once more.
                    pager.offscreenPageLimit = 1
                    then()
                    workspaceAdapter.claimWidgetsInView()
                }
            }
        }
        val pages = DesktopPreviewsOverlay.Pager(bindAllPages, { workspaceAdapter.hasWidgets(it) }) {
            viewModel.state.value.model
        }
        val onShowing = { showing: Boolean ->
            com.jwlei.nebula.ui.HomeBehindSearch.hide(binding, showing || search.isOpen)
        }
        DesktopPreviewsOverlay(this, binding.root, animationMs, pages, onShowing, object : DesktopPreviewsOverlay.Host {
            override fun pageCount(): Int = workspaceAdapter.realPageCount
            override fun currentPage(): Int = viewModel.state.value.currentPage
            override fun defaultPage(): Int = viewModel.state.value.model.defaultPage
            override fun pageViewFor(page: Int): View? = attachedPageView(page)
            override fun accentColor(): Int =
                AccentTheme.color(this@LauncherActivity, viewModel.state.value.prefs)
            override var previewsInRow: Boolean
                get() = HomeScreens.of(viewModel.state.value.prefs).previewsOpenInRow
                set(inRow) = viewModel.editHomeScreens { HomeScreens.withPreviewsInRow(it, inRow) }
            override fun jumpToPage(page: Int) {
                binding.workspacePager.turnTo(
                    workspaceAdapter.centerPosition(page), Animations.scrollPages(viewModel.state.value.prefs)
                )
            }
            // Lock home refuses here as it does in edit mode.
            override fun addPage() {
                if (refusedHome { addPage() }) return
                if (pageMoveTaps.underWay) return
                viewModel.addPage()
                refreshPreviewsSoon()
            }
            override fun removePage(page: Int) {
                if (refusedHome { removePage(page) }) return
                val count = workspaceAdapter.realPageCount
                if (pageMoveTaps.underWay || !pageRemoval.tryStart(count)) return
                // Nebula: the page in view stays in view, as in edit mode.
                val inView = currentPage()
                val follow = { followRemovedPages(count - 1, PageNumbers.afterRemoval(inView, page)) }
                if (viewModel.workspaceItems(page).isEmpty()) {
                    viewModel.removePage(page, onRemoved = follow)
                } else {
                    removePageWithUndo(page, backTo = inView, onUndo = ::refreshPreviewsSoon, onRemoved = follow)
                }
                refreshPreviewsSoon()
            }
            override val locked get() = viewModel.state.value.prefs.home.desktopLocked
            override val hidesLocked
                get() = viewModel.state.value.prefs.menu.lockedLook == com.jwlei.nebula.ui.LockedLook.HIDDEN
            override val refusesDrag = { refusedHome() }
            override val home = DesktopPreviewsOverlay.Home(
                { listOf(binding.dockBar, binding.desktopSearchBar, binding.desktopSearchWidget) },
                windowBlur.source(), ::popupSurface, privateSpaceCard.host::showMenu
            )
            override fun movePage(from: Int, to: Int, dragged: Boolean) {
                if (refusedHome { movePage(from, to, dragged) }) return
                val count = workspaceAdapter.realPageCount
                if (pageRemoval.busy(count)) return
                pageMoveTaps.moveFor(from, to, count, dragged)?.let { (page, place) -> movePreviewedPage(page, place) }
            }
            override fun setDefaultPage(page: Int) {
                if (refusedHome { setDefaultPage(page) }) return
                if (page == defaultPage() || pageMoveTaps.underWay) return
                viewModel.setDefaultPage(page)
                refreshPreviewsSoon()
            }
        })
    }

    // Page ops round-trip through DataStore; rebuild once the model lands.
    // Nebula: called right after the change was asked for, it waits for that
    // model rather than a set time, then for the pages to rebind.
    private fun refreshPreviewsSoon() {
        val before = viewModel.state.value.model
        desktopPreviews.behind = true
        lifecycleScope.launch {
            withTimeoutOrNull(FOLDER_SAVE_WAIT_MS) { viewModel.state.first { it.model !== before } }
            delay(PAGE_REBIND_WAIT_MS)
            if (desktopPreviews.isShowing) desktopPreviews.rebuild()
        }
    }

    // Nebula: a page moved in Desktop previews. The page in view stays in
    // view, whether it is the one that moved or one that made way for it.
    private fun movePreviewedPage(from: Int, to: Int) {
        val before = viewModel.state.value
        desktopPreviews.behind = true
        viewModel.movePage(from, to)
        lifecycleScope.launch {
            val saved = withTimeoutOrNull(FOLDER_SAVE_WAIT_MS) {
                viewModel.state.first { it.model !== before.model }
            }
            if (saved != null) landOnPage(PageNumbers.afterMove(before.currentPage, from, to))
            // The moved pages rebind on the next layout pass.
            delay(PAGE_REBIND_WAIT_MS)
            pageMoveTaps.done(moved = saved != null)
            if (desktopPreviews.isShowing) desktopPreviews.rebuild()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        com.jwlei.nebula.ui.OutsideIntent.unpack(intent)
        super.onCreate(savedInstanceState)
        // Nebula: the Background panels' looks, so Backdrop.wanted knows whether one blurs.
        com.jwlei.nebula.widget.BlurPanels.load(this)
        com.jwlei.nebula.ui.DialogDims.drawDims(theme)
        liveLaunchers.removeAll { it.get() == null }
        liveLaunchers += java.lang.ref.WeakReference(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        viewModel.onDisplayDensity(resources.displayMetrics.densityDpi)
        viewModel.onLanguage(resources.configuration.locales.toLanguageTags())
        appliedAccent = AccentTheme.accentKey(viewModel.state.value.prefs, this)
        AccentTheme.apply(this, viewModel.state.value.prefs)
        startPageFor = startPageRule(savedInstanceState)
        binding = ActivityLauncherBinding.inflate(layoutInflater)
        setContentView(binding.root)
        rememberConfiguration(resources.configuration)
        setUpEdgeToEdge()
        // A theme flip, or new system colors, recreates this activity with no
        // pref changing; by now its colors are the new ones.
        viewModel.refreshThemedIcons()

        widgets = WidgetController(this, binding, viewModel, host = this)

        // Without this, back falls through to the system's task-root handling,
        // which re-delivers a home intent - a full onNewIntent reset just to
        // close the drawer. A launcher always consumes back itself.
        onBackPressedDispatcher.addCallback(this) {
            when {
                // A long-press menu first: it is not focusable, so back
                // reaches here, and closing the drawer under it left the
                // menu floating over the home screen.
                // Nebula: before it, a drag in flight (backOnDrag).
                // Move item's spots next: Back puts the icon down where it was.
                backOnDrag() -> Unit
                // A widget's resize frame next: it sits on the page, under
                // whatever else is open.
                widgets.activeResizeFrame != null -> widgets.dismissResizeFrame()
                // Nebula: a docked widget's frame the same, then the
                // expanded dock folds (DockFold).
                backOnDock() -> Unit
                ::editMode.isInitialized && editMode.isOpen -> editMode.back()
                desktopPreviews.isShowing -> desktopPreviews.dismiss()
                // Nebula: a query typed in the window goes first, as in the
                // drawer (SearchBack).
                ::search.isInitialized && search.isOpen -> search.back()
                // Feed before drawer: the pane overlays the workspace, so back
                // must close it before it can ever reach the (hidden) drawer.
                ::feed.isInitialized && feed.isOpen -> feed.close()
                // A query typed in the drawer goes first: the full list
                // comes back, and the next Back closes the drawer.
                ::drawer.isInitialized && drawer.isExpanded -> SearchBack.back({ drawer.back() }) { drawer.hide() }
                else -> homePieces.back()
            }
        }

        setupWorkspace()
        setupDrawer()
        setupSearch()
        setupFeed()
        setupDock()
        drag = LiveDragController(binding, viewModel, host = this, drops = workspaceDrops)
        setupEditMode()
        observeState()
        maybeShowOnboarding()
        widgets.adoptRestoredIdsAndSweep()
        observeBadges()
        restoreDockPage()

        // Wallpaper-derived palettes go stale without any prefs emission, so
        // re-resolve and re-apply the styled chrome when the wallpaper changes.
        WallpaperManager.getInstance(this).addOnColorsChangedListener(
            wallpaperColorsListener, android.os.Handler(mainLooper)
        )

        // Registered for the activity's whole lifetime rather than between
        // onStart and onStop: the broadcast races onStop when the screen turns
        // off on the launcher itself, and a lock made from inside a launched
        // app has to reach this too.
        androidx.core.content.ContextCompat.registerReceiver(
            this, screenOffReceiver,
            android.content.IntentFilter(Intent.ACTION_SCREEN_OFF),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        com.jwlei.nebula.ui.NebulaLeft.tell(relockAsLeft)

        takeLaunchAction(savedInstanceState)
    }

    // Nebula: Back while an icon is dragged ends the drag, the icon going
    // back where it came from, as on leaving the home screen (onStop); else
    // it closes a long-press menu or Move item's spots (closeMenuOrMove).
    // False when there is none of them.
    private fun backOnDrag(): Boolean {
        if (!drag.isDragging) return closeMenuOrMove()
        drag.cancel()
        return true
    }

    // Started by another app's action. A re-create (a theme change) carries
    // the same intent, and doesn't run it again.
    private fun takeLaunchAction(savedInstanceState: Bundle?) {
        if (savedInstanceState != null || takeExternalAction(intent)) return
        com.jwlei.nebula.ui.FinePositionAsk.take(this, intent)?.let(finePositionAsk::ask)
    }

    // Short-and-wide window. Read from the live configuration rather than
    // cached, so a rotation handled in place is reflected immediately.
    private val isLandscape: Boolean
        get() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    override fun landscape(): Boolean = isLandscape

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // AppCompat re-applied the app language as the process default (#485).
        AppLanguage.keepPhoneDefault(this)
        val moved = newConfig.orientation != lastConfigOrientation ||
            newConfig.screenWidthDp != lastConfigWidthDp ||
            newConfig.screenHeightDp != lastConfigHeightDp
        rememberConfiguration(newConfig)
        if (!moved) return
        folderPopup.onScreenChanged()
        relayoutForConfiguration()
        viewModel.state.value.takeIf { it.loaded }?.let(::awaitsScreen)
    }

    private fun rememberConfiguration(config: Configuration) {
        lastConfigOrientation = config.orientation
        lastConfigWidthDp = config.screenWidthDp
        lastConfigHeightDp = config.screenHeightDp
    }

    // A rotation (or a multi-window resize) with the activity kept alive.
    // Everything below is either measured in pixels against the old window or
    // anchored to a view that has just moved, so it is torn down and rebuilt
    // rather than left pointing at the previous geometry.
    private fun relayoutForConfiguration() {
        // Overlays positioned against the old window. A PopupWindow does not
        // reposition itself, and a resize frame's span limits were worked out
        // in the old cells.
        homeMenuDialog?.dismiss()
        homeMenuDialog = null
        drag.activeItemPopup?.dismiss()
        drag.activeItemPopup = null
        activeFolderPopup?.dismissForAction(animate = false)
        activeFolderPopup = null
        widgets.dismissResizeFrame()
        dockResize.dismiss()
        finePositioning.dismiss()
        if (desktopPreviews.isShowing) desktopPreviews.dismiss(instant = true)
        // Edit mode's page zoom, sheet height and chip row were all worked
        // out for the old window; left open, the page sat off-centre under
        // a sheet covering half a landscape screen.
        if (::editMode.isInitialized && editMode.isOpen) editMode.exit()
        // A drag in flight holds cell arithmetic from the old grid; the
        // preview offsets it applied are cleared with it.
        // Nebula: and the drag itself ends, its icon back where it was, as
        // on Home: the rebind below takes the views it holds from under it.
        if (::drag.isInitialized) drag.cancel()
        workspaceDrops.cancelReorderPreview(animate = false)

        // Cached pixel geometry, and every guard that would otherwise skip
        // the re-apply because the prefs themselves did not change.
        dockHeightPx = 0
        dockSlotWidthPx = 0
        appliedDockChrome = null
        renderedDock = null
        appliedSystemChrome = null
        appliedBarIcons = null
        widgets.clearReportedSizes()

        val state = viewModel.state.value
        applySystemChrome(state.prefs)
        applyWindowInsets()
        renderDock(state)
        // Icons are placed from normalized coordinates read off the live
        // canvas, and widgets from cell sizes; both change with the window.
        workspaceAdapter.invalidateAll()
        if (::drawer.isInitialized) drawer.onWindowResized()
        if (::search.isInitialized) search.onWindowResized()
        // The wallpaper's scroll step is per-page across the new width.
        lastWallpaperPages = -1
        binding.workspacePager.post { syncWallpaperToPage() }
        backdropCapture.onTurned()
    }

    private fun observeBadges() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Nebula: nothing is read for a home screen that shows none.
                launch {
                    viewModel.state.map { it.prefs.takeIf { _ -> it.loaded } }
                        .map { it != null && (it.badge.badges || com.jwlei.nebula.ui.PopupMenus.of(it).notifies) }
                        .distinctUntilChanged().collect(NebulaNotificationListener::follow)
                }
                // Nebula: the first after each start came while the launcher
                // was away, as did what the listener then catches up with:
                // drawn at rest (BadgePops).
                var inView = false
                NebulaNotificationListener.badgeState.collect { badges ->
                    val previous = renderedBadges
                    val seen = previous.takeIf { inView && !badges.caughtUp }
                    inView = true
                    // Recorded even with badges off, so switching them on
                    // diffs against what is really on screen rather than
                    // against nothing.
                    renderedBadges = badges
                    // A StateFlow replays its value to every new collector,
                    // and this one is re-collected on every onStart: without
                    // this, every return to the home screen tore the whole
                    // workspace down and re-inflated it, during the
                    // return-home animation.
                    if (previous == badges) return@collect
                    val prefs = viewModel.state.value.prefs
                    if (!prefs.badge.badges) return@collect
                    val changed = BadgeDiff.changedKeys(previous?.counts.orEmpty(), badges.counts).toMutableSet()
                    // One chat read as another gets a message: the app's
                    // count is the same, its shortcuts' aren't (#388).
                    BadgeDiff.changedKeys(previous?.shortcutCounts.orEmpty(), badges.shortcutCounts)
                        .mapTo(changed) { it.appKey }
                    // A new notification can change a Dynamic badge's
                    // picture without changing its count.
                    if (BadgeStyle.effective(prefs) == BadgeStyle.DYNAMIC) {
                        changed += BadgeDiff.changedValues(previous?.faces.orEmpty(), badges.faces)
                        BadgeDiff.changedValues(previous?.shortcutFaces.orEmpty(), badges.shortcutFaces)
                            .mapTo(changed) { it.appKey }
                    }
                    if (changed.isEmpty()) return@collect
                    com.jwlei.nebula.ui.BadgePops.mark(this@LauncherActivity, prefs, seen, badges)
                    applyBadgeChanges(changed)
                }
            }
        }
    }

    // Redraw only what these apps' badges are actually on. "changed" holds the
    // listener's "$userHash/$packageName" keys, which is also how withBadge
    // looks a count up.
    private fun applyBadgeChanges(changed: Set<String>) {
        val prefs = viewModel.state.value.prefs
        // A folder sums its members' counts, so a member changing is the
        // folder changing - but only while folder badges are on.
        redrawApps(ChangedApps(icons = false, onFolders = prefs.folders.folderBadges) { pkg, className, userSerial ->
            // Per-app badge filter: an item excluded there never shows one,
            // so its count moving changes nothing on screen.
            val mayShow =
                prefs.badge.badgeApps.isEmpty() || "$userSerial/$pkg/${className.orEmpty()}" in prefs.badge.badgeApps
            val user = viewModel.appCatalog().userForSerial(userSerial) ?: Process.myUserHandle()
            mayShow && "${user.hashCode()}/$pkg" in changed
        })
    }

    // Nebula: the icon changes drawn so far.
    private var drawnIcons = com.jwlei.nebula.ui.IconChanges()

    // Nebula: an app updated, or edited: its icon alone, wherever it is. What
    // changes them all goes by the state's iconGeneration.
    private fun redrawChangedIcons(state: LauncherUiState) {
        val packages = state.iconChanges.since(drawnIcons)
        drawnIcons = state.iconChanges
        if (packages.isEmpty()) return
        redrawApps(ChangedApps(icons = true, onFolders = true) { pkg, _, _ -> pkg in packages })
        // Its widgets as before: one that couldn't be shown while the app was
        // being replaced is tried again.
        workspaceAdapter.invalidatePagesWith { item ->
            com.jwlei.nebula.data.WidgetStacks.of(item).any { it.provider?.substringBefore('/') in packages }
        }
    }

    // Nebula: a new app's dot comes with it and goes as it is first opened.
    private fun redrawNewDots(before: Set<String>, now: Set<String>) {
        val changed = (before - now) + (now - before)
        if (changed.isEmpty()) return
        redrawApps(ChangedApps(icons = false, onFolders = false) { pkg, className, userSerial ->
            "$userSerial/$pkg/${className.orEmpty()}" in changed
        })
    }

    // Nebula: all that shows one of these apps, and nothing else.
    private fun redrawApps(changed: ChangedApps) {
        fun affected(item: LauncherItem): Boolean =
            if (item.itemType == ItemType.FOLDER) {
                changed.onFolderWith(viewModel.folderLeaves(item.id))
            } else {
                changed.has(item)
            }

        // A folder in a folder's card or a widget may be one of the drawer's.
        fun affectedInside(item: LauncherItem): Boolean = item.itemType == ItemType.FOLDER || affected(item)

        homePieces.refreshIcons(changed)
        folderWidgets.refreshIcons(::affectedInside)
        // Redrawn in place: the icon's view stays, with a press on it.
        val pages = binding.workspacePager.getChildAt(0) as? androidx.recyclerview.widget.RecyclerView
        if (pages != null) {
            workspaceAdapter.redrawItemsWith(pages, ::affected, ::redrawItemView)
        } else {
            workspaceAdapter.invalidatePagesWith(::affected)
        }
        val dockHits = viewModel.dockItems().filter { onShownDockPage(it) && affected(it) }
        if (dockHits.isNotEmpty() && !redrawDockItems(dockHits)) {
            renderDock(viewModel.state.value, force = true)
        }
        drawer.redrawApps(changed)
        activeFolderAdapter?.refreshIcons(::affectedInside)
    }

    // Phase 8 first-run gate. GRANDFATHERING: existing users must never see
    // the wizard - an install that already has layout items or has been
    // through the old home prompt predates onboarding, so onboarding_done is
    // written silently and control falls through to the normal home-role
    // prompt. Items the wizard planted itself as it opened don't count. Until
    // the wizard finishes or is skipped (both write the flag), this re-checks
    // on every launcher create, and on Home (reopenFirstRun), so pressing
    // Home mid-wizard isn't a trap: it opens again on the step it was left on.
    private fun maybeShowOnboarding() {
        if (startedAsHome()) {
            // The first run that just made this the home app finishes from
            // here, rather than this opening a second; the launcher it was
            // opened over goes once its writes are in.
            val handover = com.jwlei.nebula.onboarding.OnboardingHomeHandover
            if (handover.finishForHome(this, ::closeOtherLaunchers)) return
            closeOtherLaunchers()
        }
        lifecycleScope.launch {
            if (!viewModel.onboardingDone()) {
                val hasItems = viewModel.hasModelItems()
                val predates = hasItems && !viewModel.defaultLayoutSeeded()
                if (predates || viewModel.homePromptShown()) {
                    viewModel.markOnboardingDone()
                } else {
                    // A run left unfinished opening again: for a report that
                    // the Welcome page came back (#583).
                    if (hasItems) Diagnostics.note("first run", "Opened again over a home screen in use")
                    openFirstRun()
                    return@launch
                }
            }
            // Nebula: after the update that renamed its classes, what is left to set up again.
            if (updateGuide.openIfDue()) return@launch
            maybePromptDefaultHome()
        }
    }

    private val updateGuide by lazy { com.jwlei.nebula.onboarding.UpdateGuideEntry(this, viewModel) }

    // Nebula: whether this screen opened the first run, which a Home press
    // then closes: until it has finished, the press opens it again on the
    // step it was left on (OnboardingResume), not a home screen half set up.
    private var firstRunOpened = false

    private suspend fun openFirstRun() {
        firstRunOpened = true
        val step = viewModel.onboardingStep()
        val run = Intent(this, com.jwlei.nebula.onboarding.OnboardingActivity::class.java)
        if (step != null) run.putExtra(com.jwlei.nebula.onboarding.OnboardingResume.EXTRA_STEP, step)
        startActivity(run)
    }

    private fun reopenFirstRun() {
        if (!firstRunOpened) return
        lifecycleScope.launch {
            if (viewModel.onboardingDone()) firstRunOpened = false else openFirstRun()
        }
    }

    private fun startedAsHome(): Boolean = intent?.hasCategory(Intent.CATEGORY_HOME) == true

    // Opened from another launcher's icon, this runs in an ordinary task;
    // once it becomes the home app, the system starts the home screen in a
    // task of its own, and the first copy stayed alive behind it, with its
    // own view model, for as long as the process lived. The home copy closes
    // it as it starts.
    private fun closeOtherLaunchers() {
        liveLaunchers.mapNotNull { it.get() }
            .filter { it !== this && !it.isFinishing && !it.startedAsHome() }
            .forEach { it.finishAndRemoveTask() }
    }

    private fun maybePromptDefaultHome() {
        if (!HomeRole.isNeeded(this)) return
        val request = HomeRole.requestIntent(this) ?: return
        lifecycleScope.launch {
            // The onboarding wizard owns the ROLE_HOME ask until it completes;
            // finishing or skipping it writes homePromptShown too, so this
            // prompt can never double-ask afterwards.
            if (!viewModel.onboardingDone()) return@launch
            if (viewModel.homePromptShown()) return@launch
            viewModel.markHomePromptShown()
            requestHomeRoleLauncher.launch(request)
        }
    }

    // The colors last acted on. A live wallpaper can report its colors over
    // and over unchanged, and each report rebound every page, in the
    // background too (#500); all that follows reads only these colors.
    private var handledWallpaperColors: android.app.WallpaperColors? = null

    // Nebula: a live wallpaper's own changes of colour, which wait until the
    // home screen is out of sight (LiveColors).
    private val liveColors by lazy { com.jwlei.nebula.ui.backdrop.LiveColors(backdropCapture.playing) }
    private var liveColorsWait = false

    // Nebula: true when these colours wait. What stands on the wallpaper has
    // to be read on it meanwhile: the labels and the bars' icons turn dark or
    // light with it at once.
    private fun waitsUnseen(colors: android.app.WallpaperColors?, turned: Boolean): Boolean {
        val live = com.jwlei.nebula.ui.backdrop.LiveWallpaper.name(this)
        val playsOn = liveColors.playsOn(colors != null, live)
        val started = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        if (!started && !wearsHandled) {
            unseenColors = true
            binding.root.removeCallbacks(wearUnseen)
            binding.root.postDelayed(wearUnseen, UNSEEN_COLORS_MS)
            return true
        }
        liveColorsWait = playsOn && started
        if (liveColorsWait && turned) {
            applyBarIcons(viewModel.state.value.prefs)
            redrawOnWallpaper()
        }
        return liveColorsWait
    }

    // Nebula: the home screen went out of sight. With something still open on
    // it (a drawer kept behind the app it launched), it is come back to first.
    // Being made anew anyway, it only has to read them as it is.
    private fun wearLiveColors() {
        if (liveColorsWait && isChangingConfigurations) com.jwlei.nebula.ui.theme.Styles.onWallpaperChanged()
        if (!liveColorsWait || isChangingConfigurations || !homeIsClear()) return
        wearHandledColors()
    }

    private fun wearHandledColors() {
        val colors = handledWallpaperColors
        handledWallpaperColors = null
        wearsHandled = true
        wallpaperColorsListener.onColorsChanged(colors, WallpaperManager.FLAG_SYSTEM)
        wearsHandled = false
    }

    // Nebula: colours reported while the home screen is out of sight are worn
    // there, once a run of them has settled: each built every page again, or
    // the whole screen. Back before that, they are worn as it starts.
    private var wearsHandled = false
    private var unseenColors = false
    private val wearUnseen = Runnable(::wearUnseenColors)

    private fun wearUnseenColors() {
        if (!unseenColors) return
        unseenColors = false
        binding.root.removeCallbacks(wearUnseen)
        // Made anew as it goes, it only has to read them as they are.
        if (isDestroyed) com.jwlei.nebula.ui.theme.Styles.onWallpaperChanged() else wearHandledColors()
    }

    private val wallpaperColorsListener =
        WallpaperManager.OnColorsChangedListener { colors, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0) {
                if (colors != null && colors == handledWallpaperColors) return@OnColorsChangedListener
                handledWallpaperColors = colors
                com.jwlei.nebula.ui.WallpaperStatusIcons.announce(colors)
                val turned = com.jwlei.nebula.ui.LabelShadow.readAgain(this)
                if (waitsUnseen(colors, turned)) return@OnColorsChangedListener
                com.jwlei.nebula.ui.theme.Styles.onWallpaperChanged()
                // A Wallpaper palette's accent moved with it: the theme's
                // accent is laid on at creation, so only a recreate wears it.
                val accent = AccentTheme.accentKey(viewModel.state.value.prefs, this)
                if (accent != appliedAccent) {
                    appliedAccent = accent
                    recreate()
                    return@OnColorsChangedListener
                }
                // A Wallpaper palette's themed icons: nothing recreates the
                // activity for that one.
                viewModel.refreshThemedIcons()
                // Based-on-wallpaper status icons; the guard skips it when
                // their colour stays.
                applySystemChrome(viewModel.state.value.prefs)
                com.jwlei.nebula.widget.WidgetTheme.sync(this, viewModel.state.value.prefs)
                folderWidgets.onWallpaperColours()
                appliedDockChrome = null
                // Palette-derived colors moved under everything the dock
                // draws, and none of that is in its signature.
                renderedDock = null
                applyDockChrome(viewModel.state.value.prefs)
                // Nebula: no state need follow this, so the dock's labels and
                // the page dots take the new ink here.
                val state = viewModel.state.value
                if (state.iconsReady) {
                    renderDock(state)
                    configurePageIndicator(state.prefs)
                }
                if (::drawer.isInitialized) drawer.invalidateStyle()
                if (::search.isInitialized) search.invalidateStyle()
                homePieces.invalidateStyle()
                if (::feed.isInitialized) feed.invalidateStyle()
                workspaceAdapter.invalidateAll()
            }
        }

    // Its own color, or the labels' as the swipe arrow has, dark on a pale
    // wallpaper as they are.
    private fun configurePageIndicator(prefs: LauncherPrefs) {
        // Nebula: as every change to the pages comes by here, the home page's
        // dot follows them.
        binding.pageIndicator.home = com.jwlei.nebula.ui.PageIndicatorView.HomePage(
            defaultPage(), com.jwlei.nebula.data.DrawerExtras.of(prefs).indicatorHome
        )
        com.jwlei.nebula.data.BlankIcon.Marks.show(
            com.jwlei.nebula.data.DrawerExtras.of(prefs).showBlankIcons, binding.root
        )
        binding.pageIndicator.configure(
            prefs.home.pageIndicatorStyle,
            workspaceAdapter.realPageCount,
            prefs.home.pageIndicatorAutoHide,
            com.jwlei.nebula.ui.WallpaperLabels.ink(
                this, prefs, prefs.home.pageIndicatorColor.ifEmpty { prefs.labels.labelColor }
            ),
            Animations.factor(prefs)
        )
    }

    override fun onDestroy() {
        liveLaunchers.removeAll { it.get() == null || it.get() === this }
        // Nebula: their windows would outlive the activity. A folder's card
        // stores the name typed in its title as it closes, so a rebuild (dark
        // mode, text size, language) closes it before the activity is gone.
        activeFolderPopup?.dismissForAction(animate = false)
        activeFolderPopup = null
        finePositioning.dismiss()
        // A recreate (a theme flip, an accent change) can come with the feed
        // showing; its media and calendar listeners are registered with the
        // system and would keep this activity alive for good.
        if (::feed.isInitialized) feed.release()
        WallpaperManager.getInstance(this).removeOnColorsChangedListener(wallpaperColorsListener)
        runCatching { unregisterReceiver(screenOffReceiver) }
        com.jwlei.nebula.ui.NebulaLeft.forget(relockAsLeft)
        // It takes itself off once the dock has settled; a destroy can come
        // first, and the window it is on may be handed to the next instance.
        if (::binding.isInitialized) binding.root.viewTreeObserver.removeOnPreDrawListener(dockChromeWatch)
        super.onDestroy()
        wearUnseenColors()
    }

    // Refreshes dynamic calendar icons when the day rolls over while the
    // launcher is visible; a no-op for packs without calendar icons.
    private val dateChangeReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: Intent) = redrawForNewDay()
    }

    // The day the calendar icons were drawn for. The receiver only listens
    // while the launcher is started, and midnight usually passes with the
    // screen off, so onStart catches up when this has fallen behind.
    private var iconsDrawnFor: java.time.LocalDate = java.time.LocalDate.now()

    private fun redrawForNewDay() {
        iconsDrawnFor = java.time.LocalDate.now()
        // Only date icons change with the day. Without any, there is
        // nothing to redraw: this rebound every page on the morning's first
        // return home.
        if (!viewModel.appCatalog().onDayChanged()) return
        workspaceAdapter.invalidateAll()
        // onDayChanged evicts the calendar icons without touching the
        // prefs, the model or the icon generation, so the dock's
        // signature is unmoved and it has to be told.
        renderDock(viewModel.state.value, force = true)
        itemIcons.forgetDrawerFolderIcons()
        drawer.notifyContentChanged()
    }

    // A lock taken off with Relock automatically on goes on again (#539).
    private val relockAsLeft = { com.jwlei.nebula.ui.relockIfPending(viewModel) }

    // Screen off: close everything over the home screen, so unlocking lands on
    // the home screen rather than on whatever was open when the screen went
    // dark, as Launcher3 does. The page stays where it was (#317), unless
    // Return to default page is on.
    private val screenOffReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: Intent) {
            appReturn = null
            homeMotion.forget()
            privateSpaceCard.cancelPending()
            com.jwlei.nebula.ui.AppLock.relock()
            com.jwlei.nebula.ui.relockIfPending(viewModel)
            val keepPage = !viewModel.state.value.prefs.gestures.homeReturnToDefaultPage
            // Nebula: a folder left open behind an app stays, as the drawer does.
            val keepFolder = keepsFolder(fromAnotherApp = true)
            val underFolder = folderKeepsDrawer(keepFolder)
            resetToHome(
                animate = false, keepDrawer = drawerBehindLaunch.isKept || underFolder,
                keepPage = keepPage || keepFolder, keepFolder = keepFolder
            )
            // Nebula: under a folder it stays at the folder's place.
            if (drawerBehindLaunch.isKept && !underFolder && ::drawer.isInitialized) drawer.resetPosition()
        }
    }

    override fun onRestart() {
        super.onRestart()
        if (::binding.isInitialized) {
            restartHoldUntil = SystemClock.uptimeMillis() + RESTART_HOLD_MS
            val observer = binding.root.viewTreeObserver
            observer.removeOnPreDrawListener(restartHold)
            observer.addOnPreDrawListener(restartHold)
        }
    }

    // Where the pager first lands. It starts on its first position, and its
    // pages only come once the layout is bound, so a fresh start (after a
    // reboot, or with the process gone) opened on the leftmost page rather
    // than the default one (#541). A fresh start opens on the default page,
    // as Launcher3's does. Only recreated, its view model kept (a theme or
    // accent change): the page it was on. Restored after the process was
    // gone: as a home press from an app, the default page unless Return to
    // default page is off.
    private fun startPageRule(savedInstanceState: Bundle?): (LauncherUiState) -> Int {
        val savedPage = savedInstanceState?.getInt(STATE_PAGE, -1) ?: -1
        return when {
            lastNonConfigurationInstance != null -> { state -> state.currentPage }
            savedPage >= 0 -> { state ->
                if (state.prefs.gestures.homeReturnToDefaultPage) state.model.defaultPage else savedPage
            }
            else -> { state -> state.model.defaultPage }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_PAGE, viewModel.state.value.currentPage)
    }

    override fun onStart() {
        super.onStart()
        // Before the widgets start: AppCompat's onStart made the app
        // language the process default (#485; Android 9 has no post-start).
        AppLanguage.keepPhoneDefault(this)
        MainStallWatch.start()
        NebulaNotificationListener.homeShown(this, true)
        viewModel.onShown(true)
        startedSinceResume = true
        wearUnseenColors()
        widgets.startListening()
        val filter = android.content.IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        androidx.core.content.ContextCompat.registerReceiver(
            this, dateChangeReceiver, filter, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        if (java.time.LocalDate.now() != iconsDrawnFor) redrawForNewDay()
        // Nebula: a feed left open behind an app or the system's settings
        // catches up with what changed there, access granted among it.
        if (::feed.isInitialized) feed.setInFront(true)
        // A listener with access but no connection a while after start is
        // one the system dropped: no badge would ever come (#344).
        if (viewModel.state.value.prefs.badge.badges) {
            binding.root.postDelayed({
                NebulaNotificationListener.rebindIfDropped(applicationContext)
            }, LISTENER_REBIND_CHECK_MS)
        }
    }

    override fun onStop() {
        moveMode.cancel(silently = true)
        // The launched app covers the launcher now: its circle can go, and
        // the lifted icon comes back.
        launchPrelude.clear()
        homeMotion.stopped()
        // Nebula: and the drawer it was opened from closes, unseen.
        drawerAfterLaunch.covered()
        // Nebula: leaving the home screen ends a private apps unlock, whatever
        // it opened (AppLock). Here, not in the card or panel that may never
        // have been made, so a missing one leaves the apps locked.
        com.jwlei.nebula.ui.AppLock.relock()
        if (::drag.isInitialized) drag.cancel()
        // Nebula: nor does an icon's tap still waiting on a double tap open
        // its app once the home screen is gone.
        IconDoubleTap.cancelPending()
        com.jwlei.nebula.widget.WidgetTapHold.cancelPending()
        homePieces.home(animate = false, keepPage = !viewModel.state.value.prefs.gestures.homeReturnToDefaultPage)
        if (!viewModel.state.value.prefs.dock.dockRememberPosition) showMainDockPage(animate = false)
        widgets.stopListening()
        if (::feed.isInitialized) feed.setInFront(false)
        runCatching { unregisterReceiver(dateChangeReceiver) }
        MainStallWatch.stop()
        NebulaNotificationListener.homeShown(this, false)
        viewModel.onShown(false)
        super.onStop()
        wearLiveColors()
    }

    override fun onResume() {
        super.onResume()
        showOpenPadlocks()
        // An instant page change while stopped can leave the new page
        // transformed as an invisible neighbour. Wait for the new layout.
        if (::binding.isInitialized && ::workspaceAdapter.isInitialized) {
            val pager = binding.workspacePager
            pager.doOnPreDraw {
                workspaceAdapter.reclaimWidgetsOnResume()
                if (appliedScrollEffect != ScrollEffect.NONE) pager.requestTransform()
            }
        }
        // Cleared after onNewIntent, which runs first on the way back in.
        val cameBack = startedSinceResume
        val returning = appReturn.takeIf { cameBack }
        // A quick Back can resume us before onStop clears the lift, or the
        // circle or card over the home screen.
        if (!cameBack) launchPrelude.clear()
        appReturn = null
        startedSinceResume = false
        // The launcher is what the user is looking at again, so a drawer still
        // open is one they came back to, not one parked behind an app.
        drawerBehindLaunch.resumed(SystemClock.uptimeMillis())
        folderBehindLaunch.resumed(SystemClock.uptimeMillis())
        dockFoldLaunch.resumed(SystemClock.uptimeMillis())
        // Nebula: back with no stop between (a dialog, a quick Back).
        drawerAfterLaunch.resumed()
        reopenDockIfAutoClosed()
        refreshHomePaneTitle()
        // The bars' tints again, set or not: the wallpaper may have changed
        // with nothing announced while an app was in front, and the window
        // may not have kept what was set before it was shown (#502). Edit
        // mode's sheet sets the navigation bar's own.
        val editing = ::editMode.isInitialized && editMode.isOpen
        // Nebula: and what stands on the wallpaper by the same rule.
        val turned = com.jwlei.nebula.ui.LabelShadow.readAgain(this)
        if (::binding.isInitialized && !editing) applyBarIcons(viewModel.state.value.prefs, force = true)
        val surfacesMade = ::search.isInitialized && ::feed.isInitialized
        if (turned && surfacesMade) redrawOnWallpaper()
        if (surfacesMade && ::drag.isInitialized && ::drawer.isInitialized) showGestureHintIfDue()
        comeHome(returning, cameBack)
    }

    // Nebula: Returning home moves every icon, so the one the app was opened
    // from doesn't settle by itself; the system is still told its place. Else
    // that comes first, as it measures the icon.
    private fun comeHome(returning: AppReturn?, cameBack: Boolean) {
        val justUnlocked = unlockWatch.take()
        val arrives = homeMotion.arrives(cameBack, justUnlocked)
        if (returning != null && !arrives) animateAppReturn(returning)
        homeMotion.resumed(cameBack, arrives, justUnlocked) {
            returning?.landingIcon(binding, viewModel.state.value.model.items)
        }
    }

    // Nebula: the dock's labels, the page dots, the list and the pages' labels
    // in the wallpaper's new ink, which no state need follow.
    private fun redrawOnWallpaper() {
        val state = viewModel.state.value
        if (!state.iconsReady) return
        renderDock(state, force = true)
        configurePageIndicator(state.prefs)
        homePieces.invalidateStyle()
        folderWidgets.onWallpaperColours()
        workspaceAdapter.invalidateAll()
    }

    // Nebula: now and then a one-time tip for a swipe (GestureHints): on the
    // grid with nothing over it, never before onboarding is done, nor with the
    // "Finish updating" guide open or about to: that return isn't counted.
    private fun showGestureHintIfDue() {
        val prefs = viewModel.state.value.prefs
        if (HomeScreens.mode(prefs) != LauncherMode.GRID) return
        lifecycleScope.launch {
            if (!viewModel.onboardingDone() || updateGuide.holdsTips() || !homeIsClear()) return@launch
            val feedOn = com.jwlei.nebula.ui.settings.FeedSwipe.opensFeed(prefs, workspaceAdapter.realPageCount)
            gestureHints.onHomeShown(
                com.jwlei.nebula.ui.GestureHints.offered(viewModel.gestureBindings(), feedOn)
            )
        }
    }

    private fun animateAppReturn(returning: AppReturn) {
        val prefs = viewModel.state.value.prefs
        if (!com.jwlei.nebula.ui.OpenFromIcon.plays(prefs)) return
        if (drawer.isVisible || search.isOpen || feed.isOpen) return
        launchPrelude.settleIcon(Animations.factor(prefs)) {
            returning.landingIcon(binding, viewModel.state.value.model.items)
        }
    }

    override fun onPause() {
        // Nebula: for the Folders preview in Settings.
        com.jwlei.nebula.ui.FolderGridRoom.noteDock(binding.root, dockTopOnScreen())
        // Home pressed while a circle was still filling, say: that launch is
        // off. One already asked for carries on.
        launchPrelude.cancelPending()
        homeMotion.paused()
        super.onPause()
    }

    override fun onPostResume() {
        super.onPostResume()
        Log.i("Nebula Launcher", "startup_ms=${SystemClock.elapsedRealtime() - launchStartMs}")
    }

    // First of all: a drawer tab or home page swipe still settling holds the
    // touch until it lands, then plays it back through here
    // (DrawerController.holdTouch, PageSettleHold).
    // Then the page swipe guards, ahead of every route: they have to see each
    // stream's lift. True while the touch is held.
    private fun holdOrGuardTouch(ev: MotionEvent): Boolean {
        val held = (::drawer.isInitialized && drawer.holdTouch(ev, ::dispatchTouchEvent)) ||
            (::binding.isInitialized && pageSettleHold.onTouch(ev, ::pressesHomePages))
        if (held) return true
        if (::binding.isInitialized) {
            pageSwipeGuard.onTouch(ev, openingDrawer = drawerPullArmed)
            if (::drawer.isInitialized) drawer.onPageTouch(ev)
        }
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) onPress()
        return false
    }

    private fun homePagesInFront(): Boolean =
        ::drawer.isInitialized && !drawer.isVisible && !search.isOpen && !feed.isOpen &&
            !editMode.isOpen && !desktopPreviews.isShowing && !moveMode.isActive && !drag.isActive

    // Nebula: what takes its own holds beside the page's cells, from the dock
    // down to the screen's edge.
    private fun barsOverPage(): List<com.jwlei.nebula.ui.OverhangHit.Box> {
        val bars = listOf(binding.desktopSearchBar, binding.desktopSearchWidget, binding.pageIndicator)
            .filter { it.isShown }.map(com.jwlei.nebula.ui.OverhangHit.Box::of)
        val dock = binding.dockBar.takeIf { it.isShown }?.let(com.jwlei.nebula.ui.OverhangHit.Box::of)
        return bars + listOfNotNull(dock?.copy(left = 0, right = Int.MAX_VALUE, bottom = Int.MAX_VALUE))
    }

    // Nebula: the press is the menu's from here, or the drag's: what was under
    // it (the pager, a swipe about to be read) lets go, as with a drag.
    private fun holdOverhang(item: LauncherItem, view: View) {
        val now = SystemClock.uptimeMillis()
        val cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        cancelTouchesBelow(cancel)
        cancel.recycle()
        view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        onWidgetLongPress(widgets.viewOf(item) ?: view, item)
    }

    // Not one on the dock, which stands still as the pages turn.
    private fun pressesHomePages(ev: MotionEvent): Boolean {
        val pager = binding.workspacePager
        val dock = binding.dockBar
        val onDock = dock.isShown && ev.y >= dock.top
        return homePagesInFront() && !onDock && ev.y >= pager.top && ev.y < pager.bottom
    }

    // Every press, before it finds its view.
    private fun onPress() {
        if (::binding.isInitialized) {
            launchPrelude.finishReturn()
            homeMotion.touched()
        }
        MainStallWatch.touched()
        // A press on the home screen: a home press after it is the user's
        // own, not the close of an unlock prompt that just went (#135).
        privateSpaceCard.prompt.onHomeTouched()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (::drag.isInitialized) drag.lastPress.note(ev)
        // A press's icon claims its swipes left and right anew (claimHomeSwipe).
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) iconSideways = emptySet()
        if (holdOrGuardTouch(ev)) return true
        if (::binding.isInitialized) overhangHold.onTouch(ev)
        // Move item's layer owns the swipe, including at a page edge
        // where a home gesture or the feed could otherwise take it.
        if (::binding.isInitialized && moveMode.isActive) return super.dispatchTouchEvent(ev)
        if (::pageDrag.isInitialized && pageDrag.isActive) {
            pageDrag.onTouch(ev)
            return true
        }
        if (::drag.isInitialized && drag.routeGesture(ev, window = null)) return true
        // An active drawer pull owns the stream until the finger lifts; it
        // runs before the visibility gate below, which the pull itself trips.
        if (drawerPullActive) return continueDrawerPull(ev)
        if (dockPageDrag.owns) return dockPageDrag.onOwned(ev)
        // Two fingers that took the stream from a widget keep it to the lift.
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) twoFingersOwnStream = false
        if (twoFingersOwnStream) return continueTwoFingerStream(ev)
        // Edit mode offers Resize too: a drag on that frame's edge is the frame's,
        // unless the press is on what edit mode puts over the page.
        val framedInEditMode = ::editMode.isInitialized && editMode.isOpen && !editMode.pressOnChrome(ev)
        if (framedInEditMode && widgets.trackResizeDrag(ev, keepOnPress = true)) return true
        // isVisible, not isExpanded: the sheet leaves EXPANDED the moment a
        // closing swipe starts, and the still-observing gesture detector
        // would read that swipe as the home swipe-down binding.
        if ((::drawer.isInitialized && drawer.isVisible && !drawer.isClosing) ||
            (::search.isInitialized && search.isOpen) ||
            // Edit mode: sheet drags and chip taps must not read as gestures.
            (::editMode.isInitialized && editMode.isOpen) ||
            // Desktop previews: its thumbnails take their own taps and
            // drags; a swipe there pulled the shade or opened the drawer
            // behind them, and a double tap ran the double-tap action.
            desktopPreviews.isShowing
        ) {
            return super.dispatchTouchEvent(ev)
        }
        // A drag on a widget resize frame's edge is the frame's alone, as a
        // live drag is the drag layer's: nothing below may read it. On the
        // first page the feed would take a rightward one for its pull, and
        // the drawer pull an upward one, each cancelling the frame a few
        // pixels in; a downward one would fire the swipe-down on the lift.
        // Nebula: and so is one on a docked widget's frame (DockResize).
        // Before it, a press off the expanded dock folds it and is used up.
        if (foldsDockFromOutside(ev)) return true
        if (widgets.trackResizeDrag(ev) || tracksDockResize(ev)) return true
        if (::feed.isInitialized) {
            when (val result = feed.onTouch(ev)) {
                // The feed owns the rest of this stream (edge-swipe drag).
                FeedController.TouchResult.CONSUMED -> return true
                FeedController.TouchResult.TAKE_OVER, FeedController.TouchResult.SWIPE_RIGHT ->
                    return takeFeedTouch(ev, result)
                FeedController.TouchResult.PASS -> Unit
            }
            // An open feed pane handles its own touches; home gestures and
            // dock swipes stay out of it like they do for drawer/search.
            if (feed.isOpen) return super.dispatchTouchEvent(ev)
        }
        if (heldBySwipe(ev)) return true
        if (indicatorTaps.onTouch(ev)) return true
        // A second finger on a widget handling the stream: the two-finger
        // home gestures take it (#523). One finger still scrolls the widget.
        if (ev.pointerCount >= 2) widgets.releaseWidgetScroll()?.let { return takeStreamFromWidget(ev, it) }
        // A widget scrolling its own content owns the vertical stream. The
        // detector observes without consuming, so otherwise a drag inside a
        // list widget also read as the home swipe-up/down binding and fired
        // the drawer or the shade the moment the finger lifted.
        if (widgets.trackWidgetScroll(ev)) {
            drawerPullArmed = false
            return super.dispatchTouchEvent(ev)
        }
        // Swipe-up bound to the drawer: once the drag reads as a swipe-up the
        // sheet comes in under the finger instead of on the lift.
        if (trackDrawerPull(ev)) {
            val cancel = MotionEvent.obtain(ev)
            cancel.action = MotionEvent.ACTION_CANCEL
            super.dispatchTouchEvent(cancel)
            gestureDetector.onTouchEvent(cancel)
            cancel.recycle()
            return true
        }
        // Gestures observe every event without consuming it, so drags, page
        // swipes and icon taps keep working underneath - until a swipe up or
        // down runs mid-stream: the views are cancelled and it takes the rest.
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            gestureDetector.moveSwipesAllowed = !inGestureStrip(ev)
            gestureDetector.moveSwipeDownAllowed = !inOneHandedZone(ev)
        }
        gestureDetector.onTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) claimForPieces(ev)
        if (gestureDetector.takeSwipedMidStream()) return takeStreamForSwipe(ev)
        return trackDockSwipe(ev) || super.dispatchTouchEvent(ev)
    }

    // Cancel the press underneath before driving the pane or running
    // the action, so a card cannot also take the lift.
    private fun takeFeedTouch(ev: MotionEvent, result: FeedController.TouchResult): Boolean {
        val swipe = if (result == FeedController.TouchResult.SWIPE_RIGHT) {
            // Nebula: the swipe to the left where the feed comes in from the right.
            val rtl = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
            FeedRightSwipe.binding(viewModel.state.value.prefs, rtl, workspaceAdapter.realPageCount)
                ?: return super.dispatchTouchEvent(ev)
        } else null
        cancelUnderneath(ev)
        if (swipe != null) {
            when (swipe.action) {
                in FeedRightSwipe.ON_HOME -> feed.close()
                GestureAction.OPEN_SEARCH, GestureAction.SEARCH_QUERY -> feed.setBehindSearch(true)
                else -> Unit
            }
            actions.run(swipe)
        }
        return true
    }

    private fun cancelUnderneath(ev: MotionEvent) {
        val cancel = MotionEvent.obtain(ev)
        cancel.action = MotionEvent.ACTION_CANCEL
        super.dispatchTouchEvent(cancel)
        cancel.recycle()
    }

    // Nebula: a press on a launcher mode's piece keeps the swipes it uses from
    // the home gestures: a list its scrolling, as far as it goes; a widget
    // stack those along its axis; a widget that scrolls those up and down.
    private fun claimForPieces(ev: MotionEvent) {
        val piece = homePieces.claims(ev.rawX, ev.rawY)
        val widget = widgets.swipeClaims(ev.rawX, ev.rawY)
        gestureDetector.suppressSwipe(
            piece.up || widget.up, piece.down || widget.down, piece.sideways || widget.sideways
        )
    }

    // The drawer pull's stream, from the move that started it to the lift.
    private fun continueDrawerPull(ev: MotionEvent): Boolean {
        drawerPullVelocity?.addMovement(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> drawer.pullTo(drawerPullDownY - ev.y)
            MotionEvent.ACTION_UP -> finishDrawerPull(cancelled = false)
            MotionEvent.ACTION_CANCEL -> finishDrawerPull(cancelled = true)
            else -> Unit
        }
        return true
    }

    // A home swipe or pinch ran mid-stream: the views under the finger are cancelled
    // and the rest of the stream is held from them (heldBySwipe).
    private fun takeStreamForSwipe(ev: MotionEvent): Boolean {
        swipeOwnsStream = true
        val cancel = MotionEvent.obtain(ev)
        cancel.action = MotionEvent.ACTION_CANCEL
        super.dispatchTouchEvent(cancel)
        gestureDetector.onTouchEvent(cancel)
        cancel.recycle()
        return true
    }

    // A second finger landed on a widget handling the stream: the widget is
    // cancelled and the rest of the stream goes to the gesture detector
    // alone. A detector the widget kept the stream from (since the press, or
    // since it claimed it) starts afresh at the second finger: reset by a
    // one-finger cancel, which no two-finger state left from an earlier
    // stream can read as a swipe's lift.
    private fun takeStreamFromWidget(ev: MotionEvent, detectorMissedStream: Boolean): Boolean {
        twoFingersOwnStream = true
        drawerPullArmed = false
        val cancel = MotionEvent.obtain(ev)
        cancel.action = MotionEvent.ACTION_CANCEL
        super.dispatchTouchEvent(cancel)
        cancel.recycle()
        if (detectorMissedStream) {
            val reset = MotionEvent.obtain(ev.downTime, ev.eventTime, MotionEvent.ACTION_CANCEL, ev.x, ev.y, 0)
            gestureDetector.onTouchEvent(reset)
            reset.recycle()
        }
        gestureDetector.onTouchEvent(ev)
        return true
    }

    private fun continueTwoFingerStream(ev: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            twoFingersOwnStream = false
        }
        return true
    }

    // Set while two fingers that took the stream from a widget own it.
    private var twoFingersOwnStream = false

    // Set while a home swipe that ran mid-stream owns the rest of it.
    private var swipeOwnsStream = false

    // The rest of a stream a home swipe ran in is the swipe's: true to drop
    // the event.
    private fun heldBySwipe(ev: MotionEvent): Boolean {
        val held = swipeOwnsStream && ev.actionMasked != MotionEvent.ACTION_DOWN
        if (!held || ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            swipeOwnsStream = false
        }
        return held
    }

    // A quick horizontal flick across the dock switches dock pages. Observed,
    // never consumed: slower or shorter motion stays a tap/long-press.
    private fun armDrawerPull(ev: MotionEvent) {
        drawerPullArmed = drawerPullAllowed(ev)
        if (drawerPullArmed) {
            drawerPullDownX = ev.x
            drawerPullDownY = ev.y
            drawerPullVelocity?.recycle()
            drawerPullVelocity = android.view.VelocityTracker.obtain().also { it.addMovement(ev) }
        }
    }

    // Arms on a down that could become a swipe-up while the drawer is the
    // swipe-up binding; returns true at the moment the drag qualifies, when
    // the caller cancels the views underneath and the pull takes the stream.
    private fun trackDrawerPull(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> armDrawerPull(ev)
            MotionEvent.ACTION_POINTER_DOWN -> drawerPullArmed = false
            MotionEvent.ACTION_MOVE -> if (drawerPullArmed) {
                drawerPullVelocity?.addMovement(ev)
                val dx = ev.x - drawerPullDownX
                val dy = ev.y - drawerPullDownY
                val slop = android.view.ViewConfiguration.get(this).scaledTouchSlop
                val bias = if (pageSwipeGuard.exploring) {
                    PageSwipeGuard.EXPLORATION_PULL_BIAS
                } else DRAWER_PULL_BIAS
                if (-dy > slop && -dy > kotlin.math.abs(dx) * bias) {
                    // The second press of a double tap. A bound double-tap
                    // swipe up owns it outright: the pull took it at the
                    // slop, long before the swipe's own distance, so that
                    // gesture could never fire. A bound double tap keeps it
                    // until the finger has gone a swipe's distance, past a
                    // tap's drift.
                    if (gestureDetector.inDoubleTap) {
                        val bindings = GestureDefaults.decode(viewModel.state.value.prefs.gestures.gestureBindings)
                        if (bindings[Gesture.DOUBLE_TAP_SWIPE_UP]?.action != GestureAction.NONE) {
                            drawerPullArmed = false
                            return false
                        }
                        if (bindings[Gesture.DOUBLE_TAP]?.action != GestureAction.NONE &&
                            -dy < gestureDetector.minSwipeDistance
                        ) {
                            return false
                        }
                    }
                    drawerPullArmed = false
                    // A long-press may have armed an item drag since the down.
                    if (drag.isArmed || drag.activeItemPopup != null) return false
                    drawerPullActive = true
                    drawer.beginPull(drawerPullDownX, drawerPullDownY)
                    drawer.pullTo(-dy)
                    // The Open App Drawer haptic: one tick as the swipe
                    // takes the drawer.
                    if (viewModel.state.value.prefs.drawer.drawerSwipeHaptic) {
                        com.jwlei.nebula.ui.Haptics.gesture(binding.root)
                    }
                    return true
                }
                val sideways = kotlin.math.abs(dx) * minOf(bias, 1f) > -dy
                if (dy > slop || (kotlin.math.abs(dx) > slop && sideways)) {
                    drawerPullArmed = false
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                drawerPullArmed = false
                drawerPullVelocity?.recycle()
                drawerPullVelocity = null
            }
            else -> Unit
        }
        return false
    }

    // An icon, folder or widget on the page in view, or a docked item, under
    // a press. Everything else - empty cells, the dock's background, the
    // strip between - is home screen, where a double tap counts.
    private fun pressOnItem(rawX: Float, rawY: Float): Boolean {
        val x = rawX.toInt()
        val y = rawY.toInt()
        binding.workspacePager.currentWorkspaceCanvas()?.let { canvas ->
            for (c in 0 until canvas.childCount) {
                val child = canvas.getChildAt(c)
                if (child is WidgetResizeFrame || !child.isShown || child.getTag(R.id.tag_item_id) == null) continue
                if (child.screenRect().contains(x, y)) return true
            }
        }
        if (binding.dockBar.isShown) {
            for (i in 0 until binding.dockBar.childCount) {
                // Nebula: not one above the fold of a folded dock.
                val slot = (binding.dockBar.getChildAt(i) as? ViewGroup)?.takeIf { it.isVisible } ?: continue
                for (c in 0 until slot.childCount) {
                    val child = slot.getChildAt(c)
                    if (child.getTag(R.id.tag_item_id) != null && child.screenRect().contains(x, y)) return true
                }
            }
        }
        return false
    }

    // A press in the bottom strip where the system always takes a swipe
    // (gesture navigation's home bar); never with button navigation.
    private fun inGestureStrip(ev: MotionEvent): Boolean {
        val inset = ViewCompat.getRootWindowInsets(binding.root)
            ?.getInsets(WindowInsetsCompat.Type.mandatorySystemGestures())?.bottom ?: 0
        return inset > 0 && ev.y >= binding.root.height - inset
    }

    // A press low enough to start Android's one-handed mode, a swipe down
    // to the bottom edge with gesture navigation. The system takes that swipe
    // only once it has gone some way, from a band taller than the home bar's
    // strip (AOSP's larger gesture height, 80dp), so a swipe down run
    // mid-move from there beat it and both ran (#476).
    private fun inOneHandedZone(ev: MotionEvent): Boolean {
        val strip = ViewCompat.getRootWindowInsets(binding.root)
            ?.getInsets(WindowInsetsCompat.Type.mandatorySystemGestures())?.bottom ?: 0
        if (strip <= 0) return false
        val zone = maxOf(strip, (ONE_HANDED_ZONE_DP * resources.displayMetrics.density).toInt())
        return ev.y >= binding.root.height - zone
    }

    // A press in the system's own gesture strip (gesture navigation's home
    // swipe) is the system's: the pull it started was cancelled a moment
    // later, and the sheet closing again swallowed the Home press that
    // followed. Nebula: nor on the A-Z list, which scrolls there, nor on a
    // widget that scrolls, or a stack that turns, up and down.
    private fun pullTakenAt(ev: MotionEvent): Boolean =
        inGestureStrip(ev) || homePieces.holdsDrawerPull || homePieces.claims(ev.rawX, ev.rawY).up ||
            widgets.swipeClaims(ev.rawX, ev.rawY).up

    private fun drawerPullAllowed(ev: MotionEvent): Boolean {
        if (!::drawer.isInitialized || (drawer.isVisible && !drawer.isClosing)) return false
        if (pullTakenAt(ev)) return false
        if (::feed.isInitialized && feed.isOpen) return false
        if (::search.isInitialized && search.isOpen) return false
        if (::editMode.isInitialized && editMode.isOpen) return false
        if (desktopPreviews.isShowing) return false
        if (drag.isArmed || drag.activeItemPopup != null) return false
        return GestureDefaults.swipeUpOpensDrawer(viewModel.state.value.prefs.gestures.gestureBindings)
    }

    private fun finishDrawerPull(cancelled: Boolean) {
        drawerPullActive = false
        val tracker = drawerPullVelocity
        var velocity = 0f
        if (tracker != null) {
            tracker.computeCurrentVelocity(1000)
            velocity = tracker.yVelocity
            tracker.recycle()
        }
        drawerPullVelocity = null
        drawer.endPull(velocity, cancelled)
        // Nebula: a pull is the swipe up its tip would tell of.
        if (!cancelled) gestureHints.used(Gesture.SWIPE_UP)
    }

    // Whether a swipe from (x, y) may pull the feed in like a pager page:
    // first page, no wrap-around, above the dock, nothing else armed.
    private fun feedPullAllowed(x: Float, y: Float): Boolean {
        val prefs = viewModel.state.value.prefs
        if (!prefs.feed.feedEnabled) return false
        if (prefs.home.infiniteScroll && workspaceAdapter.realPageCount > 1) return false
        if (workspaceAdapter.realPage(binding.workspacePager.currentItem) != 0) return false
        if (drag.isArmed || drag.activeItemPopup != null) return false
        if (homeCoveredAt(x, y)) return false
        if (::editMode.isInitialized && editMode.isOpen) return false
        val dockTop = if (binding.dockBar.visibility == View.VISIBLE) binding.dockBar.top else binding.root.height
        return y >= binding.workspacePager.top && y < dockTop && x >= 0f
    }

    // Nebula: under the desktop previews, a list's row that has a swipe, a
    // widget stack, or an open folder with a page to go to that the swipe
    // the feed comes in with brings.
    private fun homeCoveredAt(x: Float, y: Float): Boolean {
        val rtl = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        return desktopPreviews.isShowing || homePieces.claims(x, y).sideways || widgets.stackAt(x, y) ||
            widgets.folderTurnsAt(x, y, com.jwlei.nebula.ui.FeedSide.sign(rtl))
    }

    // Nebula: a press anywhere but on the expanded dock folds it, and the
    // whole stream is dropped so nothing under the finger opens as well
    // (DockFoldTouch). Not while something holds the dock open, nor with a
    // docked widget's resize frame up: the press is that thing's. Nor on a
    // bar over the page: its Undo took two taps, the first only folding.
    private fun foldsDockFromOutside(ev: MotionEvent): Boolean = when (ev.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            val folded = !dockResize.isUp && pressBesideDock(ev) && dockFoldTouch.pressOutside()
            dockFoldLaunch.pressed(folded, SystemClock.uptimeMillis())
            folded
        }
        else -> {
            if (ev.actionMasked == MotionEvent.ACTION_UP) dockFoldLaunch.lifted()
            dockFoldTouch.swallows(
                ends = ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL
            )
        }
    }

    // Nebula: a docked widget's resize frame has its touches first, and a
    // press beside the expanded dock that took it down has done its job: it
    // opened what was under the finger on the darkened page.
    private fun tracksDockResize(ev: MotionEvent): Boolean {
        val wasUp = dockResize.isUp
        if (dockResize.track(ev)) return true
        val tookDown = wasUp && !dockResize.isUp && ev.actionMasked == MotionEvent.ACTION_DOWN
        return tookDown && pressBesideDock(ev) && dockFoldTouch.usedOutside()
    }

    // Neither on the dock nor on a bar shown over the home screen.
    private fun pressBesideDock(ev: MotionEvent): Boolean =
        !pressOnDockBar(ev) &&
            !com.jwlei.nebula.ui.PillBar.isAt(binding.root, ev.rawX.toInt(), ev.rawY.toInt())

    private fun pressOnDockBar(ev: MotionEvent): Boolean =
        binding.dockBar.isShown && binding.dockBar.screenRect().contains(ev.rawX.toInt(), ev.rawY.toInt())

    // Nebula: a press on the dock may be the start of the swipe that expands
    // or folds it. The ways that swipe is the dock's are kept from the home
    // screen's own swipe and from the drawer's pull, which armed on this
    // press and would take the stream at the slop.
    private fun armDockFoldSwipe(ev: MotionEvent, free: Boolean) {
        if (!pressOnDockBar(ev)) {
            dockFoldTouch.pressElsewhere()
            return
        }
        val scrolls = widgets.swipeClaims(ev.rawX, ev.rawY)
        val claimed = setOfNotNull(
            com.jwlei.nebula.ui.DockFoldTouch.Way.UP.takeIf {
                scrolls.up || inBoundDoubleTap(Gesture.DOUBLE_TAP_SWIPE_UP)
            },
            com.jwlei.nebula.ui.DockFoldTouch.Way.DOWN.takeIf {
                scrolls.down || inBoundDoubleTap(Gesture.DOUBLE_TAP_SWIPE_DOWN)
            }
        )
        // As for the home swipes (HomeGestureDetector.moveSwipesAllowed).
        val systems = setOfNotNull(
            com.jwlei.nebula.ui.DockFoldTouch.Way.UP.takeIf { inGestureStrip(ev) },
            com.jwlei.nebula.ui.DockFoldTouch.Way.DOWN.takeIf { inOneHandedZone(ev) }
        )
        val ways = dockFoldTouch.pressOnDock(ev.rawX, ev.rawY, free, claimed, systems)
        val up = com.jwlei.nebula.ui.DockFoldTouch.Way.UP in ways
        if (up) drawerPullArmed = false
        gestureDetector.suppressSwipe(up = up, down = com.jwlei.nebula.ui.DockFoldTouch.Way.DOWN in ways)
    }

    // Nebula: the press is a double tap's second, and that swipe from it does
    // something. The dock would take the stream at the same distance.
    private fun inBoundDoubleTap(swipe: Gesture): Boolean = gestureDetector.inDoubleTap &&
        GestureDefaults.decode(viewModel.state.value.prefs.gestures.gestureBindings)[swipe]?.action !=
        GestureAction.NONE

    private fun onDockTouchDown(ev: MotionEvent) {
        val prefs = viewModel.state.value.prefs
        val paged = prefs.dock.dockEnabled && prefs.dock.dockPages > 1 && binding.dockBar.isShown
        val inDock = paged && ev.y >= binding.dockBar.top && ev.y <= binding.dockBar.bottom
        // A drag across a paged dock turns its page; the home swipe
        // left/right bindings fired on the same lift and opened their apps
        // instead. The detector saw this down first and cleared its claims,
        // so this one stands for the gesture.
        if (inDock) gestureDetector.suppressSwipe(up = false, down = false, sideways = true)
        val free = !drag.isArmed && !drag.isActive && drag.activeItemPopup == null
        // Nebula: a docked stack that turns sideways keeps a swipe that
        // starts on it, as a page's keeps it from the page turn.
        dockPageDrag.onDown(ev, canStart = inDock && free && !widgets.stackAt(ev.rawX, ev.rawY))
        // An open folder keeps only the ways it has more to bring.
        dockFolderTurns.down(
            left = widgets.folderTurnsAt(ev.rawX, ev.rawY, -1f), right = widgets.folderTurnsAt(ev.rawX, ev.rawY, 1f)
        )
        armDockFoldSwipe(ev, free)
    }

    // A sideways drag on a paged dock carries its page with the finger
    // (DockPageDrag). True from the move it takes the stream on: the views
    // under the finger and the gesture detector are cancelled, and the rest
    // of the stream goes to the drag (dispatchTouchEvent).
    private fun trackDockSwipe(ev: MotionEvent): Boolean {
        var took = false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> onDockTouchDown(ev)
            MotionEvent.ACTION_POINTER_DOWN -> dockFoldTouch.secondFinger()
            MotionEvent.ACTION_MOVE -> {
                val free = !drag.isArmed && drag.activeItemPopup == null
                // Nebula: a swipe up or down that expands or folds the dock
                // takes the rest of the stream, as a home swipe does.
                val min = gestureDetector.minSwipeDistance.toFloat()
                if (dockFoldTouch.moved(ev.rawX, ev.rawY, min, free)) return takeStreamForSwipe(ev)
                // An icon's own swipe left or right turns no page, nor does
                // one that turns an open folder.
                val claims = { dx: Float -> iconClaimsSideways(dx) || dockFolderTurns.claims(dx) }
                if (free && dockPageDrag.onMoveBeforeOwned(ev, claims)) {
                    val cancel = MotionEvent.obtain(ev)
                    cancel.action = MotionEvent.ACTION_CANCEL
                    super.dispatchTouchEvent(cancel)
                    gestureDetector.onTouchEvent(cancel)
                    cancel.recycle()
                    took = true
                }
            }
            MotionEvent.ACTION_UP -> {
                val free = !drag.isArmed && drag.activeItemPopup == null
                took = dockFoldTouch.lifted(ev.rawX, ev.rawY, gestureDetector.minSwipeDistance.toFloat(), free)
                // The icon under the finger is not tapped by it as well.
                if (took) cancelUnderneath(ev)
            }
            else -> Unit
        }
        return took
    }

    private val dockFolderTurns by lazy {
        com.jwlei.nebula.ui.WidgetTurnClaim(android.view.ViewConfiguration.get(this).scaledTouchSlop)
    }

    private val dockPageDragHost = object : com.jwlei.nebula.ui.DockPageDrag.Host {
        override val dockPage: Int get() = this@LauncherActivity.dockPage
        override val dockPages: Int get() = viewModel.state.value.prefs.dock.dockPages
        override val dockWraps: Boolean get() = viewModel.state.value.prefs.dock.dockInfiniteScroll
        override val settleMs: Long get() = Animations.duration(viewModel.state.value.prefs, DOCK_SLIDE_MS)
        override val touchSlop: Int get() = android.view.ViewConfiguration.get(this@LauncherActivity).scaledTouchSlop
        override val flingVelocity: Float
            get() = com.jwlei.nebula.ui.DockPageDrag.flingVelocity(
                android.view.ViewConfiguration.get(this@LauncherActivity), resources.displayMetrics.density
            )
        // A page is the background's width apart from the next (DockSlide).
        override val travel: Float
            get() = binding.dockBar.width.toFloat()

        override fun showDockPage(page: Int) {
            this@LauncherActivity.dockPage = page
            renderDock(viewModel.state.value, force = true)
        }

        override fun landed(page: Int) {
            if (viewModel.state.value.prefs.dock.dockRememberPosition) viewModel.persistDockPage(page)
            // Nebula: the page a turn lands on, read out for a screen reader.
            com.jwlei.nebula.ui.DockPageSpeech.announce(binding.dockBar, page, dockPages)
        }
    }

    private fun setupWorkspace() {
        workspaceAdapter = WorkspacePagerAdapter(this)
        binding.workspacePager.adapter = workspaceAdapter
        binding.pageIndicator.onPageClick = ::showPageFromIndicator
        ViewCompat.addAccessibilityAction(
            binding.workspacePager, getString(R.string.a11y_edit_home)
        ) { _, _ ->
            editMode.enter()
            true
        }
        // Build the neighbour page before the fling starts instead of during
        // it, and stop the default cross-fade on page rebinds.
        binding.workspacePager.offscreenPageLimit = 1
        // Nebula: a widget placed with Fine positioning may hang over the
        // page's top, behind the status bar, or its foot: neither the pager
        // nor its list cuts it there. Each page cuts its own sides
        // (WorkspacePagerAdapter), so it never shows on the page beside it.
        binding.workspacePager.clipChildren = false
        (binding.workspacePager.getChildAt(0) as? androidx.recyclerview.widget.RecyclerView)?.apply {
            clipChildren = false
            clipToPadding = false
            itemAnimator = null
            // The pager's list takes focus when the drawer's search field
            // lets it go (a drag out of search results, say), and with keys
            // typed it drew the system's focus highlight: a grey wash over
            // the whole home screen until the drawer next opened. The
            // settings root's reason (8dc7642).
            defaultFocusHighlightEnabled = false
            com.jwlei.nebula.ui.PageFlingSettle.attach(this) {
                Animations.enabled(viewModel.state.value.prefs)
            }
            // A scroll effect leaves every page out of view see-through, and
            // a page that has slid out of the list keeps that look in its
            // cache. Turned off (None, or Disable animations), the effect
            // resets only the pages laid out then, and with no transformer
            // left nothing reset the rest: a page came back invisible, its
            // widgets and icons still taking taps (#374).
            addOnChildAttachStateChangeListener(object :
                androidx.recyclerview.widget.RecyclerView.OnChildAttachStateChangeListener {
                override fun onChildViewAttachedToWindow(view: View) {
                    if (appliedScrollEffect == ScrollEffect.NONE) PageTransformers.resetTransforms(view)
                }

                // Nebula: a page that leaves mid-turn takes no layer into the
                // cache, where the turn's end doesn't reach it.
                override fun onChildViewDetachedFromWindow(view: View) = view.setLayerType(View.LAYER_TYPE_NONE, null)
            })
        }
        binding.workspacePager.registerOnPageChangeCallback(pageSettleHold)
        binding.workspacePager.registerOnPageChangeCallback(object : androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                if (::editMode.isInitialized && editMode.isOpen) editMode.onPageChanged()
                val pages = workspaceAdapter.realPageCount
                val addPage = workspaceAdapter.isAddPage(position)
                // Edit mode's add-page slot reports as the page past the
                // last: the model's current page stays a real one, and the
                // clock rule sees the slot as away from home.
                val page = workspaceAdapter.realPage(position).coerceAtMost(pages - 1)
                viewModel.setCurrentPage(page)
                // Leaving the page takes an open resize frame down with it.
                widgets.activeResizeFrame?.let { frame ->
                    val framePage = viewModel.state.value.model.items.firstOrNull { it.id == frame.itemId }?.page
                    if (addPage || framePage != page) widgets.dismissResizeFrame()
                }
                // A pane title, not an announcement: a screen reader says
                // it as the page changes, where an announcement was cut off
                // by its focus landing on the new page's first icon (#605).
                refreshHomePaneTitle(entering = false)
            }

            override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) {
                dispatchWorkspacePageScrolled(position, positionOffset)
                // Nebula: a page with a widget reaching past it has none.
                if (pageHardwareLayers) workspacePages()?.layerTurningPages()
            }

            override fun onPageScrollStateChanged(state: Int) {
                binding.pageIndicator.onScrollStateChanged(state)
                val idle = state == androidx.viewpager2.widget.ViewPager2.SCROLL_STATE_IDLE
                // The page effects scale, fade and rotate whole pages; a
                // hardware layer per page while they move draws each page
                // once and transforms the texture, instead of re-rasterising
                // every icon and widget on every frame. Dropped again at rest
                // so widgets and badges keep repainting normally. Nebula: not
                // where the items move inside their page: it would be drawn
                // anew into its layer on every frame.
                val turnsPages = appliedScrollEffect != ScrollEffect.NONE && appliedScrollEffect?.movesItems != true
                setPageHardwareLayers(!idle && turnsPages)
                if (idle) {
                    workspaceAdapter.onPagerIdle(binding.workspacePager)
                    removeEmptyPages()
                }
            }
        })
        PageTransformers.attachImmediateJumpSync(binding.workspacePager) { position ->
            dispatchWorkspacePageScrolled(position, 0f)
        }
    }

    private fun dispatchWorkspacePageScrolled(position: Int, positionOffset: Float) {
        val realPage = workspaceAdapter.realPage(position)
        updateWallpaperOffset(
            WallpaperScrollMode.scrollPosition(
                realPage,
                positionOffset,
                workspaceAdapter.realPageCount,
                workspaceAdapter.wrapsAfter(position),
            )
        )
        binding.pageIndicator.onPageScrolled(realPage, positionOffset)
        workspaceAdapter.claimWidgetsInView()
    }

    private var pageHardwareLayers = false

    private fun setPageHardwareLayers(on: Boolean) {
        if (on == pageHardwareLayers) return
        pageHardwareLayers = on
        val recycler = workspacePages() ?: return
        // Nebula: page by page (layerTurningPages).
        if (on) {
            recycler.layerTurningPages()
        } else {
            for (index in 0 until recycler.childCount) {
                recycler.getChildAt(index).setLayerType(View.LAYER_TYPE_NONE, null)
            }
        }
    }

    private fun workspacePages() = binding.workspacePager.getChildAt(0) as? androidx.recyclerview.widget.RecyclerView

    // Parallax for live and static wallpapers: report our scroll position as a
    // 0..1 offset so the wallpaper pans with the pages. Nebula: once more
    // when the mode changes, so Off puts the wallpaper back in the middle,
    // and once for a window not told yet (WallpaperScrollMode.sends).
    private fun updateWallpaperOffset(scrollPosition: Float, modeChanged: Boolean = false) {
        val mode = WallpaperScrollMode.fromPrefs(viewModel.state.value.prefs)
        val pages = workspaceAdapter.realPageCount
        if (!mode.sends(modeChanged, pages, lastWallpaperPages)) return
        val token = binding.root.windowToken ?: return
        lastWallpaperPages = pages
        val offset = mode.offset(scrollPosition, pages)
        val step = if (pages <= 1) 0f else 1f / (pages - 1)
        com.jwlei.nebula.ui.WallpaperOffsets.send(this, token, offset, step)
    }

    // An instant page jump behind another app can finish before our
    // wallpaper is visible again. No further scroll callback follows (#679).
    // Nebula: not before the layout is in: the pages still count one then,
    // which would centre a wallpaper that is about to scroll to its page.
    private fun syncWallpaperToPage() {
        if (!::workspaceAdapter.isInitialized || workspaceAdapter.itemCount == 0) return
        val pager = binding.workspacePager
        if (pager.scrollState == androidx.viewpager2.widget.ViewPager2.SCROLL_STATE_IDLE) {
            updateWallpaperOffset(workspaceAdapter.realPage(pager.currentItem).toFloat())
        }
    }

    private fun setupDrawer() {
        drawer = DrawerController(
            binding = binding,
            viewModel = viewModel,
            wallpaperBlur = windowBlur.source(),
            decorateIcon = { icon, app -> itemIcons.withBadge(icon, app.packageName, app.className, app.userSerial) },
            onAppClick = { view, app -> launchTapped(app, view) },
            onAppLongPress = ::longPressNewApp,
            onWebSearch = { query ->
                val engine = com.jwlei.nebula.search.WebEngine.of(viewModel.state.value.prefs)
                if (openUri(engine.searchUrl(query))) hideDrawer()
            },
            onChipSearch = { chip, query ->
                if (openUri(chip.url(query), chip.fallbackUrl(query))) hideDrawer()
            },
            // Pull to search leaves the drawer open under the window: Back
            // or a tap beside it comes back to the same tab and place (#619).
            // Deferred: `search` is initialized right after the drawer, and
            // this only runs on a user's pull.
            onPullSearch = { search.open() },
            buildFolderIcon = { group, members, onLate ->
                itemIcons.drawerFolderIcon(group, members, onLate = onLate)
            },
            decorateFolderIcon = itemIcons::withFolderBadge,
            onFolderClick = { view, group, members -> showDrawerFolderPopup(view, group, members) },
            onFolderLongPress = ::longPressDrawerFolder,
            onTabMenu = ::showDrawerTabMenu,
            onSelectTabApps = ::showDrawerGroupChecklist,
            customTabIcon = { group ->
                itemIcons.customFolderIcon(group.iconBase64, group.iconPack, group.iconName, group.iconRaw)
            },
            onSearchBarLongPress = ::showDrawerSearchBarMenu
        )
        drawer.dockItems = drawerDockItems()
        drawer.badgeCount = { itemIcons.badgeCount(it.packageName, it.className, it.userSerial) }
        drawer.showsNew = { itemIcons.isNew(it.packageName, it.className, it.userSerial) }
        drawer.appActions = { drawerAppActions(it) }
        drawer.allTabIcon = itemIcons::allTabIcon
        drawer.onNewTabMenu = ::showNewTabMenu
        // Covers every close path (back, close button, drag-dismiss); opening
        // is also triggered directly from openDrawer for immediacy.
        drawer.onFolderTouched = folderPopup::onFolderTouched
        drawer.onOpenStateChanged = { open ->
            // Nebula: closed some other way since the launch.
            if (!open) drawerAfterLaunch.forget()
            if (open) foldDockLeavingHome()
            refreshWindowTitle()
            zoomWallpaperForDrawer(open)
            drawerOverBars = open
            applyBarIcons(viewModel.state.value.prefs)
        }
        drawer.dragHidesStatusBar = ::hideStatusBarForDrag
        drawer.onIndexMenu = ::showIndexMenu
        drawer.onSurfaceChanged = { applyBarIcons(viewModel.state.value.prefs) }
    }

    // Search's private space row (PrivateSpaceSearchProvider): offered
    // while the phone has a private space, with the action's own tile.
    private fun privateSpaceSearchLabel(): String? =
        viewModel.privateSpace()?.let { getString(R.string.action_private_space) }

    private fun privateSpaceSearchIcon(): android.graphics.drawable.Drawable? =
        androidx.appcompat.content.res.AppCompatResources.getDrawable(this, R.drawable.ic_action_private_space)
            ?.let { viewModel.appCatalog().renderActionTile(it) }

    // The search row of the private space, or of Nebula's Private apps.
    private fun openSearchCard(row: com.jwlei.nebula.search.SearchResult.Folder) =
        if (row.lockedApps) openLockedApps(null) else privateSpaceCard.open(null)

    // A folder's icon in search's results, badged as the folder is at home
    // or in the drawer.
    private fun searchFolderIcon(
        hit: com.jwlei.nebula.search.FolderSearchProvider.Hit
    ): android.graphics.drawable.Drawable? {
        val folder = hit.itemId?.let { id -> viewModel.state.value.model.items.firstOrNull { it.id == id } }
        val placed = folder?.let(itemIcons::folderPreviewDrawable)?.let { icon ->
            itemIcons.withFolderBadge(icon, folder)
        }
        if (placed != null) return placed
        val group = hit.groupId?.let { id -> viewModel.drawerFolderGroups().firstOrNull { it.id == id } }
        return group?.let {
            val apps = viewModel.drawerFolderApps(it)
            itemIcons.withFolderBadge(itemIcons.drawerFolderIcon(it, apps), viewModel.drawerFolderBadgeApps(it, apps))
        }
    }

    private fun setupSearch() {
        search = SearchController(
            binding = binding,
            viewModel = viewModel,
            scope = lifecycleScope,
            onLaunchApp = { view, app -> launchTapped(app, view) },
            onLaunchShortcut = { view, shortcut ->
                launchShortcut(shortcut.packageName, shortcut.shortcutId, shortcut.userSerial, view)
            },
            onOpenUri = ::openUri,
            // Nebula: through openAppInfo, whose Open button is behind a
            // private app's lock.
            onAppInfo = { app ->
                runLogged("open app info") { openAppInfo(app.packageName, app.className, app.userSerial) }
            },
            folderHits = {
                val items = viewModel.state.value.model.items
                    .filter { it.itemType == ItemType.FOLDER }
                    .map {
                        com.jwlei.nebula.search.FolderSearchProvider.Hit(
                            it.id, null, shownFolderName(it.label)
                        )
                    }
                val groups = viewModel.drawerFolderGroups()
                    .map { com.jwlei.nebula.search.FolderSearchProvider.Hit(null, it.id, it.name) }
                items + groups
            },
            folderIcon = ::searchFolderIcon,
            onOpenFolder = { folder ->
                if (folder.opensCard) {
                    openSearchCard(folder)
                } else {
                    (folder.itemId ?: folder.groupId)?.let { openFolder(FolderTarget(folder.itemId == null, it)) }
                }
            },
            // A card launch from search hides the overlay, as every result does.
            cardBinder = cards.binder(afterLaunch = { search.hide() }),
            drawerColumns = { drawer.columns() },
            drawerTiles = { drawer.tileLook() },
            onShown = { fullScreen ->
                foldDockLeavingHome()
                holdHomeUnderSearch(fullScreen)
                searchOverBars = fullScreen
                applyBarIcons(viewModel.state.value.prefs)
                drawer.coverWithSearch(true)
            },
            // A widget card it showed took the feed card's widget view.
            onHidden = {
                searchOverBars = false
                applyBarIcons(viewModel.state.value.prefs)
                drawer.holdHomeForSearch(false)
                // Nebula: an open drawer under the window keeps the home screen from a reader.
                com.jwlei.nebula.ui.HomeBehindSearch
                    .hide(binding, desktopPreviews.isShowing || drawer.isExpanded)
                drawer.coverWithSearch(false)
                if (::feed.isInitialized) {
                    feed.setBehindSearch(false)
                    if (feed.isOpen) feed.rebindCards()
                }
            },
            // Search's apps, shortcuts and drawer folders are drawer icons
            // too, in the drawer's field or the search window alike.
            onAppLongPress = ::longPressNewApp,
            onShortcutLongPress = { view, shortcut ->
                longPressNewShortcut(
                    view,
                    DragPayload.DrawerShortcut(
                        shortcut.packageName, shortcut.shortcutId, shortcut.userSerial, shortcut.label
                    )
                )
            },
            onFolderLongPress = { view, folder ->
                viewModel.drawerFolderGroups().firstOrNull { it.id == folder.groupId }?.let { group ->
                    longPressDrawerFolder(view, group, viewModel.drawerFolderApps(group))
                }
            },
            privateSpaceLabel = ::privateSpaceSearchLabel,
            privateSpaceIcon = ::privateSpaceSearchIcon
        )
        // Its apps are drawer icons: badged and padlocked as there.
        search.decorateIcon = { icon, app -> itemIcons.withBadge(icon, app.packageName, app.className, app.userSerial) }
        search.appActions = { drawerAppActions(it) }
        search.behind = com.jwlei.nebula.ui.SearchBackdrop(
            binding.searchBackdrop,
            homeBlur.source(viewsOverDock + listOf(binding.dockBar, binding.dockSwipeIndicator, binding.drawerSheet)),
            windowBlur.source()
        )
        search.onContactLongPress = ::longPressContact
        // The drawer search is the search window: the drawer's field feeds
        // the same results (top hit, bold tiles, "Search with") and completes
        // inline. An app or shortcut launched from there behaves like any
        // drawer tap; everything else closes the drawer on its way out.
        drawer.externalSearch = search.attachDrawer(
            input = binding.drawerSearch,
            ghost = binding.drawerSearchGhost,
            results = binding.drawerSearchResults,
            cards = cards.binder(afterLaunch = { hideDrawer() }),
            afterLaunch = {},
            dismiss = { hideDrawer() }
        )
        // Immersive search (the default): the home bar opens the drawer, which
        // arrives with its own field focused and the keyboard up, whatever
        // the drawer's keyboard setting. Window search: the bar opens the
        // search window over the home screen instead (#488). The bar's
        // search chip and the gestures reach the search window either way.
        // A drawer field that is hidden, or hands its taps to the search
        // window, would leave a plain drawer with nothing to type in: the
        // bar opens the search window then too (#520).
        binding.desktopSearchBar.onTap = { onHomeBarTap(binding.desktopSearchBar) }
        binding.desktopSearchBar.prefs = { viewModel.state.value.prefs }
        binding.desktopSearchBar.onLongPress = { anchor -> showSearchBarMenu(anchor) }
        com.jwlei.nebula.ui.TouchRoom.attachBar(
            binding.root, binding.desktopSearchBar, binding.desktopSearchBar::buttons
        )
    }

    // The home search bar tapped, in its fixed place or as a piece of the
    // page (BarPiece).
    private fun onHomeBarTap(bar: View) {
        if (com.jwlei.nebula.ui.HomeBarTap.opensDrawer(viewModel.state.value.prefs)) {
            openDrawer(forSearch = true)
        } else {
            search.open(from = bar)
        }
    }

    // Nebula: the bar's setting and its piece on the page kept in step
    // (BarPieceSync): where the piece was just put by hand (on the page, or
    // off it) until the setting has followed, and where a bar set free from
    // its menu goes (page, and whether at its top).
    private var barByHand: Boolean? = null
    private var barSpot: Pair<Int, Boolean>? = null

    // The home screen last synced: each style and each screen (unfolded,
    // sideways) has a layout of its own, with or without the piece, and the
    // hand's word is about the one it was given on.
    private var barLayout: String? = null

    // The bar's piece is being taken off the page (false) or put back
    // (true) by hand, with these items. Put back on a home screen that no
    // longer shows, it can't lead: the setting comes back here instead.
    private fun barPieceByHand(items: List<LauncherItem>, onPage: Boolean, shows: Boolean = true) {
        when {
            items.none { it.homePiece == HomePiece.BAR } -> Unit
            shows -> barByHand = onPage
            else -> viewModel.editDesktopBar { it.withShown(true).placedAt(SearchBarPlacement.WIDGET) }
        }
    }

    private fun syncBarPiece(state: com.jwlei.nebula.ui.LauncherUiState) {
        val sync = com.jwlei.nebula.modes.BarPieceSync
        val layout = state.model.mode + "/" + state.model.screen
        // Not while another style's or screen's layout is on its way in.
        val now = sync.seen(state.prefs, state.model).takeIf { modeAsked == null && screenAsked == null }
        if (now == null || layout != barLayout) barByHand = null
        barLayout = layout
        if (now == null) return
        when (sync.next(now, barByHand)) {
            Step.NONE -> Unit
            Step.ADD_PIECE -> {
                val spot = barSpot ?: (state.currentPage to false)
                viewModel.addBarPiece(spot.first, spot.second)
            }
            Step.REMOVE_PIECE -> {
                val page = state.model.items.firstOrNull { it.homePiece == HomePiece.BAR }?.desktopPage()
                viewModel.removeBarPiece { removeEmptyPages(emptied = page) }
            }
            Step.BAR_OFF -> viewModel.editDesktopBar { it.withShown(false) }
            Step.BAR_FREE -> viewModel.editDesktopBar { it.withShown(true).placedAt(SearchBarPlacement.WIDGET) }
        }
        if (sync.settled(now, barByHand)) barByHand = null
        // Kept until the piece stands: the setting lands a state or two
        // after the menu's row.
        if (now.has) barSpot = null
    }

    // The Direct dial intent waiting on the phone permission. Refused, it
    // opens the dialer with the number in instead.
    private var pendingCall: Intent? = null

    private val requestCallPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val call = pendingCall ?: return@registerForActivityResult
            pendingCall = null
            val intent = if (granted) call else Intent(call).setAction(Intent.ACTION_DIAL).setComponent(null)
            runLogged("launch direct dial") { startActivity(intent) }
                .onFailure { PillToast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show() }
        }

    // In-card grant buttons on the feed's calendar/contacts cards; a grant
    // refreshes the still-open feed so the card upgrades in place.
    private val requestFeedCalendarPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted && ::feed.isInitialized) feed.refreshSources()
        }

    private val requestFeedContactsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted && ::feed.isInitialized) feed.refreshSources()
        }

    private fun setupFeed() {
        feed = FeedController(
            binding = binding,
            viewModel = viewModel,
            scope = lifecycleScope,
            // In the feed a long-press picks a card up; its menu opens when
            // it is let go unmoved.
            cardBinder = cards.binder(
                afterLaunch = null,
                inFeed = true,
                onResize = { card, row -> feed.startResize(card, row) }
            ),
            canPullFromWorkspace = ::feedPullAllowed,
            itemDragArmed = { drag.isArmed || drag.isActive },
            host = object : FeedController.Host {
                override fun onOpenSearch() {
                    feed.setBehindSearch(true)
                    search.open()
                }

                override fun requestCalendarPermission() {
                    val permission = android.Manifest.permission.READ_CALENDAR
                    com.jwlei.nebula.ui.PermissionPrompts.askRuntime(this@LauncherActivity, permission) {
                        requestFeedCalendarPermission.launch(permission)
                    }
                }

                override fun requestContactsPermission() {
                    val permission = android.Manifest.permission.READ_CONTACTS
                    com.jwlei.nebula.ui.PermissionPrompts.askRuntime(this@LauncherActivity, permission) {
                        requestFeedContactsPermission.launch(permission)
                    }
                }

                override fun requestMediaAccess() {
                    com.jwlei.nebula.ui.PermissionPrompts.explainNotificationAccess(
                        this@LauncherActivity, R.string.notification_access_media
                    )
                }

                override fun openCalendarEvent(event: com.jwlei.nebula.widget.CalendarEvents.Event) {
                    val open = com.jwlei.nebula.widget.CalendarEvents.opens(event)
                    // Nebula: the calendar app may be private.
                    if (com.jwlei.nebula.ui.PackageLock.guardStart(this@LauncherActivity, open) {
                            openCalendarEvent(event)
                        }
                    ) return
                    runLogged("open calendar event") { startActivity(open) }
                }

                override fun openContact(
                    contact: com.jwlei.nebula.feed.ContactsCardSource.Starred,
                    anchor: View
                ) {
                    val uri = android.provider.ContactsContract.Contacts.getLookupUri(
                        contact.contactId, contact.lookupKey
                    )
                    // Nebula: the contacts app may be private.
                    if (com.jwlei.nebula.ui.PackageLock.guardStart(
                            this@LauncherActivity, Intent(Intent.ACTION_VIEW, uri)
                        ) { openContact(contact, anchor) }
                    ) return
                    runCatching {
                        android.provider.ContactsContract.QuickContact.showQuickContact(
                            this@LauncherActivity, anchor, uri,
                            android.provider.ContactsContract.QuickContact.MODE_LARGE, null
                        )
                    }.onFailure {
                        runLogged("open contact") { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    }
                }

                override fun addWidgetCard() = cards.addWidget()

                override fun addShortcutsCard() = cards.edit(null)

                override fun openFeedSettings() {
                    startActivity(
                        Intent(this@LauncherActivity, SettingsActivity::class.java)
                            .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.settings_section_feed)
                    )
                }

            }
        )
        feed.wallpaperBlur = windowBlur.source()
        feed.onPaneShown = { gestureHints.feedOpened() }
        feed.onOpenStateChanged = { open ->
            if (open) {
                foldDockLeavingHome()
                binding.workspacePager.accessibilityPaneTitle = null
                refreshWindowTitle()
            } else refreshHomePaneTitle()
        }
        feed.setStatusBarHidden = { hidden ->
            if (feedHidesStatusBar != hidden) {
                feedHidesStatusBar = hidden
                syncStatusBar(viewModel.state.value.prefs)
            }
        }
        // Edge swipes flip pages rather than run system Back, while nothing
        // is over the home screen.
        com.jwlei.nebula.ui.HomeEdgeSwipes(
            binding.workspacePager,
            homeInFront = {
                !((::drawer.isInitialized && drawer.isVisible) ||
                    (::search.isInitialized && search.isOpen) ||
                    (::editMode.isInitialized && editMode.isOpen) ||
                    feed.isOpen || desktopPreviews.isShowing ||
                    // Nebula: a List or Index letter, folder or the hidden apps, which Back closes.
                    homePieces.canGoBack)
            }
        )
        // A launch from the drawer leaves it open behind the app (unless Close
        // drawer after launching is on), so its frequent row catches up here
        // rather than on the next open. The feed pane watches for itself.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.launchGeneration.collect {
                    // Nebula: not while the app opens over it; the next open does.
                    if (drawerAfterLaunch.staysOpen(drawer.isVisible)) drawer.refreshFrequentRow()
                }
            }
        }

        (binding.workspacePager.getChildAt(0) as? androidx.recyclerview.widget.RecyclerView)
            ?.edgeEffectFactory = com.jwlei.nebula.ui.PageEdges()
    }

    // Search targets (web engines, chips) launch without probing for a
    // handler (no <queries> entry): a refusal tries the fallback page, and
    // with nothing to open either the user is told. False then, so the search
    // that asked stays open on its query.
    private fun openUri(uri: String, fallback: String? = null): Boolean {
        fun view(target: String) = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(target))
        fun open(target: String) = runCatching { startActivity(view(target)) }.isSuccess
        // Nebula: a link Android hands to a private app opens that app (a
        // "Search with" mark, an address typed into search): behind its lock,
        // as the app's own icon is.
        val own = viewModel.appCatalog().ownSerial
        if (com.jwlei.nebula.ui.PackageLock.guard(this, viewModel, own, intentTarget(view(uri))) { open(uri) }) {
            return true
        }
        val opened = open(uri) || (fallback != null && open(fallback))
        if (!opened) PillToast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show()
        return opened
    }

    private fun setupDock() {
        // The dock sizes itself to its icon columns, so its height is only
        // known once it has been laid out - and the workspace, indicator and
        // an above-dock search bar are all spaced off that height. Reading it
        // back here keeps them in step with a label that wrapped, an icon
        // scale change or a font-size change, whatever caused it. The margins
        // can't be rewritten from inside a layout pass, so dockChromeWatch
        // applies them after it, before the pass draws.
        binding.dockBar.addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
            // Nebula: of the folded dock, whatever shows above it: the
            // expanded rows lie over the page and move nothing. The arrow
            // alone rides the bar's top edge.
            val height = binding.dockBar.foldedHeight
            binding.dockSwipeIndicator.translationY = -(bottom - top - height).toFloat()
            if (height > 0 && height != dockHeightPx) {
                dockHeightPx = height
                dockChromePending = true
                val observer = binding.root.viewTreeObserver
                observer.removeOnPreDrawListener(dockChromeWatch)
                observer.addOnPreDrawListener(dockChromeWatch)
            }
        }
        // Nebula: a paged dock turns with TalkBack's scroll actions too.
        com.jwlei.nebula.ui.DockPageSpeech.attach(binding.dockBar, dockPageDragHost)
        dockMenu.attachToBar(binding.dockBar)
    }

    // A dock height that moved in a layout pass leaves everything spaced off
    // it - the workspace, the page indicator, an above-dock search bar - laid
    // out against the old height, and a posted re-space came too late: the
    // frame drew first. On a cold start the dock fills in the same pass page
    // 0 first binds, and the post only ran after the next frame as well, so
    // the page and its indicator drew twice sized for the empty dock before
    // jumping up. Instead the chrome is re-spaced between layout and draw and
    // the frame dropped, so the pass re-runs against the new margins before
    // anything reaches the screen.
    //
    // Only a height that really moved holds a frame, and at most
    // MAX_DOCK_CHROME_HOLDS in a row: a cold start can move it in back-to-back
    // passes (the empty dock, then its icons), but a height still moving
    // after that is not settling, and holding every frame would freeze the
    // screen.
    private var dockChromePending = false
    private var dockChromeHolds = 0
    private val dockChromeWatch = object : ViewTreeObserver.OnPreDrawListener {
        override fun onPreDraw(): Boolean {
            if (dockChromePending) {
                dockChromePending = false
                applyDockChrome(viewModel.state.value.prefs)
                if (dockChromeHolds < MAX_DOCK_CHROME_HOLDS) {
                    dockChromeHolds++
                    return false
                }
            }
            // Laid out against the chrome as it stands (or out of holds).
            binding.root.viewTreeObserver.removeOnPreDrawListener(this)
            dockChromeHolds = 0
            return true
        }
    }

    // dockRememberPosition: pull the persisted page back in (0 when the pref
    // is off); renderDock clamps it against the current page count.
    // Back to the dock's main page (page 0, the middle one): a Home press on
    // the home screen and the Default page action slide it there; leaving home
    // with Remember position off puts it there unseen.
    private fun showMainDockPage(animate: Boolean) {
        if (dockPage == 0) return
        val state = viewModel.state.value
        val direction = com.jwlei.nebula.ui.DockPages.direction(dockPage, 0, state.prefs.dock.dockPages)
        dockPage = 0
        if (state.prefs.dock.dockRememberPosition) viewModel.persistDockPage(0)
        // Not yet bindable: the emission that flips iconsReady renders page 0.
        if (state.iconsReady) renderDock(state, slide = if (animate) direction else 0)
    }

    private fun restoreDockPage() {
        lifecycleScope.launch {
            val saved = viewModel.restoredDockPage()
            if (saved > 0 && saved != dockPage) {
                dockPage = saved
                val state = viewModel.state.value
                // Not yet bindable: the state emission that flips iconsReady
                // renders the dock on this page anyway.
                if (state.iconsReady) renderDock(state)
            }
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    // The stateIn placeholder would paint an empty workspace
                    // for one frame before the real layout decodes.
                    if (!state.loaded) return@collect
                    com.jwlei.nebula.ui.HoldDelay.follow(state.prefs)
                    if (awaitsScreen(state)) return@collect
                    if (awaitsMode(state)) return@collect
                    ThemeEngine.applyMode(this@LauncherActivity, state.prefs)
                    val accent = AccentTheme.accentKey(state.prefs, this@LauncherActivity)
                    if (accent != appliedAccent) {
                        appliedAccent = accent
                        recreate()
                        return@collect
                    }
                    widgets.rebindRestoredWidgets(state.model)
                    // After this emission has filled the drawer.
                    if (launchDrawerAction != null) binding.root.post(::runLaunchDrawerAction)
                    pendingEditAddPage?.let { pending ->
                        if (pending.landed && state.currentPage == pending.page) {
                            pendingEditAddPage = null
                            pending.then?.invoke()
                        }
                    }
                    // A page swipe emits a state differing only in currentPage;
                    // everything below is page-agnostic, so skip it and leave
                    // the settle animation's frames alone.
                    val last = lastRenderedState
                    lastRenderedState = state
                    if (last != null && state.onlyPageMovedFrom(last)) return@collect
                    // Nebula: the last icons of items gone from the model go too.
                    if (last?.model !== state.model) {
                        lastItemIcons.keys.retainAll(com.jwlei.nebula.ui.LiveItemIds.of(state.model))
                    }
                    // Disable-animations forces the NONE transformer path.
                    applyScrollEffect(
                        if (Animations.pageEffects(state.prefs)) {
                            state.prefs.home.scrollEffect
                        } else {
                            ScrollEffect.NONE
                        }
                    )
                    applySystemChrome(state.prefs)
                    com.jwlei.nebula.ui.AppLock.lasts = state.prefs.privacy.unlockLasts
                    feed.onPrefs(state.prefs)
                    com.jwlei.nebula.ui.backdrop.Backdrop.update(state.prefs)
                    com.jwlei.nebula.ui.LabelShadow.follow(state.prefs)
                    com.jwlei.nebula.widget.WidgetTheme.sync(this@LauncherActivity, state.prefs)
                    com.jwlei.nebula.widget.own.OwnWidgets.followPrivate(this@LauncherActivity, state.prefs)
                    // Unlocked from the "locked" message, or relocked, with
                    // edit mode open: it follows (#539).
                    if (::editMode.isInitialized) editMode.onLockChanged(state.prefs.home.desktopLocked)
                    showOpenPadlocks()
                    // Everything above needs no icons, so it runs as soon as
                    // the persisted state decodes. Everything below binds
                    // icons: doing that before the catalog is configured and
                    // the first frame's icons are warmed renders them on this
                    // thread, and with an icon pack draws stock icons that
                    // are evicted moments later. The generation going 0 -> 1
                    // brings us straight back here.
                    if (!state.iconsReady) return@collect
                    if (!reportedFullyDrawn) {
                        reportedFullyDrawn = true
                        runCatching { reportFullyDrawn() }
                    }
                    if (state.iconChanges != drawnIcons) itemIcons.forgetKept()
                    drawer.onState(state)
                    homePieces.onState(state)
                    folderWidgets.onState()
                    syncBarPiece(state)
                    // Search lists what the apps, the hidden and private sets,
                    // app edits and the drawer's groups made; a change to any
                    // of them (Hide, Make private, Edit or Rename from one of
                    // its own menus, an install) runs a showing query again.
                    if (last != null) {
                        val searchOptionsChanged =
                            last.prefs.search.searchShortcuts != state.prefs.search.searchShortcuts ||
                            last.prefs.privacy.hiddenApps != state.prefs.privacy.hiddenApps ||
                            last.prefs.privacy.lockedApps != state.prefs.privacy.lockedApps ||
                            last.prefs.privacy.shortcutMenus != state.prefs.privacy.shortcutMenus ||
                            last.prefs.privacy.privateAppsInSearch != state.prefs.privacy.privateAppsInSearch ||
                            last.prefs.drawer.drawerGroups != state.prefs.drawer.drawerGroups
                        val searchAppsChanged = last.apps !== state.apps || last.pausedApps != state.pausedApps ||
                            last.model.appOverrides != state.model.appOverrides
                        if (searchOptionsChanged || searchAppsChanged) search.refresh()
                    }
                    // And in an open folder, which draws its icons only once.
                    if (last != null && last.pausedApps != state.pausedApps) activeFolderAdapter?.refreshIcons()
                    workspaceAdapter.refresh(binding.workspacePager)
                    workspaceAdapter.recenterIfNeeded(binding.workspacePager)
                    drag.carryOverToNewPage()
                    movePages.pagesChanged()
                    pendingPageAfterRemoval?.let { pending ->
                        pendingPageAfterRemoval = null
                        if (workspaceAdapter.realPageCount == pending.pageCount) landOnPage(pending.page)
                    }
                    // Nebula: a new wallpaper scroll mode shows at once, not after the next swipe.
                    if (last != null && last.prefs.home.wallpaperScrollMode != state.prefs.home.wallpaperScrollMode) {
                        val page = workspaceAdapter.realPage(binding.workspacePager.currentItem)
                        updateWallpaperOffset(page.toFloat(), modeChanged = true)
                    }
                    // And a window told nothing yet is placed once its pages are
                    // in: with the scrolling off no swipe would do it.
                    if (lastWallpaperPages < 0 && workspaceAdapter.itemCount > 0) {
                        updateWallpaperOffset(workspaceAdapter.realPage(binding.workspacePager.currentItem).toFloat())
                    }
                    // Edit mode's Remove page follows the page emptying or filling.
                    if (::editMode.isInitialized) editMode.onPageChanged()
                    // Snapshot once the real layout has arrived, so a bad edit
                    // later in the session is recoverable.
                    if (state.model.items.isNotEmpty()) {
                        viewModel.writeAutoBackupOnce(com.jwlei.nebula.data.AutoBackupName.Cause.OPENED)
                        viewModel.repinShortcutsOnce()
                    }
                    configurePageIndicator(state.prefs)
                    startPageFor?.let { rule ->
                        startPageFor = null
                        landOnPage(rule(state).coerceIn(0, workspaceAdapter.realPageCount - 1))
                    }
                    // Edit mode's "+" page asked for a page; it exists now, so
                    // leave edit mode on it. When not looping the pager already
                    // sits at its position - the slot became the page - so no
                    // scroll event tells the indicator and the wallpaper.
                    pendingEditAddPage?.let { pending ->
                        if (!pending.landed && pending.page < workspaceAdapter.realPageCount) {
                            pending.landed = true
                            if (pending.then == null) pendingEditAddPage = null
                            if (!pending.stay) editMode.exit()
                            landOnPage(pending.page)
                        }
                    }
                    renderDock(state)
                    redrawChangedIcons(state)
                    if (last != null) redrawNewDots(last.unopened, state.unopened)
                    runExternalAction()
                    finePositionAsk.run()
                }
            }
        }
    }

    // The action another app asked for (#591, takeExternalAction), once the
    // layout is in and the window has focus, whichever comes last.
    private fun runExternalAction() {
        val state = viewModel.state.value
        if (!state.loaded || !state.iconsReady || !hasWindowFocus()) return
        runExternalAction(waitingAction.take(SystemClock.elapsedRealtime()) ?: return)
    }

    private fun applyScrollEffect(effect: ScrollEffect) {
        if (effect == appliedScrollEffect) return
        appliedScrollEffect = effect
        // Transformers only reset the properties they mutate, so the previous
        // effect's leftovers (rotation, alpha, ...) must be cleared by hand.
        (binding.workspacePager.getChildAt(0) as? androidx.recyclerview.widget.RecyclerView)?.let { recycler ->
            for (index in 0 until recycler.childCount) {
                PageTransformers.resetTransforms(recycler.getChildAt(index))
            }
        }
        binding.workspacePager.setPageTransformer(PageTransformers.forEffect(effect))
    }

    // Status bar visibility/icon tint, nav bar transparency and rotation
    // (Part E). Guarded so repeat emissions don't touch the window.
    private fun applySystemChrome(prefs: LauncherPrefs) {
        applyBarIcons(prefs)
        val key = listOf(
            prefs.screen.hideStatusBar, prefs.screen.transparentNav,
            prefs.screen.transparentStatus,
            prefs.screen.homeOrientation
        )
        if (appliedSystemChrome == key) return
        appliedSystemChrome = key

        syncStatusBar(prefs)

        window.statusBarColor =
            if (prefs.screen.transparentStatus) android.graphics.Color.TRANSPARENT else android.graphics.Color.BLACK
        // Same contrast scrim story as the nav bar below, on the other edge.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = !prefs.screen.transparentStatus
        }
        window.navigationBarColor =
            if (prefs.screen.transparentNav) android.graphics.Color.TRANSPARENT else android.graphics.Color.BLACK
        // Without this the system paints its own translucent scrim over a
        // transparent nav bar (API 29+ contrast enforcement), leaving a dim
        // strip instead of true wallpaper.
        // Contrast scrim control is Android 10+; Android 9 keeps its default.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = !prefs.screen.transparentNav
        }
        // From targetSdk 35 the window colours above are ignored (the bars
        // are always transparent), so the opaque choice is drawn by hand.
        binding.statusBarBand.isVisible = !prefs.screen.transparentStatus && !prefs.screen.hideStatusBar
        binding.navBarBand.isVisible = !prefs.screen.transparentNav

        requestedOrientation = homeOrientationRequest(prefs)
    }

    // The status and navigation bar icon tints, from what is under the bars:
    // the open drawer, or the home screen. Guarded, as every wallpaper read
    // and prefs emission asks; force sets them again whatever was set.
    private fun applyBarIcons(prefs: LauncherPrefs, force: Boolean = false) {
        val covering = when {
            drawerOverBars -> drawer.surface
            searchOverBars -> com.jwlei.nebula.ui.theme.SurfaceId.DRAWER
            else -> null
        }
        val surface = covering?.let { com.jwlei.nebula.ui.theme.Styles.resolve(this, prefs).of(it).surface }
        val icons = com.jwlei.nebula.ui.SystemBarIcons.lightStatusBar(this, prefs, surface) to
            com.jwlei.nebula.ui.SystemBarIcons.lightNavBar(this, prefs, surface)
        if (!force && icons == appliedBarIcons) return
        appliedBarIcons = icons
        WindowInsetsControllerCompat(window, binding.root).apply {
            isAppearanceLightStatusBars = icons.first
            // Edit mode's sheet owns the navigation buttons until it closes.
            if (!::editMode.isInitialized || !editMode.isOpen) isAppearanceLightNavigationBars = icons.second
        }
    }

    // Landscape keeps the portrait grid: every icon stays in its cell,
    // and the cells reshape to the wider window. The manifest doesn't pin
    // orientation; this is the one pin. DEFAULT is portrait on a phone
    // and follows the system's auto-rotate on a tablet, which sits in a
    // stand or a keyboard case as often as in a hand (Android 16 ignores
    // a portrait pin on large screens anyway). The forced axes use the
    // sensor variants so the 180-degree flip still works.
    private fun homeOrientationRequest(prefs: LauncherPrefs): Int = when (HomeOrientation.fromPrefs(prefs)) {
        HomeOrientation.DEFAULT ->
            if (com.jwlei.nebula.data.DeviceProfile.isWide(this)) {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        HomeOrientation.AUTO_ROTATE -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        HomeOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        HomeOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    // The feed page asks for the status bar while a full-page card has the
    // screen; it is ORed with the user's own "Hide status bar".
    private var feedHidesStatusBar = false

    // Nebula: so does a drag in the drawer, which keeps the bar's room.
    private val dragStatusBar = com.jwlei.nebula.ui.DragStatusBar()

    private fun hideStatusBarForDrag(hide: Boolean) {
        if (hide) {
            val insets = ViewCompat.getRootWindowInsets(binding.root)
            dragStatusBar.hide(insets?.isVisible(WindowInsetsCompat.Type.statusBars()) == true)
        } else {
            if (!dragStatusBar.hidden) return
            dragStatusBar.show()
        }
        syncStatusBar(viewModel.state.value.prefs)
    }

    private fun syncStatusBar(prefs: LauncherPrefs) {
        val hide = prefs.screen.hideStatusBar || feedHidesStatusBar
        if (hide) dragStatusBar.letGo()
        applyStatusBarVisibility(hide || dragStatusBar.hidden)
    }

    private fun applyStatusBarVisibility(hide: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val controller = window.insetsController ?: return
            if (hide) {
                controller.systemBarsBehavior =
                    android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(android.view.WindowInsets.Type.statusBars())
            } else {
                controller.show(android.view.WindowInsets.Type.statusBars())
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (hide) {
                window.decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_FULLSCREEN
            } else {
                window.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_FULLSCREEN.inv()
            }
        }
    }

    // Nebula: the views get their window token as this attach finishes, so the
    // wallpaper can be placed then (posted: the decor view attaches before its
    // children). With the scrolling off no swipe sends an offset, and those
    // sent while the pages were set up had no window.
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (::binding.isInitialized) binding.root.post { syncWallpaperToPage() }
    }

    private val homePages = PageAnnouncements()
    private var homeWindowTitle: String? = null

    private fun refreshHomePaneTitle(entering: Boolean = true) {
        if (!::binding.isInitialized || !::workspaceAdapter.isInitialized) return
        val pager = binding.workspacePager
        val position = pager.currentItem
        val pages = workspaceAdapter.realPageCount.coerceAtLeast(1)
        val page = if (workspaceAdapter.isAddPage(position)) null else {
            workspaceAdapter.realPage(position).coerceIn(0, pages - 1)
        }
        val change = homePages.select(page, pages, entering)
        if (change != PageAnnouncements.Change.SAME) {
            homeWindowTitle = if (page == null) getString(R.string.add_page) else {
                getString(R.string.home_page_pane_title, page + 1, pages)
            }
            pager.accessibilityPaneTitle = when {
                ::feed.isInitialized && feed.isOpen -> null
                page != null && change == PageAnnouncements.Change.TURN ->
                    getString(R.string.page_desc, page + 1, pages)
                else -> homeWindowTitle
            }
        }
        // Changing the activity title during a turn speaks the full name
        // over the short pane title. Publish it on entry and focus return.
        if (change == PageAnnouncements.Change.ENTRY) refreshWindowTitle()
    }

    // TalkBack names a window by its title as the window comes to the front,
    // a popup over it closing included: the app's name, said as the user came
    // home from an app. The title is the place instead, "Home screen, page 1
    // of 3" or the drawer, as the reference launcher's window says where it
    // is (it fills in the window's event text, which TalkBack no longer
    // reads); a pane title alone is said only as it changes (#613).
    private fun refreshWindowTitle() {
        if (!::binding.isInitialized || !::workspaceAdapter.isInitialized) return
        val drawerTitle = if (::drawer.isInitialized) drawer.windowTitle else null
        val feedTitle = if (::feed.isInitialized && feed.isOpen) getString(R.string.settings_section_feed) else null
        title = drawerTitle ?: feedTitle ?: homeWindowTitle ?: return
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) focusGainedAt = SystemClock.uptimeMillis()
        // Pages added or removed away from home, or a single page, which no
        // page change has titled.
        if (hasFocus) {
            refreshHomePaneTitle()
            syncWallpaperToPage()
            waitingAction.focusBack()
            runExternalAction()
            if (::binding.isInitialized) finePositionAsk.run()
        }
        if (!hasFocus) dialogDims.onFocusLost()
        // A launched app can restore the status bar; re-hide on return.
        if (hasFocus && (viewModel.state.value.prefs.screen.hideStatusBar || feedHidesStatusBar)) {
            applyStatusBarVisibility(true)
        }
    }

    // Whether the workspace pager can still move in a direction (+1 = next
    // page). Horizontal edge-swipe gestures fire only when it can't.
    private fun workspaceCanScroll(direction: Int): Boolean {
        val pages = workspaceAdapter.realPageCount
        if (viewModel.state.value.prefs.home.infiniteScroll && pages > 1) return true
        val page = workspaceAdapter.realPage(binding.workspacePager.currentItem)
        return if (direction > 0) page < pages - 1 else page > 0
    }

    // force: the dock's content changed without anything in its signature
    // moving. Two callers need it - a badge count, and the day rolling over
    // under a calendar icon - because neither lives in the prefs or the model.
    // slide: a page turn to animate, 1 when the new page comes in from the
    // right and -1 from the left; 0 rebuilds in place.
    // A page turn slides when animations are on and the dock is on screen,
    // never under a drag (its drop lookup reads the slots' places).
    private fun dockSlides(slide: Int, prefs: LauncherPrefs): Boolean {
        val wanted = slide != 0 && Animations.enabled(prefs)
        return wanted && binding.dockBar.isShown && !drag.isActive
    }

    private fun renderDock(state: LauncherUiState, force: Boolean = false, slide: Int = 0) {
        syncDockFold(state.prefs)
        val key = dockSignature(state)
        if (!force && renderedDock == key) return
        renderedDock = key
        val prefs = state.prefs
        dockSlide.beforeRebuild(slide, prefs.dock.dockEnabled)
        val leaving = if (dockSlides(slide, prefs)) dockSlide.capture() else null
        binding.dockBar.removeAllViews()
        if (!prefs.dock.dockEnabled) {
            applyDockChrome(prefs)
            return
        }

        // Fewer pages than the one showing: back to the main page.
        if (dockPage >= prefs.dock.dockPages) dockPage = 0
        // Nebula: each item on the cells it is drawn on, a widget's several
        // (DockSpans), bottom one first (DockLayers). An icon is in its slot;
        // a widget is on a layer over the slots, as is an icon whose slot has
        // another one in it.
        val dockGrid = com.jwlei.nebula.data.DockSpans.Grid.of(prefs)
        val dockBlocks = com.jwlei.nebula.data.DockSpans.shown(viewModel.state.value.model.items, dockGrid)
        val dockByRank = com.jwlei.nebula.data.DockLayers.inSlots(dockBlocks)
        val underWidget = com.jwlei.nebula.data.DockLayers.covered(dockBlocks, dockGrid)
        // Nebula: a page of dockRows rows (DockRows), drawn by DockGridLayout.
        val perPage = com.jwlei.nebula.data.DockRows.perPage(prefs)
        binding.dockBar.columns = prefs.dock.dockCount.coerceAtLeast(1)
        binding.dockBar.rows = com.jwlei.nebula.data.DockRows.rows(prefs)
        // Nebula: all the grid's rows are built; the bar shows those above
        // the fold only while the dock is expanded (syncDockFold).
        binding.dockBar.foldRows = dockGrid.fold
        val rankBase = dockPage * perPage
        // Divide the usable width evenly, rounding down to fit the narrowest slot.
        dockSlotWidthPx = dockContentWidth(prefs) / prefs.dock.dockCount.coerceAtLeast(1)
        drawnDockIconBox = dockIconBoxPx(prefs)
        // Every slot is as tall as an icon column with its label at full
        // length, whether it holds an icon or not, so every dock page is the
        // same height (#553). An empty page used to be only a bare icon's
        // height, with neither the label nor the dock's own padding, and a
        // swipe across it fell outside it (#547).
        val slotMinHeight = dockColumnHeightPx(prefs) + dp(DOCK_SLOT_PADDING_V_DP * 2)

        repeat(perPage) { slotIndex ->
            val rank = rankBase + slotIndex
            val slot = dockSlotView().apply {
                minimumHeight = slotMinHeight
                // An empty slot takes its own taps, so they don't fall
                // through to whatever lies behind the dock.
                isClickable = true
                dockMenu.attach(this)
                // The drag layer turns "the slot under the finger" into a rank.
                setTag(R.id.tag_dock_rank, rank)
                // Nebula: a screen reader finds the widget there, not the slot.
                if (rank in underWidget && rank !in dockByRank) {
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }
            }

            dockByRank[rank]?.let { block ->
                slot.setTag(R.id.tag_dock_layer, dockBlocks.indexOf(block) + 1)
                seatDockItem(slot, block.item)
            }

            binding.dockBar.addView(
                slot,
                android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            )
        }
        dockBlocks.forEachIndexed { place, block ->
            val slotIndex = block.rank - rankBase
            if (slotIndex in 0 until perPage && dockByRank[block.rank] !== block) {
                binding.dockBar.addView(dockLayer(block, slotIndex, place + 1, prefs))
            }
        }
        // The slots go in at MATCH_PARENT under a wrap_content dock, so they
        // come out uniform at the tallest column's height and every icon lines
        // up whether or not its neighbour's label wrapped. The chrome goes on
        // after the slots: the height it spaces from is theirs.
        binding.dockBar.syncFold()
        applyDockChrome(prefs)
        dockSlide.afterRebuild(leaving, slide, Animations.duration(prefs, DOCK_SLIDE_MS))
        dockResize.onDockBuilt()
    }

    // Nebula: what the prefs say of the dock's fold, on every state: a dock
    // that no longer expands is folded here, and the bar is where the fold
    // says, at once.
    private fun syncDockFold(prefs: LauncherPrefs) {
        dockFoldTouch.swipeExpands = prefs.dock.dockSwipeExpands
        val expandable = prefs.dock.dockEnabled && com.jwlei.nebula.data.DockRows.expandable(prefs)
        val behind = com.jwlei.nebula.ui.DockBehind.dim(prefs) to com.jwlei.nebula.ui.DockBehind.blur(prefs)
        val key = Triple(expandable, prefs.dock.dockCloseOnLaunch, behind)
        if (key == dockFoldPrefs) return
        dockFoldPrefs = key
        dockFold.set(expandable, prefs.dock.dockCloseOnLaunch)
        dockFoldMotion.show(dockFold.expanded, ms = 0L, behind.first, behind.second)
        com.jwlei.nebula.ui.DockFoldSpeech.sync(binding.dockBar, dockFold, expandable)
    }

    private var dockFoldPrefs: Triple<Boolean, Boolean, Pair<Int, Int>>? = null

    // The one place the dock's fold is drawn from (DockFold.onChanged).
    private fun onDockFoldChanged(expanded: Boolean) {
        val prefs = viewModel.state.value.prefs
        dockFoldMotion.show(
            expanded, Animations.duration(prefs, DOCK_FOLD_MS),
            com.jwlei.nebula.ui.DockBehind.dim(prefs), com.jwlei.nebula.ui.DockBehind.blur(prefs)
        )
        syncSwipeArrow(prefs)
        com.jwlei.nebula.ui.DockFoldSpeech.sync(binding.dockBar, dockFold, expandable = true)
        com.jwlei.nebula.ui.DockFoldSpeech.announce(binding.dockBar, expanded)
    }

    // Edit mode draws the dock as it finds it (EditHomeChrome): the folded
    // one, there at once, whichever way edit mode was asked for.
    private fun foldDockForEditMode() {
        foldDockLeavingHome()
        dockFoldMotion.foldNow()
    }

    private fun backOnDock(): Boolean =
        dockResize.dismiss() || dockFold.on(com.jwlei.nebula.ui.DockFold.Event.BACK)

    // The home pages are left for the drawer, the search or the feed, or
    // the dock went out of sight.
    private fun foldDockLeavingHome() {
        dockFold.on(com.jwlei.nebula.ui.DockFold.Event.LEFT_HOME)
    }

    // Nebula: an item over the dock's slots, on the cells from `slotIndex` on
    // (DockGridLayout.Span). It is not clickable: a press beside the item is
    // for what is under it, as on a page.
    private fun dockLayer(
        block: com.jwlei.nebula.data.DockSpans.Block,
        slotIndex: Int,
        place: Int,
        prefs: LauncherPrefs
    ): View = dockSlotView().also { layer ->
        val span = com.jwlei.nebula.ui.DockGridLayout.Span(slotIndex, block.spanX, block.spanY, block.isWidget)
        layer.setTag(R.id.tag_dock_layer, place)
        layer.setTag(R.id.tag_dock_span, span)
        val itemView = seatDockItem(layer, block.item)
        if (block.isWidget) seatDockWidget(itemView, block, prefs)
    }

    // A dock slot, or a layer over the slots, with nothing in it.
    private fun dockSlotView(): FrameLayout = FrameLayout(this).apply {
        // No horizontal inset: the LinearLayout already spaces the
        // slots evenly, so padding here only narrowed the label - the
        // reason "Chrome" used to render as "Chro".
        setPadding(0, dp(DOCK_SLOT_PADDING_V_DP), 0, dp(DOCK_SLOT_PADDING_V_DP))
        // A corner badge (#250) reaches past its tile.
        clipChildren = false
        clipToPadding = false
    }

    // The item's view, put in its slot or layer.
    private fun seatDockItem(slot: FrameLayout, item: LauncherItem): View {
        val itemView = viewForItem(item)
        (itemView.parent as? ViewGroup)?.removeView(itemView)
        // Same as the workspace rebind: never inherit the
        // drag-source hiding on a reused view - but an item whose
        // drop is still settling stays hidden until it lands.
        itemView.alpha = if (drag.isSettling(item.id)) 0f else 1f
        slot.addView(
            itemView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        return itemView
    }

    // Nebula: a widget on its dock layer, which is laid out over the widget's
    // cells (DockGridLayout.Span). The view is the one a page showed it in
    // (WidgetController keeps one a widget), so what a page left on it goes;
    // it keeps the margin a widget keeps in its cells on a page, and is told
    // its size once it has one.
    private fun seatDockWidget(
        view: View,
        block: com.jwlei.nebula.data.DockSpans.Block,
        prefs: LauncherPrefs
    ) {
        view.setTag(R.id.tag_item_id, block.item.id)
        view.setTag(R.id.tag_preview_base, null)
        view.animate().cancel()
        view.translationX = 0f
        view.translationY = 0f
        view.rotation = 0f
        view.scaleX = 1f
        view.scaleY = 1f
        val room = com.jwlei.nebula.ui.theme.WidgetRoom.margin(prefs, block.item.ownMargins)
        view.updateLayoutParams<FrameLayout.LayoutParams> {
            setMargins(dp(room.side), dp(room.top), dp(room.side), dp(room.bottom))
        }
        view.doOnLayout { widgets.reportWidgetSize(block.item, view) }
    }

    // How tall a dock icon column is with every label line its labels may
    // take filled: an icon dressed as viewForItem dresses a dock icon,
    // measured at the slot's width. Without dock labels, the bare icon.
    private fun dockColumnHeightPx(prefs: LauncherPrefs): Int =
        com.jwlei.nebula.ui.DockContent.columnPx(this, prefs, dockIconBoxPx(prefs), dockSlotWidthPx)

    // Everything the dock draws from. renderDock tears the row down with
    // removeAllViews and rebuilds every slot, and it runs on every state
    // emission that gets past observeState's guard - so dragging an icon
    // around page 3 re-inflated the dock on every model write.
    //
    // The whole prefs object goes in rather than a list of the dock-relevant
    // fields: a pref change is rare and user-driven, so rebuilding on all of
    // them costs nothing, while missing one would leave the dock stale. The
    // window width and insets also affect how much of each slot an icon can fill.
    private fun dockSignature(state: LauncherUiState): List<Any?> {
        // Nebula: in the list's order, which is what lies over what (DockLayers).
        val docked = viewModel.state.value.model.items.filter { it.container == ContainerType.DOCK }
        val items = docked.joinToString(";") { item ->
            "${item.id}:${item.rank}:${item.label}:${item.hideLabel}:${item.packageName}/${item.className}" +
                // The swipes decide the icon's touch handling and its mark.
                ":${item.gestureKey}" +
                // Nebula: what a tap opens, as on a page (pageSignature).
                ":${item.intentUri}" +
                // Nebula: a docked widget's cells and margin, and the id a
                // restored one gets back, which swaps its placeholder for it.
                ":${item.spanX}x${item.spanY}:${item.appWidgetId}:${item.widgetMargins}:${item.widgetPadding}" +
                ":${item.widgetScale}:${item.stacked}:${item.stackStyle}" +
                PausedIcon.mark(state, item) +
                FolderIconDrawable.customIconKey(item) +
                // A folder's icon is drawn from its members, which are not
                // dock items themselves, or from its own custom icon.
                if (item.itemType == ItemType.FOLDER) {
                    com.jwlei.nebula.ui.FolderPreviewKey.of(state, item.id)
                } else {
                    ""
                }
        }
        return listOf(
            state.prefs,
            state.iconGeneration,
            dockPage,
            drag.settlingItemId,
            isLandscape,
            resources.displayMetrics.widthPixels,
            systemInsets,
            // A matched dock draws the desktop's drawn icon, which the home
            // screen's cell decides (#383): the box changes while the prefs
            // do not, and a page resize ticks this signature.
            dockIconBoxPx(state.prefs),
            items
        )
    }

    // How wide the bottom chrome is allowed to grow in landscape: the
    // display's short edge (the width this same chrome has in portrait) with
    // some slack, so it uses the extra room without spreading across it. 0 in
    // portrait, and whenever the window is already narrower than the cap.
    private fun landscapeChromeWidthPx(): Int {
        if (!isLandscape) return 0
        val metrics = resources.displayMetrics
        val available = metrics.widthPixels - systemInsets.left - systemInsets.right
        val cap = (minOf(metrics.widthPixels, metrics.heightPixels) * LANDSCAPE_CHROME_WIDTH).toInt()
        return if (cap in 1 until available) cap else 0
    }

    // A phone (not a tablet) on its side with a dock: the dock and a search
    // bar share one row, when the dock's icons fit beside a usable bar.
    private fun phoneSideBySide(prefs: LauncherPrefs): Boolean =
        isLandscape && !com.jwlei.nebula.data.DeviceProfile.isWide(this) && prefs.dock.dockEnabled

    // The dock's icon box before any slot squeezes it.
    private fun dockBoxPx(prefs: LauncherPrefs): Int =
        (
            dp(ICON_BASE_DP) * if (prefs.dock.dockMatchDesktop) prefs.icons.iconScale else prefs.dock.dockIconScale
        ).toInt()

    // A dock slot's width: roomy, about a portrait dock's spacing, or as
    // tight as an icon (and its label) still reads at.
    private fun dockSlotPx(prefs: LauncherPrefs, tight: Boolean): Int {
        val box = dockBoxPx(prefs)
        return if (tight) {
            maxOf(dp(DOCK_SLOT_TIGHT_DP), box + dp(DOCK_SLOT_TIGHT_EXTRA_DP))
        } else {
            maxOf(dp(DOCK_SLOT_ROOMY_DP), box + dp(DOCK_SLOT_ROOMY_EXTRA_DP))
        }
    }

    private class SharedRow(val bar: Int, val dock: Int)

    // The shared row's split: the dock as wide as its icons need at a roomy
    // spacing (tighter only to leave the bar its minimum), the bar the rest.
    // Splitting the row in half crammed a seven-icon dock and spread three
    // icons far apart. Null when even tight slots leave the bar too short:
    // the two stack instead.
    private fun sharedRowPx(prefs: LauncherPrefs): SharedRow? {
        val available = resources.displayMetrics.widthPixels - systemInsets.left - systemInsets.right -
            dp(SIDE_BY_SIDE_GAP_DP) * SIDE_BY_SIDE_GAPS
        val padding = 2 * dockFrame(prefs, edgeToEdge = false, behindNav = false).padSide
        val count = prefs.dock.dockCount.coerceAtLeast(1)
        val slot = ((available - dp(SHARED_BAR_MIN_DP) - padding) / count)
            .coerceAtMost(dockSlotPx(prefs, tight = false))
        if (slot < dockSlotPx(prefs, tight = true)) return null
        val dock = slot * count + padding
        return SharedRow(available - dock, dock)
    }

    // A landscape dock on a row of its own: no wider than roomy slots need
    // and no wider than the cap near its portrait width, so three icons
    // don't spread across the screen; but never so narrow its icons lose
    // their tight slots, up to the window.
    // A tablet keeps the cap itself: its dock has room, and its bar matches.
    // Nebula: each narrower by its Width, a side margin of so many px.
    private fun stackedDockWidthPx(prefs: LauncherPrefs, cap: Int, margin: Int): Int {
        val width = sidewaysWidth(margin)
        if (com.jwlei.nebula.data.DeviceProfile.isWide(this)) return width.of(cap)
        val available = resources.displayMetrics.widthPixels - systemInsets.left - systemInsets.right
        val padding = 2 * dockFrame(prefs, edgeToEdge = false, behindNav = false).padSide
        val roomy = prefs.dock.dockCount * dockSlotPx(prefs, tight = false) + padding
        val tight = prefs.dock.dockCount * dockSlotPx(prefs, tight = true) + padding
        return width.ofDock(cap, roomy, tight, available)
    }

    private fun sidewaysWidth(margin: Int) =
        com.jwlei.nebula.ui.SidewaysWidth(margin, upright = dp(com.jwlei.nebula.ui.BarWidth.screenDp(this)))

    // The dock's margins and padding (DockFrame): a dock without a
    // background spans the width, so its slots stand on the grid's columns;
    // a background stands its own margin in from the edges, unless it runs
    // edge to edge, and its icons keep theirs.
    // Nebula: as the first run's home screen has it too (DockFrame.of).
    private fun dockFrame(prefs: LauncherPrefs, edgeToEdge: Boolean, behindNav: Boolean): DockFrame.Frame =
        DockFrame.of(
            prefs, resources.displayMetrics.density, edgeToEdge, behindNav, com.jwlei.nebula.ui.BarWidth.screenDp(this)
        )

    // Use the current margins and padding even on the first frame after
    // a settings change. The laid-out dock still has the old width then.
    private fun dockContentWidth(prefs: LauncherPrefs): Int {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        val slot = com.jwlei.nebula.ui.DockShape.slot(barPlacementOf(prefs, bar), prefs.dock.dockEnabled)
        val share = slot != null && slot != BarSlot.TOP && phoneSideBySide(prefs)
        val shared = if (share) sharedRowPx(prefs) else null
        // Nebula: the edges and the frame applyDockChrome gives it (DockShape, DockFrame).
        val edges = com.jwlei.nebula.ui.DockShape.edges(prefs, slot, shared != null)
        val frame = dockFrame(prefs, edgeToEdge = edges.toBottom, behindNav = edges.behindNav)
        val cap = landscapeChromeWidthPx()
        val window = resources.displayMetrics.widthPixels
        val available = window - systemInsets.left - systemInsets.right - 2 * frame.margin
        val width = when {
            shared != null -> shared.dock
            cap > 0 && !edges.toBottom -> minOf(stackedDockWidthPx(prefs, cap, frame.margin), available)
            else -> available
        }
        return (width - 2 * frame.padSide).coerceAtLeast(1)
    }

    // The icon box a dock item draws in. The scale rides in the box size
    // rather than in scaleX/scaleY so the row measures what it draws, and the
    // box never outgrows its slot - a seven-icon dock hands out slots narrower
    // than the 48dp base, and an oversized icon used to be clipped to them.
    override fun dockIconBoxPx(prefs: LauncherPrefs): Int {
        val box = if (prefs.dock.dockMatchDesktop) {
            desktopDrawnIconBoxPx(prefs)
        } else {
            (dp(ICON_BASE_DP) * prefs.dock.dockIconScale).toInt()
        }
        return IconFitRoom.dockBoxPx(box, dockSlotWidthPx)
    }

    // The desktop icon as the home screen actually draws it: a cell too small
    // for the icon size shrinks it into the cell (WorkspaceCanvas.IconFit),
    // and "Match desktop size" means the drawn size, not the size the bar
    // asks for - a matched dock kept the full size beside shrunken home icons
    // and looked a size larger (#383). The same arithmetic as the canvas, so
    // the two land on the same pixel. Before the home screen has been laid
    // out there is no cell to fit into; renderDock runs again once there is
    // (onCanvasRoomChanged).
    fun desktopDrawnIconBoxPx(prefs: LauncherPrefs): Int = IconFitRoom.desktopDrawnBoxPx(
        prefs.home.gridCols, prefs.home.gridRows, desktopIconBoxPx(prefs), dp(ICON_ITEM_PADDING_DP)
    )

    // The icon box a desktop item draws in, sized for the same reason. It has
    // no slot to stay inside: the canvas places an item by its centre, and a
    // big icon's item may be larger than its cell.
    override fun desktopIconBoxPx(prefs: LauncherPrefs): Int = (dp(ICON_BASE_DP) * prefs.icons.iconScale).toInt()

    // Dock visibility, background, scrims, the desktop search bar, and the
    // workspace/indicator insets that depend on them; guarded so repeat
    // emissions don't rebuild drawables.
    // Edge-to-edge: the window draws behind the status and navigation bars so
    // the wallpaper is unbroken. Nothing is consumed here - the drawer sheet,
    // the search overlay, the feed pane and the edit-mode overlay all run their
    // own listeners downstream of this one.
    private fun setUpEdgeToEdge() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Without SHORT_EDGES the window stops at the cutout in landscape,
        // leaving a bare strip down the camera edge. The listener below already
        // unions displayCutout() in, so content still clears the notch.
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, now ->
            val insets = dragStatusBar.insets(now)
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val corners = com.jwlei.nebula.ui.ScreenCorners.of(insets.toWindowInsets())
            if (bars != systemInsets || corners != screenCorners) {
                systemInsets = bars
                screenCorners = corners
                applyWindowInsets()
            }
            insets
        }
    }

    // Fans the current insets out to the chrome that is always present. The
    // dock, workspace, indicator and desktop bar take theirs inside
    // applyDockChrome, which already owns every margin on those views.
    private fun applyWindowInsets() {
        binding.scrimTop.updateLayoutParams { height = dp(96) + systemInsets.top }
        binding.scrimBottom.updateLayoutParams { height = dp(96) + systemInsets.bottom }
        binding.statusBarBand.updateLayoutParams { height = systemInsets.top }
        binding.navBarBand.updateLayoutParams { height = systemInsets.bottom }
        if (::drawer.isInitialized) drawer.setSystemInsets(systemInsets, screenCorners)
        binding.dropTargetBar.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = systemInsets.top + dp(16)
        }
        // applyDockChrome's guard key carries systemInsets, so this re-applies.
        applyDockChrome(viewModel.state.value.prefs)
    }

    // Nebula: a launcher mode has its own search, or room for a widget.
    private fun barPlacementOf(
        prefs: LauncherPrefs,
        bar: com.jwlei.nebula.ui.DesktopSearchBarConfig
    ): SearchBarPlacement = SearchBarPlacement.onHome(prefs, bar)

    private fun applyDockChrome(prefs: LauncherPrefs) {
        val key = listOf(
            prefs.dock.dockEnabled, prefs.dock.dockBgStyle, prefs.dock.dockBgOpacity, prefs.dock.dockBgRadius,
            prefs.dock.dockBgPill, prefs.dock.dockMargin,
            prefs.dock.dockOverlay, com.jwlei.nebula.ui.EdgeShade.of(prefs),
            prefs.colors.styleConfig, prefs.colors.paletteSource, prefs.colors.paletteSeed, prefs.icons.themedIcons,
            prefs.search.searchBarConfig, prefs.search.searchBarWidgetId, HomeScreens.mode(prefs),
            // Nebula: a restored bar widget waiting for its app is tried again as apps come.
            viewModel.state.value.iconGeneration.takeIf { widgets.searchBarWidgetWaits } ?: 0,
            prefs.dock.dockPaddingH, prefs.dock.dockPaddingV,
            prefs.dock.dockBgBehindNav,
            // What a landscape dock's width is worked out from.
            prefs.dock.dockCount, prefs.icons.iconScale, prefs.dock.dockIconScale, prefs.dock.dockMatchDesktop,
            swipeArrowWanted(prefs), prefs.labels.labelColor,
            prefs.home.pageIndicatorStyle != IndicatorStyle.NONE, prefs.home.desktopPaddingV,
            prefs.home.desktopPaddingBottom,
            systemInsets, dockHeightPx, com.jwlei.nebula.data.DockRows.expandable(prefs), isLandscape,
            // The corners a behind-nav dock takes, and the icons it keeps clear of them.
            screenCorners, dockIconBoxPx(prefs),
            // Nebula: blur turned on makes a background one that can draw it (Backdrop.apply).
            com.jwlei.nebula.ui.backdrop.BackdropStrength.homeScreen(prefs)
        )
        if (appliedDockChrome == key) return
        appliedDockChrome = key

        binding.dockBar.rowGap = dp(com.jwlei.nebula.ui.DockRowStack.gapDp(prefs))
        syncDockShown(prefs)
        val shade = com.jwlei.nebula.ui.EdgeShade.of(prefs)
        binding.scrimTop.visibility = if (shade.top) View.VISIBLE else View.GONE
        binding.scrimBottom.visibility = if (shade.bottom) View.VISIBLE else View.GONE
        // Desktop search bar placement. DOCK_ABOVE/DOCK_BELOW only exist
        // relative to a visible dock; PERSISTENT degrades to the bare bottom
        // when the dock is off. TOP is pinned under the status bar whatever
        // the dock does. WIDGET has no slot: the bar is a piece of a home
        // screen page then (BarPiece).
        val barConfig = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        val slot = com.jwlei.nebula.ui.DockShape.slot(barPlacementOf(prefs, barConfig), prefs.dock.dockEnabled)
        val barHeight = com.jwlei.nebula.ui.SearchBarHeight.of(this, barConfig)
        val topBar = if (slot == BarSlot.TOP) {
            BottomChrome.topBar(
                resources.displayMetrics.density, systemInsets.top,
                com.jwlei.nebula.ui.SearchBarGap.top(barConfig), barHeight
            )
        } else {
            null
        }
        // A Replace widget takes the bar's slot; the built-in bar steps aside
        // but keeps driving the slot's geometry below.
        val barWidget = if (slot == null) null else widgets.bindSearchBarWidget(prefs)
        binding.desktopSearchWidget.visibility =
            if (barWidget == null) View.GONE else View.VISIBLE
        binding.desktopSearchBar.visibility =
            if (slot == null || barWidget != null) View.GONE else View.VISIBLE
        if (::editMode.isInitialized) editMode.homeChrome.keepHidden()
        if (slot != null) {
            binding.desktopSearchBar.apply(
                barConfig,
                com.jwlei.nebula.ui.theme.Styles.resolve(this, prefs)
                    .of(com.jwlei.nebula.ui.theme.SurfaceId.SEARCH_BAR),
                com.jwlei.nebula.ui.theme.SurfaceShadows
                    .of(prefs, com.jwlei.nebula.ui.theme.SurfaceId.SEARCH_BAR),
                barHeight
            )
        }
        // A phone on its side shares one row between the bar (left) and the
        // dock (right): stacked, the two took a third of the short window
        // and the grid's icons shrank to half size to fit what was left.
        val shared = if (slot != null && topBar == null && phoneSideBySide(prefs)) sharedRowPx(prefs) else null
        val sideBySide = shared != null
        // Behind-nav mode drops the side and bottom margins so the background
        // slab runs flush to the window's bottom edge; with no side margin
        // the slab spans the full width and rests on the navigation bar
        // (DockShape.edges, which the Dock page's preview reads too).
        val edges = com.jwlei.nebula.ui.DockShape.edges(prefs, slot, sideBySide)
        val dockBehindNav = edges.behindNav
        val dockFullBleed = edges.fullBleed
        val frame = dockFrame(prefs, edgeToEdge = dockBehindNav || dockFullBleed, behindNav = dockBehindNav)
        val padV = frame.padTop
        val padBottom = frame.padBottom
        binding.dockBar.widgetReach = frame.widgetReach(dp(com.jwlei.nebula.ui.DockFrame.keptDp(prefs)))
        val dockPadLeft = frame.padSide + if (dockBehindNav) systemInsets.left else 0
        val dockPadRight = frame.padSide + if (dockBehindNav) systemInsets.right else 0
        // Behind the navigation bar the dock's bottom corners are the
        // screen's own, unless they are set round (Nebula: DockPill), as
        // the top ones are. Its top corners keep the Corner radius, square
        // at 0.
        val screenCornered = com.jwlei.nebula.ui.DockShape.screenCornered(prefs, edges, screenCorners)
        val dockRadius = if (prefs.dock.dockBgStyle == DockBgStyle.ROUNDED) {
            dp(com.jwlei.nebula.ui.DockShape.radiusDp(prefs, edges)).toFloat()
        } else {
            0f
        }
        val cornerRoom = if (screenCornered) {
            dockCornerRoomPx(prefs, dockRadius.toInt(), padV, dockPadLeft, dockPadRight)
        } else {
            0
        }
        binding.dockBar.setPadding(
            dockPadLeft,
            padV + cornerRoom,
            dockPadRight,
            padBottom + if (dockBehindNav) systemInsets.bottom else 0
        )
        val density = resources.displayMetrics.density
        val arrowWanted = swipeArrowWanted(prefs)
        val arrow = if (arrowWanted) {
            SwipeArrowDrawable(density, com.jwlei.nebula.ui.WallpaperLabels.ink(this, prefs))
        } else {
            null
        }
        // Heights above the window bottom for the dock, the bar, the arrow,
        // the page indicator and the workspace's floor (BottomChrome). Before
        // the dock's first layout the old fixed bar height stands in;
        // behind-nav folds the navigation bar into the dock's own padding, so
        // the laid-out height counts it already.
        val chrome = BottomChrome.layout(
            BottomChrome.Spec(
                density = density,
                landscape = isLandscape,
                navInset = systemInsets.bottom,
                dockEnabled = prefs.dock.dockEnabled,
                dockOverlay = prefs.dock.dockOverlay,
                dockBehindNav = dockBehindNav,
                dockFullBleed = dockFullBleed,
                dockMargin = dp(com.jwlei.nebula.ui.theme.SurfaceSpacing.dockBottomMargin(prefs)),
                dockHeight = dockHeightPx.takeIf { it > 0 } ?: dp(72),
                dockIconInset = binding.dockBar.paddingTop + dp(DOCK_SLOT_PADDING_V_DP + DOCK_ITEM_PADDING_V_DP),
                dockBare = prefs.dock.dockBgStyle == DockBgStyle.NONE,
                slot = slot,
                arrowWanted = arrowWanted,
                arrowHeight = arrow?.intrinsicHeight ?: 0,
                indicatorOn = prefs.home.pageIndicatorStyle != IndicatorStyle.NONE,
                pagePadding = pagePaddingVPx(com.jwlei.nebula.ui.GridRoom.pageBottom(prefs), density, isLandscape),
                pageRoomSet = com.jwlei.nebula.ui.GridRoom.isSet(prefs),
                sideBySide = sideBySide,
                barGap = com.jwlei.nebula.ui.SearchBarGap.dockPx(barConfig, density),
                barHeight = barHeight,
                barGapUnder = com.jwlei.nebula.ui.SearchBarGap.dockPx(barConfig, density, under = true),
                dockIconFoot = padBottom + dp(DOCK_SLOT_PADDING_V_DP + DOCK_ITEM_PADDING_V_DP),
                barFoot = com.jwlei.nebula.ui.SearchBarFoot.px(barConfig, density)
            )
        )
        val dockParams = binding.dockBar.layoutParams as ViewGroup.MarginLayoutParams
        dockParams.bottomMargin = chrome.dockBottom
        dockParams.leftMargin = if (dockBehindNav) 0 else frame.margin + systemInsets.left
        dockParams.rightMargin = if (dockBehindNav) 0 else frame.margin + systemInsets.right
        // Landscape: the slots share the bar's width by weight, so a bar that
        // spans a window twice as wide leaves the same icons stranded a
        // half-screen apart. Cap the bar near its portrait width and centre
        // it, so the dock reads as one row rather than a scattered line. The
        // edge-to-edge background styles are the exception - a slab that
        // stops short of the edges is not the thing they are asking for.
        val dockCap = landscapeChromeWidthPx()
        if (shared != null) {
            dockParams.width = shared.dock
            // The bar's 16dp, mirrored at the other edge.
            dockParams.rightMargin = dp(SIDE_BY_SIDE_GAP_DP) + systemInsets.right
            (dockParams as? androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams)
                ?.gravity = Gravity.BOTTOM or Gravity.END
        } else if (dockCap > 0 && !edges.toBottom) {
            dockParams.width = stackedDockWidthPx(prefs, dockCap, frame.margin)
            (dockParams as? androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams)
                ?.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        } else {
            dockParams.width = ViewGroup.LayoutParams.MATCH_PARENT
            (dockParams as? androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams)
                ?.gravity = Gravity.BOTTOM
        }
        binding.dockBar.layoutParams = dockParams

        val barParams = binding.desktopSearchBar.layoutParams as ViewGroup.MarginLayoutParams
        barParams.bottomMargin = if (topBar != null) 0 else chrome.barBottom
        barParams.topMargin = topBar?.barTop ?: 0
        // Sharing its row with the dock, the bar keeps that row's own gaps.
        val barSide = dp(
            if (shared != null) SIDE_BY_SIDE_GAP_DP else com.jwlei.nebula.ui.theme.SurfaceSpacing.barSide(
                prefs, com.jwlei.nebula.ui.BarWidth.screenDp(this)
            )
        )
        barParams.leftMargin = barSide + systemInsets.left
        barParams.rightMargin = barSide + systemInsets.right
        // Same landscape cap the dock takes: a search field running the full
        // width of a landscape window is a very long, very empty box.
        // Nebula: narrower by its Width there too (SidewaysWidth).
        // Side by side it takes what the dock leaves of the row, at the start.
        val barWidth = when {
            shared != null -> shared.bar
            dockCap > 0 -> sidewaysWidth(barSide).of(dockCap)
            else -> ViewGroup.LayoutParams.MATCH_PARENT
        }
        val barEdge = if (topBar != null) Gravity.TOP else Gravity.BOTTOM
        val barGravity = when {
            shared != null -> barEdge or Gravity.START
            dockCap > 0 -> barEdge or Gravity.CENTER_HORIZONTAL
            else -> barEdge
        }
        barParams.width = barWidth
        // Rounded as the layout file's own height is.
        barParams.height = (barHeight * density).roundToInt()
        (barParams as? androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams)
            ?.gravity = barGravity
        binding.desktopSearchBar.layoutParams = barParams
        binding.desktopSearchWidget.layoutParams =
            (binding.desktopSearchWidget.layoutParams as ViewGroup.MarginLayoutParams).apply {
                bottomMargin = barParams.bottomMargin
                topMargin = barParams.topMargin
                leftMargin = barParams.leftMargin
                rightMargin = barParams.rightMargin
                width = barWidth
                height = barParams.height
                (this as? androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams)
                    ?.gravity = barGravity
            }

        if (arrow != null) {
            binding.dockSwipeIndicator.setImageDrawable(arrow)
            binding.dockSwipeIndicator.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = chrome.arrowBottom
            }
        }
        val pagerParams = binding.workspacePager.layoutParams as ViewGroup.MarginLayoutParams
        pagerParams.bottomMargin = chrome.pagerBottom
        pagerParams.topMargin = topBar?.pagerTop ?: systemInsets.top
        pagerParams.leftMargin = systemInsets.left
        pagerParams.rightMargin = systemInsets.right
        binding.workspacePager.layoutParams = pagerParams
        val indicatorParams = binding.pageIndicator.layoutParams as ViewGroup.MarginLayoutParams
        indicatorParams.bottomMargin = chrome.indicatorBottom
        indicatorParams.leftMargin = systemInsets.left
        indicatorParams.rightMargin = systemInsets.right
        binding.pageIndicator.layoutParams = indicatorParams

        // The Home surface: a color over the wallpaper, under everything on the
        // home screen. Transparent until one is picked, so the wallpaper shows.
        binding.root.setBackgroundColor(
            com.jwlei.nebula.ui.theme.Styles.resolve(this, prefs)
                .of(com.jwlei.nebula.ui.theme.SurfaceId.HOME).surface
        )
        com.jwlei.nebula.ui.backdrop.Backdrop
            .apply(binding.root, com.jwlei.nebula.ui.theme.SurfaceId.HOME)
        val resolvedDock = com.jwlei.nebula.ui.theme.Styles.resolve(this, prefs)
            .of(com.jwlei.nebula.ui.theme.SurfaceId.DOCK)
        // [TL, TR, BR, BL]. A dock behind the navigation bar meets the
        // screen's bottom corners, so its bottom ones take the screen's
        // radius on their side; its top ones are the Background radius the
        // user set. Where the phone reports none, a square bottom as before.
        // Nebula: one that folds keeps the folded dock's corners expanded.
        val dockRadii = com.jwlei.nebula.ui.DockShape.radii(prefs, edges, screenCorners, dockRadius).let {
            val folds = com.jwlei.nebula.data.DockRows.expandable(prefs)
            if (folds) com.jwlei.nebula.ui.DockShape.heldToFolded(it, dockHeightPx) else it
        }
        binding.dockBar.background = when (prefs.dock.dockBgStyle) {
            DockBgStyle.NONE -> null
            DockBgStyle.ROUNDED, DockBgStyle.SQUARE ->
                com.jwlei.nebula.ui.theme.SurfaceShapes.background(
                    resolvedDock.surface, dockRadii, dockRadius, com.jwlei.nebula.ui.theme.SurfaceId.DOCK
                )
        }
        com.jwlei.nebula.ui.backdrop.Backdrop
            .apply(binding.dockBar, com.jwlei.nebula.ui.theme.SurfaceId.DOCK)
        // Nebula: its shadow round the background (SurfaceShadows), none
        // without one; the root doesn't clip it.
        val dockShadow = com.jwlei.nebula.ui.backdrop.CastShadow
            .painted(binding.dockBar, prefs, com.jwlei.nebula.ui.theme.SurfaceId.DOCK)
        com.jwlei.nebula.ui.backdrop.CastShadow
            .on(binding.dockBar, com.jwlei.nebula.ui.theme.SurfaceId.DOCK, dockShadow, prefs)
        // As a view: the dock's border may run along some sides only.
        com.jwlei.nebula.ui.theme.SurfaceBorder
            .apply(binding.dockBar, resolvedDock.outline, resources.displayMetrics.density)
        // A moving page is held inside the background, corners and all.
        binding.dockBar.corners = if (prefs.dock.dockBgStyle == DockBgStyle.NONE) {
            FloatArray(dockRadii.size)
        } else {
            dockRadii
        }
    }

    // Extra top padding that keeps the end icons clear of a behind-nav dock's
    // top corners (DockShape.cornerRoomPx).
    private fun dockCornerRoomPx(prefs: LauncherPrefs, topRadius: Int, padTop: Int, padLeft: Int, padRight: Int): Int {
        val width = binding.root.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        val iconTop = padTop + dp(DOCK_SLOT_PADDING_V_DP + DOCK_ITEM_PADDING_V_DP)
        return com.jwlei.nebula.ui.DockShape.cornerRoomPx(
            topRadius,
            com.jwlei.nebula.ui.DockShape.Row(
                width, padLeft, padRight, prefs.dock.dockCount, dockIconBoxPx(prefs), iconTop
            )
        )
    }

    private fun openDrawer(forSearch: Boolean = false, forIndex: Boolean = false) {
        // Nebula: the A-Z list has every app itself, but not the index.
        if (!forSearch && !forIndex && homePieces.showAllApps()) return
        zoomWallpaperForDrawer(open = true)
        // Nebula: asked for again, so a launch before this no longer closes it.
        drawerAfterLaunch.forget()
        drawer.open(forSearch, instant = drawerOpensInstantly)
    }

    // Ramp the wallpaper zoom toward target (0 = normal, 1 = zoomed out).
    // Zooming in requires the pref; restoring to 0 is always allowed so a
    // mid-open pref flip can't strand a zoomed wallpaper.
    override fun animateWallpaperZoom(target: Float) {
        if (wallpaperZoomBroken) return
        val method = com.jwlei.nebula.ui.WallpaperZoom.method ?: return
        val prefs = viewModel.state.value.prefs
        if (target > 0f && (!prefs.home.wallpaperZoom || !Animations.enabled(prefs))) return
        val token = binding.root.windowToken ?: return
        if (target == wallpaperZoomTarget) return
        wallpaperZoomTarget = target
        wallpaperZoomAnimator?.cancel()
        // Sent from a background thread (WallpaperOffsets): each is a binder
        // call, per frame of the ramp. A service that throws stops the zoom.
        val onFail: () -> Unit = {
            wallpaperZoomBroken = true
            wallpaperZoomAnimator?.cancel()
        }
        if (!Animations.enabled(prefs)) {
            // Restore-to-0 still applies (a mid-open pref flip can't strand a
            // zoomed wallpaper), just without the ramp.
            wallpaperZoomValue = target
            com.jwlei.nebula.ui.WallpaperOffsets.zoom(this, token, method, target, onFail)
            return
        }
        wallpaperZoomAnimator = android.animation.ValueAnimator.ofFloat(wallpaperZoomValue, target).apply {
            duration = Animations.duration(prefs, WALLPAPER_ZOOM_MS)
            addUpdateListener { animator ->
                wallpaperZoomValue = animator.animatedValue as Float
                com.jwlei.nebula.ui.WallpaperOffsets.zoom(
                    this@LauncherActivity, token, method, wallpaperZoomValue, onFail
                )
            }
            start()
        }
    }

    // Nebula: with the drawer's None the wallpaper is where it ends at once,
    // as the drawer is: it zoomed on behind a drawer already open or gone.
    private fun zoomWallpaperForDrawer(open: Boolean) {
        animateWallpaperZoom(if (open) 1f else 0f)
        if (viewModel.state.value.prefs.drawer.drawerTransition == com.jwlei.nebula.ui.DrawerTransition.NONE) {
            wallpaperZoomAnimator?.takeIf { it.isStarted }?.end()
        }
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    private fun expandNotificationShade() {
        val statusBarService = getSystemService("statusbar") ?: return
        val statusBarManagerClass = runCatching {
            Class.forName("android.app.StatusBarManager")
        }.getOrElse { error ->
            Log.w("Nebula Launcher", "Unable to resolve StatusBarManager", error)
            return
        }

        val candidateMethods = listOf("expandNotificationsPanel", "expand")
        var lastError: Throwable? = null

        for (methodName in candidateMethods) {
            val method = runCatching {
                statusBarManagerClass.getMethod(methodName)
            }.getOrNull() ?: runCatching {
                statusBarManagerClass.getDeclaredMethod(methodName).apply { isAccessible = true }
            }.getOrNull()

            if (method != null) {
                val result = runCatching { method.invoke(statusBarService) }
                if (result.isSuccess) {
                    return
                }
                lastError = result.exceptionOrNull()
            }
        }

        Log.w("Nebula Launcher", "Unable to expand notification shade from launcher", lastError)
    }

    private fun hideDrawer(instant: Boolean = false) {
        drawer.hide(instant)
    }

    // Everything the home screen can have standing over its default page:
    // menus, popups, edit mode, the page previews, a widget resize frame, the
    // feed, the drawer, search and move mode - then the page itself. Two
    // callers: the home press, and the screen turning off (which keeps the
    // page, as does a press made in another app).
    //
    // Returns whether any of it was actually open, which the home press needs
    // to tell a press with a job to do from a second press with none.
    // keepDrawer spares the drawer alone (the drawerAutoClose pref), keepPage
    // the page (a press that only closed the private space's unlock prompt),
    // and animate = false makes the whole reset instant, for a screen nobody
    // is looking at. animateFolder is the folder card's own say: an open one
    // takes the launcher's focus, so a home press over it doesn't count as
    // made on the home screen, though that is on show. keepFolder spares the
    // folder card (Nebula: one left open behind an app, FolderBehindLaunch).
    private fun resetToHome(
        animate: Boolean,
        keepDrawer: Boolean,
        keepPage: Boolean = false,
        animateFolder: Boolean = animate,
        keepFolder: Boolean = false
    ): Boolean {
        var closed = false
        homeMenuDialog?.let {
            it.dismiss()
            closed = true
        }
        homeMenuDialog = null
        drag.activeItemPopup?.let {
            it.dismiss()
            closed = true
        }
        drag.activeItemPopup = null
        activeFolderPopup?.takeUnless { keepFolder }?.let {
            if (animateFolder) it.dismiss(animate = true) else it.dismissForAction(animate = false)
            closed = true
            activeFolderPopup = null
        }
        if (::editMode.isInitialized && editMode.isOpen) {
            editMode.exit(animate)
            closed = true
        }
        if (desktopPreviews.isShowing) {
            desktopPreviews.dismiss(instant = !animate)
            closed = true
        }
        if (widgets.dismissResizeFrame()) closed = true
        if (dockResize.dismiss()) closed = true
        if (finePositioning.dismiss()) closed = true
        if (homePieces.home(animate, keepPage)) closed = true
        reopenDockIfAutoClosed()
        if (::feed.isInitialized && feed.isOpen) {
            feed.close(instant = !animate)
            closed = true
        }
        // A drawer already sliding shut isn't closed by this press: its Home
        // action (open the drawer, by default) runs and turns it round.
        if (::drawer.isInitialized && drawer.isExpanded && !drawer.isClosing) {
            closed = true
            if (!keepDrawer) hideDrawer(instant = !animate)
        }
        if (::search.isInitialized && search.isOpen) {
            search.hide()
            closed = true
        }
        if (!keepPage) turnToPage(defaultPage(), animate)
        return closed
    }

    // Nebula: a turn to a page by its number. Scrolled there, the pager tells
    // the indicator and the wallpaper as it goes. At once it may tell them
    // nothing: with two pages both are always laid out, and the large dot
    // stayed on the page left behind.
    private fun turnToPage(page: Int, animate: Boolean) {
        if (animate) binding.workspacePager.turnTo(workspaceAdapter.centerPosition(page), true) else landOnPage(page)
    }

    private fun defaultPage(): Int {
        val model = viewModel.state.value.model
        return model.defaultPage.coerceIn(0, model.pageCount - 1)
    }

    // Where the model's default page sits in the pager (centred when looping).
    private fun defaultPagePosition(): Int = workspaceAdapter.centerPosition(defaultPage())

    // An action another app asked for (a gesture app, Tasker, a Nebula
    // action shortcut): not a Home press, so none of the home-press logic
    // below. It runs now when the home screen is already in front, or once
    // the window has focus when it is still coming up.
    private fun takeExternalAction(intent: Intent): Boolean {
        if (takeWallpaperAction(intent)) return true
        val bound = com.jwlei.nebula.gesture.ExternalActions.binding(
            intent.action, intent.getStringExtra(com.jwlei.nebula.gesture.ExternalActions.EXTRA_QUERY)
        ) ?: com.jwlei.nebula.ui.ExternalActions.read(intent)
        when {
            bound == null -> Unit
            hasWindowFocus() && viewModel.state.value.loaded -> runExternalAction(bound)
            // From another app, an action that opens in the drawer (Search by
            // index, Open drawer) runs now, before the first frame: waiting
            // for focus, the home screen showed and the drawer slid over it.
            com.jwlei.nebula.gesture.ExternalActions.opensInDrawer(bound) &&
                ::drawer.isInitialized && viewModel.state.value.loaded -> runExternalAction(bound, instant = true)
            // Not ready yet (the home screen is starting): it runs as the
            // layout comes in, the first frame held for it.
            com.jwlei.nebula.gesture.ExternalActions.opensInDrawer(bound) && ::binding.isInitialized -> {
                launchDrawerAction = bound
                launchDrawerHoldUntil = SystemClock.uptimeMillis() + LAUNCH_DRAWER_HOLD_MS
                binding.root.viewTreeObserver.addOnPreDrawListener(launchDrawerHold)
            }
            else -> waitingAction.hold(bound, SystemClock.elapsedRealtime(), fromElsewhere = startedSinceResume)
        }
        // One that isn't an action offered to other apps only brings the launcher up.
        return bound != null || intent.action == com.jwlei.nebula.ui.ExternalActions.ACTION_RUN
    }

    // Whatever was open over the home screen closes first, on the page it is
    // on, so the action opens as from a gesture there. An open drawer stays
    // for an action that opens in it (Search by index, Open drawer), started
    // over: closed and opened again, the home screen showed in between.
    private fun runLaunchDrawerAction() {
        val bound = launchDrawerAction ?: return
        launchDrawerAction = null
        runExternalAction(bound, instant = true)
    }

    // instant: the drawer it opens comes up with no slide.
    private fun runExternalAction(bound: com.jwlei.nebula.gesture.GestureBinding, instant: Boolean = false) {
        com.jwlei.nebula.ui.OpenDialogs.dismissAll(this)
        val keepDrawer = com.jwlei.nebula.gesture.ExternalActions.opensInDrawer(bound) &&
            ::drawer.isInitialized && drawer.isExpanded && !drawer.isClosing
        resetToHome(animate = false, keepDrawer = keepDrawer, keepPage = true)
        if (keepDrawer) drawer.startOver()
        drawerOpensInstantly = instant
        waitingAction.ran(bound)
        try {
            actions.run(bound)
        } finally {
            drawerOpensInstantly = false
        }
    }

    // Nebula: Settings' Add widget, taken off the intent either way.
    private fun takeAddFeedWidget(intent: Intent): Boolean {
        val asked = intent.getBooleanExtra(EXTRA_ADD_FEED_WIDGET, false)
        intent.removeExtra(EXTRA_ADD_FEED_WIDGET)
        return asked && com.jwlei.nebula.ui.OwnIntents.isOwn(this, intent)
    }

    override fun onNewIntent(intent: Intent) {
        com.jwlei.nebula.ui.OutsideIntent.unpack(intent)
        super.onNewIntent(intent)
        // Nebula: an icon's tap still waiting on its double tap is off: the
        // press (Home, an action) came after it.
        IconDoubleTap.cancelPending()
        com.jwlei.nebula.widget.WidgetTapHold.cancelPending()
        // Another app's action (#591) is not a home press.
        if (takeExternalAction(intent)) return
        onHomeIntent(intent)
        if (startedSinceResume) appReturn?.readGesture(intent)
    }

    private fun onHomeIntent(intent: Intent) {
        // Home puts an icon being moved (Move item) down where it was, and
        // calls off another app's action that has not run yet.
        moveMode.cancel()
        waitingAction.drop()
        finePositionAsk.drop()
        // Nebula: a widget's Fine positioning, from its page in Settings.
        com.jwlei.nebula.ui.FinePositionAsk.take(this, intent)?.let { itemId ->
            com.jwlei.nebula.ui.OpenDialogs.dismissAll(this)
            resetToHome(animate = false, keepDrawer = false, keepPage = true)
            finePositionAsk.ask(itemId)
            return
        }
        // Settings' Add card chose a widget: the feed opens and the picker
        // comes up over it (only the launcher can bind one).
        // Nebula: signed by Settings (OwnIntents), as any app can start this.
        if (takeAddFeedWidget(intent)) {
            com.jwlei.nebula.ui.OpenDialogs.dismissAll(this)
            if (viewModel.state.value.prefs.feed.feedEnabled) feed.open()
            cards.addWidget()
            return
        }
        reopenFirstRun()
        updateGuide.reopenAsHome()
        // Home press re-delivers MAIN/HOME to the singleTask instance: drawer
        // and menus close. cameFromBackground separates the two presses that
        // land here: one made on the home screen itself, and one made in another
        // app to get back to it. Only the first is a home press "on" the
        // launcher, and only it goes to the default page; from an app home
        // comes back on the page the user left (#317), unless Return to
        // default page is on. Either way it closes the drawer: one left open
        // behind an app (drawerAutoClose off) is for coming back by Back, by
        // closing the app or from the recents, and Remember position is only
        // about where the drawer next opens (#673). Nebula: unless Home is set
        // to come back to it, or a folder in it is kept open (keepsDrawer).
        val cameFromBackground = startedSinceResume
        val onHome = pressedOnHome(intent)
        // Read before the reset moves the pager off it.
        // The dock counts too: a press on home with the dock on a side page
        // brings it back to its main page rather than running the action.
        val wasOnDefaultPage = binding.workspacePager.currentItem == defaultPagePosition() && dockPage == 0
        // Whether this press had a job of its own. Anything dismissed by the
        // reset is what the press was for, so the home-button action stays out
        // of it.
        // A sheet or dialog left open is one too: the Edit sheet stayed up
        // and the drawer opened behind it (#91). `or`, so both run.
        // A private space card still waiting on its unlock is called off too,
        // and a swipe home over its unlock prompt is that prompt's close:
        // the home screen stays on its page under it (#135), even when the
        // prompt finished as the swipe began and the launcher is already
        // back in front.
        val promptClosed = privateSpaceCard.cancelPending()
        // With animations off (the launcher's or the system's) home lands
        // at once instead of scrolling past every page in between (#123).
        // From another app the launcher wasn't showing: whatever it closes
        // closes at once (#292), and the page stays put, or with Return to
        // default page on lands on the default page at once, as Launcher3's
        // does: scrolled, a slow return showed the pages in between (#292).
        // Nebula: the folder an app was opened from is still open, on its page,
        // as Back comes back to it, and so is the drawer a folder in it is over.
        val fromAnotherApp = pressedInAnotherApp(intent)
        val keepFolder = keepsFolder(fromAnotherApp)
        val keepPage = keepPageForHomePress(onHome, promptClosed, keepFolder)
        val scroll = Animations.scrollPages(viewModel.state.value.prefs) && !cameFromBackground &&
            !movesPageUnseen(onHome, keepPage)
        // A folder card the same swipe closed on its first touch (#110), read
        // after the reset, whose own closes don't count twice.
        val closed = com.jwlei.nebula.ui.OpenDialogs.dismissAll(this) or
            // Nebula: the drawer's sort menu stayed up over the home screen.
            com.jwlei.nebula.ui.ChoiceMenu.dismissCurrent() or
            resetToHome(
                scroll, keepDrawer = keepsDrawer(keepFolder, fromAnotherApp), keepPage = keepPage,
                animateFolder = !cameFromBackground, keepFolder = keepFolder
            ) or
            cardSwipeClose.takeFor(SystemClock.uptimeMillis()) or promptClosed or
            dockFoldLaunch.home(fromAnotherApp, SystemClock.uptimeMillis())
        // A press on the home screen itself also slides the dock back to its
        // main page. One made in another app leaves it, unless onStop already
        // put it there (Remember position off).
        if (onHome && !promptClosed) showMainDockPage(animate = scroll)
        // The double-home action: pressing home when there was nothing to
        // close and nowhere to scroll runs the configured action instead of
        // no-opping; dispatch reuses the gesture action path.
        // Three things have to hold for the press to count as that second
        // press: the launcher was already what the user was looking at (a
        // press made in another app is how you GET home, not a press on it),
        // it was already showing the main page, and nothing above needed
        // closing - a drag in flight included.
        val prefs = viewModel.state.value.prefs
        val reachedHome = wasOnDefaultPage || !prefs.gestures.homeButtonOnMainPage
        if (onHome && reachedHome && !closed && !drag.isActive) {
            actions.run(HomeButtonAction.effective(prefs.gestures.homeButtonAction))
        }
    }

    // A home press made on the home screen: the launcher was in front, with
    // its window focused for a moment, and no bring to front: a swipe home from the
    // system's recents screen sends more home intents after the launcher has
    // resumed but before it has focus, which went to the default page and ran
    // the home-button action (#317).
    private fun pressedOnHome(intent: Intent): Boolean =
        !startedSinceResume && hasWindowFocus() &&
            SystemClock.uptimeMillis() - focusGainedAt > HOME_FOCUS_SETTLE_MS &&
            intent.flags and Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT == 0

    // Whether a home press leaves the page where it is: one that only closed
    // the private space's unlock prompt does, or that comes back to a folder
    // open on it (keepFolder), and so does one made in another app unless Return to
    // default page is on (#317).
    private fun keepPageForHomePress(onHome: Boolean, promptClosed: Boolean, keepFolder: Boolean): Boolean =
        promptClosed || keepFolder || (!onHome && !viewModel.state.value.prefs.gestures.homeReturnToDefaultPage)

    // Nebula: behind another app the launcher was stopped, or, with Home
    // pressed before the app had covered it, is brought to the front.
    private fun pressedInAnotherApp(intent: Intent): Boolean =
        startedSinceResume || intent.flags and Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT != 0

    // Nebula: whether the open folder is one to come back to from an app.
    private fun keepsFolder(fromAnotherApp: Boolean): Boolean =
        folderBehindLaunch.staysOpen(activeFolderPopup, fromAnotherApp, SystemClock.uptimeMillis())

    // Nebula: whether the drawer stays too, under the folder that does.
    private fun folderKeepsDrawer(keepFolder: Boolean): Boolean =
        keepFolder && folderBehindLaunch.holdsDrawer(activeFolderPopup)

    // Nebula: whether a Home press leaves the drawer open.
    private fun keepsDrawer(keepFolder: Boolean, fromAnotherApp: Boolean): Boolean = drawerBehindLaunch.staysOpen(
        homeCloses = viewModel.state.value.prefs.drawer.drawerHomeCloses,
        underFolder = folderKeepsDrawer(keepFolder), fromAnotherApp, SystemClock.uptimeMillis()
    )

    // Nebula: a folder of the drawer's was opened: over the drawer, or from a
    // widget or search over the home screen, with no drawer to hold.
    private fun noteDrawerFolder(popup: android.widget.PopupWindow?) =
        folderBehindLaunch.openedInDrawer(popup.takeIf { folderOver() == com.jwlei.nebula.ui.FolderOver.DRAWER })

    // Nebula: a launch, once it is on its way. The private space's card is no
    // folder, and Home closes it as before.
    private fun noteFolderBehindLaunch() =
        folderBehindLaunch.launched(activeFolderPopup?.takeUnless(privateSpaceCard::isCard))

    // A page change the user didn't ask for on the home screen itself (Return
    // to default page), made at once rather than scrolled.
    private fun movesPageUnseen(onHome: Boolean, keepPage: Boolean): Boolean = !onHome && !keepPage

    // Nebula: the app of a row or icon just tapped, which the lock's prompt
    // may name as the screen did (LockPrompt); a gesture's goes to launchApp.
    // labeled: for a card, whose tap comes without its view.
    private fun launchTapped(app: LaunchableApp, from: View? = null, labeled: Boolean = false) {
        val name = com.jwlei.nebula.ui.LockPrompt.nameOf(app.label, viewModel.overrideFor(app))
        launchApp(app, from, name?.takeIf { labeled || com.jwlei.nebula.ui.LockPrompt.reads(from, it) })
    }

    private fun launchApp(app: LaunchableApp, anchor: View? = null, shownAs: String? = null) {
        // Nebula: a shortcut in the drawer's list (DrawerShortcuts).
        DrawerShortcuts.idOf(app.className)?.let { id ->
            launchShortcut(app.packageName, id, app.userSerial, anchor) { viewModel.noteLaunch(app) }
            return
        }
        // Nebula: a locked app asks for the phone's lock first (AppLock).
        val key = viewModel.hiddenKey(app)
        val asked = com.jwlei.nebula.ui.LockPrompt { shownAs }
        if (com.jwlei.nebula.ui.AppLock.guard(this, viewModel, key, asked) { launchApp(app, anchor) }) return
        launchWithAnimation(anchor, homeMotion.following { bounds, options ->
            runLogged("launch app") {
                val catalog = viewModel.appCatalog()
                val still = opensStill() &&
                    StillLaunch.started(this, app, catalog.ownSerial, bounds, options)
                if (!still) catalog.launchFollowing(app, bounds, options)
            }.onSuccess {
                val prefs = viewModel.state.value.prefs
                appReturn = if (bounds != null && com.jwlei.nebula.ui.OpenFromIcon.plays(prefs)) {
                    AppReturn.fromHome(app, anchor)
                } else null
                viewModel.noteLaunch(app)
                maybeAutoCloseDock()
                maybeAutoCloseDrawer()
                noteFolderBehindLaunch()
            }.onFailure {
                PillToast.makeText(this, getString(R.string.unable_to_launch, app.label), Toast.LENGTH_SHORT).show()
            }.isSuccess
        })
    }

    // drawerAutoClose: the drawer slides away behind the opening app or
    // shortcut; off keeps it open, so returning to the launcher (back/recents)
    // lands back in the drawer - and the screen turning off while that app is
    // in front leaves it alone too. A launch with no drawer open (home, dock,
    // gestures, the feed) leaves this nothing to do.
    // Nebula: on or off, a folder kept open in it holds it (closeDrawerAfterLaunch).
    private fun maybeAutoCloseDrawer() {
        if (!::drawer.isInitialized || !drawer.isExpanded) return
        val closes = viewModel.state.value.prefs.drawer.drawerAutoClose
        drawerBehindLaunch.launched(closes)
        if (closes) {
            // Nebula: once the app covers it (DrawerAfterLaunch); the keyboard goes now.
            drawer.hideKeyboardIfShowing()
            drawerAfterLaunch.launched()
        }
    }

    // Nebula: asked as it closes, not at the launch: a folder that closes with
    // the launch may only be gone after it.
    private fun closeDrawerAfterLaunch(instant: Boolean) {
        if (!folderBehindLaunch.holdsDrawer(activeFolderPopup)) hideDrawer(instant)
    }

    // Overlay-only auto-close: the dock hides after a launch and reappears
    // when home is re-entered (onNewIntent/onResume).
    // Nebula: and every launch folds the expanded dock, with Close after
    // launching on (dockCloseOnLaunch): expanded, there is nothing to launch
    // from but the dock, a folder opened from it, and a gesture.
    private fun maybeAutoCloseDock() {
        dockFoldLaunch.launched()
        val prefs = viewModel.state.value.prefs
        if (!prefs.dock.dockEnabled || !prefs.dock.dockOverlay || !prefs.dock.dockAutoClose) return
        foldDockLeavingHome()
        dockAutoClosed = true
        binding.dockBar.visibility = View.GONE
        syncSwipeArrow(prefs)
    }

    private fun reopenDockIfAutoClosed() {
        dockAutoClosed = false
        // Closed or not: Show dock in Settings brings a hidden dock back with
        // no setting changed (DockHide).
        val state = viewModel.state.value
        if (::binding.isInitialized && state.loaded) syncDockShown(state.prefs)
    }

    // The dock out of sight or not: off, closed behind the drawer, or hidden
    // by its action (DockHide). Visibility only, its margins stay.
    private fun syncDockShown(prefs: LauncherPrefs) {
        val shown = prefs.dock.dockEnabled && !dockAutoClosed && !com.jwlei.nebula.ui.DockHide.hidden
        binding.dockBar.visibility = if (shown) View.VISIBLE else View.GONE
        syncSwipeArrow(prefs)
    }

    // TOGGLE_DOCK action: transient visibility flip, mirroring the overlay
    // auto-close behavior (reserved margins stay, so no workspace relayout).
    private fun toggleDock() {
        if (!viewModel.state.value.prefs.dock.dockEnabled) return
        com.jwlei.nebula.ui.DockHide.toggle()
        if (com.jwlei.nebula.ui.DockHide.hidden) foldDockLeavingHome()
        syncDockShown(viewModel.state.value.prefs)
    }

    // The swipe indicator belongs to a swipe up that opens the drawer, and
    // points at the dock: it is only wanted with both.
    private fun swipeArrowWanted(prefs: LauncherPrefs): Boolean =
        prefs.drawer.drawerSwipeIndicator && prefs.dock.dockEnabled &&
            GestureDefaults.swipeUpOpensDrawer(prefs.gestures.gestureBindings)

    // It hides and comes back with the dock (auto-close, the dock toggle),
    // keeping its strip as the dock keeps its margins.
    // Nebula: and not over a folded dock that expands: a swipe up from the
    // dock expands it then, and opens the drawer once it is expanded, where
    // the arrow is back, above the rows that came.
    private fun syncSwipeArrow(prefs: LauncherPrefs) {
        val shown = swipeArrowWanted(prefs) && binding.dockBar.visibility == View.VISIBLE &&
            !dockFoldTouch.expandsOnSwipe
        binding.dockSwipeIndicator.visibility = if (shown) View.VISIBLE else View.GONE
    }

    // The app-open transition. Single choke point: every app, shortcut and
    // intent launch routes through here, so the launchAnimation pref and the
    // disable-animations switch apply everywhere. [launch] starts the app
    // with the icon's screen bounds and the transition's options, and says
    // whether it did. Circle fills first. Adaptive icon moves with the launch.
    private fun launchWithAnimation(item: View?, launch: (Rect?, android.os.Bundle?) -> Boolean) {
        launchPrelude.finishReturn()
        // A tap while another launch's prelude plays.
        if (launchPrelude.isBusy || homeMotion.isOpening) return
        appReturn = null
        val prefs = viewModel.state.value.prefs
        // With animations off: no transition at all. Recent Android needs the
        // intent's own flag for that too (StillLaunch, launchIntentUri).
        val none = if (Animations.enabled(prefs)) null else
            android.app.ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()
        // From the icon, as Launcher3's opens, rather than the whole item: a
        // desktop icon spans its cell, label and all.
        // Nebula: wherever it is (LaunchIcon). An item that shows none, a row of
        // a list with its icons off, has nothing to carry and opens as with Zoom.
        val icon = item?.let(com.jwlei.nebula.ui.LaunchIcon::shownIn)
        val anchor = icon ?: item
        if (anchor == null || anchor.width == 0 || anchor.height == 0) {
            launch(null, none)
            return
        }
        val bounds = anchor.screenRect()
        if (none != null) {
            launch(bounds, none)
            return
        }
        val style = prefs.screen.launchAnimation
        if (icon != null && launchOnCard(style, icon, bounds, launch)) return
        // Nebula: no picture of an icon not laid out yet (a tap as the home
        // screen comes back): it opens by the style's own options below.
        val snapshot = if (style == LaunchAnimation.CIRCLE || style == LaunchAnimation.ADAPTIVE_ICON && icon != null) {
            runLogged("draw launch icon") { anchor.takeIf { it.isLaidOut }?.drawToBitmap() }.getOrNull()
        } else {
            null
        }
        if (snapshot == null) {
            launch(bounds, runLogged("build launch options") { launchOptions(style, anchor) }.getOrNull())
            return
        }
        val root = IntArray(2).also { binding.root.getLocationOnScreen(it) }
        val rect = android.graphics.RectF(bounds).apply { offset(-root[0].toFloat(), -root[1].toFloat()) }
        homeMotion.opens(bounds)
        if (style == LaunchAnimation.CIRCLE) {
            val fillMs = Animations.duration(prefs, com.jwlei.nebula.ui.LaunchPrelude.CIRCLE_FILL_MS)
            launchPrelude.circle(rect.centerX(), rect.centerY(), launchColor(anchor, snapshot), fillMs) {
                if (!launch(bounds, launchOptions(style, anchor))) launchPrelude.clear()
            }
        } else {
            item?.let(com.jwlei.nebula.ui.OpenFromIcon::endPress)
            // Nebula: Open from icon off, the icon lifts first and the app
            // starts from where it got to.
            if (!com.jwlei.nebula.ui.OpenFromIcon.plays(prefs)) {
                val height = (item ?: anchor).height.toFloat()
                launchPrelude.liftIcon(anchor, rect, snapshot, height, Animations.factor(prefs)) { from ->
                    val lifted = com.jwlei.nebula.ui.OpenFromIcon.fromLifted(binding.root, from)
                    if (!launch(bounds, lifted)) launchPrelude.clear()
                }
                return
            }
            // Ask immediately, from the pressed icon. The system gets the same
            // origin even when the next animation frame arrives late.
            val scaleUp = runLogged("build launch options") {
                android.app.ActivityOptions.makeScaleUpAnimation(
                    binding.root, rect.left.toInt(), rect.top.toInt(), bounds.width(), bounds.height()
                ).toBundle()
            }.getOrNull()
            if (launch(bounds, scaleUp)) {
                val cellHeight = (item ?: anchor).height.toFloat()
                launchPrelude.liftIcon(anchor, rect, snapshot, cellHeight, Animations.factor(prefs))
            }
        }
    }

    // Nebula: Circle's and the cards', from the icon without its badges.
    private fun launchColor(icon: View, picture: android.graphics.Bitmap): Int =
        com.jwlei.nebula.ui.LaunchIcon.color(icon, picture, viewModel.appCatalog().profileBadge::colorUnder)
            ?: android.graphics.Color.WHITE

    // Nebula: with no transition of the system's: animations off, or a card over
    // the screen, which was the animation.
    private fun opensStill(): Boolean =
        !Animations.enabled(viewModel.state.value.prefs) || launchPrelude.hasCard

    // Nebula: Icon to card and Rising card: the card fills the screen, then the
    // app comes in over it. False for the other styles, and for an icon that
    // can't be pictured, which opens as with Zoom.
    private fun launchOnCard(
        style: LaunchAnimation,
        anchor: View,
        bounds: Rect,
        launch: (Rect?, android.os.Bundle?) -> Boolean
    ): Boolean {
        val card = com.jwlei.nebula.ui.LaunchCard.of(style)
        val picture = card?.let {
            runLogged("draw launch icon") { com.jwlei.nebula.ui.LaunchCard.picture(anchor) }.getOrNull()
        }
        if (card == null || picture == null) return false
        val root = IntArray(2).also { binding.root.getLocationOnScreen(it) }
        val rect = android.graphics.RectF(bounds).apply { offset(-root[0].toFloat(), -root[1].toFloat()) }
        val color = launchColor(anchor, picture)
        val drawn = com.jwlei.nebula.ui.LaunchCardDrawable(
            card, rect, picture, color, resources.displayMetrics.density
        )
        val fillMs = Animations.duration(viewModel.state.value.prefs, com.jwlei.nebula.ui.LaunchCard.FILL_MS)
        homeMotion.opens(bounds)
        launchPrelude.card(drawn, fillMs) {
            if (!launch(bounds, com.jwlei.nebula.ui.LaunchCard.handOver(binding.root))) launchPrelude.clear()
        }
        return true
    }

    // Each style's options. Circle's is the fade the
    // app opens with once its circle has filled the screen; Adaptive icon
    // falls back to the plain scale-up when its icon can't be pictured.
    private fun launchOptions(style: LaunchAnimation, anchor: View): android.os.Bundle = when (style) {
        LaunchAnimation.SYSTEM, LaunchAnimation.REVEAL -> android.app.ActivityOptions
            .makeClipRevealAnimation(anchor, 0, 0, anchor.width, anchor.height)
        LaunchAnimation.ADAPTIVE_ICON, LaunchAnimation.ZOOM, LaunchAnimation.ICON_CARD,
        LaunchAnimation.RISING_CARD, LaunchAnimation.NEIGHBOURS_PART -> android.app.ActivityOptions
            .makeScaleUpAnimation(anchor, 0, 0, anchor.width, anchor.height)
        LaunchAnimation.CIRCLE -> android.app.ActivityOptions
            .makeCustomAnimation(this, R.anim.launch_fade_enter, R.anim.launch_fade_exit)
        // Recent Android skips a custom animation for an app that opens as its
        // own task, and plays its default instead of the two slides.
        LaunchAnimation.SLIDE_UP -> android.app.ActivityOptions
            .makeCustomAnimation(this, R.anim.launch_slide_up_enter, R.anim.launch_slide_up_exit)
        LaunchAnimation.SLIDE_LEFT -> android.app.ActivityOptions
            .makeCustomAnimation(this, R.anim.launch_slide_left_enter, R.anim.launch_slide_left_exit)
    }.toBundle()

    // Nebula: launchItem for the icon just tapped itself, which the lock's
    // prompt may name; not a folder's app opened from the folder's own icon.
    private fun launchTappedItem(item: LauncherItem, anchor: View? = null, labeled: Boolean = false) {
        val name = com.jwlei.nebula.ui.LockPrompt.nameOn(item, viewModel.overrideFor(item))
        launchItem(item, anchor, name?.takeIf { labeled || com.jwlei.nebula.ui.LockPrompt.reads(anchor, it) })
    }

    private fun launchItem(item: LauncherItem, anchor: View? = null, shownAs: String? = null) {
        when (item.itemType) {
            ItemType.FOLDER -> showFolderPopup(anchor ?: binding.root, item)
            ItemType.WIDGET -> Unit
            ItemType.APP -> item.toLaunchableApp()?.let { launchApp(it, anchor, shownAs) }
            ItemType.SHORTCUT -> {
                val uri = item.intentUri
                when {
                    uri != null -> {
                        val action = com.jwlei.nebula.gesture.ActionShortcut.decode(uri)
                        if (action != null) actions.run(action, anchor) else launchIntentUri(uri, anchor)
                    }
                    item.packageName != null && item.shortcutId != null ->
                        launchShortcut(item.packageName, item.shortcutId, item.userSerial, anchor)
                    else -> item.toLaunchableApp()?.let { launchApp(it, anchor) }
                }
            }
        }
    }

    // Long-press on a recent search. Pinning keeps the query as a home icon
    // that re-runs it - "make shortcuts from my recent searches".
    // The search-bar long press: swap the bar for a search widget, or jump
    // to the bar's own settings.
    private fun showSearchBarMenu(anchor: View) {
        val menu = newItemPopup()
        drag.activeItemPopup = menu
        menu.addRow(getString(R.string.search_bar_replace), R.drawable.ic_menu_resize, action = onOpenHome {
            widgets.showSearchWidgetPicker()
        })
        if (viewModel.state.value.prefs.search.searchBarWidgetId != 0) {
            menu.addRow(getString(R.string.search_bar_restore), R.drawable.ic_menu_remove, action = onOpenHome {
                widgets.restoreBuiltInSearchBar()
            })
        }
        // Nebula: onto this page as a piece, moved, resized and nudged as a
        // widget is (BarPiece); its fixed place is kept for the way back. Not
        // for a widget standing in for the bar: the piece is the bar itself.
        if (viewModel.state.value.prefs.search.searchBarWidgetId == 0) {
            val placeFreely = onOpenHome {
                val state = viewModel.state.value
                val bar = SearchBarConfig.decode(state.prefs.search.searchBarConfig).desktop
                val from = SearchBarPlacement.fromName(bar.placement)
                barSpot = state.currentPage to (from == SearchBarPlacement.TOP)
                viewModel.editDesktopBar { it.placedAt(SearchBarPlacement.WIDGET) }
                // There is one search bar: from here on it is on this page
                // alone, where a fixed one shows on every page.
                PillToast.makeText(this, R.string.search_bar_free_hint, Toast.LENGTH_LONG).show()
            }
            val label = getString(R.string.search_bar_place_free)
            menu.addRow(label, R.drawable.ic_menu_fine_position, placeFreely)
        }
        menu.addRow(getString(R.string.search_bar_settings), R.drawable.ic_menu_settings) {
            startActivity(
                Intent(this, SettingsActivity::class.java)
                    .putExtra(SettingsActivity.EXTRA_OPEN_SEARCH_BAR, true)
            )
        }
        menu.show(anchor, menuTouchX)
        menu.makeModal()
    }

    // The drawer search bar held (#217): Paste while the clipboard has text
    // and the field takes typing, and the bar's own settings page.
    private fun showDrawerSearchBarMenu(anchor: View) {
        val clipboard = getSystemService(android.content.ClipboardManager::class.java)
        // Only the clip's type is checked here: reading it shows the system's
        // "pasted" notice, so the text is read on the row's tap.
        val canPaste = drawer.searchTypable && clipboard?.hasPrimaryClip() == true &&
            clipboard.primaryClipDescription?.let {
                it.hasMimeType(android.content.ClipDescription.MIMETYPE_TEXT_PLAIN) ||
                    it.hasMimeType(android.content.ClipDescription.MIMETYPE_TEXT_HTML)
            } == true
        drawer.hideKeyboardForMenu()
        val menu = newItemPopup()
        drag.activeItemPopup = menu
        if (canPaste) {
            menu.addRow(getString(android.R.string.paste), R.drawable.ic_menu_paste) {
                val text = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
                    ?.getItemAt(0)?.coerceToText(this)
                if (!text.isNullOrBlank()) drawer.pasteIntoSearch(text)
            }
        }
        addLockedAppsRow(menu, anchor)
        // Nebula: here too, as the tab bar can be off (#42).
        com.jwlei.nebula.ui.DrawerLock.addRow(menu, this, viewModel)
        menu.addRow(getString(R.string.search_bar_settings), R.drawable.ic_menu_settings) {
            startActivity(
                Intent(this, SettingsActivity::class.java)
                    .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, R.string.drawer_search_bar)
            )
        }
        menu.show(anchor, menuTouchX)
        menu.makeModal()
    }

    // Nebula: the private-apps guard is a third way out.
    @Suppress("ReturnCount")
    private fun launchShortcut(
        packageName: String,
        shortcutId: String,
        userSerial: Long,
        anchor: View? = null,
        onOpened: () -> Unit = {}
    ) {
        // A paused work app's shortcut can't start (an app itself gets the
        // system's own prompt): offer to turn work apps back on instead.
        if (userSerial in viewModel.state.value.pausedWorkProfiles) {
            offerTurnOnWorkApps()
            return
        }
        // Nebula: a private app's shortcut opens the app, so it asks as the app does.
        if (com.jwlei.nebula.ui.PackageLock.guard(this, viewModel, userSerial, packageName) {
                launchShortcut(packageName, shortcutId, userSerial, anchor, onOpened)
            }
        ) return
        val launcherApps = getSystemService(LauncherApps::class.java) ?: return
        val user = viewModel.appCatalog().userForSerial(userSerial) ?: Process.myUserHandle()
        launchWithAnimation(anchor, homeMotion.following { bounds, options ->
            runLogged("launch shortcut") {
                launcherApps.startShortcut(packageName, shortcutId, bounds, options, user)
            }.onSuccess {
                onOpened()
                maybeAutoCloseDock()
                maybeAutoCloseDrawer()
                noteFolderBehindLaunch()
            }.onFailure {
                // A pin-only shortcut (an app's "add to home screen") doesn't
                // outlive the install that pinned it: a reinstall and restore
                // brings the icon back but not the shortcut, and only its app
                // can make it again.
                if (shortcutInfo(packageName, shortcutId, userSerial) == null) {
                    val app = installedApp(packageName, userSerial)?.label ?: packageName
                    PillToast.makeText(this, getString(R.string.shortcut_gone, app), Toast.LENGTH_LONG).show()
                } else {
                    PillToast.makeText(this, R.string.shortcut_failed, Toast.LENGTH_SHORT).show()
                }
            }.isSuccess
        })
    }

    private fun offerTurnOnWorkApps() {
        outlinedDialog(dialogColors())
            .setTitle(R.string.work_apps_paused_title)
            .setPositiveButton(R.string.work_apps_turn_on) { _, _ -> viewModel.setWorkPaused(false) }
            .setNegativeButton(R.string.cancel, null)
            .showTracked()
    }

    // Fires an arbitrary intent stored on an item (an activity chosen from the
    // picker, or a legacy created shortcut). Reuses the app-launch reveal.
    // Nebula: the private-apps guard is a third way out.
    @Suppress("ReturnCount")
    private fun launchIntentUri(uri: String, anchor: View?) {
        val intent = runLogged("read intent item") { Intent.parseUri(uri, Intent.URI_INTENT_SCHEME) }.getOrNull()
        if (intent == null) {
            PillToast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show()
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // Nebula: the icon only opens something. An intent read from a backup
        // (another launcher's too) could ask to hand a file of Nebula's on.
        intent.flags = intent.flags and com.jwlei.nebula.ui.IntentItems.GRANTS.inv()
        // Nebula: an activity of a private app asks as the app does.
        val target = intentTarget(intent)
        val own = viewModel.appCatalog().ownSerial
        if (com.jwlei.nebula.ui.PackageLock.guard(this, viewModel, own, target) { launchIntentUri(uri, anchor) }) {
            return
        }
        // A Direct dial shortcut places the call itself, which needs the
        // phone permission; ask once, then call (or dial, when refused).
        if (intent.action == Intent.ACTION_CALL &&
            checkSelfPermission(android.Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingCall = intent
            requestCallPermission.launch(android.Manifest.permission.CALL_PHONE)
            return
        }
        launchWithAnimation(anchor, homeMotion.following { bounds, options ->
            intent.sourceBounds = bounds
            if (opensStill()) intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
            runLogged("launch intent item") { startActivity(intent, options) }
                .onSuccess {
                    maybeAutoCloseDock()
                    noteFolderBehindLaunch()
                }
                .onFailure { PillToast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show() }
                .isSuccess
        })
    }

    // Nebula: the package an intent item opens. One with neither a component
    // nor a package (a legacy shortcut's view or dial intent) names it only
    // once resolved, and a private app's got past the lock without this.
    // The chooser ("android") is no app's.
    private fun intentTarget(intent: Intent): String? = com.jwlei.nebula.ui.PackageLock.targetOf(this, intent)

    // Nebula: App info's Open button starts the app, so a private app's
    // asks for the unlock as the app does.
    private fun openAppInfo(packageName: String, className: String?, userSerial: Long) {
        val open = { viewModel.appCatalog().openAppInfo(packageName, className, userSerial) }
        if (!com.jwlei.nebula.ui.PackageLock.guard(this, viewModel, userSerial, packageName, open)) open()
    }

    // The resolved POPUP surface styles every NebulaPopupMenu.
    private fun popupSurface(): com.jwlei.nebula.ui.theme.ResolvedSurface =
        com.jwlei.nebula.ui.theme.Styles.resolve(this, viewModel.state.value.prefs)
            .of(com.jwlei.nebula.ui.theme.SurfaceId.POPUP)

    // forItem: an app's, folder's or widget's own menu, whose actions can be
    // a row of icons (popupActionIcons); the smaller menus keep their labels.
    // tiles: its shortcuts can stand on tiles of their own (Group shortcuts).
    // rows: the optional ones it is set to have, the home screen's or the drawer's.
    private fun newItemPopup(
        forItem: Boolean = false, tiles: Boolean = true, rows: Set<PopupExtraRow> = homeExtras()
    ): NebulaPopupMenu {
        val menu = NebulaPopupMenu(
            this, popupSurface(), Animations.factor(viewModel.state.value.prefs),
            cardBackground = viewModel.state.value.prefs.menu.popupCardBg,
            style = viewModel.state.value.prefs.menu.popupStyle,
            groupShortcuts = tiles && viewModel.state.value.prefs.menu.popupGroupShortcuts
        )
        menu.onTouch = drag.lastPress::note
        menu.notifies = PopupExtraRow.NOTIFICATIONS in rows
        menu.actionIcons = forItem && viewModel.state.value.prefs.menu.popupActionIcons
        menu.lockedLook = viewModel.state.value.prefs.menu.lockedLook
        menu.room = com.jwlei.nebula.ui.PopupRoom.of(viewModel.state.value.prefs)
        menu.arrow = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).menuArrow
        menu.zone = com.jwlei.nebula.ui.MenuZone.of(viewModel.state.value.prefs)
        menu.zoneDivider = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).menuContextDivider
        menu.hint = com.jwlei.nebula.ui.MenuHintLook.of(viewModel.state.value.prefs)
        menu.entrance.look = com.jwlei.nebula.ui.MenuAnimation.of(viewModel.state.value.prefs)
        // Nebula: and its shadow, set on its page (SurfaceShadows).
        menu.shadow = com.jwlei.nebula.ui.theme.SurfaceShadows
            .of(viewModel.state.value.prefs, com.jwlei.nebula.ui.theme.SurfaceId.POPUP)
        // Same dismiss contract PopupMenu had; the armed-drag interplay
        // (activeItemPopup dismissal in routeItemGesture) relies on it.
        menu.setOnDismissListener { if (drag.activeItemPopup === menu) drag.activeItemPopup = null }
        return menu
    }

    // Up to two notification lines on top of the popup, gated by the pref and
    // by notification access (previews are empty without the listener). A
    // swiped line's place goes to the app's next notification, read fresh so
    // one cleared or posted meanwhile is skipped or shown.
    // Nebula: shortcutId, for an app shortcut's icon: only what is about it, as
    // its badge counts (#388). opened: closes what the menu was opened on, as a
    // shortcut's row does; the dock and the drawer go here, as after a launch.
    private fun addNotificationRows(
        menu: NebulaPopupMenu, packageName: String?, userSerial: Long, shortcutId: String? = null,
        opened: () -> Unit = {}
    ) {
        packageName ?: return
        val source = MenuNotifications.Source(packageName, userSerial, shortcutId)
        addNotificationRows(menu, listOf(source), opened) { null }
    }

    // Nebula: a folder's, of all the apps in it, the folders inside it too, as
    // its badge counts them; each with its app's icon (#39). The newest of
    // them all has the place an app's own has, and as many lines.
    private fun addFolderNotificationRows(
        menu: NebulaPopupMenu, sources: List<MenuNotifications.Source>, opened: () -> Unit = {}
    ) = addNotificationRows(menu, sources, opened) { source ->
        val app = installedApp(source.packageName, source.userSerial) ?: return@addNotificationRows null
        val icon = viewModel.appCatalog().let { it.cachedIcon(app) ?: it.iconFor(app) }
        // A copy: the drawer draws the cached one at its own size.
        icon?.let { NotificationLine.App(app.label, it.constantState?.newDrawable(resources) ?: it) }
    }

    private fun addNotificationRows(
        menu: NebulaPopupMenu,
        sources: List<MenuNotifications.Source>,
        opened: () -> Unit,
        appOf: (MenuNotifications.Source) -> NotificationLine.App?
    ) {
        if (!menu.notifies) return
        val shown = HashSet<String>()
        fun lineOf(waiting: MenuNotifications.Waiting): NotificationLine {
            val preview = waiting.preview
            shown += preview.key
            // A swipe clears it, unless the app made it one the shade won't.
            val clear: (() -> Unit)? = preview.clearKey?.let { key -> { NebulaNotificationListener.clear(key) } }
            val open = open@{
                // The app's own tap intent; a stale one just no-ops.
                val sent = runLogged("open notification") { preview.contentIntent?.let(PendingStarts::send) }
                if (sent.getOrNull() == null) return@open
                // Nebula: the shade clears one itself as it is tapped; sent from
                // here it stayed, and its badge with it.
                preview.tapClearKey?.let(NebulaNotificationListener::clear)
                // One that opens no screen (it only tells its app something)
                // would leave the dock hidden with nothing over the home
                // screen. Before Android 12 there is no asking.
                val opensScreen = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
                    preview.contentIntent?.isActivity == true
                if (opensScreen) {
                    maybeAutoCloseDock()
                    noteFolderBehindLaunch()
                }
                maybeAutoCloseDrawer()
                opened()
            }
            return NotificationLine(preview.title, preview.text, clear, open, appOf(waiting.source))
        }
        waitingNotifications(sources).take(NebulaNotificationListener.PREVIEWS_SHOWN)
            .forEach { menu.addNotification(lineOf(it)) }
        menu.nextNotification = {
            waitingNotifications(sources).firstOrNull { it.preview.key !in shown }?.let(::lineOf)
        }
    }

    // Nebula: none of a private app's before the unlock, which say what it holds.
    private fun waitingNotifications(sources: List<MenuNotifications.Source>) = MenuNotifications.newestFirst(
        sources,
        hidden = {
            com.jwlei.nebula.ui.PackageLock.hides(viewModel.state.value.prefs, it.userSerial, it.packageName)
        }
    ) {
        val user = viewModel.appCatalog().userForSerial(it.userSerial) ?: Process.myUserHandle()
        NebulaNotificationListener.previewsFor(it.packageName, user.hashCode(), it.shortcutId)
    }

    // Nebula: the apps and shortcuts of a home or dock folder, and a drawer folder's.
    private fun notificationSources(folder: LauncherItem) =
        viewModel.folderLeaves(folder.id).mapNotNull(MenuNotifications.Source::of)

    private fun notificationSources(folder: DrawerGroup, apps: List<LaunchableApp>) =
        viewModel.drawerFolderBadgeApps(folder, apps).map(MenuNotifications.Source::of)

    // Opt-in: the Edit sheet's tick list of drawer tabs and folders, one tap
    // from the drawer menu (#533). A private space app has none, and with no
    // groups yet there is nothing to tick.
    private fun addDrawerGroupsRow(
        menu: NebulaPopupMenu.Fold,
        extras: Set<PopupExtraRow>,
        app: LaunchableApp
    ) {
        if (PopupExtraRow.DRAWER_GROUPS !in extras || app.privateSpace || viewModel.drawerGroups().isEmpty()) return
        menu.addDrawerPlace(getString(R.string.drawer_tabs_folders), R.drawable.ic_menu_drawer_groups) {
            com.jwlei.nebula.ui.DrawerGroupsPick.pickNow(this, viewModel, app)
        }
    }

    // Nebula: the places in the drawer an app or a shortcut can go to. source:
    // the drawer folder's window it was held in, if any.
    private fun addDrawerPlaces(
        menu: NebulaPopupMenu.Fold,
        extras: Set<PopupExtraRow>,
        app: LaunchableApp,
        source: android.widget.PopupWindow?
    ) {
        addDrawerFolderRow(menu, app, source)
        addDrawerGroupsRow(menu, extras, app)
    }

    // One of them. A locked drawer still lists it, and says why it can't (#55).
    private fun NebulaPopupMenu.Fold.addDrawerPlace(
        label: CharSequence,
        icon: Int,
        full: CharSequence = label,
        go: () -> Unit
    ) = add(label, icon, onOpenDrawer(go), full)

    // Nebula: a new folder with the app, in the tab it was held in. Not from
    // search or an open folder, nor for the apps no personal tab shows.
    // Existing folder: one of the drawer folders the app is not in yet,
    // wherever the menu was opened.
    private fun addDrawerFolderRow(
        menu: NebulaPopupMenu.Fold, app: LaunchableApp, source: android.widget.PopupWindow?
    ) {
        val inList = drawerExpanded && source == null && !(::search.isInitialized && search.isOpen)
        val elsewhere = app.privateSpace || (app.work && viewModel.workTabActive())
        if (elsewhere) return
        val existing = com.jwlei.nebula.ui.ExistingFolder(this, viewModel)
        if (existing.open(app).isNotEmpty()) {
            val full = getString(R.string.add_to_existing_folder)
            menu.addDrawerPlace(getString(R.string.existing_folder), R.drawable.ic_menu_add, full) {
                existing.pick(app)
            }
        }
        addTabRow(menu, app, inList)
        // Nebula: nor from New while All is hidden, or All while it shows none:
        // no tab would show the folder.
        val unseen = drawer.groupShown == null &&
            (viewModel.allHidesFolders() || (drawer.newTabShown && viewModel.allTabHidden()))
        if (!inList || unseen) return
        menu.addDrawerPlace(getString(R.string.new_folder_group), R.drawable.ic_menu_new_folder) {
            newFolder.inDrawer(drawer.groupShown, app)
        }
    }

    // Add to > Tab: the drawer's tabs, to move the app to one (TabMove), from
    // the tab it was held in; from anywhere else, as if from All. Only while
    // the drawer has group tabs.
    private fun addTabRow(menu: NebulaPopupMenu.Fold, app: LaunchableApp, inList: Boolean) {
        if (viewModel.drawerTabGroups().isEmpty()) return
        val shown = if (inList) drawer.groupShown else null
        val fromNew = inList && drawer.newTabShown
        val full = getString(R.string.move_to_tab)
        menu.addDrawerPlace(getString(R.string.tab_short), R.drawable.ic_menu_add, full) {
            if (fromNew) drawer.tabMove.pickFromNew(app) else drawer.tabMove.pick(app, shown)
        }
    }

    // Nebula: Uninstall, where a menu is set to have it; it ends the menu
    // (MenuPlace), after a home icon's Remove. A system app's is dimmed and
    // says why.
    private fun addUninstallRow(menu: NebulaPopupMenu, extras: Set<PopupExtraRow>, app: LaunchableApp) {
        if (PopupExtraRow.UNINSTALL !in extras) return
        val system = isSystemApp(app)
        menu.addRow(getString(R.string.uninstall), R.drawable.ic_menu_uninstall, MenuPlace.REMOVE, dimmed = system) {
            uninstallApp(app, system)
        }
    }

    // Nebula: App info, Remove and Widgets, where a menu is set to have them.
    private fun addAppInfoRow(
        menu: NebulaPopupMenu, extras: Set<PopupExtraRow>, packageName: String, className: String?, userSerial: Long
    ) {
        if (PopupExtraRow.APP_INFO !in extras) return
        menu.addRow(getString(R.string.app_info), R.drawable.ic_menu_info, MenuPlace.APP_INFO) {
            openAppInfo(packageName, className, userSerial)
        }
    }

    // Nebula: a row's action that changes the home screen, or the drawer:
    // locked, it brings up the padlock first (DesktopLock.guarded).
    private fun onOpenHome(action: () -> Unit) = DesktopLock.guarded(this, viewModel, action = action)

    private fun onOpenDrawer(action: () -> Unit) = DrawerLock.guarded(this, viewModel, action = action)

    // Nebula: for what leaves the home screen for the drawer: either lock keeps it.
    private fun onOpenBoth(action: () -> Unit): com.jwlei.nebula.ui.LockableAction {
        val drawer = onOpenDrawer(action)
        val home = DesktopLock.guarded(this, viewModel, action = drawer.run)
        return com.jwlei.nebula.ui.LockableAction(home.hidden || drawer.hidden, home.locked || drawer.locked, home.run)
    }

    // Nebula: the same for what no menu row asks for: whether a lock refuses it,
    // with the padlock up.
    private fun refusedHome(then: (() -> Unit)? = null) = DesktopLock.refused(this, viewModel, then = then)

    private fun refusedDrawer(then: () -> Unit) = DrawerLock.refused(this, viewModel, then = then)

    override fun notePress(event: MotionEvent) = drag.lastPress.note(event)

    // Nebula: the padlock over the home screen, the drawer, an open folder or a
    // sheet (LockPad), one of the launcher's menus.
    override fun showLockPad(
        from: View?, card: (NebulaPopupMenu) -> com.jwlei.nebula.ui.LockCard
    ) {
        // Asked for in a sheet, over the sheet.
        val over = from?.rootView?.takeIf { it.isAttachedToWindow && it.isApplicationWindow } ?: binding.root
        val inPlace = viewModel.state.value.prefs.menu.padlockPlace == com.jwlei.nebula.ui.PadlockPlace.IN_PLACE
        // Nothing was pressed for a screen reader's or a keyboard's.
        val press = if (inPlace) drag.lastPress.point() else null
        drag.activeItemPopup?.dismiss()
        val menu = newItemPopup(tiles = false)
        val pad = card(menu)
        menu.addPanel(pad)
        if (press == null) menu.showCentred(over) else pad.showUnder(press, menu, over)
        drag.activeItemPopup = menu
        menu.makeModal()
        menu.dimBehind(LockPad.DIM)
    }

    private fun addRemoveRow(menu: NebulaPopupMenu, remove: () -> Unit) {
        if (PopupExtraRow.REMOVE !in homeExtras()) return
        val action = onOpenHome(remove)
        menu.addRow(getString(R.string.remove), R.drawable.ic_menu_remove_item, action, MenuPlace.REMOVE)
    }

    // The app's own widgets, for one that has any. before: closes the folder
    // it is in.
    private fun addWidgetsRow(
        menu: NebulaPopupMenu, item: LauncherItem, before: () -> Unit = {}
    ) {
        val pkg = item.packageName?.takeIf { item.itemType == ItemType.APP } ?: return
        if (PopupExtraRow.WIDGETS !in homeExtras() ||
            !com.jwlei.nebula.ui.WidgetPickerGroups.offersAny(this, pkg)
        ) {
            return
        }
        menu.addRow(getString(R.string.widgets_row), R.drawable.ic_menu_widgets, action = onOpenHome {
            before()
            widgets.showPickerFor(pkg, item.userSerial)
        })
    }

    // Nebula: the extra rows of a home, dock or folder app's menu.
    private fun addHomeExtraRows(menu: NebulaPopupMenu, app: LaunchableApp) {
        val extras = homeExtras()
        addUninstallRow(menu, extras, app)
        addExtraRows(menu, extras, app)
    }

    // The configurable extra rows (popupItemsHome/popupItemsDrawer). HIDE is
    // added by the drawer menu itself so it keeps its historical position.
    private fun addExtraRows(menu: NebulaPopupMenu, extras: Set<PopupExtraRow>, app: LaunchableApp) {
        if (PopupExtraRow.SHARE in extras) {
            menu.addRow(getString(R.string.popup_row_share), R.drawable.ic_menu_share) {
                com.jwlei.nebula.ui.ShareApp.share(this, app.packageName, app.label)
            }
        }
        // Opens the app's page in the store that installed it, or a
        // market:// page any store can take, so the row names no store.
        if (PopupExtraRow.PLAY_STORE in extras) {
            menu.addRow(getString(R.string.popup_row_store), R.drawable.ic_menu_store) {
                // The store page's Open button starts the app, so a private
                // app's asks for the unlock first, as App info does.
                val open = { openPlayStore(app.packageName) }
                val lock = com.jwlei.nebula.ui.PackageLock
                if (!lock.guard(this, viewModel, app.userSerial, app.packageName, open)) open()
            }
        }
        // Nebula: these two only where Android lets them work (PopupRows.offered).
        val offered = PopupRows.offered(extras)
        if (PopupExtraRow.CLOSE_APP in offered) {
            menu.addRow(getString(R.string.popup_row_close_app), R.drawable.ic_menu_close_app) {
                closeApp(app.packageName, app.label)
            }
        }
        if (PopupExtraRow.RELAUNCH in offered) {
            menu.addRow(getString(R.string.popup_row_relaunch), R.drawable.ic_menu_relaunch) {
                relaunchApp(app)
            }
        }
        if (PopupExtraRow.SAVE_APK in extras) {
            menu.addRow(getString(R.string.popup_row_save_apk), R.drawable.ic_menu_save) {
                saveApk(app.packageName)
            }
        }
    }

    // A shortcut's icon in a menu: one published without any shows its
    // app's, the picture a drag of it lifts. `appEdit`: a placed icon's own.
    private fun menuShortcutIcon(
        shortcut: ShortcutInfo,
        appEdit: com.jwlei.nebula.data.AppOverride? = null
    ): android.graphics.drawable.Drawable? {
        val serial = getSystemService(android.os.UserManager::class.java)
            ?.getSerialNumberForUser(shortcut.userHandle) ?: 0L
        val catalog = viewModel.appCatalog()
        val app = installedApp(shortcut.`package`, serial)
        return catalog.shortcutIcon(shortcut, appEdit, standIn = app?.let { { catalog.iconFor(it, appEdit) } })
    }

    // What a new item's menu closes as it sends the item home, and what its
    // drag leaves for the home screen: the drawer, the search window, and the
    // feed that search was opened over - the item lands on a home page.
    private fun placeTapped(page: Int, add: (LauncherViewModel.FreeSpot) -> Unit) =
        com.jwlei.nebula.ui.TappedPlacement.place(viewModel, page, add = add)

    override fun closeItemSources() {
        // A folder card is a window of its own: a shortcut dragged out of a
        // member's menu left it standing over the home screen. Not the card
        // a drag is carried by, which closes with the drop.
        activeFolderPopup?.takeUnless { drag.ownsGestureIn(it) }?.dismissForAction()
        hideDrawer()
        if (::search.isInitialized && search.isOpen) search.hide()
        if (::feed.isInitialized && feed.isOpen) feed.close()
    }

    // The installed app a package and user resolve to (a shortcut's owner).
    override fun installedApp(packageName: String, userSerial: Long): LaunchableApp? =
        viewModel.state.value.apps.firstOrNull {
            it.packageName == packageName && it.userSerial == userSerial &&
                !DrawerShortcuts.isOne(it)
        }

    // A drawer shortcut's home item, worked out as it is placed: filed under
    // the activity the shortcut belongs to (else its app), with the
    // shortcut's own icon kept inline as a pin request's is
    // (handleCreateShortcutResult) - without it the item drew its app's icon
    // - and pinned to this launcher (pinShortcut).
    private fun shortcutItem(shortcut: DragPayload.DrawerShortcut): ShortcutItem {
        val info = shortcutInfo(shortcut.packageName, shortcut.shortcutId, shortcut.userSerial)
        val className = info?.activity?.className
            ?: installedApp(shortcut.packageName, shortcut.userSerial)?.className.orEmpty()
        // As the app published it: its shape goes on as it is drawn.
        val icon = info?.let(::shortcutOwnIcon)
        pinShortcut(shortcut.packageName, shortcut.shortcutId, shortcut.userSerial)
        return ShortcutItem(
            LaunchableApp(shortcut.packageName, className, shortcut.label, shortcut.userSerial),
            icon?.let { com.jwlei.nebula.data.GalleryIconCodec.encode(it) }
        )
    }

    private fun shortcutInfo(packageName: String, shortcutId: String, userSerial: Long): ShortcutInfo? {
        val launcherApps = getSystemService(LauncherApps::class.java) ?: return null
        val user = viewModel.appCatalog().userForSerial(userSerial) ?: Process.myUserHandle()
        val query = LauncherApps.ShortcutQuery()
            .setPackage(packageName)
            .setShortcutIds(listOf(shortcutId))
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        return runCatching { launcherApps.getShortcuts(query, user)?.firstOrNull() }.getOrNull()
    }

    // A shortcut on the home screen is pinned to this launcher, as a pin
    // request's is and as Launcher3 pins its own: an app can drop a dynamic
    // shortcut at any time, and an unpinned home item then no longer starts.
    // pinShortcuts sets the package's whole pinned list, so it is the list
    // already pinned plus this one. Never unpinned here: an undone removal
    // would find a pin-only shortcut gone.
    private fun pinShortcut(packageName: String, shortcutId: String, userSerial: Long) {
        val launcherApps = getSystemService(LauncherApps::class.java) ?: return
        val user = viewModel.appCatalog().userForSerial(userSerial) ?: Process.myUserHandle()
        runLogged("query app shortcuts") {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(packageName)
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
            val pinned = launcherApps.getShortcuts(query, user).orEmpty().map { it.id }
            if (shortcutId !in pinned) launcherApps.pinShortcuts(packageName, pinned + shortcutId, user)
        }
    }

    private fun shortcutOwnIcon(shortcut: ShortcutInfo): android.graphics.drawable.Drawable? =
        runCatching {
            getSystemService(LauncherApps::class.java)
                ?.getShortcutIconDrawable(shortcut, resources.displayMetrics.densityDpi)
        }.getOrNull()

    private fun isSystemApp(app: LaunchableApp): Boolean =
        SystemApps.isSystem(this, app.packageName, viewModel.appCatalog().userForSerial(app.userSerial)) == true

    // The drawer menu's Uninstall row: dimmed for an app that came with the
    // phone, which it says it can't remove.
    private fun uninstallApp(app: LaunchableApp, system: Boolean) {
        if (system) {
            PillToast.makeText(this, R.string.uninstall_system_app, Toast.LENGTH_SHORT).show()
        } else {
            startActivity(viewModel.appCatalog().uninstallIntent(app.packageName, app.userSerial))
        }
    }

    // The drawer menu's Add to Home, Uninstall, App info and Edit as a screen
    // reader's actions on the app (#607, #615), each running its row's code.
    // Add to Home only where the menu has it; Uninstall is left out where
    // the menu has no row for it, and for an app that came with the phone,
    // whose row only says it can't.
    private fun drawerAppActions(app: LaunchableApp, source: android.widget.PopupWindow? = null): List<IconAction> {
        val extras = drawerExtras()
        val kinds = com.jwlei.nebula.ui.IconActionPlan.drawer(
            toHome = !app.privateSpace,
            uninstallable = PopupExtraRow.UNINSTALL in extras && !isSystemApp(app) &&
                !DrawerShortcuts.isOne(app)
        )
        return kinds.mapNotNull { kind ->
            when (kind) {
                ActionKind.ADD_TO_HOME -> IconAction(R.id.a11y_add_to_home, R.string.add_to_home) {
                    addDrawerAppToHome(app, source)
                }
                ActionKind.UNINSTALL -> IconAction(R.id.a11y_uninstall, R.string.uninstall) {
                    uninstallApp(app, system = false)
                }
                ActionKind.APP_INFO -> IconAction(R.id.a11y_app_info, R.string.app_info) {
                    openAppInfo(app.packageName, app.className, app.userSerial)
                }
                ActionKind.EDIT -> IconAction(R.id.a11y_edit, R.string.edit) { editDrawerApp(app, source) }
                ActionKind.MOVE_ITEM, ActionKind.REMOVE -> null
            }
        } + topRowMenu.actions(app) + listOfNotNull(
            IconAction(R.id.a11y_remove, R.string.remove) { removeDrawerShortcut(app) }
                .takeIf { DrawerShortcuts.isOne(app) }
        )
    }

    // Nebula: a shortcut taken out of the drawer's list, with an Undo. A locked
    // drawer keeps it until its padlock is held.
    private fun removeDrawerShortcut(app: LaunchableApp, source: android.widget.PopupWindow? = null) {
        if (refusedDrawer { removeDrawerShortcut(app, source) }) return
        source?.dismissForAction()
        val back = com.jwlei.nebula.ui.DrawerShortcutEdits.remove(viewModel, app) ?: return
        if (com.jwlei.nebula.ui.UndoBar.afterRemove(viewModel.state.value.prefs)) {
            drawer.undo.offer(getString(R.string.item_removed), onUndo = back)
        }
    }

    // Nebula: the menu of a shortcut in the drawer's list: where it can go, as
    // an app, and Remove in place of what is only an app's.
    private fun showDrawerShortcutMenu(
        anchor: View, app: LaunchableApp, source: android.widget.PopupWindow?, more: (NebulaPopupMenu) -> Unit
    ): NebulaPopupMenu {
        val menu = newItemPopup(forItem = true)
        val extras = drawerExtras()
        menu.addFold(getString(R.string.add_to), R.drawable.ic_menu_add) {
            if (menu.actionIcons) topRowMenu.addTo(this, app, anchor)
            drawerDockRows().app(menu, app, this, offerAdd = false)
            if (!app.privateSpace) {
                val toHome = onOpenHome { addDrawerAppToHome(app, source) }
                val full = getString(R.string.add_to_home)
                add(getString(R.string.add_to_home_short), R.drawable.ic_menu_add, toHome, full)
            }
            addDrawerPlaces(this, extras, app, source)
        }
        topRowMenu.rows(menu, app, anchor)
        val remove = onOpenDrawer { removeDrawerShortcut(app, source) }
        menu.addRow(getString(R.string.remove), R.drawable.ic_menu_remove_item, remove, MenuPlace.REMOVE)
        addAppInfoRow(menu, extras, app.packageName, app.className, app.userSerial)
        menu.addRow(getString(R.string.edit), R.drawable.ic_menu_edit) {
            editDrawerApp(app, source, inDock = drawer.inDock(anchor))
        }
        more(menu)
        menu.show(anchor, menuTouchX)
        return menu
    }

    private fun drawerDockRows() =
        com.jwlei.nebula.ui.DrawerDockRows(this, viewModel, drawer, ::offerDrawerDockUndo)

    // Nebula: Move to drawer, for an app's shortcut on the home screen: it
    // leaves one and joins the other, so either lock keeps it.
    private fun addShortcutToDrawerRow(menu: NebulaPopupMenu, item: LauncherItem) {
        val edits = com.jwlei.nebula.ui.DrawerShortcutEdits
        if (edits.of(item) == null) return
        val move = onOpenBoth {
            val shortcut = edits.of(item) ?: return@onOpenBoth
            val before = viewModel.state.value.model
            val taken = com.jwlei.nebula.data.ItemRemoval.taken(before, item.id)
            val home = HomePlace.of(before)
            edits.add(viewModel, shortcut, item)
            viewModel.removeItem(item.id)
            showHomeUndo(getString(R.string.added_to_drawer), taken, home) {
                viewModel.restoreFolder(taken, home)
                edits.remove(viewModel, DrawerShortcuts.entry(shortcut))
            }
        }
        menu.addRow(getString(R.string.move_to_drawer), R.drawable.ic_menu_export, move)
    }

    // The drawer menu's Add to Home: the app goes to the first free cell
    // from the page in view, and the drawer closes onto it.
    private fun addDrawerAppToHome(app: LaunchableApp, source: android.widget.PopupWindow?) {
        if (refusedHome { addDrawerAppToHome(app, source) }) return
        placeTapped(viewModel.state.value.currentPage) { spot ->
            viewModel.addAppToWorkspace(app, spot.page, spot.cellX, spot.cellY)
            source?.dismissForAction()
            closeItemSources()
        }
    }

    // Nebula: held on the drawer's Home screen plate with Lock home on: to the
    // first free cell once unlocked, as the finger that held it is gone.
    override fun onMovesInWindow() = drawer.hideKeyboardIfShowing()

    override fun addHomeOnceUnlocked(payload: DragPayload) {
        val add = { addHeldToHome(payload) }
        if (!refusedHome(add)) add()
    }

    private fun addHeldToHome(payload: DragPayload) {
        val page = viewModel.state.value.currentPage
        val spot = com.jwlei.nebula.ui.TappedPlacement.find(viewModel, page) ?: return
        val undo = com.jwlei.nebula.ui.HeldToHome.add(viewModel, payload, spot) ?: return
        closeItemSources()
        val said = com.jwlei.nebula.ui.HeldToHome.said(this, spot, page)
        showHomeUndo(said, emptyList(), HomePlace.of(viewModel.state.value.model), onUndo = undo)
    }

    // Nebula: let go on that plate (#72). The drawer stays, so the next one can
    // follow, and a short message says what can't be seen from there.
    override fun addHomeFromPlate(payload: DragPayload) {
        if (refusedHome { addHomeFromPlate(payload) }) return
        val page = viewModel.state.value.currentPage
        val spot = com.jwlei.nebula.ui.TappedPlacement.find(viewModel, page) ?: return
        if (com.jwlei.nebula.ui.HeldToHome.add(viewModel, payload, spot) != null) {
            val said = com.jwlei.nebula.ui.HeldToHome.said(this, spot, page)
            com.jwlei.nebula.ui.PillToast.makeText(this, said, Toast.LENGTH_SHORT).show()
            com.jwlei.nebula.ui.PlateHint.learn(this)
        }
    }

    override fun heldOnPlate() = com.jwlei.nebula.ui.PlateHint.sayOnce(this)

    private fun drawerFolderMemberActions(
        item: LauncherItem,
        held: Map<String, DrawerGroup>,
        popup: android.widget.PopupWindow?
    ): List<IconAction> =
        item.takeUnless { it.id in held }?.toLaunchableApp()?.let { drawerAppActions(it, source = popup) }.orEmpty()

    // A long-press menu, else Move item's spots: closed, and true, if one
    // was up.
    private fun closeMenuOrMove(): Boolean = when {
        drag.activeItemPopup?.isShowing == true -> {
            drag.activeItemPopup?.dismiss()
            true
        }
        moveMode.isActive -> {
            moveMode.cancel()
            true
        }
        else -> false
    }

    // source: the drawer folder's window the app was long-pressed in, if any.
    // It closes with the drawer when the app goes home, before Edit (as a
    // focusable window it would keep the sheet's field from the keyboard),
    // after Hide, which takes the app out of it, and after a shortcut the
    // menu opens if the Close folder when launching setting is on, as after
    // the card's own launches.
    // Nebula: into the locked apps (AppLock), out of the drawer; offered to
    // an app that isn't hidden, while the menu is set to have the row. One
    // that is locked (Search by index shows them) can be taken out instead.
    private fun addLockAppRow(
        menu: NebulaPopupMenu,
        extras: Set<PopupExtraRow>,
        app: LaunchableApp,
        source: android.widget.PopupWindow?
    ) {
        val key = viewModel.hiddenKey(app)
        if (com.jwlei.nebula.ui.AppLock.isLocked(viewModel.state.value.prefs, key)) {
            // Past the lock again, if the unlock ran out while its list stayed open.
            val takeOut = {
                com.jwlei.nebula.ui.AppLock.setLocked(viewModel, setOf(key), locked = false)
                source?.dismissForAction()
                Unit
            }
            menu.addRow(getString(R.string.locked_apps_remove), R.drawable.ic_menu_show) {
                if (!com.jwlei.nebula.ui.AppLock.guard(this, viewModel, key, open = takeOut)) takeOut()
            }
            return
        }
        // Not for an app in Android's private space: its own tab is the
        // only place it shows, so it would vanish from every private list.
        if (PopupExtraRow.LOCK !in extras || viewModel.isAppHidden(app) || app.privateSpace) return
        // With no screen lock there is nothing to keep it behind: the app
        // could not be opened again. The dimmed row says why instead.
        val noLock = !com.jwlei.nebula.ui.AppLock.hasScreenLock(this)
        menu.addRow(getString(R.string.lock_app), R.drawable.ic_menu_lock, dimmed = noLock) {
            if (noLock) {
                PillToast.makeText(this, R.string.locked_apps_no_screen_lock, Toast.LENGTH_LONG).show()
            } else {
                source?.dismissForAction()
                com.jwlei.nebula.ui.MakePrivate.run(this, viewModel, app, ::showMadePrivateBar)
            }
        }
    }

    // Nebula: a page the app's icons left empty stays while the bar does,
    // for Undo to put them back on.
    private fun showMadePrivateBar(said: String, undo: () -> Unit) {
        val entry = com.jwlei.nebula.ui.UndoBar.Entry(
            onUndo = undo,
            onEnd = { event, last ->
                if (last && event != Snackbar.Callback.DISMISS_EVENT_ACTION) removeEmptyPages()
            }
        )
        undoBar.show(binding.root, said, UNDO_DURATION_MS, entry) { bar ->
            bar.view.elevation = dp(OVER_OVERLAYS_ELEVATION_DP)
        }
    }

    // Nebula: the extra rows a home, dock or folder item's menu is set to have.
    private fun homeExtras(): Set<PopupExtraRow> =
        com.jwlei.nebula.ui.PopupMenus.of(viewModel.state.value.prefs).home

    // Nebula: and a drawer app's or folder's.
    private fun drawerExtras(): Set<PopupExtraRow> =
        com.jwlei.nebula.ui.PopupMenus.of(viewModel.state.value.prefs).drawer

    // Nebula: the app's shortcuts a menu lists, none while they are set off.
    private fun menuShortcuts(extras: Set<PopupExtraRow>, packageName: String, userSerial: Long) =
        if (PopupExtraRow.SHORTCUTS in extras &&
            // A private app's shortcuts (a chat's names) wait for the unlock.
            !com.jwlei.nebula.ui.PackageLock.hides(viewModel.state.value.prefs, userSerial, packageName)
        ) {
            val (prefs, catalog) = viewModel.state.value.prefs to viewModel.appCatalog()
            val own = com.jwlei.nebula.data.ShortcutMenus.of(prefs).of(userSerial, packageName)
            val added = own.added.filterNot {
                com.jwlei.nebula.ui.AddedShortcuts.waits(prefs, it, catalog.ownSerial)
            }
            PopupShortcuts.of(catalog.appShortcuts(packageName, userSerial), own, added)
        } else {
            PopupShortcuts.Listed(emptyList(), emptyList())
        }

    // Nebula: what holding a shortcut in an item's menu does. drags: false where
    // the home screen takes nothing new: its menu alone. barHost: a view in the
    // window Hide shortcut's bar shows in, null for the activity's.
    private class HeldShortcut(val drags: Boolean, val barHost: () -> View? = { null })

    // Nebula: their rows: the first few as they are, the rest folded under one.
    private fun addShortcutRows(
        menu: NebulaPopupMenu,
        shortcuts: PopupShortcuts.Listed<MenuShortcut>,
        held: HeldShortcut,
        appEdit: com.jwlei.nebula.data.AppOverride? = null,
        launch: (MenuShortcut) -> Unit
    ) {
        val users = getSystemService(android.os.UserManager::class.java)
        fun row(shortcut: MenuShortcut) = when (shortcut) {
            is MenuShortcut.Own -> NebulaPopupMenu.Shortcut(
                shortcut.info.shortLabel ?: shortcut.info.longLabel ?: shortcut.id,
                icon = { menuShortcutIcon(shortcut.info, appEdit) },
                onLongPress = shortcutHold(
                    menu, shortcut.info, users?.getSerialNumberForUser(shortcut.info.userHandle) ?: 0L, held
                ),
                onClick = { launch(shortcut) }
            )
            // Nothing of the app's to drag out or hide: Manage shortcuts removes it.
            is MenuShortcut.Added -> NebulaPopupMenu.Shortcut(
                shortcut.shortcut.label,
                icon = { com.jwlei.nebula.ui.AddedShortcuts.icon(this, viewModel, shortcut.shortcut.target) },
                onLongPress = null,
                onClick = { launch(shortcut) }
            )
        }
        shortcuts.first.forEach { menu.addShortcut(row(it)) }
        menu.foldShortcuts(getString(R.string.popup_more_shortcuts), shortcuts.more.map(::row))
    }

    // userSerial: the profile of the app whose menu it is in.
    private fun launchMenuShortcut(shortcut: MenuShortcut, userSerial: Long, anchor: View? = null) = when (shortcut) {
        is MenuShortcut.Own -> launchShortcut(shortcut.info.`package`, shortcut.id, userSerial, anchor)
        is MenuShortcut.Added -> launchTarget(shortcut.shortcut.target, shortcut.shortcut.label, userSerial)
    }

    // Nebula: Pin to favorites, Unpin from favorites and Don't suggest.
    private val topRowMenu by lazy { com.jwlei.nebula.ui.TopRowMenu(binding.root, viewModel, drawer) }

    // Nebula: with the A-Z list, on or off its favorites.
    private fun favoriteRow(app: LaunchableApp): FavoriteRow? {
        if (!homePieces.listShows || app.privateSpace) return null
        return FavoriteRow(adds = !com.jwlei.nebula.modes.FavoriteStore.holds(viewModel, app)) {
            com.jwlei.nebula.modes.FavoriteToggle.run(binding.root, viewModel, app, sayAdded = false)
        }
    }

    // adds: with the actions as icons it is under Add to, whose + it would
    // look the same as.
    private class FavoriteRow(val adds: Boolean, val onClick: () -> Unit) {
        val label = if (adds) R.string.list_favorite_add else R.string.list_favorite_drop
        val icon = if (adds) R.drawable.ic_menu_add else R.drawable.ic_menu_remove_item
    }

    // A drawer app's Edit. Nebula: from its icon in the drawer's dock, with
    // that icon's swipes and double tap, as a home dock icon's Edit has them.
    private fun editDrawerApp(app: LaunchableApp, source: android.widget.PopupWindow?, inDock: Boolean = false) {
        source?.dismissForAction()
        if (!inDock) {
            AppEditSheet.show(this, lifecycleScope, viewModel, app, ::pickPhoto, fromDrawer = true)
            return
        }
        val key = DrawerDock.appKey(app.userSerial, app.packageName, app.className)
        AppEditSheet.place =
            com.jwlei.nebula.ui.EditPreviewLook.Place.drawerDock(key, drawer.dockTab, drawer.dockColumns())
        AppEditSheet.saveGestures = { picks -> saveIconGestures(dockGestureItem(key, app.userSerial).id, picks) }
        AppEditSheet.show(
            this, lifecycleScope, viewModel, app, ::pickPhoto, fromDrawer = true,
            swipeLabels = { dockGesture(key, it)?.label },
            swipeTargets = { dockGesture(key, it)?.target },
            onEditSwipe = { gesture, onPicked ->
                showSwipeActionPicker(dockGestureItem(key, app.userSerial), gesture, onPicked)
            }
        )
    }

    // Nebula: the card or search window a launch from an item's menu closes.
    private fun closeMenuSource(source: android.widget.PopupWindow?) {
        if (viewModel.state.value.prefs.folders.folderCloseOnLaunch) source?.dismissForAction()
        if (::search.isInitialized && search.isOpen) search.hide()
    }

    // Nebula: more, the rows of where the icon is (a Folder widget's).
    private fun showDrawerItemMenu(
        anchor: View,
        app: LaunchableApp,
        source: android.widget.PopupWindow? = null,
        more: (NebulaPopupMenu) -> Unit = {}
    ): NebulaPopupMenu {
        if (DrawerShortcuts.isOne(app)) return showDrawerShortcutMenu(anchor, app, source, more)
        val extras = drawerExtras()
        val menu = newItemPopup(forItem = true, rows = extras)
        val closeSource = { closeMenuSource(source) }
        addNotificationRows(menu, app.packageName, app.userSerial, opened = closeSource)

        // Drawer menu: Add to home, App info, Uninstall, Edit (+
        // Hide). Placement into the dock, opening, and widgets are all
        // drag/tap gestures, so they leave the menu. Extra rows stay opt-in.
        // Nothing of a private space app goes home (longPressNewApp).
        val favorite = favoriteRow(app)
        if (favorite != null && !(menu.actionIcons && favorite.adds)) {
            menu.addRow(getString(favorite.label), favorite.icon, MenuPlace.CONTEXT, onClick = favorite.onClick)
        }
        // Nebula: every place it can go in one Add to row, which opens them.
        menu.addFold(getString(R.string.add_to), R.drawable.ic_menu_add) {
            if (menu.actionIcons) {
                favorite?.takeIf { it.adds }?.let { add(getString(it.label), it.icon, onClick = it.onClick) }
                topRowMenu.addTo(this, app, anchor)
            }
            drawerDockRows().app(menu, app, this, offerAdd = false)
            if (!app.privateSpace) {
                val toHome = onOpenHome { addDrawerAppToHome(app, source) }
                val full = getString(R.string.add_to_home)
                add(getString(R.string.add_to_home_short), R.drawable.ic_menu_add, toHome, full)
            }
            addDrawerPlaces(this, extras, app, source)
        }
        if (source == null) addRemoveFromNewRow(menu, app)
        topRowMenu.rows(menu, app, anchor)
        addAppInfoRow(menu, extras, app.packageName, app.className, app.userSerial)
        addUninstallRow(menu, extras, app)
        menu.addRow(getString(R.string.edit), R.drawable.ic_menu_edit) {
            editDrawerApp(app, source, inDock = drawer.inDock(anchor))
        }
        // A hidden app only gets here through search or Show hidden apps,
        // whatever the row setting.
        if (viewModel.isAppHidden(app)) {
            menu.addRow(getString(R.string.unhide_app), R.drawable.ic_menu_hide) {
                viewModel.setAppHidden(app, false)
                source?.dismissForAction()
            }
        } else if (PopupExtraRow.HIDE in extras) {
            menu.addRow(getString(R.string.hide_app), R.drawable.ic_menu_hide) {
                source?.dismissForAction()
                com.jwlei.nebula.ui.HideApp.run(binding.root, viewModel, app)
            }
        }
        addLockAppRow(menu, extras, app, source)
        addExtraRows(menu, extras, app)

        // A tapped shortcut opens, as from a home icon's menu (#452: it used
        // to be put on the home screen); held, it drags out onto the home
        // screen unless that takes nothing new. The card or search window it
        // came from closes as after any launch from them.
        val shortcuts = menuShortcuts(extras, app.packageName, app.userSerial)
        addShortcutRows(menu, shortcuts, HeldShortcut(drags = !desktopLocked && !app.privateSpace)) { shortcut ->
            launchMenuShortcut(shortcut, app.userSerial, anchor)
            closeSource()
        }
        more(menu)
        menu.show(anchor, menuTouchX)
        return menu
    }

    // An app shortcut long-pressed in search, or in its app's menu:
    // Add to Home, Add to drawer, Hide shortcut and its app's App info. A drag
    // pins it where it lands.
    // from: the item's menu it was held in, which closes with this one, unless
    // a drag out of it is still to be carried to its drop.
    private fun showShortcutItemMenu(
        anchor: View,
        shortcut: DragPayload.DrawerShortcut,
        from: NebulaPopupMenu? = null,
        barHost: () -> View? = { null }
    ): NebulaPopupMenu {
        val menu = newItemPopup()
        if (from != null) {
            menu.setOnDismissListener {
                if (drag.activeItemPopup === menu) {
                    drag.activeItemPopup = null
                    if (!drag.isActive) from.dismiss()
                }
            }
        }
        if (!viewModel.isPrivateSerial(shortcut.userSerial)) {
            menu.addRow(getString(R.string.add_to_home), R.drawable.ic_menu_add, action = onOpenHome {
                placeTapped(viewModel.state.value.currentPage) { spot ->
                    val item = shortcutItem(shortcut)
                    viewModel.addShortcutToWorkspace(
                        item.owner, shortcut.shortcutId, shortcut.label, spot.page, spot.cellX, spot.cellY,
                        iconBase64 = item.iconBase64
                    )
                    closeItemSources()
                }
            })
        }
        installedApp(shortcut.packageName, shortcut.userSerial)?.let { app ->
            addToDrawerRow(menu, shortcut, app)
            if (!app.privateSpace) {
                menu.addRow(getString(R.string.shortcut_hide_row), R.drawable.ic_menu_hide) {
                    com.jwlei.nebula.ui.HideShortcut.run(barHost() ?: binding.root, viewModel, shortcut)
                }
            }
            menu.addRow(getString(R.string.app_info), R.drawable.ic_menu_info, MenuPlace.APP_INFO) {
                openAppInfo(app.packageName, app.className, app.userSerial)
            }
        }
        if (saysLocked(menu)) return menu
        if (from == null) menu.show(anchor, menuTouchX) else menu.show(anchor, host = binding.root)
        return menu
    }

    // Nebula: a menu whose every row a lock blocks and Show locked actions off
    // leaves out has nothing to open: the lock says so in its place.
    private fun saysLocked(menu: NebulaPopupMenu): Boolean {
        if (menu.hasRows) return false
        if (!DesktopLock.refused(this, viewModel)) DrawerLock.refused(this, viewModel)
        return true
    }

    // Nebula: straight into the drawer's list (#55), for one not in it yet.
    // Pinned as one on the home screen is, or it stops when its app drops it.
    private fun addToDrawerRow(menu: NebulaPopupMenu, shortcut: DragPayload.DrawerShortcut, owner: LaunchableApp) {
        val added = com.jwlei.nebula.data.DrawerShortcut(
            shortcut.userSerial, shortcut.packageName, shortcut.shortcutId, shortcut.label, System.currentTimeMillis()
        )
        val listed = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).shortcuts
        if (owner.privateSpace || listed.any(added::isSameAs)) return
        menu.addRow(getString(R.string.add_to_drawer), R.drawable.ic_menu_export, action = onOpenDrawer {
            pinShortcut(shortcut.packageName, shortcut.shortcutId, shortcut.userSerial)
            lifecycleScope.launch {
                appGraph.preferences.addDrawerShortcut(added, DrawerShortcuts.entry(added, owner))
                PillToast.makeText(this@LauncherActivity, R.string.added_to_drawer, Toast.LENGTH_SHORT).show()
            }
        })
    }

    // A drawer folder long-pressed: Add to Home puts a copy of it on the
    // home screen (a drag does too, where it lands); Select apps picks its
    // apps; Edit is its sheet, whose Style row leads to
    // its Folders page; Folder settings is its page in Settings > Drawer
    // groups, and Drawer groups that list.
    // Nebula: source and more, as in showDrawerItemMenu.
    private fun showDrawerFolderMenu(
        anchor: View,
        group: DrawerGroup,
        apps: List<LaunchableApp>,
        source: android.widget.PopupWindow? = null,
        more: (NebulaPopupMenu) -> Unit = {}
    ): NebulaPopupMenu {
        val menu = newItemPopup(rows = drawerExtras())
        addFolderNotificationRows(menu, notificationSources(group, apps)) { closeMenuSource(source) }
        menu.addFold(getString(R.string.add_to), R.drawable.ic_menu_add) {
            drawerDockRows().folder(menu, group, this)
            addGroupToHomeRow(this, group, apps)
        }
        // A drawer folder lists its apps in the drawer's order, so it has no
        // order of its own to Sort.
        val select = onOpenDrawer { showDrawerGroupChecklist(group) }
        menu.addRow(getString(R.string.select_apps), R.drawable.ic_menu_select_apps, select)
        // Nebula: Edit, as a home folder's and an app's menu have it, on the
        // one sheet (EditableFolder). In the
        // drawer's dock the sheet also has what its icon has there: the
        // preview, Hide label, Swipe to open folder, its swipes and double tap.
        val key = DrawerDock.folderKey(group.id)
        val docked = FolderEditSheet.Docked(
            key,
            com.jwlei.nebula.ui.EditPreviewLook.Place.drawerDock(key, drawer.dockTab, drawer.dockColumns()),
            label = { dockGesture(key, it)?.label },
            target = { dockGesture(key, it)?.target },
            onEdit = { gesture, onPicked -> editGestureNow(dockGestureItem(key, 0L), gesture, onPicked) }
        ).takeIf { drawer.inDock(anchor) }
        menu.addRow(getString(R.string.edit), R.drawable.ic_menu_edit) {
            FolderEditSheet.showDrawerFolder(this, lifecycleScope, viewModel, group, ::pickPhoto, docked)
        }
        // Its group's page in Settings > Drawer groups (tab or folder, apps,
        // Delete), and that list, as a tab's menu has it.
        menu.addRow(getString(R.string.drawer_folder_settings), R.drawable.ic_menu_folder_settings) {
            openDrawerGroupSettings(group.id)
        }
        menu.addRow(getString(R.string.drawer_tabs_folders), R.drawable.ic_menu_drawer_groups) {
            openDrawerGroupSettings(null)
        }
        more(menu)
        menu.show(anchor, menuTouchX)
        return menu
    }

    // Add to Home for a drawer folder or a group tab (#412): a home folder
    // with the group's name, icon, apps and folders. A tab also lists its
    // work apps, which drawerFolderHasContent leaves out while the Work tab
    // is on, so the apps given count too.
    private fun addGroupToHomeRow(
        menu: NebulaPopupMenu.Fold, group: DrawerGroup, apps: List<LaunchableApp>
    ) {
        if (apps.isEmpty() && !viewModel.drawerFolderHasContent(group)) return
        val add = onOpenHome {
            placeTapped(viewModel.state.value.currentPage) { spot ->
                viewModel.addFolderToWorkspace(group, apps, spot.page, spot.cellX, spot.cellY)
                closeItemSources()
            }
        }
        menu.add(
            getString(R.string.add_to_home_short), R.drawable.ic_menu_add, add, getString(R.string.add_to_home)
        )
    }

    // Nebula: when the last press on an item's menu began, for Hold to drag.
    private var menuPressedAt = 0L

    // A shortcut held in an item's menu opens a menu of its own over that one,
    // Add to Home and Add to drawer (#57), and drags out onto the home screen
    // or the dock once the finger moves, as one from search does. The item
    // menu's window carries the rest of that gesture, so it hands its touches
    // to the drag engine while the drag is the engine's, and hides and closes
    // with the drop. Private space shortcuts have neither: on the home screen
    // they would show while the space is locked. The interceptor only hands a
    // drag to the engine; a tap still reaches the row as a click.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun shortcutHold(
        menu: NebulaPopupMenu,
        shortcut: ShortcutInfo,
        userSerial: Long,
        held: HeldShortcut
    ): ((View) -> Unit)? {
        if (viewModel.isPrivateSerial(userSerial)) return null
        val window = menu.window
        window.setTouchInterceptor { _, ev ->
            if (drag.ownsGestureIn(window)) {
                drag.routeGesture(ev, window)
            } else {
                val pressed = ev.actionMasked == MotionEvent.ACTION_DOWN
                if (pressed) menuPressedAt = ev.eventTime
                pressed && closeShortcutMenu(menu)
            }
        }
        return { row ->
            val label = (shortcut.shortLabel ?: shortcut.longLabel ?: shortcut.id).toString()
            val payload = DragPayload.DrawerShortcut(shortcut.`package`, shortcut.id, userSerial, label)
            if (held.drags) {
                drag.arm(row, payload, window = window, menu = null)
                drag.waitFrom(menuPressedAt)
            }
            val own = showShortcutItemMenu(row, payload, from = menu, barHost = held.barHost)
            drag.activeItemPopup = own
            // Nothing to drag, so nothing waits for the finger to lift.
            if (!held.drags) own.makeModal()
        }
    }

    // Nebula: a press on the item's menu beside the shortcut's own over it
    // closes that one alone. False with none open.
    private fun closeShortcutMenu(menu: NebulaPopupMenu): Boolean {
        val own = drag.activeItemPopup?.takeIf { it !== menu } ?: return false
        drag.activeItemPopup = menu
        own.dismiss()
        return true
    }

    // The long-presses of every new-item surface - the drawer's grid, recent
    // row and folders, search's results, a drawer folder's apps - end here:
    // the item's menu while the finger is held, and a drag to the home
    // screen once it moves. Nebula: the keyboard stays up under the menu
    // (MenuKeyboard), and goes as the item is moved about in the drawer
    // (onMovesInWindow) or taken out of it.
    private fun longPressNewApp(view: View, app: LaunchableApp) {
        drawer.hideKeyboardForMenu()
        // A private space app stays in the drawer: on the home screen it
        // would show while the space is locked.
        drag.arm(view, DragPayload.DrawerApp(app), draggable = !app.privateSpace) { showDrawerItemMenu(view, app) }
        // Nebula: in the drawer's list it rearranges first; held at the top
        // it goes home.
        drawer.reorderDrag(view)?.let(drag::armInPlaceDrag)
    }

    private fun longPressNewShortcut(view: View, shortcut: DragPayload.DrawerShortcut) {
        drawer.hideKeyboardForMenu()
        drag.arm(view, shortcut, draggable = !viewModel.isPrivateSerial(shortcut.userSerial)) {
            showShortcutItemMenu(view, shortcut)
        }
    }

    private fun longPressContact(view: View, contact: com.jwlei.nebula.search.SearchResult.Contact) {
        // Nebula: what other apps offer for them past the row's buttons.
        val more = contact.inApps - contact.chats.toSet()
        drawer.hideKeyboardForMenu()
        val target = com.jwlei.nebula.ui.ShortcutTarget.Contact(contact)
        drag.arm(view, DragPayload.NewShortcut(target)) {
            val menu = newItemPopup()
            more.take(CONTACT_MENU_ROWS).forEach { entry ->
                val label = listOfNotNull(entry.app.label, entry.label).joinToString(getString(R.string.separator))
                val icon = if (entry.call) R.drawable.ic_action_phone else R.drawable.ic_action_message
                menu.addRow(label, icon) {
                    com.jwlei.nebula.ui.ContactInApp.open(this, entry)
                    closeItemSources()
                }
            }
            menu.addRow(getString(R.string.add_to_home), R.drawable.ic_menu_add, action = onOpenHome {
                shortcutPlacer.pick(target)
                closeItemSources()
            })
            if (!saysLocked(menu)) menu.show(view, menuTouchX)
            menu
        }
    }

    private fun longPressDrawerFolder(view: View, group: DrawerGroup, apps: List<LaunchableApp>) {
        drawer.hideKeyboardForMenu()
        // Search finds a folder whose apps are all hidden too; lifted, it
        // closed the drawer only to be refused where it was dropped.
        val draggable = viewModel.drawerFolderHasContent(group)
        drag.arm(view, DragPayload.DrawerFolder(group, apps), draggable = draggable) {
            showDrawerFolderMenu(view, group, apps)
        }
        drawer.reorderDrag(view)?.let(drag::armInPlaceDrag)
    }

    private fun showWorkspaceItemMenu(anchor: View, item: LauncherItem): NebulaPopupMenu {
        val locked = desktopLocked
        val menu = newItemPopup(forItem = true)
        if (item.itemType == ItemType.APP || item.itemType == ItemType.SHORTCUT) {
            addNotificationRows(menu, item.packageName, item.userSerial, item.shortcutId)
        }

        when (item.itemType) {
            ItemType.FOLDER -> {
                addFolderNotificationRows(menu, notificationSources(item))
                // Select apps, Sort, Edit, Remove. The icon is changed in
                // Edit, as an app's is.
                addRemoveRow(menu) { removeItemWithUndo(item) }
                menu.addRow(getString(R.string.select_apps), R.drawable.ic_menu_select_apps, action = onOpenHome {
                    showFolderChecklist(item)
                })
                menu.addRow(getString(R.string.sort), R.drawable.ic_menu_sort, action = onOpenHome {
                    sortFolderWithUndo(item.id)
                })
                addResizeRow(menu, item, anchor)
                addMoveToDrawerRow(menu, item)
                // Folder Edit: name, icon, Swipe to open folder and the swipe
                // actions in one sheet, as an app's Edit holds its label, icon
                // and swipes - and like an app's, it keeps the name and icon
                // on a locked desktop. Nebula: its Style row leads to the
                // folder's own Folders page.
                menu.addRow(getString(R.string.edit), R.drawable.ic_menu_edit) {
                    editItem(item)
                }
                addExportPngRow(menu, anchor, item.label)
            }
            ItemType.WIDGET -> {
                // The one a stack shows.
                val shown = com.jwlei.nebula.data.WidgetStacks.only(item, widgets.shownIn(item))
                // Nebula: a Folder widget is its folder, open.
                addFolderNotificationRows(
                    menu,
                    com.jwlei.nebula.ui.FolderWidgetContents(this, viewModel)
                        .notificationSources(shown.widgetProvider, shown.appWidgetId)
                )
                // Nebula: every widget's settings on its own page in Settings
                // (its look as a surface's, a Clock's style, a stack's),
                // locked or not; its layout rows say so while it is locked.
                shown.appWidgetId?.let { widgetId ->
                    menu.addRow(getString(R.string.widget_style), R.drawable.ic_menu_edit) {
                        val target = com.jwlei.nebula.ui.settings.WidgetTarget(item.id, widgetId)
                        startActivity(
                            Intent(this, SettingsActivity::class.java)
                                .putExtra(SettingsActivity.EXTRA_WIDGET, target.key())
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
                folderWidgets.addRows(menu, shown.widgetProvider, shown.appWidgetId)
                // Nebula: in the dock its frame counts the dock's cells
                // (DockResize), and it has none of a page's fine steps.
                val docked = item.container == ContainerType.DOCK
                menu.addRow(getString(R.string.widget_resize), R.drawable.ic_menu_resize, action = onOpenHome {
                    if (docked) dockResize.show(item.id) else widgets.showResizeFrame(item, anchor)
                })
                // Nebula: nudged in small steps, past the grid's edge too.
                if (!docked) {
                    val nudge = onOpenHome { finePositioning.show(item, widgets.stackView(item) ?: anchor) }
                    menu.addRow(getString(R.string.fine_position), R.drawable.ic_menu_fine_position, nudge)
                }
                widgetStacks.addRows(menu, item)
                // The quickmenu pair, for a widget that overlaps other
                // items: which of them draws on top and takes the touch.
                // Each row is offered only when it would change something.
                val stacking = viewModel.stacking(item)
                if (stacking.above) {
                    menu.addRow(getString(R.string.bring_to_front), R.drawable.ic_menu_to_front, action = onOpenHome {
                        viewModel.restackItem(item.id, toFront = true)
                    })
                }
                if (stacking.below) {
                    menu.addRow(getString(R.string.send_to_back), R.drawable.ic_menu_to_back, action = onOpenHome {
                        viewModel.restackItem(item.id, toFront = false)
                    })
                }
                val remove = onOpenHome { removeItemWithUndo(item) }
                menu.addRow(
                    widgetStacks.removeLabel(item), R.drawable.ic_menu_remove_item, remove, MenuPlace.REMOVE
                )
                item.homePiece?.let { addPieceRows(menu, it) }
                // The widget menu has the provider's App info, locked or not,
                // as an app's menu does.
                // Nebula: the one a stack shows (shown, above).
                widgetAppOf(shown)?.let { provider ->
                    menu.addRow(getString(R.string.app_info), R.drawable.ic_menu_info, MenuPlace.APP_INFO) {
                        // The provider names the package and, through the
                        // user, the profile its details open in.
                        openAppInfo(provider.packageName, provider.className, shown.userSerial)
                    }
                }
                // The widget's own settings screen, for widgets that offer it
                // after they are placed.
                // A Background panel's are on its page in Settings (Style).
                if (!com.jwlei.nebula.widget.BlurPanels.isPanel(shown.widgetProvider) && widgets.isReconfigurable(shown.appWidgetId)) {
                    menu.addRow(getString(R.string.widget_settings), R.drawable.ic_menu_edit) {
                        widgets.openWidgetSettings(shown.appWidgetId)
                    }
                }
                val widgetLabel = shown.appWidgetId?.let(widgets::label)
                addExportPngRow(menu, anchor, widgetLabel ?: shown.label)
            }
            ItemType.APP,
            ItemType.SHORTCUT -> {
                // Add to and Edit, which holds what is configurable (swipe
                // gestures, label, icon); the rest as Long-press menu items has them.
                addRemoveRow(menu) { removeItemWithUndo(item) }
                if (item.itemType == ItemType.APP) addHomeFolderRows(menu, item)
                addWidgetsRow(menu, item)
                addResizeRow(menu, item, anchor)
                addShortcutToDrawerRow(menu, item)
                // A launcher action or a picked activity has no package, and
                // the row did nothing for it.
                item.packageName?.let { pkg ->
                    addAppInfoRow(menu, homeExtras(), pkg, item.className, item.userSerial)
                }
                menu.addRow(getString(R.string.edit), R.drawable.ic_menu_edit) {
                    showItemEditSheet(item)
                }
                item.toLaunchableApp()?.let { app ->
                    addHomeExtraRows(menu, app)
                }
                addExportPngRow(menu, anchor, item.label)
                // Workspace semantics: tapping a shortcut launches it.
                item.packageName?.let { pkg ->
                    val shortcuts = menuShortcuts(homeExtras(), pkg, item.userSerial)
                    addShortcutRows(menu, shortcuts, HeldShortcut(drags = !locked), item.appEdit) { shortcut ->
                        launchMenuShortcut(shortcut, item.userSerial)
                    }
                }
            }
        }

        menu.show(anchor, menuTouchX)
        return menu
    }

    private fun widgetAppOf(item: LauncherItem): ComponentName? =
        item.widgetProvider?.takeIf { item.homePiece == null }?.let(ComponentName::unflattenFromString)

    // Nebula: a home or dock app's Add to, as a drawer app's: a folder already
    // there, then a new one. Folded with New folder alone in it too.
    private fun addHomeFolderRows(menu: NebulaPopupMenu, item: LauncherItem) {
        menu.addFold(getString(R.string.add_to), R.drawable.ic_menu_add, always = true) {
            val existing = com.jwlei.nebula.ui.ExistingHomeFolder(this@LauncherActivity, viewModel)
            if (existing.offered()) {
                val full = getString(R.string.add_to_existing_folder)
                val pick = onOpenHome {
                    existing.pick(::shownLabel, { itemIcons.folderPreviewDrawable(it) }) { moveIntoFolder(item, it) }
                }
                add(getString(R.string.existing_folder), R.drawable.ic_menu_add, pick, full)
            }
            val around = onOpenHome { newFolder.around(item) }
            add(getString(R.string.new_folder_group), R.drawable.ic_menu_new_folder, around)
        }
    }

    private fun moveIntoFolder(item: LauncherItem, folder: LauncherItem) {
        val home = HomePlace.of(viewModel.state.value.model)
        viewModel.moveIntoFolder(item.id, folder.id)
        showHomeUndo(getString(R.string.added_to_folder, shownLabel(folder)), listOf(item), home) {
            viewModel.restoreFolder(listOf(item), home)
        }
    }

    // Resize, for an icon or folder on the desktop: the widgets' frame, from
    // one cell to the whole grid.
    private fun addResizeRow(menu: NebulaPopupMenu, item: LauncherItem, anchor: View) {
        if (item.container != ContainerType.WORKSPACE || PopupExtraRow.RESIZE !in homeExtras()) return
        menu.addRow(getString(R.string.widget_resize), R.drawable.ic_menu_resize, action = onOpenHome {
            widgets.showResizeFrame(item, anchor)
        })
    }

    override fun previewResize(
        canvas: ViewGroup,
        itemId: String,
        rect: com.jwlei.nebula.data.WorkspaceGeometry.CellRect?
    ) = workspaceDrops.previewResize(canvas, itemId, rect)

    // Edit for a placed workspace item: the app-level fields (label, icon)
    // plus per-item swipe gestures, so the popup menu stays minimal.
    private fun showItemEditSheet(item: LauncherItem) {
        // A launcher action has a name and an icon of its own, as a folder has.
        if (com.jwlei.nebula.gesture.ActionShortcut.decode(item.intentUri) != null) {
            com.jwlei.nebula.ui.FolderEditSheet.show(
                this, lifecycleScope, viewModel, item, ::pickPhoto,
                onEditSwipe = { gesture, onPicked -> editGestureNow(item, gesture, onPicked) }
            )
        } else {
            showAppEditSheet(item)
        }
    }

    private fun showAppEditSheet(item: LauncherItem) {
        val app = item.toLaunchableApp()
        // Anything but an app icon edits its own name, label and icon, not
        // its app's.
        val shortcut = if (item.itemType == ItemType.APP) {
            null
        } else {
            AppEditSheet.ShortcutEdit(
                item.label, item.shortcutEdit ?: AppOverride(), pinnedShortcutLabel(item),
                // Drawn as the item is on home, with the edit in the sheet.
                preview = { edit ->
                    itemIcons.intentItemIcon(item.copy(shortcutEdit = edit))
                        ?: app?.let { viewModel.appCatalog().iconFor(it) }
                }
            ) { label, edit -> viewModel.editShortcut(item.id, label, edit) }
        }
        if (app == null && shortcut == null) return
        // An app icon's Edit is this copy's own, not the drawer's.
        val placed = item.takeIf { shortcut == null }
        // Nebula: its preview stands where the item does, a shortcut's too.
        AppEditSheet.place = com.jwlei.nebula.ui.EditPreviewLook.Place.of(item)
        AppEditSheet.tile = com.jwlei.nebula.ui.TileBackgroundRow.of(item, viewModel)
        AppEditSheet.saveGestures = { picks -> saveIconGestures(item.id, picks) }
        AppEditSheet.show(
            this, lifecycleScope, viewModel, app, ::pickPhoto, shortcut = shortcut, placed = placed,
            // Read live so a re-open (or a just-committed pick) shows the
            // current binding, not the snapshot captured when the menu opened.
            swipeLabels = { gesture ->
                viewModel.state.value.model.items.firstOrNull { it.id == item.id }?.gestureLabel(gesture)
            },
            swipeTargets = { gesture ->
                viewModel.state.value.model.items.firstOrNull { it.id == item.id }?.gestureTarget(gesture)
            },
            onEditSwipe = { gesture, onPicked -> showSwipeActionPicker(item, gesture, onPicked) }
        )
    }

    // The name an app gives its pinned shortcut, for Edit's Reset; null when
    // the item isn't one or the app no longer has it.
    private fun pinnedShortcutLabel(item: LauncherItem): String? {
        val id = item.shortcutId
        val info = item.packageName?.takeIf { id != null }
            ?.let { pkg -> shortcutsFor(pkg, item.userSerial).firstOrNull { it.id == id } }
        return (info?.shortLabel ?: info?.longLabel)?.toString()?.takeIf { it.isNotBlank() }
    }

    // A widget's host id is kept while the Undo bar shows, so Undo brings the
    // same widget back; it is deleted once the bar goes without an Undo.
    override fun removeItemWithUndo(item: LauncherItem) = removeItemWithUndo(item, null, null)

    // `window` is a view in the window the bar shows in (null: the
    // activity's), as an open folder covers the activity's; `onUndo` is
    // handed the model from before the Undo, to redraw that folder. A locked
    // home screen keeps the item, and says so (#54).
    private fun removeItemWithUndo(
        item: LauncherItem,
        window: View?,
        onUndo: ((com.jwlei.nebula.data.LauncherModel) -> Unit)?
    ) {
        val again = { removeItemWithUndo(item, window, onUndo) }
        if (refusedHome(again)) return
        val widget = item.itemType == ItemType.WIDGET
        if (widget) widgets.onWidgetItemRemoved(item)
        // Capture before removal: the exact item plus everything in it (the
        // folders inside a folder too, #369), so undo restores the same ids
        // into the same cells (or the nearest free).
        val members = if (item.itemType == ItemType.FOLDER) {
            viewModel.folderContents(item.id)
        } else {
            emptyList()
        }
        // An item out of a two-item folder leaves the other in the folder's
        // place (#345): Undo puts the whole folder back, name and icon too.
        // Nebula: and its last item out takes the folder, and a folder that
        // held only that one with it: whatever the removal changed beyond
        // the item itself is put back as it was (ItemRemoval.taken).
        val dissolved = com.jwlei.nebula.data.ItemRemoval.taken(viewModel.state.value.model, item.id)
            .takeIf { it.size > 1 + members.size }
        // Another home screen can show by the time of the Undo (HomePlace).
        val home = HomePlace.of(viewModel.state.value.model)
        barPieceByHand(listOf(item), onPage = false)
        viewModel.removeItem(item.id)
        if (!com.jwlei.nebula.ui.UndoBar.afterRemove(viewModel.state.value.prefs)) {
            if (widget) widgets.releaseWidget(item)
            removeEmptyPages(emptied = item.desktopPage())
            return
        }
        val host = window ?: binding.root
        // Nebula: the search bar taken off the page is the bar turned off.
        val said = if (item.homePiece == HomePiece.BAR) R.string.search_bar_removed else R.string.item_removed
        val undo = com.jwlei.nebula.ui.UndoBar.Entry(
            onUndo = {
                val before = viewModel.state.value.model
                if (dissolved != null) {
                    viewModel.restoreFolder(dissolved, home)
                } else {
                    barPieceByHand(listOf(item), onPage = true, home.shows(before))
                    viewModel.restoreItems(listOf(item) + members, home)
                    onUndo?.invoke(before)
                }
            },
            onEnd = { event, last -> removalEnded(item, event, last, home) }
        )
        undoBar.show(host, getString(said), UNDO_DURATION_MS, undo) { bar ->
            if (host === binding.root && binding.dockBar.visibility == View.VISIBLE) {
                bar.anchorView = binding.dockBar
            }
        }
    }

    // A removal's bar went, or the next removal took it over: unless Undo
    // put the item back, that removal is final now (a widget's host id goes
    // with it). Empty pages wait for the bar's last removal.
    private fun removalEnded(item: LauncherItem, event: Int, last: Boolean, home: HomePlace) {
        if (event == Snackbar.Callback.DISMISS_EVENT_ACTION) return
        if (item.itemType == ItemType.WIDGET) widgets.releaseWidget(item)
        if (last) removeEmptyPages(emptied = item.desktopPage(), home)
    }

    // A folder's Sort rewrites its stored order, so the order it had stays an
    // Undo away (#136). `window` is a view in the window the bar shows in
    // (null: the activity's); `refresh` is handed the model from before each
    // change, to redraw an open folder once that change is saved.
    private fun sortFolderWithUndo(
        folderId: String,
        window: View? = null,
        refresh: ((com.jwlei.nebula.data.LauncherModel) -> Unit)? = null
    ) {
        val members = viewModel.folderMembers(folderId)
        val manual = members.map { it.id }
        val model = viewModel.state.value.model
        viewModel.sortFolder(folderId)
        refresh?.invoke(model)
        // Already A-Z: nothing to take back.
        if (com.jwlei.nebula.data.FolderSort.byName(members).map { it.id } == manual) return
        val home = HomePlace.of(model)
        showHomeUndo(getString(R.string.folder_sorted), emptyList(), home, window) {
            val sorted = viewModel.state.value.model
            viewModel.undoFolderSort(folderId, manual, home)
            refresh?.invoke(sorted)
        }
    }

    // Move to drawer, in a home or dock folder's menus: offered for
    // a folder holding an app, in a folder inside it too
    // (FolderToDrawer.offered); either lock keeps it, as one side gives it and
    // the other takes it in. `first` runs before the dialog opens (the open
    // folder closes).
    private fun addMoveToDrawerRow(menu: NebulaPopupMenu, folder: LauncherItem, first: () -> Unit = {}) {
        if (!FolderToDrawer.offered(viewModel.folderLeaves(folder.id))) return
        val move = onOpenBoth {
            first()
            promptMoveFolderToDrawer(folder)
        }
        menu.addRow(getString(R.string.move_to_drawer), R.drawable.ic_menu_export, move)
    }

    // Move to drawer: a home or dock folder becomes a drawer folder, on the
    // main list or in a tab, or a tab of its own. Its apps and the folders
    // inside it go with it; what a drawer group can't hold (shortcuts,
    // contacts) stays on the home screen.
    private fun promptMoveFolderToDrawer(folder: LauncherItem) {
        val members = viewModel.folderLeaves(folder.id)
        val movable = FolderToDrawer.movable(members)
        // An app in two of its folders counts once.
        val apps = movable.distinctBy(FolderToDrawer::memberKey).size
        val stays = members.size - movable.size
        val name = FolderToDrawer.groupName(folder.label, getString(R.string.folder))
        val colors = dialogColors()
        val view = DialogMoveToDrawerBinding.inflate(LayoutInflater.from(colors))
        val iconSize = resources.getDimensionPixelSize(R.dimen.move_folder_icon)
        val icon = itemIcons.folderPreviewDrawable(folder)?.apply { setBounds(0, 0, iconSize, iconSize) }
        view.moveFolderSummary.setCompoundDrawablesRelative(icon, null, null, null)
        view.moveFolderSummary.text = resources.getQuantityString(R.plurals.move_to_drawer_summary, apps, name, apps)
        view.moveTabHint.text = getString(R.string.move_to_drawer_tab_hint, name)
        view.moveLeftBehind.isVisible = stays > 0
        view.moveLeftBehind.text = resources.getQuantityString(R.plurals.move_to_drawer_stays, stays, stays)
        val tabTargets = addMoveTabChips(view.moveTabs)
        view.moveType.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            view.moveTabSection.isVisible = id == R.id.moveAsFolder
            view.moveTabHint.isVisible = id == R.id.moveAsTab
        }
        outlinedDialog(colors)
            .setTitle(R.string.move_to_drawer)
            .setView(view.root)
            .setPositiveButton(R.string.move) { _, _ ->
                val target = if (view.moveType.checkedButtonId == R.id.moveAsTab) {
                    DrawerTarget.OwnTab
                } else {
                    tabTargets[view.moveTabs.checkedChipId] ?: DrawerTarget.MainList
                }
                viewModel.moveFolderToDrawer(folder.id, target, ::showFolderMovedBar)
            }
            .setNegativeButton(R.string.cancel, null)
            .showTracked()
    }

    // The Put it in chips: All, then each drawer tab, All chosen. Returns
    // each chip's id with the place it stands for.
    private fun addMoveTabChips(group: ChipGroup): Map<Int, DrawerTarget> {
        val targets = listOf(DrawerTarget.MainList) +
            viewModel.drawerTabGroups().map { DrawerTarget.InTab(it.id, it.name) }
        val byId = targets.associateBy { View.generateViewId() }
        val all = com.jwlei.nebula.ui.DrawerTabSet.allName(this, viewModel.state.value.prefs)
        byId.forEach { (id, target) ->
            val chip = LayoutInflater.from(group.context).inflate(R.layout.chip_move_tab, group, false) as Chip
            chip.id = id
            chip.text = if (target is DrawerTarget.InTab) target.label else all
            group.addView(chip)
        }
        group.check(byId.keys.first())
        return byId
    }

    // A page goes with everything on it (#215). Its widgets keep their host
    // ids while the Undo bar shows, so Undo brings the same widgets back;
    // they go once the bar ends without one. `onRemoved` runs once the page
    // has gone, `onUndo` once Undo is tapped. `backTo`: the page Undo shows.
    private fun removePageWithUndo(
        page: Int,
        backTo: Int = page,
        onUndo: () -> Unit = {},
        onRemoved: () -> Unit = {}
    ) {
        val count = workspaceAdapter.realPageCount
        barPieceByHand(viewModel.state.value.model.items.filter { it.desktopPage() == page }, onPage = false)
        viewModel.removePageWithItems(page) { removed ->
            onRemoved()
            removed.widgets.forEach(widgets::onWidgetItemRemoved)
            if (!com.jwlei.nebula.ui.UndoBar.afterRemove(viewModel.state.value.prefs)) {
                removed.widgets.forEach(widgets::releaseWidget)
                return@removePageWithItems
            }
            val undo = com.jwlei.nebula.ui.UndoBar.Entry(
                onUndo = {
                    // Nebula: turned or folded since, the page goes back to the
                    // home screen it was on, and the one showing stays put.
                    val shows = removed.home.shows(viewModel.state.value.model)
                    barPieceByHand(removed.items, onPage = true, shows)
                    viewModel.restorePage(removed)
                    if (shows) followRemovedPages(count, backTo)
                    onUndo()
                },
                onEnd = { event, _ ->
                    if (event != Snackbar.Callback.DISMISS_EVENT_ACTION) {
                        removed.widgets.forEach(widgets::releaseWidget)
                    }
                }
            )
            undoBar.show(binding.root, getString(R.string.page_removed), UNDO_DURATION_MS, undo) { bar ->
                // Over the Desktop previews scrim, so Undo isn't a tap on the scrim.
                if (desktopPreviews.isShowing) bar.view.elevation = dp(OVER_PREVIEWS_ELEVATION_DP)
                // In edit mode, over its row of controls rather than on them; in the previews, over their bar.
                when {
                    desktopPreviews.isShowing -> bar.anchorView = findViewById(R.id.desktop_previews_bar)
                    ::editMode.isInitialized && editMode.isOpen -> bar.anchorView = editMode.undoAnchor
                    binding.dockBar.isVisible -> bar.anchorView = binding.dockBar
                }
            }
        }
    }

    // Says what stayed on the home screen, and offers the move back.
    private fun showFolderMovedBar(move: com.jwlei.nebula.data.FolderMove) {
        val text = if (move.leftBehind == 0) {
            getString(R.string.moved_to_drawer)
        } else {
            resources.getQuantityString(R.plurals.moved_to_drawer_left_behind, move.leftBehind, move.leftBehind)
        }
        showHomeUndo(text, move.items, move.home) { viewModel.undoFolderMove(move) }
    }

    // A bar with the Undo of a change that took these home items away or
    // moved them, on `home`; a page they left empty goes once it ends
    // without one. `window` is a view in the window it shows in, as for a
    // removal.
    private fun showHomeUndo(
        text: String,
        items: List<LauncherItem>,
        home: HomePlace,
        window: View? = null,
        onUndo: () -> Unit
    ) {
        val page = items.firstNotNullOfOrNull { it.desktopPage() }
        val undo = com.jwlei.nebula.ui.UndoBar.Entry(
            onUndo = onUndo,
            onEnd = { event, last ->
                if (last && event != Snackbar.Callback.DISMISS_EVENT_ACTION) removeEmptyPages(emptied = page, home)
            }
        )
        undoBar.show(window ?: binding.root, text, UNDO_DURATION_MS, undo) { bar ->
            if (window == null && binding.dockBar.isShown) bar.anchorView = binding.dockBar
        }
    }

    // Nebula: an Undo made in an open folder outlives its window: closed by
    // Back, Home, a rotation or the app opened from it, its bar waits on over
    // the home screen.
    private fun keepFolderUndo() = undoBar.moveTo(binding.root) { bar ->
        if (binding.dockBar.isShown) bar.anchorView = binding.dockBar
    }

    // Posted: a drag can end inside the pickup of the next one (its settle cut
    // short), and that drag is under way by the time this runs.
    // Nebula: a page the drag added for nothing goes, and no other: it left
    // none empty. A drag under way by then may be on it, and keeps it.
    override fun onDragFinished(sourcePage: Int?, addedPage: com.jwlei.nebula.ui.DragPages.Added?) {
        binding.root.post {
            when {
                addedPage == null -> removeEmptyPages(emptied = sourcePage)
                !drag.isArmed && !drag.isActive -> removeAddedPage(addedPage.page, addedPage.count, addedPage.home)
            }
        }
    }

    // Nebula: a page added for a drag or for Move item goes again if it is
    // still empty, and the pager steps back off it, as off a page edit mode
    // removes. count: how many pages there are with it. home: the home screen
    // it is a page of. With another one showing by then (the phone turned with
    // the finger down), it is left to that one's empty-page rule.
    private fun removeAddedPage(page: Int, count: Int, home: com.jwlei.nebula.modes.HomePlace) {
        val inView = workspaceAdapter.realPage(binding.workspacePager.currentItem)
        viewModel.removePage(page, home) {
            // Not laid out anew yet, the pager may have been turned since, by a press of Home.
            val turned = workspaceAdapter.realPageCount == count
            val from = if (turned) workspaceAdapter.realPage(binding.workspacePager.currentItem) else inView
            if (from >= page) followRemovedPages(count - 1, (from - 1).coerceAtLeast(0))
        }
    }

    private fun LauncherItem.desktopPage(): Int? = page.takeIf { container == ContainerType.WORKSPACE }

    // Remove empty pages: one empty page may stay, the rest go, but never
    // the home page or the one in view - so a page being filled (edit mode's
    // "+", a widget's setup screen) is never taken from under it
    // (LauncherRepository.emptyPagesToRemove). Runs when a drag ends, when
    // the pager comes to rest and when an Undo times out; not while anything
    // is still moving items or pages about.
    //
    // emptied: a page the user just emptied (its last item removed or
    // dragged away). It isn't spared for being in view - it is not a page
    // being filled - so it goes if another page is the empty one, and the
    // pager steps back onto the page before it.
    // on: the home screen `emptied` is a page of. With another one showing
    // by now, the number is one of its pages that nobody emptied.
    private fun removeEmptyPages(emptied: Int? = null, on: HomePlace? = null) {
        if (!emptyPagesRemovable()) return
        val inView = workspaceAdapter.realPage(binding.workspacePager.currentItem)
        val count = workspaceAdapter.realPageCount
        val shows = on == null || on.shows(viewModel.state.value.model)
        val keep = if (shows && emptied == inView) emptySet() else setOf(inView)
        viewModel.removeEmptyPages(keep) { removed ->
            val remaining = count - removed.size
            val shifted = inView - removed.count { it < inView }
            val page = if (inView in removed) shifted - 1 else shifted
            followRemovedPages(remaining, page.coerceIn(0, remaining - 1))
        }
    }

    private fun emptyPagesRemovable(): Boolean =
        viewModel.state.value.prefs.home.removeEmptyPages &&
            !drag.isArmed && !drag.isActive && drag.settlingItemId == null &&
            !(::editMode.isInitialized && editMode.isOpen) &&
            !desktopPreviews.isShowing && pendingEditAddPage == null && !undoBar.isUp && !moveMode.isActive &&
            binding.workspacePager.scrollState == androidx.viewpager2.widget.ViewPager2.SCROLL_STATE_IDLE &&
            workspaceAdapter.realPageCount > 1 && !workspaceAdapter.isAddPage(binding.workspacePager.currentItem)

    // Pages before the one in view went, so it is further left now. The
    // adapter may have the new count already (then the pager moves at once)
    // or not yet (then the emission bringing it does; see observeState).
    private fun followRemovedPages(pageCount: Int, page: Int) {
        if (workspaceAdapter.realPageCount == pageCount) {
            landOnPage(page)
        } else {
            pendingPageAfterRemoval = PageAfterRemoval(pageCount, page)
        }
    }

    // No scroll event tells the indicator and the wallpaper when the pager
    // jumps to a page showing what it already showed.
    private fun showPageFromIndicator(page: Int) {
        val pager = binding.workspacePager
        if (workspaceAdapter.realPage(pager.currentItem) == page) return
        pager.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        turnToPage(page, Animations.scrollPages(viewModel.state.value.prefs))
    }

    // Puts the pager on a page at once, with the indicator and the wallpaper.
    private fun landOnPage(page: Int) {
        binding.workspacePager.turnTo(workspaceAdapter.centerPosition(page), false)
        viewModel.setCurrentPage(page)
        binding.pageIndicator.onPageScrolled(page, 0f)
        updateWallpaperOffset(page.toFloat())
        if (::editMode.isInitialized) editMode.onPageChanged()
    }

    private fun openPlayStore(packageName: String) {
        if (!com.jwlei.nebula.ui.AppStores.showApp(this, packageName)) {
            openUri("https://play.google.com/store/apps/details?id=$packageName")
        }
    }

    // Android only lets a launcher end an app's background processes, and
    // never says whether it did, so the toast says what was asked rather
    // than claiming the app closed (#169). From Android 14 on not even those
    // of another app: neither row is offered there (PopupRows.offered).
    private fun closeApp(packageName: String, label: CharSequence, toast: Boolean = true) {
        runLogged("close app") {
            getSystemService(android.app.ActivityManager::class.java)
                ?.killBackgroundProcesses(packageName)
        }
        if (toast) PillToast.makeText(this, getString(R.string.popup_close_asked, label), Toast.LENGTH_SHORT).show()
    }

    private fun relaunchApp(app: LaunchableApp) {
        closeApp(app.packageName, app.label, toast = false)
        launchApp(app)
    }

    private fun saveApk(packageName: String) {
        val info = runCatching { packageManager.getApplicationInfo(packageName, 0) }.getOrNull()
        if (info == null) {
            PillToast.makeText(this, R.string.apk_save_failed, Toast.LENGTH_SHORT).show()
            return
        }
        pendingApk = PendingApk(info.sourceDir, !info.splitSourceDirs.isNullOrEmpty())
        runLogged("open APK save picker") { saveApkLauncher.launch("$packageName.apk") }
            .onFailure { pendingApk = null }
    }

    // onPicked reports what was picked, its label and its target (null =
    // cleared), and what to do with it is the caller's: an app's Edit sheet
    // holds it until Save, a folder's stores it at once (editGestureNow).
    // The action picker for an icon swipe: the launcher's actions (Jump to
    // page included), any app or one of its shortcuts, or an app's shortcut
    // screen. Targets are stored as LaunchTarget strings, action uris
    // (ActionShortcut) or intent URIs (CreatedShortcuts).
    private fun pickerTitle(gesture: IconGesture): Int = when (gesture) {
        IconGesture.UP -> R.string.set_swipe_up_action
        IconGesture.DOWN -> R.string.set_swipe_down_action
        IconGesture.LEFT -> R.string.set_swipe_left_action
        IconGesture.RIGHT -> R.string.set_swipe_right_action
        IconGesture.DOUBLE_TAP -> R.string.set_double_tap_action
    }

    // Nebula: on the item, or for a drawer dock entry (DrawerDock.gestureItem)
    // with the dock's own settings.
    private fun saveIconGestures(itemId: String, picks: Map<IconGesture, GesturePick>) {
        if (picks.isEmpty()) return
        val key = com.jwlei.nebula.data.DockGesture.keyOf(itemId)
        if (key == null) {
            picks.forEach { (gesture, pick) -> viewModel.setSwipeAction(itemId, gesture, pick.target, pick.label) }
            return
        }
        viewModel.editDrawerDock { withGestures(key, picks) }
    }

    // Nebula: a drawer dock entry's gestures for an Edit sheet's rows, read
    // live as a home item's are.
    private fun dockGesture(key: String, gesture: IconGesture) =
        com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock.gestureOf(key, gesture)

    private fun dockGestureItem(key: String, serial: Long): LauncherItem =
        com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock.gestureItem(key, serial)

    // Nebula: a folder's or a launcher action's gesture, stored as it is picked.
    private fun editGestureNow(item: LauncherItem, gesture: IconGesture, onPicked: (String?, String?) -> Unit) =
        showSwipeActionPicker(item, gesture) { label, target ->
            saveIconGestures(item.id, mapOf(gesture to GesturePick(target, label)))
            onPicked(label, target)
        }

    private fun showSwipeActionPicker(item: LauncherItem, gesture: IconGesture, onPicked: (String?, String?) -> Unit) {
        val actions = buildList {
            // A folder's own swipes can open one of its apps by position, or
            // the folder, listed first, right under Nothing.
            if (item.itemType == ItemType.FOLDER) {
                val inDrawerDock = com.jwlei.nebula.data.DockGesture.keyOf(item.id) != null
                addAll(com.jwlei.nebula.gesture.ActionShortcut.folderChoices(inDrawerDock))
            }
            add(GestureAction.LONG_PRESS)
            addAll(com.jwlei.nebula.gesture.ActionShortcut.homeChoices)
        }
        com.jwlei.nebula.ui.ActionPickerSheet.show(
            this,
            viewModel,
            getString(pickerTitle(gesture)),
            actions
        ) { pick -> savePick(pick, onPicked) }
    }

    // Nebula (#74): for a shortcut added to an app's menu, what a swipe can open.
    override fun pickShortcutTarget(onPicked: (label: String, target: String) -> Unit) {
        com.jwlei.nebula.ui.ActionPickerSheet.showTargets(
            this, viewModel, getString(R.string.shortcut_add), com.jwlei.nebula.gesture.ActionShortcut.homeChoices
        ) { pick ->
            savePick(pick) { label, target -> if (target != null) onPicked(label.orEmpty(), target) }
        }
    }

    // What was picked as the target that is stored (launchTarget), with its name.
    private fun savePick(pick: com.jwlei.nebula.ui.ActionPick, onPicked: (String?, String?) -> Unit) {
        fun save(target: String?, label: String?) = onPicked(label, target)
        when (pick) {
            com.jwlei.nebula.ui.ActionPick.None -> save(null, null)
            is com.jwlei.nebula.ui.ActionPick.Action ->
                save(com.jwlei.nebula.gesture.ActionShortcut.encode(pick.action), pick.label)
            is com.jwlei.nebula.ui.ActionPick.FolderItem ->
                save(
                    com.jwlei.nebula.gesture.ActionShortcut.encode(
                        GestureAction.LAUNCH_FOLDER_ITEM, pick.index.toString()
                    ),
                    pick.label
                )
            is com.jwlei.nebula.ui.ActionPick.Page -> {
                val page = pick.index.toString()
                val target = com.jwlei.nebula.gesture.ActionShortcut.encode(GestureAction.JUMP_TO_PAGE, page)
                save(target, pick.label)
            }
            is com.jwlei.nebula.ui.ActionPick.Folder ->
                save(
                    com.jwlei.nebula.gesture.ActionShortcut.encode(GestureAction.OPEN_CHOSEN_FOLDER, pick.target),
                    pick.label
                )
            // With the app's profile: a swipe can open a work app from a
            // personal icon, and used to open its personal copy.
            is com.jwlei.nebula.ui.ActionPick.App -> {
                val component = ComponentName(pick.app.packageName, pick.app.className).flattenToString()
                save("$component@${pick.app.userSerial}", pick.app.label)
            }
            is com.jwlei.nebula.ui.ActionPick.Shortcut ->
                save("${pick.app.packageName}|${pick.shortcutId}@${pick.app.userSerial}", pick.label)
            // Launched as a shortcut screen's intent is (launchSwipeAction).
            is com.jwlei.nebula.ui.ActionPick.Activity -> save(pick.intentUri, pick.label)
            is com.jwlei.nebula.ui.ActionPick.Legacy -> {
                pendingSwipeShortcut = onPicked
                val create = Intent(Intent.ACTION_CREATE_SHORTCUT).setComponent(pick.component)
                runLogged("open shortcut creator") { createSwipeShortcutLauncher.launch(create) }.onFailure {
                    pendingSwipeShortcut = null
                    PillToast.makeText(this, R.string.launch_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Nebula: barHost, the view its Undo bar is made from, asked for as it runs.
    private fun removeFolderMember(
        folder: LauncherItem,
        member: LauncherItem,
        barHost: () -> View?,
        applied: (com.jwlei.nebula.data.LauncherModel) -> Unit
    ) {
        val again = { removeFolderMember(folder, member, barHost, applied) }
        if (refusedHome(again)) return
        val before = viewModel.state.value.model
        // The folder's last app takes the folder with it, and one of
        // two leaves the other in its place (#345).
        val left = viewModel.folderMembers(folder.id).size
        // A member's Undo bar shows in the folder's own window, as
        // Sort's does; when the folder goes, the folder closes and
        // the bar shows on the home screen.
        if (left <= 1) {
            removeItemWithUndo(folder)
        } else if (left == 2) {
            removeItemWithUndo(member)
        } else {
            removeItemWithUndo(member, barHost(), applied)
        }
        applied(before)
    }

    // A folder member's Move item, Remove, Uninstall, App info and Edit as a
    // screen reader's actions on its tile (#607, #615): the code
    // folderMemberMenu's rows run, and the drawer's Uninstall. move: its
    // Move item, when it has places to go; remove: its Remove row's code.
    private fun folderMemberActions(
        member: LauncherItem,
        move: IconAction?,
        remove: () -> Unit,
        closeFolder: () -> Unit
    ): List<IconAction> {
        val app = member.toLaunchableApp()
        val kinds = com.jwlei.nebula.ui.IconActionPlan.placed(
            member.itemType, moves = move != null, hasAppInfo = member.packageName != null,
            uninstallable = uninstallable(member)
        )
        return kinds.mapNotNull { kind ->
            when (kind) {
                ActionKind.MOVE_ITEM -> move
                ActionKind.REMOVE -> IconAction(R.id.a11y_remove, R.string.remove, remove)
                ActionKind.UNINSTALL -> app?.let(::uninstallAction)
                ActionKind.APP_INFO -> member.packageName?.let { pkg ->
                    IconAction(R.id.a11y_app_info, R.string.app_info) {
                        openAppInfo(pkg, member.className, member.userSerial)
                    }
                }
                ActionKind.EDIT -> IconAction(R.id.a11y_edit, R.string.edit) {
                    closeFolder()
                    editItem(member)
                }
                ActionKind.ADD_TO_HOME -> null
            }
        }
    }

    // An app on the home screen, in the dock or a folder that can be
    // uninstalled: one that is installed and didn't come with the phone
    // (#615). isSystemApp would count one it can't find as the user's own.
    private fun uninstallable(item: LauncherItem): Boolean =
        item.itemType == ItemType.APP && item.toLaunchableApp()?.let {
            SystemApps.isSystem(this, it.packageName, viewModel.appCatalog().userForSerial(it.userSerial)) == false
        } == true

    private fun uninstallAction(app: LaunchableApp) =
        IconAction(R.id.a11y_uninstall, R.string.uninstall) { uninstallApp(app, system = false) }

    // An icon's name as it shows under it, for what a screen reader says.
    private fun shownLabel(item: LauncherItem): String =
        viewModel.overrideFor(item)?.customLabel ?: item.label.ifEmpty {
            getString(if (item.itemType == ItemType.WIDGET) R.string.widget else R.string.folder)
        }

    // Nebula: Move item, which a locked home screen's padlock stands before.
    private fun homeMove(move: () -> Unit) = IconAction(R.id.a11y_move_item, R.string.a11y_move_item) {
        if (!refusedHome(move)) move()
    }

    // Move item on an app in an open folder (#607): its places to pick
    // from, and the order then kept as a drag inside the card keeps it.
    private fun folderMoveAction(
        folder: LauncherItem,
        member: LauncherItem,
        popup: android.widget.PopupWindow?,
        adapter: FolderMemberAdapter
    ): IconAction? {
        val content = popup?.contentView as? ViewGroup
        val grid = content?.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.folderGrid)
        val members = adapter.members
        if (content == null || grid == null) return null
        return homeMove {
            val from = members.indexOfFirst { it.id == member.id }
            com.jwlei.nebula.ui.FolderMoveMode.start(content, grid, shownLabel(member), from) { index ->
                val now = adapter.members
                val order = com.jwlei.nebula.data.PlacementSpots.reordered(now.map { it.id }, member.id, index)
                val byId = now.associateBy { it.id }
                adapter.submit(order.mapNotNull(byId::get))
                viewModel.reorderFolder(folder.id, order)
            }
        }
    }

    // A home or dock icon's Move item, Remove, Uninstall, App info and Edit,
    // and a widget's Move item, Remove and App info, as screen reader actions
    // (#607, #615): the code showWorkspaceItemMenu's rows run, offered where
    // it offers them, Move item opening MoveItemMode, and the drawer's
    // Uninstall for an app that can be.
    private fun homeItemActions(item: LauncherItem): List<IconAction> {
        // Nebula: a stack's App info is the shown widget's, and one of
        // Nebula's own pieces has none (widgetAppOf), as in its menu.
        val shown = if (item.itemType == ItemType.WIDGET) {
            com.jwlei.nebula.data.WidgetStacks.only(item, widgets.shownIn(item))
        } else {
            item
        }
        val infoOf = appInfoOf(shown)
        val kinds = com.jwlei.nebula.ui.IconActionPlan.placed(
            item.itemType,
            moves = item.container == ContainerType.WORKSPACE || item.container == ContainerType.DOCK,
            hasAppInfo = infoOf != null, uninstallable = uninstallable(item)
        )
        return kinds.mapNotNull { kind ->
            when (kind) {
                ActionKind.MOVE_ITEM -> homeMove {
                    // Nebula: its spots are on the dock's upper rows too.
                    // Held once it is under way: a start that comes to
                    // nothing has no end to let the dock go.
                    moveMode.start(item.id)
                    if (moveMode.isActive) {
                        dockFold.hold(com.jwlei.nebula.ui.DockFold.Hold.EDIT_MODE, up = true)
                    }
                }
                ActionKind.REMOVE -> IconAction(R.id.a11y_remove, R.string.remove) { removeItemWithUndo(item) }
                ActionKind.UNINSTALL -> item.toLaunchableApp()?.let(::uninstallAction)
                ActionKind.APP_INFO -> infoOf?.let { (pkg, cls) ->
                    IconAction(R.id.a11y_app_info, R.string.app_info) {
                        openAppInfo(pkg, cls, shown.userSerial)
                    }
                }
                ActionKind.EDIT -> IconAction(R.id.a11y_edit, R.string.edit) { editItem(item) }
                ActionKind.ADD_TO_HOME -> null
            }
        } + IconAction(R.id.a11y_edit_home, R.string.a11y_edit_home) { editMode.enter() }
    }

    // The app App info shows: an icon's, a widget's provider's.
    private fun appInfoOf(item: LauncherItem): Pair<String, String?>? = when (item.itemType) {
        ItemType.APP, ItemType.SHORTCUT -> item.packageName?.let { it to item.className }
        ItemType.WIDGET -> widgetAppOf(item)?.let { it.packageName to it.className }
        ItemType.FOLDER -> null
    }

    // An app in a home folder: its home icon's rows, with Move to Home
    // among them. The folder's own order is changed by dragging.
    private fun folderMemberMenu(
        folder: LauncherItem,
        member: LauncherItem,
        memberView: View,
        closeFolder: () -> Unit,
        applied: (com.jwlei.nebula.data.LauncherModel) -> Unit
    ): NebulaPopupMenu {
        val locked = desktopLocked
        val menu = newItemPopup(forItem = true)
        // Nebula: a redraw of the folder can give the app a new view while the menu is up (barHost).
        // One in a Folder widget is on the home screen itself, whose bar it then is.
        val root = memberView.rootView
        val barHost = {
            com.jwlei.nebula.ui.barHost(memberView, root).takeUnless { root === binding.root.rootView }
        }
        if (member.itemType == ItemType.FOLDER) {
            addFolderNotificationRows(menu, notificationSources(member), closeFolder)
        } else {
            addNotificationRows(menu, member.packageName, member.userSerial, member.shortcutId, opened = closeFolder)
        }
        addRemoveRow(menu) { removeFolderMember(folder, member, barHost, applied) }
        addWidgetsRow(menu, member, before = closeFolder)
        member.packageName?.let { pkg ->
            addAppInfoRow(menu, homeExtras(), pkg, member.className, member.userSerial)
        }
        menu.addRow(getString(R.string.edit), R.drawable.ic_menu_edit) {
            // The folder closes first: as a focusable window it
            // would keep the keyboard from the sheet's name field.
            closeFolder()
            editItem(member)
        }
        addMoveToHomeRow(menu, folder, member, barHost, applied)
        member.toLaunchableApp()?.let { app ->
            addHomeExtraRows(menu, app)
        }
        addExportPngRow(menu, memberView, member.label)
        member.packageName?.let { pkg ->
            // Held, a row drags out onto the home screen or the dock, as
            // from a home icon's menu; the card closes as the drag starts.
            val shortcuts = menuShortcuts(homeExtras(), pkg, member.userSerial)
            addShortcutRows(menu, shortcuts, HeldShortcut(drags = !locked, barHost), member.appEdit) { shortcut ->
                closeFolder()
                launchMenuShortcut(shortcut, member.userSerial)
            }
        }
        return menu
    }

    // A home icon's Edit row: a folder's sheet, on home or inside a folder
    // (#369), or an app's or shortcut's.
    private fun editItem(member: LauncherItem) {
        if (member.itemType == ItemType.FOLDER) {
            FolderEditSheet.show(
                this, lifecycleScope, viewModel, member, ::pickPhoto,
                onEditSwipe = { gesture, onPicked -> editGestureNow(member, gesture, onPicked) }
            )
        } else {
            showItemEditSheet(member)
        }
    }

    // The way out of a folder that covers the screen, where nothing shows the
    // app land: a bar says it did, with an Undo, in the folder's own window
    // while the folder stays (folderMemberMenu's Remove).
    private fun addMoveToHomeRow(
        menu: NebulaPopupMenu,
        folder: LauncherItem,
        member: LauncherItem,
        barHost: () -> View?,
        applied: (com.jwlei.nebula.data.LauncherModel) -> Unit
    ) {
        val move = onOpenHome {
            val page = pageForFolderMembers(folder)
            val spot = com.jwlei.nebula.ui.TappedPlacement.find(viewModel, page) ?: return@onOpenHome
            val before = viewModel.state.value.model
            // The move changes what a removal would take, so its Undo is that.
            val taken = com.jwlei.nebula.data.ItemRemoval.taken(before, member.id)
            val folderStays = taken.none { it.id == folder.id }
            // The move a drag onto that free cell makes, so a folder
            // left with one app gives way to it here too.
            viewModel.moveItemToWorkspace(member.id, spot.page, spot.cellX, spot.cellY, mergeFolders = false)
            applied(before)
            val said = if (spot.page == page) {
                getString(R.string.moved_to_home)
            } else {
                getString(R.string.moved_to_page, spot.page + 1)
            }
            val home = HomePlace.of(before)
            showHomeUndo(said, taken, home, barHost().takeIf { folderStays }) {
                val moved = viewModel.state.value.model
                viewModel.restoreFolder(taken, home)
                if (folderStays) applied(moved)
            }
        }
        menu.addRow(getString(R.string.remove_from_folder), R.drawable.ic_menu_add, move, MenuPlace.CONTEXT)
    }

    // A tap in a home folder's card. A folder inside opens in the card's
    // place (#369, openFolder), and Back then returns to this one.
    // look: the settings its card is drawn with (FolderLooks.prefs).
    private fun openFolderMember(
        member: LauncherItem, look: LauncherPrefs, closeCard: () -> Unit, openFolder: (LauncherItem) -> Unit
    ) {
        // A swipe-to-open folder inside works as on home: a tap opens its
        // first app, and only a folder with nothing to launch opens (#438).
        val target = if (member.itemType == ItemType.FOLDER && member.swipeToOpen) {
            viewModel.folderFirstMember(member.id) ?: member
        } else {
            member
        }
        if (target.itemType == ItemType.FOLDER) {
            openFolder(target)
        } else {
            if (look.folders.folderCloseOnLaunch) closeCard()
            if (target === member) launchTappedItem(target, labeled = look.folders.folderLabels) else launchItem(target)
        }
    }

    // A swipe-to-open folder inside a folder: its tap launches the first
    // app, so a screen reader gets the open as an action of its own, as on
    // home. Tiles are recycled, so another member's tile drops it (no label
    // and no command).
    private fun bindOpenFolderAction(tile: View, member: LauncherItem, open: (LauncherItem) -> Unit) {
        val opensOnSwipe = member.itemType == ItemType.FOLDER && member.swipeToOpen
        ViewCompat.replaceAccessibilityAction(
            tile,
            AccessibilityNodeInfoCompat.AccessibilityActionCompat(R.id.a11y_open_folder, null),
            if (opensOnSwipe) getString(R.string.open_folder) else null,
            if (opensOnSwipe) { _, _ -> open(member); true } else null
        )
    }

    private fun onFolderTouched(folder: LauncherItem, down: Boolean) =
        folderPopup.onFolderTouched(if (down) viewModel.folderMembers(folder.id).size else 0, down)

    // Nebula: what a folder opened now lies over. A drawer on its way out is
    // the home screen already, as for its gestures (dispatchTouchEvent).
    private fun folderOver() = com.jwlei.nebula.ui.FolderOver.of(
        drawerShown = ::drawer.isInitialized && drawer.isVisible && !drawer.isClosing
    )

    // Nebula: how it opens for this show only: the folder keeps its own.
    // Search and an action give the home screen itself for the icon they have
    // none of (openFolder).
    private fun placedLook(look: com.jwlei.nebula.data.FolderLook, prefs: LauncherPrefs, anchor: View) =
        if (anchor === binding.workspacePager) {
            look.withoutIcon(prefs.folders.folderMode)
        } else {
            look.centred(prefs.folders.folderMode, com.jwlei.nebula.data.DrawerExtras.of(prefs).folderCentred)
        }

    // Nebula: the folder a search result or an action names, out of anchor or,
    // with none, in the middle of the screen. False when it is not there.
    private fun openFolder(target: FolderTarget, anchor: View? = null): Boolean {
        val from = anchor ?: binding.workspacePager
        val home = target.homeFolder(viewModel.state.value.model)
        val group = target.drawerFolder(viewModel.drawerFolderGroups())
        if (home == null && group == null) return false
        // In place of a folder that is open, as one inside it opens.
        activeFolderPopup?.dismissForAction()
        home?.let { showFolderPopup(from, it) }
        group?.let { showDrawerFolderPopup(from, it, viewModel.drawerFolderApps(it)) }
        return true
    }

    // outer: the folders it was opened through, for Back (FolderBack).
    private fun showFolderPopup(anchor: View, folder: LauncherItem, outer: List<OuterFolder> = emptyList()) {
        var folderAdapter: FolderMemberAdapter? = null
        var popup: android.widget.PopupWindow? = null
        // Moving an app inside the card, before it is taken out past the
        // card's edge (FolderReorderDrag).
        var reorder: FolderReorderDrag? = null
        // A member's long-press menu, closed with the folder: Back, Home,
        // the screen going off and rotation all close the folder, and the
        // menu used to float on over the home screen, its rows still aimed
        // at the closed folder.
        var memberMenu: NebulaPopupMenu? = null

        // The folder shows its members again once a change is saved - waited
        // for, not guessed at with a delay.
        fun applied(before: com.jwlei.nebula.data.LauncherModel) {
            lifecycleScope.launch {
                withTimeoutOrNull(FOLDER_SAVE_WAIT_MS) { viewModel.state.first { it.model !== before } }
                val remaining = viewModel.folderMembers(folder.id)
                if (remaining.isEmpty()) popup?.dismissForAction() else folderAdapter?.submit(remaining)
            }
        }

        // Nebula: the Folders page's settings with this folder's own in
        // their place (FolderLooks), for everything the card draws.
        val folderPrefs = com.jwlei.nebula.ui.FolderLooks.prefs(viewModel.state.value.prefs, folder.folderLook)
        // A folder inside, opened in place of this card.
        val openInPlace: (LauncherItem) -> Unit = {
            val through = outer + OuterFolder.of(folder.id, popup)
            popup?.dismissForAction()
            showFolderPopup(anchor, it, through)
        }
        val adapter = FolderMemberAdapter(
            appCatalog = viewModel.appCatalog(),
            showLabels = folderPrefs.folders.folderLabels,
            labelPrefs = folderPrefs,
            iconScale = if (folderPrefs.folders.folderMatchDesktop) {
                folderPrefs.icons.iconScale
            } else {
                folderPrefs.folders.folderIconScale
            },
            onClick = { openFolderMember(it, folderPrefs, { popup?.dismissForAction() }, openInPlace) },
            // An app in a home folder is a home icon like any other: its
            // menu while the finger is held, and a drag once it moves - to
            // another place in the folder, or out past the card's edge onto
            // the home screen or the dock. An immersive card is the whole
            // screen, with no edge to pass: there a drag only reorders, and
            // the menu's Move to Home and Remove take an app out. The card
            // is its own window, so the gesture's touches come in through its
            // interceptor (below), not dispatchTouchEvent.
            onLongPress = { memberView, member ->
                memberMenu?.dismiss()
                drag.arm(memberView, DragPayload.ExistingItem(member.id), window = popup) {
                    folderMemberMenu(folder, member, memberView, { popup?.dismissForAction() }, ::applied).also {
                        it.show(memberView, menuTouchX)
                        memberMenu = it
                    }
                }
                reorder?.let(drag::armWindowDrag)
            }
        )
        adapter.labelAt = com.jwlei.nebula.ui.FolderLabelAt.of(folderPrefs)
        itemIcons.drawFolderTiles(adapter)
        adapter.onFolderTouched = ::onFolderTouched
        // Swipes work in the open folder too, as on the home screen: an
        // app's, and a folder inside's from its Edit sheet. A swipe-to-open
        // folder's swipe up opens it in place of this card.
        adapter.attachSwipe = { tile, member ->
            attachIconSwipe(tile, member, openFolder = openInPlace) {
                if (folderPrefs.folders.folderCloseOnLaunch) popup?.dismissForAction()
            }
            bindOpenFolderAction(tile, member, openInPlace)
        }
        adapter.actions = { tile, member ->
            val move = folderMoveAction(folder, member, popup, adapter).takeIf { adapter.itemCount > 1 }
            val barHost = { com.jwlei.nebula.ui.barHost(tile, tile.rootView) }
            folderMemberActions(
                member, move, { removeFolderMember(folder, member, barHost, ::applied) }, { popup?.dismissForAction() }
            )
        }
        folderAdapter = adapter

        animateWallpaperZoom(1f)
        val prefs = folderPrefs
        folderPopup.spacing = FolderSpacing.of(prefs)
        val look = com.jwlei.nebula.ui.FolderLooks.opening(prefs, folder.folderLook)
        // Folder settings' Centered, for this show only: the folder keeps its own.
        folderPopup.look = placedLook(look, prefs, anchor)
        folderPopup.arrow = com.jwlei.nebula.data.DrawerExtras.of(prefs).folderArrow
        folderPopup.pageDots = com.jwlei.nebula.ui.FolderPageDots.Look.of(this, prefs)
        folderPopup.scrollHint = com.jwlei.nebula.ui.FolderScrollHint.of(prefs)
        folderPopup.largeTitle = com.jwlei.nebula.data.DrawerExtras.of(prefs).folderLargeTitle
        folderPopup.motion = com.jwlei.nebula.ui.FolderMotion.of(
            prefs, inside = outer.isNotEmpty(), itemIcons.inFolderIcon(folder)
        )
        val styled = com.jwlei.nebula.ui.theme.Styles.resolve(this, prefs)
            .of(com.jwlei.nebula.ui.theme.SurfaceId.FOLDER)
        folderPopup.onBack = FolderBack.action(
            outer, { FolderBack.homeFolder(viewModel.state.value.model.items, it) }
        ) { back ->
            folderPopup.place = back.place
            val from = FolderBack.anchor(anchor, outer.first().id, binding.workspacePager)
            showFolderPopup(from, back.folder, back.outer)
        }
        popup = folderPopup.show(
            anchor = anchor,
            title = folder.label,
            members = viewModel.folderMembers(folder.id),
            adapter = adapter,
            columnsOverride = prefs.folders.folderColumns,
            mode = look.mode(prefs.folders.folderMode),
            scroll = prefs.folders.folderScroll,
            surfaceColor = styled.surface,
            textColor = styled.text,
            cornerRadiiDp = styled.cornerRadiiDp,
            outline = styled.outline,
            showTitle = prefs.folders.folderShowName,
            showCount = prefs.folders.folderShowCount,
            shadow = prefs.folders.folderShadow,
            glass = com.jwlei.nebula.data.GlassPrefs.folder(prefs),
            blurPercent = com.jwlei.nebula.data.GlassPrefs.folderBlur(prefs),
            behindDim = com.jwlei.nebula.ui.FolderBehind.dimOf(
                prefs, look.mode(prefs.folders.folderMode), folderOver()
            ),
            behindBlur = com.jwlei.nebula.ui.FolderBehind.blurOf(prefs, folderOver()),
            animate = Animations.enabled(prefs),
            speed = Animations.factor(prefs),
            keepAboveScreenY = dockTopOnScreen(),
            onRename = { viewModel.renameFolder(folder.id, it) },
            // The title row's overflow: Select apps and Sort, as the folder's
            // long-press has them. Opened by a tap, so modal at once, and the
            // card's touch interceptor closes it on a tap outside it.
            onMenu = { button ->
                memberMenu?.dismiss()
                val menu = newItemPopup()
                val select = onOpenHome {
                    // The folder closes first: as a focusable window it stays
                    // the IME target even under the dialog, so the checklist's
                    // rename field could never summon the keyboard while it
                    // was up.
                    popup?.dismissForAction(animate = false)
                    showFolderChecklist(folder, reopenAt = anchor, outer = outer)
                }
                menu.addRow(getString(R.string.select_apps), R.drawable.ic_menu_select_apps, select)
                menu.addRow(getString(R.string.sort), R.drawable.ic_menu_sort, action = onOpenHome {
                    // The folder's window covers the activity's, so its
                    // Undo bar shows in the folder's own window.
                    sortFolderWithUndo(folder.id, popup?.contentView, ::applied)
                })
                addMoveToDrawerRow(menu, folder) { popup?.dismissForAction(animate = false) }
                if (!saysLocked(menu)) {
                    drag.activeItemPopup = menu
                    menu.show(button)
                    menu.makeModal()
                    memberMenu = menu
                }
            },
            onDismiss = {
                // A shortcut being dragged out of a member's menu closes the
                // card too, and that close is the drag's as well.
                val menuCarried = memberMenu?.let { drag.ownsGestureIn(it.window) } == true
                cardSwipeClose.onCardClosed(
                    SystemClock.uptimeMillis(), carried = popup?.let(drag::ownsGestureIn) == true || menuCarried
                )
                // That menu carries the rest of the gesture, and closes with
                // its drop.
                if (!menuCarried) memberMenu?.dismiss()
                memberMenu = null
                // Closed under a held app or its drag (a home press, Back, a
                // rotation): the rest of that gesture would only ever have
                // come through this card, so it ends here.
                drag.onWindowDismissed(popup)
                keepFolderUndo()
                activeFolderPopup = null
                activeFolderAdapter = null
                animateWallpaperZoom(0f)
            }
        )
        // Every touch on the card goes through the item gesture first: an
        // app held there, the drag it becomes, and the press that closes its
        // menu once modal, swallowed so it doesn't also launch the app it
        // lands on. A modal menu leaves outside taps to its host (see
        // makeModal), and the card's window is the host here: the activity
        // never sees taps in a folder.
        cardSwipeClose.onCardShown()
        popup?.let { window ->
            window.setTouchInterceptor { _, ev ->
                cardSwipeClose.onTouch(ev.actionMasked)
                drag.routeGesture(ev, window)
            }
        }
        reorder = (popup?.contentView as? ViewGroup)?.let { content ->
            FolderReorderDrag(content, adapter, { viewModel.state.value.prefs }, !look.fillsScreen) { order ->
                viewModel.reorderFolder(folder.id, order)
            }.also { speakFolderMoves(content, adapter, folder.id) }
        }
        activeFolderPopup = popup
        activeFolderAdapter = adapter
        // Nebula: the card follows its folder while it is up (FolderCardFollow).
        popup?.let { window ->
            com.jwlei.nebula.ui.FolderCardFollower(window, adapter) { drag.ownsGestureIn(window) }.follow(
                lifecycleScope,
                viewModel.state,
                inside = { com.jwlei.nebula.ui.FolderCardFollow.homeInside(it.model.items, folder.id) }
            ) { com.jwlei.nebula.ui.FolderCardFollow.homeMembers(it.model.items, folder.id) }
            takeInWaitingUndo(window)
        }
    }

    // Nebula: an Undo still waiting on the home screen (from the folder this
    // card was opened out of, or from this one before Back brought it up
    // again) would lie under the card's window, out of reach: it comes in,
    // once the card is in its window.
    private fun takeInWaitingUndo(card: android.widget.PopupWindow) {
        val content = card.contentView ?: return
        content.post { if (activeFolderPopup === card) undoBar.moveTo(content) }
    }

    // Nebula: a folder's apps a place at a time, for a screen reader, as a
    // drag in the card moves them (FolderReorderDrag): not on a locked desktop.
    private fun speakFolderMoves(content: ViewGroup, adapter: FolderMemberAdapter, folderId: String) {
        val grid = content.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.folderGrid) ?: return
        com.jwlei.nebula.ui.ListMoveActions.attach(
            grid, { row -> adapter.members.getOrNull(row.bindingAdapterPosition)?.id.takeUnless { desktopLocked } }
        ) { id, delta ->
            val order = com.jwlei.nebula.ui.ListMoveActions.moved(adapter.members.map { it.id }, id, delta)
                .takeUnless { desktopLocked }
            order?.let {
                adapter.move(adapter.positionOf(id), it.indexOf(id))
                viewModel.reorderFolder(folderId, it)
            }
            order != null
        }
    }

    // The folder-popup Edit checklist: every visible app, checked = member.
    // Newly checked apps become fresh items inside the folder; unchecked
    // members are removed, with an Undo that brings each back as it was, and
    // the folder if it gave way. Only a checklist opened inside the folder
    // returns to the card, with the folders it was opened through (outer).
    private fun showFolderChecklist(
        folder: LauncherItem, reopenAt: View? = null, outer: List<OuterFolder> = emptyList()
    ) {
        val apps = viewModel.visibleApps()
        if (apps.isEmpty()) return
        fun keyOf(pkg: String?, cls: String?, serial: Long) = "$serial/$pkg/$cls"
        val memberByKey = DrawerShortcuts.byKey(viewModel.folderMembers(folder.id))
        val checked = apps
            .map { keyOf(it.packageName, it.className, it.userSerial) in memberByKey }
            .toBooleanArray()

        val checklist = com.jwlei.nebula.ui.AppChecklist(
            com.jwlei.nebula.ui.PickerLook.of(this, viewModel.state.value.prefs),
            apps, checked.copyOf(), viewModel.appCatalog()::iconFor, LaunchableApp::label
        )
        checklist.show(shownFolderName(folder.label)) { ticks ->
            val added = ArrayList<LaunchableApp>()
            val removed = HashSet<String>()
            apps.forEachIndexed { index, app ->
                val member = memberByKey[keyOf(app.packageName, app.className, app.userSerial)]
                when {
                    ticks[index] && member == null -> added += app
                    !ticks[index] && member != null -> removed += member.id
                }
            }
            val changed = added.isNotEmpty() || removed.isNotEmpty()
            val before = viewModel.folderMembers(folder.id)
            val undoable = removed.isNotEmpty() &&
                com.jwlei.nebula.ui.UndoBar.afterRemove(viewModel.state.value.prefs)
            if (changed) {
                viewModel.applyFolderChecklist(folder.id, added, removed) { change ->
                    if (undoable) {
                        showHomeUndo(getString(R.string.folder_changed), change.items, change.home) {
                            viewModel.undoChange(change)
                        }
                    }
                }
            }
            // Nebula: not over the Undo bar, which the card's window would cover.
            if (reopenAt != null && !undoable) {
                reopenAfterChecklist(folder.id, reopenAt, before.takeIf { changed }, outer)
            }
        }
    }

    private fun reopenAfterChecklist(
        folderId: String, anchor: View, before: List<LauncherItem>?, outer: List<OuterFolder>
    ) {
        lifecycleScope.launch {
            if (before != null) {
                withTimeoutOrNull(FOLDER_SAVE_WAIT_MS) {
                    viewModel.state.first { viewModel.folderMembers(folderId) != before }
                } ?: return@launch
            }
            // Let the dialog release its window before opening the card.
            binding.root.post {
                if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@post
                val current = viewModel.state.value.model.items.firstOrNull {
                    it.id == folderId && it.itemType == ItemType.FOLDER
                } ?: return@post
                if (viewModel.folderMembers(folderId).isEmpty()) return@post
                // Nebula: an app added draws the folder's icon anew, so the card
                // comes out of the new one, as Back's does.
                val target = FolderBack.anchor(anchor, outer.firstOrNull()?.id ?: folderId, binding.workspacePager)
                showFolderPopup(target, current, outer)
            }
        }
    }

    // Where a member taken out of a folder goes: the folder's page. A docked
    // folder's page is left over from before it was docked and may be gone,
    // so its members land on the page in view instead.
    private fun pageForFolderMembers(folder: LauncherItem): Int {
        val model = viewModel.state.value.model
        val lastPage = (model.pageCount - 1).coerceAtLeast(0)
        // Nebula: a folder inside another (#369) kept the page it was on
        // before it went in, so the outermost folder's is the one that counts.
        val top = generateSequence(folder) { inner ->
            inner.takeIf { it.container == ContainerType.FOLDER }
                ?.let { model.items.firstOrNull { item -> item.id == it.folderId } }
        }.take(FOLDER_CHAIN_MAX).last()
        val page = if (top.container == ContainerType.WORKSPACE) {
            top.page
        } else {
            workspaceAdapter.realPage(binding.workspacePager.currentItem)
        }
        return page.coerceIn(0, lastPage)
    }

    // Drawer folders (FOLDER-type groups): the same popup chrome fed from
    // LaunchableApps via transient items - nothing here touches the model.
    // outer: the folders it was opened through, for Back (FolderBack).
    private fun showDrawerFolderPopup(
        anchor: View, group: DrawerGroup, members: List<LaunchableApp>, outer: List<OuterFolder> = emptyList()
    ) {
        // Nebula: the Folders settings with this folder's own over them (FolderLooks).
        val prefs = com.jwlei.nebula.ui.FolderLooks.prefs(
            viewModel.state.value.prefs, viewModel.groupFolderLook(group.id)
        )
        // Its apps, and the drawer folders inside it (#229) as folder tiles.
        val held = HashMap<String, DrawerGroup>()
        val items = viewModel.drawerFolderTiles(group, members, held)
        // Made as an item is held, as the locks may have changed since.
        var heldDrag: () -> com.jwlei.nebula.ui.DrawerFolderDrag? = { null }
        var popup: android.widget.PopupWindow? = null
        // An app's menu open over the card, if any: it closes with the card.
        var memberMenu: NebulaPopupMenu? = null
        // The group's name as of now: a rename typed into the title is saved
        // as the popup closes, which Edit does before opening the checklist.
        var groupName = group.name
        val adapter = FolderMemberAdapter(
            appCatalog = viewModel.appCatalog(),
            showLabels = prefs.folders.folderLabels,
            labelPrefs = prefs,
            iconScale = com.jwlei.nebula.ui.FolderLooks.iconScale(prefs),
            onClick = { item ->
                // A folder inside opens in this card's place; Back then
                // returns to this one.
                val child = held[item.id]
                val through = outer + OuterFolder.of(group.id, popup)
                if (child != null || prefs.folders.folderCloseOnLaunch) popup?.dismissForAction()
                child?.let { showDrawerFolderPopup(anchor, it, viewModel.drawerFolderApps(it), through) }
                item.toLaunchableApp()?.let { launchApp(it) }
            },
            // As in a home folder, a drag reorders inside the card. Nebula:
            // past its edge it goes on over the drawer (DrawerFolderDrag). The
            // card is its own window, so the gesture's touches come in
            // through its interceptor (below), not dispatchTouchEvent.
            onLongPress = { memberView, item ->
                // A folder inside: the drawer folder's menu, and a drag of
                // it to the home screen.
                held[item.id]?.let { child ->
                    val apps = viewModel.drawerFolderApps(child)
                    val payload = DragPayload.DrawerFolder(child, apps)
                    val draggable = viewModel.drawerFolderHasContent(child)
                    drag.arm(memberView, payload, window = popup, draggable = draggable) {
                        showDrawerFolderMenu(memberView, child, apps, source = popup).also { memberMenu = it }
                    }
                }
                item.toLaunchableApp()?.let { app ->
                    drag.arm(memberView, DragPayload.DrawerApp(app), window = popup) {
                        showDrawerItemMenu(memberView, app, source = popup).also { memberMenu = it }
                    }
                }
                heldDrag()?.let(drag::armWindowDrag)
            }
        )
        adapter.labelAt = com.jwlei.nebula.ui.FolderLabelAt.of(prefs)
        adapter.onFolderTouched = { item, down ->
            folderPopup.onFolderTouched(held[item.id]?.members?.size ?: 0, down)
        }
        // A folder inside has the drawer folder's own menu, not an app's.
        adapter.actions = { _, item -> drawerFolderMemberActions(item, held, popup) }
        adapter.decorateIcon = { icon, member ->
            itemIcons.withBadge(icon, member)
        }
        adapter.shortcutIcon = { member, onLate ->
            com.jwlei.nebula.ui.ItemIcons.ShortcutLook(
                held[member.id]?.let { child ->
                    itemIcons.drawerFolderIcon(child, viewModel.drawerFolderApps(child), nested = false, onLate)
                }
            )
        }
        folderPopup.spacing = FolderSpacing.of(prefs)
        val look = com.jwlei.nebula.ui.FolderLooks.opening(prefs, viewModel.groupFolderLook(group.id))
        // Folder settings' Centered, for this show only: the folder keeps its own.
        folderPopup.look = placedLook(look, prefs, anchor)
        folderPopup.arrow = com.jwlei.nebula.data.DrawerExtras.of(prefs).folderArrow
        folderPopup.pageDots = com.jwlei.nebula.ui.FolderPageDots.Look.of(this, prefs)
        folderPopup.scrollHint = com.jwlei.nebula.ui.FolderScrollHint.of(prefs)
        folderPopup.largeTitle = com.jwlei.nebula.data.DrawerExtras.of(prefs).folderLargeTitle
        folderPopup.motion = com.jwlei.nebula.ui.FolderMotion.of(
            prefs, inside = outer.isNotEmpty(), itemIcons.inFolderIcon(viewModel.groupFolderLook(group.id))
        )
        val styled = com.jwlei.nebula.ui.theme.Styles.resolve(this, prefs)
            .of(com.jwlei.nebula.ui.theme.SurfaceId.FOLDER)
        folderPopup.onBack = FolderBack.action(
            outer,
            { FolderBack.drawerFolder(viewModel.drawerFolderGroups(), it, viewModel::drawerFolderHasContent) }
        ) { back ->
            folderPopup.place = back.place
            val from = FolderBack.anchor(anchor, outer.first().id, binding.workspacePager)
            showDrawerFolderPopup(from, back.folder, viewModel.drawerFolderApps(back.folder), back.outer)
        }
        popup = folderPopup.show(
            anchor = anchor,
            title = group.name,
            members = items,
            adapter = adapter,
            columnsOverride = prefs.folders.folderColumns,
            mode = look.mode(prefs.folders.folderMode),
            scroll = prefs.folders.folderScroll,
            surfaceColor = styled.surface,
            textColor = styled.text,
            cornerRadiiDp = styled.cornerRadiiDp,
            outline = styled.outline,
            showTitle = prefs.folders.folderShowName,
            showCount = prefs.folders.folderShowCount,
            shadow = prefs.folders.folderShadow,
            glass = com.jwlei.nebula.data.GlassPrefs.folder(prefs),
            blurPercent = com.jwlei.nebula.data.GlassPrefs.folderBlur(prefs),
            behindDim = com.jwlei.nebula.ui.FolderBehind.dimOf(
                prefs, look.mode(prefs.folders.folderMode), folderOver()
            ),
            behindBlur = com.jwlei.nebula.ui.FolderBehind.blurOf(prefs, folderOver()),
            animate = Animations.enabled(prefs),
            speed = Animations.factor(prefs),
            onRename = { newName -> groupName = viewModel.renameGroup(group, newName) },
            onMenu = {
                // The group editor rewrites the members pref; the drawer
                // rebuilds from the emission, so close the stale popup.
                popup?.dismissForAction(animate = false)
                // Titled with the name it has now: a rename in the title may
                // not be stored yet.
                showDrawerGroupChecklist(group, groupName)
            },
            onDismiss = {
                // A menu a shortcut is being dragged out of carries the rest
                // of that gesture, and closes with its drop.
                memberMenu?.takeUnless { drag.ownsGestureIn(it.window) }?.dismiss()
                memberMenu = null
                // Closed under a held app or its drag (a home press, Back, a
                // rotation): the rest of that gesture would only ever have
                // come through this card, so it ends here.
                drag.onWindowDismissed(popup)
                activeFolderPopup = null
                activeFolderAdapter = null
                // The drawer sheet is usually still open underneath; only
                // release the wallpaper zoom when it isn't.
                if (!drawer.isExpanded) animateWallpaperZoom(0f)
            }
        )
        // Every touch on the card goes through the item gesture first: an
        // app held there, the drag it becomes, and the press that closes its
        // menu once modal (without also launching the app it lands on).
        popup?.let { window -> window.setTouchInterceptor { _, ev -> drag.routeGesture(ev, window) } }
        heldDrag = drawerFolderDrag(popup, adapter, group, look.fillsScreen)
        activeFolderPopup = popup
        activeFolderAdapter = adapter
        noteDrawerFolder(popup)
        followDrawerFolder(popup, adapter, group.id, held)
    }

    // Nebula: the card follows its folder while it is up (FolderCardFollow):
    // the group as stored now, with its apps less any hidden or uninstalled
    // since.
    private fun followDrawerFolder(
        popup: android.widget.PopupWindow?,
        adapter: FolderMemberAdapter,
        groupId: String,
        held: MutableMap<String, DrawerGroup>
    ) {
        val window = popup ?: return
        com.jwlei.nebula.ui.FolderCardFollower(window, adapter) { drag.ownsGestureIn(window) }
            .follow(lifecycleScope, viewModel.state) {
                viewModel.drawerGroups()
                    .firstOrNull { it.id == groupId }
                    ?.takeIf { it.type == com.jwlei.nebula.data.DrawerGroupType.FOLDER }
                    ?.let { now -> viewModel.drawerFolderTiles(now, viewModel.drawerFolderApps(now), held) }
            }
    }

    // Nebula: what a drag of an item held in the card does (DrawerFolderDrag):
    // over the drawer, its plate is the way home. None for a full-screen card
    // over the home screen: it has no edge, so a drag there is the home screen's.
    private fun drawerFolderDrag(
        popup: android.widget.PopupWindow?,
        adapter: FolderMemberAdapter,
        group: DrawerGroup,
        wholeScreen: Boolean
    ): () -> com.jwlei.nebula.ui.DrawerFolderDrag? {
        val card = popup as? com.jwlei.nebula.ui.FolderWindow
        val content = card?.contentView as? ViewGroup ?: return { null }
        val layer by lazy { com.jwlei.nebula.ui.reorderLayerOver(content) }
        return {
            val overDrawer = drawer.isExpanded && !(::search.isInitialized && search.isOpen)
            if (wholeScreen && !overDrawer) {
                null
            } else {
                val prefs = viewModel.state.value.prefs
                val ordered = com.jwlei.nebula.data.DrawerExtras.of(prefs).dragOrderInFolders && !wholeScreen
                val place = FolderReorderDrag.Place.inCard(content, arranges = ordered && !drawerLocked, layer)
                val inside = FolderReorderDrag(
                    place, adapter, { viewModel.state.value.prefs }, leavesWindow = true
                ) { order -> viewModel.reorderDrawerFolder(group.id, order) }
                val askDrawer = { refuseDrawerMove() }
                val home = if (overDrawer) drawer.homeMark() else null
                com.jwlei.nebula.ui.DrawerFolderDrag(
                    inside,
                    com.jwlei.nebula.ui.DrawerFolderDrag.Out(
                        home, card, wholeScreen,
                        homeLocked = prefs.home.desktopLocked,
                        onRefused = askDrawer.takeIf { ordered && drawerLocked },
                        list = home?.let { drawer.folderExit(group, it) { card.dismissForAction(animate = false) } }
                    )
                )
            }
        }
    }

    // Once the drag has ended, which closes the menus.
    private fun refuseDrawerMove() {
        binding.root.post { com.jwlei.nebula.ui.DrawerLock.refused(this, viewModel) }
    }

    // Full screen over the desktop, the search window keeps it faded as the
    // drawer does; the feed hides it already when search opens there.
    private fun holdHomeUnderSearch(fullScreen: Boolean) {
        if (fullScreen && !(::feed.isInitialized && feed.isOpen)) drawer.holdHomeForSearch(true)
        // Nebula: and out of a screen reader's reach, whichever way search shows.
        com.jwlei.nebula.ui.HomeBehindSearch.hide(binding, true)
    }

    // A drawer tab held, or tapped while it shows, its rows in the order an
    // icon's and a drawer folder's menu have theirs (#241): Add to, what is in
    // it, Tab settings, what hides or locks, then the drawer's own rows. Tab
    // settings is its page in Settings > Drawer groups; the All tab has its hidden
    // apps, shown in its list for a moment (Show hidden apps) or picked (Hide
    // apps). Handed back so a drag of the tab can close it.
    private fun showDrawerTabMenu(anchor: View, group: DrawerGroup?): NebulaPopupMenu {
        drawer.hideKeyboardForMenu()
        val menu = newItemPopup()
        menu.addFold(getString(R.string.add_to), R.drawable.ic_menu_add) {
            if (group != null) addGroupToHomeRow(this, group, viewModel.appsInGroup(group))
            addDrawerPlaceRows(this, anchor, group)
        }
        addTabArrangeRows(menu, group)
        menu.addRow(getString(R.string.drawer_tab_settings), R.drawable.ic_menu_settings) {
            openDrawerGroupSettings(group?.id ?: com.jwlei.nebula.data.AllTab.ID)
        }
        if (group == null) addHiddenAppsRows(menu)
        // Nebula: not while there are none, nor with Make private left out
        // of the drawer's menu.
        if (PopupExtraRow.LOCK in drawerExtras() && viewModel.state.value.prefs.privacy.lockedApps.isNotEmpty()) {
            addLockedAppsRow(menu, anchor)
        }
        com.jwlei.nebula.ui.DrawerLock.addRow(menu, this, viewModel)
        menu.addRow(getString(R.string.drawer_tabs_folders), R.drawable.ic_menu_drawer_groups) {
            openDrawerGroupSettings(null)
        }
        // Tracked as the item menus are, so back and home close it.
        drag.activeItemPopup = menu
        menu.show(anchor)
        return menu
    }

    // Nebula: a tab's rows that put something new in the drawer, New folder
    // last as in an app's Add to.
    private fun addDrawerPlaceRows(fold: NebulaPopupMenu.Fold, anchor: View, group: DrawerGroup?) {
        if (com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock.enabled) {
            val full = getString(R.string.drawer_dock_add_more)
            val add = onOpenDrawer { showDrawerDockAddMenu(anchor) }
            fold.add(getString(R.string.add_to_dock_short), R.drawable.ic_menu_add, add, full)
        }
        if (group == null && viewModel.allHidesFolders()) return
        fold.add(getString(R.string.new_folder_group), R.drawable.ic_menu_new_folder, action = onOpenDrawer {
            newFolder.inDrawer(group)
        })
    }

    // Nebula: which apps a tab has and, for one arranged by drag, their order
    // put back (asked before it goes), as a home folder's Select apps and Sort.
    private fun addTabArrangeRows(menu: NebulaPopupMenu, group: DrawerGroup?) {
        if (group != null) {
            menu.addRow(getString(R.string.select_apps), R.drawable.ic_menu_select_apps, action = onOpenDrawer {
                showDrawerGroupChecklist(group)
            })
        }
        if (viewModel.hasDrawerOrder(group?.id)) {
            menu.addRow(getString(R.string.reset_order), R.drawable.ic_menu_sort, action = onOpenDrawer {
                com.jwlei.nebula.ui.ResetOrderConfirm.show(this) { viewModel.resetDrawerOrder(group?.id) }
            })
        }
    }

    // The first says what it will do: shown, the hidden apps go back out of
    // sight. Nebula: left out while there are none, as the list would be empty.
    private fun addHiddenAppsRows(menu: NebulaPopupMenu) {
        if (drawer.hiddenAppsShown) {
            menu.addRow(getString(R.string.hide_hidden_apps), R.drawable.ic_menu_hide) { drawer.toggleHiddenApps() }
        } else if (drawer.hasHiddenApps) {
            menu.addRow(getString(R.string.show_hidden_apps), R.drawable.ic_menu_show) { drawer.toggleHiddenApps() }
        }
        menu.addRow(getString(R.string.hide_apps), R.drawable.ic_menu_hide) { showHiddenAppsChecklist() }
    }

    // Nebula: an app on the New tab taken off it, without a place of its own.
    private fun addRemoveFromNewRow(menu: NebulaPopupMenu, app: LaunchableApp) {
        if (!drawer.newTabShown || app !in viewModel.newApps()) return
        menu.addRow(getString(R.string.new_apps_remove), R.drawable.ic_menu_remove_item, MenuPlace.CONTEXT) {
            drawer.tabMove.clearNew(listOf(app), getString(R.string.new_apps_removed))
        }
    }

    // Nebula: the drawer's New tab, held (NewApps).
    private fun showNewTabMenu(anchor: View) {
        drawer.hideKeyboardForMenu()
        val menu = newItemPopup()
        menu.addRow(getString(R.string.new_apps_clear), R.drawable.ic_menu_remove_item, MenuPlace.REMOVE) {
            drawer.tabMove.clearNew(viewModel.newApps(), getString(R.string.new_apps_cleared))
        }
        menu.addRow(getString(R.string.new_apps_to), R.drawable.ic_menu_add) {
            com.jwlei.nebula.ui.NewAppsPick.show(this, viewModel)
        }
        menu.addRow(getString(R.string.drawer_tabs_folders), R.drawable.ic_menu_drawer_groups) {
            openDrawerGroupSettings(null)
        }
        drag.activeItemPopup = menu
        menu.show(anchor)
    }

    // Nebula: a drawer dock's shortcuts and widgets (DrawerController.DockItems).
    private fun drawerDockItems() = object : DrawerController.DockItems {
        override fun shortcutIcon(serial: Long, packageName: String, shortcutId: String) =
            viewModel.appCatalog().let { catalog ->
                catalog.shortcutsFor(packageName, serial).firstOrNull { it.id == shortcutId }
                    ?.let { catalog.shortcutIcon(it) }
                    ?: installedApp(packageName, serial)?.let(catalog::iconFor)
            }

        override fun openShortcut(view: View, serial: Long, packageName: String, shortcutId: String) =
            launchShortcut(packageName, shortcutId, serial, view)

        override fun widgetView(appWidgetId: Int): View? = widgets.drawerDockWidget(appWidgetId)

        override fun entryMenu(view: View, key: String) {
            showEntryMenu(view, key).makeModal()
        }

        override fun entryHeld(view: View, key: String) {
            val along = drawer.reorderDrag(view)
            val held = DragPayload.ExistingItem(com.jwlei.nebula.data.DockGesture.itemId(key))
            drag.arm(view, held, draggable = along != null) { showEntryMenu(view, key) }
            along?.let(drag::armInPlaceDrag)
        }

        // A widget's order among the ones it shares cells with, and the
        // entry off the dock.
        private fun showEntryMenu(view: View, key: String): NebulaPopupMenu {
            val menu = newItemPopup()
            if (DrawerDock.widgetOf(key) != null) addDockOrderRows(menu, key)
            menu.addRow(getString(R.string.drawer_dock_remove), R.drawable.ic_menu_remove_item, action = onOpenDrawer {
                takeOff(key)
            })
            // Its rows are all under the drawer's lock, whatever the home screen's is.
            if (!menu.hasRows) {
                refusedDrawer { takeOff(key) }
                return menu
            }
            drag.activeItemPopup = menu
            menu.show(view, menuTouchX)
            return menu
        }

        private fun addDockOrderRows(menu: NebulaPopupMenu, key: String) {
            val tab = drawer.dockTab
            val order = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock.stacking(tab, key)
            if (order.above) {
                menu.addRow(getString(R.string.bring_to_front), R.drawable.ic_menu_to_front, action = onOpenDrawer {
                    viewModel.editDrawerDock { restacked(tab, key, toFront = true) }
                })
            }
            if (order.below) {
                menu.addRow(getString(R.string.send_to_back), R.drawable.ic_menu_to_back, action = onOpenDrawer {
                    viewModel.editDrawerDock { restacked(tab, key, toFront = false) }
                })
            }
        }

        override fun takeOff(key: String) {
            val extras = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs)
            val tab = drawer.dockTab
            val dock = extras.dock.withRemoved(tab, key)
            viewModel.editDrawerDock { withRemoved(tab, key) }
            // Its id is kept while another tab's dock, or the shared one, has it.
            val widget = DrawerDock.widgetOf(key)?.takeIf { it !in dock.widgetIds() }
            offerDrawerDockUndo(extras.dock, widget)
        }

        override fun addMenu(view: View) = showDrawerDockAddMenu(view)

        override fun openMenu(anchor: View, rows: (NebulaPopupMenu) -> Unit): NebulaPopupMenu {
            drag.activeItemPopup?.dismiss()
            val menu = newItemPopup(tiles = false)
            rows(menu)
            drag.activeItemPopup = menu
            menu.show(anchor)
            // Opened by a tap: there is no finger to wait for.
            menu.makeModal()
            return menu
        }

        // No home swipe or drawer pull to take the directions from here:
        // the cell holds the finger as a folder's tile does (inFolder).
        override fun bindGestures(
            view: View,
            key: String,
            userSerial: Long,
            openFolder: (() -> Unit)?,
            opensOnSwipe: Boolean
        ) {
            val dock = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock
            attachIconSwipe(
                view, dock.gestureItem(key, userSerial, opens = opensOnSwipe),
                openFolder = openFolder?.let { open -> { _ -> open() } }, inFolder = {}
            )
            // A screen reader's tap opens the first app, as a touch does: the
            // folder itself is its Open folder action, as a home folder's is.
            val open = openFolder?.takeIf { opensOnSwipe }
            ViewCompat.replaceAccessibilityAction(
                view,
                AccessibilityNodeInfoCompat.AccessibilityActionCompat(R.id.a11y_open_folder, null),
                open?.let { getString(R.string.open_folder) },
                open?.let { { _, _ -> it(); true } }
            )
        }
    }

    // Nebula: an entry taken off the drawer dock, with the Undo bar a home
    // item has (removeItemWithUndo): Undo puts the dock back as it was,
    // before. A widget's id goes back to the system only once the bar is gone
    // without it, or at once with Undo turned off.
    private fun offerDrawerDockUndo(before: com.jwlei.nebula.data.DrawerDock, appWidgetId: Int? = null) {
        val forget = { appWidgetId?.let { widgets.removeDrawerDockWidget(it) } ?: Unit }
        if (!com.jwlei.nebula.ui.UndoBar.afterRemove(viewModel.state.value.prefs)) return forget()
        drawer.undo.offer(getString(R.string.item_removed), onGone = forget) {
            viewModel.editDrawerDock { before }
        }
    }

    // Nebula: what can go on the drawer dock besides an app or folder from
    // its menu: a shortcut (the app picker's), or a widget one row tall.
    private fun showDrawerDockAddMenu(anchor: View) {
        if (refusedDrawer { showDrawerDockAddMenu(anchor) }) return
        val tab = drawer.dockTab
        val columns = drawer.dockColumns()
        val menu = newItemPopup()
        menu.addRow(getString(R.string.drawer_dock_add_app), R.drawable.ic_menu_add) {
            val title = getString(R.string.drawer_dock_add_app)
            com.jwlei.nebula.ui.ActionPickerSheet.showApps(this, viewModel, title) {
                addToDrawerDock(tab, columns, it)
            }
        }
        menu.addRow(getString(R.string.drawer_dock_add_widget), R.drawable.ic_menu_widgets) {
            widgets.pickDrawerDockWidget(tab, columns)
        }
        drag.activeItemPopup = menu
        menu.show(anchor, menuTouchX)
        menu.makeModal()
    }

    private fun addToDrawerDock(tab: String?, columns: Int, pick: com.jwlei.nebula.ui.ActionPick) {
        if (viewModel.addPickToDrawerDock(this, tab, columns, pick)) return
        PillToast.makeText(this, R.string.drawer_dock_full, Toast.LENGTH_SHORT).show()
    }

    // Nebula: the Private apps (AppLock), in every tab's menu and the drawer
    // search bar's: the All tab can be off, and the whole tab bar too.
    private fun addLockedAppsRow(menu: NebulaPopupMenu, anchor: View) =
        menu.addRow(getString(R.string.locked_apps), R.drawable.ic_menu_lock) { openLockedApps(anchor) }

    // Settings > Drawer groups, on the group's own page (by its id), or the list.
    private fun openDrawerGroupSettings(group: String?) {
        startActivity(
            Intent(this, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_DRAWER_GROUP, group.orEmpty())
        )
    }

    // Settings' Hidden apps picker, from the All tab's menu. Private apps
    // are kept out, as from every list (AppLock).
    private fun showHiddenAppsChecklist() {
        val apps = viewModel.appsForPicking()
        val checked = apps.map { viewModel.isAppHidden(it) }.toBooleanArray()
        val checklist = com.jwlei.nebula.ui.AppChecklist(
            com.jwlei.nebula.ui.PickerLook.of(this, viewModel.state.value.prefs),
            apps, checked.copyOf(), viewModel.appCatalog()::iconFor, LaunchableApp::label
        )
        checklist.show(getString(R.string.hidden_apps)) { ticks ->
            apps.indices.filter { ticks[it] != checked[it] }.forEach { viewModel.setAppHidden(apps[it], ticks[it]) }
        }
    }

    private fun showDrawerGroupChecklist(group: DrawerGroup, name: String? = null) {
        if (refusedDrawer { showDrawerGroupChecklist(group, name) }) return
        // A folder on the personal list offers no work apps while they have
        // their own tab.
        val personalOnly = group.type == com.jwlei.nebula.data.DrawerGroupType.FOLDER && viewModel.workTabActive()
        val apps = if (personalOnly) viewModel.personalApps() else viewModel.visibleApps()
        com.jwlei.nebula.ui.GroupChecklist(this, viewModel, itemIcons).show(group, apps, name)
    }

    private fun shortcutsFor(packageName: String, userSerial: Long): List<ShortcutInfo> {
        val launcherApps = getSystemService(LauncherApps::class.java) ?: return emptyList()
        val user = viewModel.appCatalog().userForSerial(userSerial) ?: Process.myUserHandle()
        val query = LauncherApps.ShortcutQuery()
            .setPackage(packageName)
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )

        return runCatching {
            launcherApps.getShortcuts(query, user) ?: emptyList()
        }.getOrElse { emptyList() }
    }

    private val desktopLocked: Boolean
        get() = viewModel.state.value.prefs.home.desktopLocked

    private val drawerLocked: Boolean
        get() = com.jwlei.nebula.ui.DrawerLock.on(viewModel.state.value.prefs)

    // ---- LiveDragController.Host: what the drag engine asks of the activity
    // beyond the functions above that it shares with the rest of the screen.

    override val drawerExpanded: Boolean
        get() = ::drawer.isInitialized && drawer.isExpanded

    // The dock's top on screen, which a folder card opened over the home
    // screen stays above: none with the dock hidden or the drawer over it.
    private fun dockTopOnScreen(): Int? {
        val dock = binding.dockBar
        if (!dock.isShown || dock.height == 0 || drawerExpanded) return null
        return IntArray(2).also(dock::getLocationOnScreen)[1]
    }

    override fun onGestureDown(ev: MotionEvent) {
        menuTouchX = ev.x
    }

    override fun onItemHeld() = gestureDetector.suppressSwipe(up = true, down = true, sideways = true)

    // Release the hierarchy under a drag that has just begun: the anchor
    // drops its press, the pager or list under it never reads the movement
    // as a scroll, and the gesture detector, which saw the same down, lets
    // go too.
    override fun cancelTouchesBelow(cancel: MotionEvent) {
        super.dispatchTouchEvent(cancel)
        gestureDetector.onTouchEvent(cancel)
    }

    override fun exitEditMode() {
        if (::editMode.isInitialized && editMode.isOpen) editMode.exit()
    }

    override fun dockIconTopInsetPx(): Int = dp(DOCK_SLOT_PADDING_V_DP + DOCK_ITEM_PADDING_V_DP)

    override fun desktopIconBasePx(): Int = dp(ICON_BASE_DP)

    override fun isSettling(itemId: String): Boolean = drag.isSettling(itemId)

    // False when the drop can't be taken: the picture then flies back.
    override fun canMergeIntoDock(payload: DragPayload, rank: Int): Boolean =
        dockMergeItem(payload, preview = true)?.let { moving ->
            val state = viewModel.state.value
            // Nebula: not with an icon under a widget.
            val grid = com.jwlei.nebula.data.DockSpans.Grid.of(state.prefs)
            val top = com.jwlei.nebula.data.DockLayers.topAt(state.model, rank, moving.id, grid)
            com.jwlei.nebula.data.DockFolders.target(state.model, moving, rank)?.takeIf { it.id == top?.id }
        } != null

    // The item a dock merge drops: the dragged one, or a new one for an app
    // or shortcut from the drawer. preview: only asking, so a shortcut isn't
    // pinned yet.
    private fun dockMergeItem(payload: DragPayload, preview: Boolean): LauncherItem? = when (payload) {
        is DragPayload.ExistingItem -> viewModel.state.value.model.items.firstOrNull { it.id == payload.itemId }
        is DragPayload.DrawerApp -> LauncherItem(
            id = java.util.UUID.randomUUID().toString(),
            itemType = ItemType.APP,
            container = ContainerType.DOCK,
            label = payload.app.label,
            packageName = payload.app.packageName,
            className = payload.app.className,
            userSerial = payload.app.userSerial
        )
        is DragPayload.DrawerShortcut -> {
            val shortcut = if (preview) null else shortcutItem(payload)
            LauncherItem(
                id = java.util.UUID.randomUUID().toString(),
                itemType = ItemType.SHORTCUT,
                container = ContainerType.DOCK,
                label = payload.label,
                packageName = shortcut?.owner?.packageName ?: payload.packageName,
                className = shortcut?.owner?.className,
                shortcutId = payload.shortcutId,
                userSerial = shortcut?.owner?.userSerial ?: payload.userSerial,
                iconBase64 = shortcut?.iconBase64
            )
        }
        else -> null
    }

    // Nebula: what a widget drop on the dock asks and does (DockWidgetDrops).
    private val dockWidgetDrops by lazy {
        com.jwlei.nebula.ui.DockWidgetDrops(this, viewModel) { info, target -> widgets.bind(info, target) }
    }

    override fun docks(payload: DragPayload): Boolean = dockWidgetDrops.takes(payload)

    // Nebula: the open padlocks, on the home screen's pages and in the drawer
    // (OpenPadlock). Both put their lock on at once, as its button in Settings does.
    private val homePadlock by lazy {
        com.jwlei.nebula.ui.OpenPadlock(binding.homePadlock.root, ::motion) {
            DesktopLock.setByHand(viewModel, locked = true)
        }
    }
    private val drawerPadlock by lazy {
        com.jwlei.nebula.ui.OpenPadlock(binding.drawerPadlock.root, ::motion) {
            DrawerLock.setByHand(viewModel, locked = true)
        }
    }

    private fun motion(): Float = Animations.factor(viewModel.state.value.prefs)

    private fun showOpenPadlocks() {
        if (!::binding.isInitialized) return
        val prefs = viewModel.state.value.prefs
        val editing = ::editMode.isInitialized && editMode.isOpen
        homePadlock.show(DesktopLock.isOpenForNow(prefs) && !editing, statusBarRoom())
        drawerPadlock.show(DrawerLock.isOpenForNow(prefs))
    }

    private fun statusBarRoom(): Int = androidx.core.view.ViewCompat.getRootWindowInsets(binding.root)
        ?.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())?.top ?: 0

    // Nebula: what holds the foldable dock expanded (DockFold.Hold): a drag
    // over it, and the menu of an item in it, which is any menu that comes
    // up while it is expanded, a press anywhere else having folded it.
    override fun onDragOverDock(over: Boolean?) =
        if (over == null) dockFoldHover.onDragEnded() else dockFoldHover.onDrag(over)

    override fun onItemMenu(up: Boolean) =
        dockFold.hold(com.jwlei.nebula.ui.DockFold.Hold.ITEM_MENU, up && dockFold.expanded)

    override fun dockWidgetCells(payload: DragPayload, rank: Int): List<Int> = dockWidgetDrops.cells(payload, rank)

    // Nebula: a docked widget's resize frame (DockResize), as a page
    // widget's: opened from its menu's Resize, down at a press elsewhere.
    private val dockResize by lazy {
        com.jwlei.nebula.ui.DockResize(binding.dockBar, viewModel) { holds ->
            dockFold.hold(com.jwlei.nebula.ui.DockFold.Hold.RESIZE, holds)
        }
    }

    // Nebula: where an icon dropped on a dock slot goes: there, or off a
    // docked widget's cells onto a free slot of that page where it may not
    // lie over it (DockSpans.landing).
    // Null, with a word why, when that page has none.
    private fun dockLanding(payload: DragPayload, rank: Int): Int? {
        val state = viewModel.state.value
        val moving = (payload as? DragPayload.ExistingItem)?.itemId
        val grid = com.jwlei.nebula.data.DockSpans.Grid.of(state.prefs)
        return com.jwlei.nebula.data.DockSpans.landing(state.model, rank, moving, grid)
            ?: null.also { PillToast.makeText(this, R.string.no_room_in_dock, Toast.LENGTH_SHORT).show() }
    }

    override fun handleDropToDock(payload: DragPayload, rank: Int, merge: Boolean): Boolean {
        if (desktopLocked) return false
        if (merge && canMergeIntoDock(payload, rank)) {
            dockMergeItem(payload, preview = false)?.let { viewModel.mergeIntoDock(it, rank) }
            return true
        }
        // Nebula: a widget takes cells of its own, and an icon none of them
        // unless it may lie over it: `at` is the slot it lands in.
        dockWidgetDrops.drop(payload, rank)?.let { return it }
        val at = dockLanding(payload, rank) ?: return false
        val liesOver = viewModel.state.value.prefs.home.overlapWhenPlacing
        val moving = (payload as? DragPayload.ExistingItem)?.itemId
        val onAnother = at != rank ||
            com.jwlei.nebula.data.DockFolders.slotIcon(viewModel.state.value.model, at, moving) != null
        when (payload) {
            is DragPayload.ExistingItem -> {
                // A folder's app on a docked folder, its own included, can't
                // trade places with it - a folder goes into no folder - and
                // the move leaves both where they are.
                val model = viewModel.state.value.model
                if (!liesOver && LauncherRepository.movedToDock(model, payload.itemId, at) === model) return false
                viewModel.moveItemToDock(payload.itemId, at)
            }
            is DragPayload.DrawerApp, is DragPayload.DrawerShortcut, is DragPayload.DrawerFolder -> {
                // A drawer folder with none of its apps showing, nor any
                // inside its folders, has nothing to put there.
                if (payload is DragPayload.DrawerFolder && !viewModel.drawerFolderHasContent(payload.group)) {
                    return false
                }
                val page = workspaceAdapter.realPage(binding.workspacePager.currentItem)
                // A new item onto an occupied slot sends that icon to the
                // home screen, which needs a free cell somewhere.
                val model = viewModel.state.value.model
                val occupied = !liesOver && com.jwlei.nebula.data.DockFolders.slotIcon(model, at, null) != null
                if (occupied && (0 until model.pageCount).none { viewModel.firstFreeWorkspaceCell(it) != null }) {
                    PillToast.makeText(this, R.string.no_room_anywhere, Toast.LENGTH_SHORT).show()
                    return false
                }
                when (payload) {
                    is DragPayload.DrawerApp -> viewModel.addAppToDock(payload.app, at, page)
                    is DragPayload.DrawerShortcut -> {
                        val item = shortcutItem(payload)
                        viewModel.addShortcutToDock(
                            item.owner, payload.shortcutId, payload.label, item.iconBase64, at, page
                        )
                    }
                    is DragPayload.DrawerFolder -> viewModel.addFolderToDock(payload.group, payload.apps, at, page)
                    else -> Unit
                }
            }
            // The add sheet's shortcut rows don't dock. Nebula: a widget has
            // gone its own way by now (dockWidgetDrops).
            is DragPayload.NewWidget, is DragPayload.NewShortcut -> return false
        }
        if (onAnother) com.jwlei.nebula.ui.OverlapHint.tell(this, viewModel)
        return true
    }

    override fun state(): LauncherUiState = viewModel.state.value

    // A home or dock item's icon with its badge. An app's icon, or a
    // folder's member, still to be rendered is left out (an app's draws
    // nothing yet), rendered on the icon thread, and `onLate` runs on the
    // main thread once it is in. A bind used to render it right there.
    private fun itemIcon(item: LauncherItem, onLate: () -> Unit): android.graphics.drawable.Drawable? {
        val app = item.toLaunchableApp()
        val shown = lastItemIcons[item.id]
        val fresh = when (item.itemType) {
            ItemType.FOLDER -> itemIcons.folderPreviewDrawable(item, onLate, pendingAsNull = shown != null)
            ItemType.WIDGET -> getDrawable(R.drawable.ic_widget)
            ItemType.APP -> if (app == null) getDrawable(R.drawable.ic_nebula_app) else appItemIcon(item, app, onLate)
            ItemType.SHORTCUT -> when (val look = itemIcons.shortcutLook(item, onLate)) {
                null -> null
                else -> look.icon ?: app?.let { appItemIcon(item, it, onLate) } ?: getDrawable(R.drawable.ic_nebula_app)
            }
        }
        // While a late icon renders, the item keeps the picture it last
        // showed: a page built again blanked its icons until they came
        // back, which read as the home screen reloading (#292).
        return badgedItemIcon(item, fresh?.also { lastItemIcons[item.id] = it } ?: shown)
    }

    private fun badgedItemIcon(
        item: LauncherItem,
        icon: android.graphics.drawable.Drawable?
    ): android.graphics.drawable.Drawable? =
        if (item.itemType == ItemType.FOLDER) {
            icon?.let { itemIcons.withFolderBadge(it, item) }
        } else {
            itemIcons.withBadge(icon, item)
        }

    // Each home and dock item's last icon (before its badge), by item id.
    private val lastItemIcons = HashMap<String, android.graphics.drawable.Drawable>()

    // An item view's icon drawn again where it is (a badge moved).
    private fun redrawItemView(view: View, item: LauncherItem) {
        if (item.itemType == ItemType.WIDGET) return
        runCatching { ItemIconBinding.bind(view) }.getOrNull()?.let { redrawItemIcon(it, item) }
    }

    // Nebula: the dock has views for the page it shows alone (renderDock); an
    // item on another page is drawn as that page is turned to.
    private fun onShownDockPage(item: LauncherItem): Boolean {
        val perPage = com.jwlei.nebula.data.DockRows.perPage(viewModel.state.value.prefs)
        return item.rank / perPage.coerceAtLeast(1) == dockPage
    }

    // The dock's views for these items redrawn in place; false when one of
    // them isn't found, for the caller to build the dock again.
    private fun redrawDockItems(items: List<LauncherItem>): Boolean {
        val wanted = items.associateBy { it.id }
        val found = HashSet<String>()
        fun walk(view: View) {
            wanted[view.getTag(R.id.tag_item_id)]?.let {
                redrawItemView(view, it)
                found += it.id
                return
            }
            if (view is ViewGroup) for (index in 0 until view.childCount) walk(view.getChildAt(index))
        }
        walk(binding.dockBar)
        return found.size == wanted.size
    }

    // A placed app's icon from the cache (its Large copy for a Large icon),
    // or null with the render queued.
    private fun appItemIcon(
        item: LauncherItem,
        app: LaunchableApp,
        onLate: () -> Unit
    ): android.graphics.drawable.Drawable? {
        val catalog = viewModel.appCatalog()
        val large = item.isLargeIcon
        return catalog.cachedIcon(app, item.appEdit, large) ?: run {
            com.jwlei.nebula.data.IconThread.renderAll(
                listOf { catalog.iconFor(app, item.appEdit, large) }, onLate
            )
            null
        }
    }

    // A late icon is in: drawn on the view, if it still shows this item.
    // Nebula: a setting changed meanwhile empties the icon cache (from either
    // activity's view model), so a missing icon is asked for again, a few
    // times at most, the view keeping what it shows. Given up on, an icon on a
    // page not shown before stayed an empty cell until the page was rebuilt.
    private fun redrawItemIcon(binding: ItemIconBinding, item: LauncherItem, retries: Int = LATE_ICON_RETRIES) {
        if (binding.root.getTag(R.id.tag_item_id) != item.id) return
        itemIcon(item) { if (retries > 0) redrawItemIcon(binding, item, retries - 1) }
            ?.let(binding.icon::setImageDrawable)
        // A badge moved: its count is said with the name.
        describeItem(binding, item)
    }

    // What the icon actually is, and its badge's count; the label may be
    // hidden. Nebula: and that its app is paused, which is only drawn.
    private fun describeItem(binding: ItemIconBinding, item: LauncherItem) {
        val name = viewModel.overrideFor(item)?.customLabel ?: item.label
        val paused = viewModel.state.value.pausedApps.isPaused(item.userSerial, item.packageName)
        binding.root.describeIcon(
            resources.withPaused(name, paused), item.itemType == ItemType.FOLDER, binding.icon.drawable
        )
    }

    override fun viewForItem(item: LauncherItem): View {
        if (item.itemType == ItemType.WIDGET) {
            val view = homePieces.viewFor(item) ?: widgets.buildWidgetView(item)
            // Nebula: on the bar itself where it is the piece: a screen
            // reader lands on the bar, not on the frame round it.
            val handle = (view as? com.jwlei.nebula.modes.BarPiece)?.handle ?: view
            itemMoves.attachSized(handle, item.id)
            return view
        }

        val iconBinding = ItemIconBinding.inflate(LayoutInflater.from(this))
        com.jwlei.nebula.ui.PressScale.attachIcon(iconBinding.icon)
        iconBinding.root.marksCells = item.itemType != ItemType.FOLDER
        // Icons not rendered yet draw in once they are, off the main thread.
        iconBinding.icon.setImageDrawable(itemIcon(item) { redrawItemIcon(iconBinding, item) })

        val prefs = viewModel.state.value.prefs
        val override = viewModel.overrideFor(item)
        val inDock = item.container == ContainerType.DOCK
        val labelsOn = if (inDock) prefs.dock.dockLabels else prefs.labels.showLabels
        // An item's own Hide label (a folder's, or an app or shortcut's
        // Edit) hides the text, not its place: on the home screen the label
        // is laid out unseen, so the icon stays level with its row (#630).
        // The dock keeps its own: an app's goes, a folder's stays blank.
        val ownHidden = override?.hideLabel == true
        val hiddenHere = ownHidden || item.hideLabel
        val onPlate = com.jwlei.nebula.ui.TileBackground.shown(item)
        if (inDock) {
            // The dock splits a fixed width dockCount ways, so scaleX/scaleY
            // here drew outside the slot and was clipped by it. Sizing the box
            // instead means the column measures what it draws, and the dock
            // grows to fit rather than shaving the icon's top and bottom off.
            val box = dockIconBoxPx(prefs)
            iconBinding.icon.updateLayoutParams { width = box; height = box }
            // Icons align across the row while labels grow downward, so a
            // wrapped label doesn't push its own icon out of line.
            iconBinding.root.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            iconBinding.root.setPadding(0, dp(DOCK_ITEM_PADDING_V_DP), 0, dp(DOCK_ITEM_PADDING_V_DP))
        } else {
            // Sized, not scaled, for the dock's reason: scaleX/scaleY drew a
            // big icon out past its box, where the item's padding cut it
            // square and the label, drawn after it, covered its bottom. The
            // item now measures what it draws, so the label sits below the
            // icon at any size. The label fills the item, which the page's
            // canvas widens to its cell (WorkspaceCanvas), so it runs the
            // cell's width, whatever the icon's size. One of more cells is
            // sized there too (IconTileLayout).
            val box = desktopIconBoxPx(prefs)
            iconBinding.icon.updateLayoutParams { width = box; height = box }
        }
        val displayLabel = override?.customLabel ?: item.label
        iconBinding.label.text = if (inDock) override?.customLabel ?: item.shownLabel else displayLabel
        LabelStyler.apply(
            iconBinding.label, prefs, onWallpaper = true,
            context = if (inDock) com.jwlei.nebula.ui.LabelContext.DOCK
            else com.jwlei.nebula.ui.LabelContext.DESKTOP
        )
        iconBinding.label.visibility = when {
            !labelsOn -> View.GONE
            inDock -> if (ownHidden) View.GONE else View.VISIBLE
            // Nebula: a tile on its own plate has its icon in the middle of it.
            hiddenHere -> if (onPlate) View.GONE else View.INVISIBLE
            else -> View.VISIBLE
        }
        if (onPlate) {
            com.jwlei.nebula.ui.TileBackground.dress(iconBinding.root, iconBinding.label, prefs, item.tileStyle)
        }
        if (!inDock) iconBinding.root.setTag(R.id.tag_icon_fit, desktopIconFit(iconBinding, prefs))
        describeItem(iconBinding, item)
        iconBinding.icon.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        // The workspace adapter tags its children the same way; the dock has
        // no adapter, and the settle reveal looks items up by this tag.
        iconBinding.root.setTag(R.id.tag_item_id, item.id)
        // A bound icon swipe is invisible otherwise; the mark rides as the
        // icon's foreground so it costs no layout and can't move the label.
        // A swipe-to-open folder has a swipe too.
        iconBinding.icon.foreground =
            if (prefs.icons.iconSwipeIndicator && item.boundGestures.isNotEmpty()) {
                com.jwlei.nebula.ui.SwipeIndicatorDrawable(
                    resources.displayMetrics.density,
                    com.jwlei.nebula.ui.SwipeIndicatorDrawable.colorFor(this, prefs)
                )
            } else {
                null
            }

        val swipeToOpen = item.itemType == ItemType.FOLDER && item.swipeToOpen
        iconBinding.root.setOnClickListener {
            if (swipeToOpen) launchFolderFirstItem(item, it) else launchTappedItem(item, it)
        }
        iconBinding.root.setOnLongClickListener { v ->
            if (liftPageFromItem(v, item)) return@setOnLongClickListener true
            drag.arm(v, DragPayload.ExistingItem(item.id)) { showWorkspaceItemMenu(v, item) }
            true
        }
        // A swipe-to-open folder's tap opens its first app instead.
        if (item.itemType == ItemType.FOLDER && !swipeToOpen) {
            iconBinding.root.onTouched = { down -> onFolderTouched(item, down) }
        }
        attachIconSwipe(iconBinding.root, item)
        if (inDock) itemMoves.attach(iconBinding.root, item.id) else itemMoves.attachSized(iconBinding.root, item.id)
        if (swipeToOpen) {
            // A tap no longer opens it, so a screen reader gets the swipe as
            // an action of its own.
            ViewCompat.addAccessibilityAction(iconBinding.root, getString(R.string.open_folder)) { view, _ ->
                showFolderPopup(view, item)
                true
            }
        }

        return iconBinding.root
    }

    // How a desktop icon shrinks into a cell smaller than it needs, which the
    // page's canvas decides: icon, label and padding by the same scale, and
    // the label on one line, so icons in a dense grid stay clear of their
    // neighbours. Scale 1 puts it back as bound.
    private fun desktopIconFit(iconBinding: ItemIconBinding, prefs: LauncherPrefs): WorkspaceCanvas.IconFit {
        val textPx = iconBinding.label.textSize
        val linePx = iconBinding.label.lineHeight
        val lines = iconBinding.label.maxLines
        // Nebula: the cell's padding, not the view's, which is wider on a plate
        // (TileBackground) and shrank the icon in a grid of small cells.
        val pad = resources.getDimensionPixelSize(R.dimen.space_xs)
        val gap = resources.getDimensionPixelSize(R.dimen.icon_label_gap)
        val box = desktopIconBoxPx(prefs)
        return WorkspaceCanvas.IconFit(box, pad) { size, cellIcon, room ->
            iconBinding.icon.updateLayoutParams { width = size; height = size }
            val scale = (cellIcon / box.toFloat()).coerceAtMost(1f)
            fitDesktopLabel(iconBinding.label, textPx * scale, linePx, lines, (room - gap).coerceAtLeast(0))
        }
    }

    // The label under a fitted desktop icon. The icon has taken its size
    // from the Icon size bar alone (#383), and the label keeps its own size
    // beside it (`sizePx`), shrunk only by the scale a cell too small for the
    // icon shrank the grid's icons by, as the Settings preview draws it.
    // Squeezed into what the icon left of a short cell, it went down to 60%
    // under big icons (#494). It wraps only where two lines fit.
    private fun fitDesktopLabel(label: android.widget.TextView, sizePx: Float, linePx: Int, lines: Int, roomPx: Int) {
        if (label.isGone || linePx <= 0) return
        if (label.textSize != sizePx) label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, sizePx)
        val wanted = if (roomPx >= linePx * 2) lines else 1
        if (label.maxLines != wanted) label.maxLines = wanted
    }

    // Per-icon swipe: a short vertical flick on the icon runs its bound app
    // (up and down independently), while taps and long-presses keep working
    // through the normal listeners. `inFolder` is set for an app in an open
    // folder (#224) and runs just before the action (the folder's close on
    // launch).
    // `openFolder` opens a folder inside an open folder, by a gesture that
    // opens it, which replaces that folder's card instead of opening from the
    // tile; and one in the drawer's dock.
    private fun attachIconSwipe(
        view: View,
        item: LauncherItem,
        openFolder: ((LauncherItem) -> Unit)? = null,
        inFolder: (() -> Unit)? = null
    ) {
        val bound = item.boundGestures
        // Nebula: a screen reader keeps swipes and double taps for itself.
        // A swipe-to-open folder has its Open folder action for those that
        // open it.
        val opens = item.itemType == ItemType.FOLDER && item.swipeToOpen
        val spoken = if (opens) bound.filterNotTo(mutableSetOf(), item::opensFolderOn) else bound
        com.jwlei.nebula.ui.IconGestureActions.set(view, spoken, { item.gestureLabel(it) }) {
            runIconGesture(view, item, it, inFolder, openFolder)
        }
        if (bound.isEmpty()) return
        val swipes = bound - IconGesture.DOUBLE_TAP
        var startY = 0f
        var startX = 0f
        // The swipe ran: the rest of the stream is the icon's, so the lift
        // can't also tap it.
        var swiped = false
        val hold = inFolder?.let { FolderTileSwipeHold(view, swipes) }
        // Nebula: a double tap holds the tap back until it can't be one.
        val doubleTap = if (IconGesture.DOUBLE_TAP in bound) {
            IconDoubleTap(view) { runIconGesture(view, item, IconGesture.DOUBLE_TAP, inFolder, openFolder) }
        } else {
            null
        }
        view.setOnTouchListener { v, event ->
            // In an open folder the grid is held off until the finger has
            // gone one way.
            hold?.onTouch(v, event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startY = event.rawY
                    startX = event.rawX
                    swiped = false
                    // An open folder's window never feeds the home detector
                    // or the drawer pull.
                    if (hold == null) claimHomeSwipe(swipes)
                }
                // Decided as the finger crosses the home swipe's distance,
                // not on the lift: waiting for the lift needed twice that
                // distance, and a short flick still inside the icon read
                // as a tap, a slow one as a long-press.
                // The lift too, for a flick whose last move fell just short.
                // Not with a second finger down on the home screen: that is
                // a two-finger gesture, the home screen's.
                MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> if (
                    !swiped && mayStillSwipe(v, inFolder = hold != null)
                ) {
                    val min = gestureDetector.minSwipeDistance.toFloat()
                    val gesture = IconGesture.swipeOf(event.rawX - startX, event.rawY - startY, min, swipes)
                    if (gesture != null) {
                        swiped = true
                        cancelIconPress(v, event)
                        runIconGesture(v, item, gesture, inFolder, openFolder)
                    }
                }
            }
            swiped || doubleTap?.onTouch(v, event) == true
        }
    }

    // Nebula: nor once the icon has been held: its menu is open.
    private fun mayStillSwipe(icon: View, inFolder: Boolean): Boolean =
        (inFolder || !gestureDetector.sawSecondFinger) &&
            (icon as? com.jwlei.nebula.ui.HoldTimed)?.holdPress?.held != true

    // Nebula: the swipes left and right of the icon pressed, which the home
    // pages and a paged dock keep out of; cleared on every press.
    private var iconSideways: Set<IconGesture> = emptySet()

    private fun iconClaimsSideways(dx: Float): Boolean =
        (dx < 0 && IconGesture.LEFT in iconSideways) || (dx > 0 && IconGesture.RIGHT in iconSideways)

    private fun claimHomeSwipe(swipes: Set<IconGesture>) {
        // Both the icon's listener and the home detector decide on the same
        // lift, so the icon claims the directions it binds - otherwise one
        // swipe ran the icon's action AND the home binding. dispatchTouchEvent
        // feeds the detector before the press reaches the icon, so this lands
        // after the detector has cleared the flags for this gesture.
        iconSideways = swipes.filterTo(mutableSetOf()) { it.sideways }
        gestureDetector.suppressSwipe(
            up = IconGesture.UP in swipes, down = IconGesture.DOWN in swipes, sideways = iconSideways.isNotEmpty()
        )
        // The drawer pull arms on the same down, before the press reaches the
        // icon, and takes the stream once the finger rises past the slop:
        // every icon's swipe up went to the drawer while a swipe up opens it.
        // The icon takes it back.
        if (IconGesture.UP in swipes) drawerPullArmed = false
        // Nebula: nor does it expand or fold the dock the icon is in.
        dockFoldTouch.iconClaims(
            setOfNotNull(
                com.jwlei.nebula.ui.DockFoldTouch.Way.UP.takeIf { IconGesture.UP in swipes },
                com.jwlei.nebula.ui.DockFoldTouch.Way.DOWN.takeIf { IconGesture.DOWN in swipes }
            )
        )
    }

    // The rest of the stream never reaches the icon's own handler, so its
    // press state and pending long-press are cancelled by hand; a folder
    // opening in place would keep the press.
    private fun cancelIconPress(v: View, event: MotionEvent) {
        val cancel = MotionEvent.obtain(event)
        cancel.action = MotionEvent.ACTION_CANCEL
        v.onTouchEvent(cancel)
        cancel.recycle()
        // The swipe fired.
        iconGestureTick(v)
    }

    // An icon's swipe or double tap ticks as a home screen gesture does
    // (Haptics.gesture), by the same switch: Vibrate on gestures.
    private fun iconGestureTick(v: View) {
        if (GestureTick.onGestures(viewModel.state.value.prefs)) com.jwlei.nebula.ui.Haptics.gesture(v)
    }

    // `openFolder`: opens a folder in an open folder in place of that
    // folder's card, or one in the drawer's dock.
    private fun runIconGesture(
        v: View,
        item: LauncherItem,
        gesture: IconGesture,
        inFolder: (() -> Unit)?,
        openFolder: ((LauncherItem) -> Unit)? = null
    ) {
        val opensFolder = item.opensFolderOn(gesture)
        if (gesture == IconGesture.DOUBLE_TAP) iconGestureTick(v)
        if (opensFolder && openFolder != null) {
            nudgeIcon(v, gesture, atRest = true) { openFolder(item) }
            return
        }
        val target = item.gestureTarget(gesture)
        // Nebula: over the icon as it stands, in a folder's open card too.
        if (item.longPressesOn(gesture)) {
            nudgeIcon(v, gesture, atRest = true) { drag.openMenuOf(v) }
            return
        }
        // A folder's own position action is resolved against the swiped icon,
        // its item opening out of it unless the icon sat in a folder card that
        // has just closed.
        val folderItem = com.jwlei.nebula.gesture.ActionShortcut.decode(target)
            ?.takeIf { it.action == GestureAction.LAUNCH_FOLDER_ITEM && item.itemType == ItemType.FOLDER }
        nudgeIcon(v, gesture, atRest = opensFolder) {
            inFolder?.invoke()
            when {
                opensFolder -> showFolderPopup(v, item)
                folderItem != null ->
                    launchFolderItem(item, folderItem.payload?.toIntOrNull() ?: 0, v.takeIf { inFolder == null })
                else -> launchSwipeAction(item, target, item.gestureLabel(gesture))
            }
        }
    }

    // The swiped icon moves the way the finger went and the action runs as
    // it gets there (#455), as the reference launcher plays it.
    private fun nudgeIcon(v: View, gesture: IconGesture, atRest: Boolean = false, action: () -> Unit) {
        com.jwlei.nebula.ui.IconSwipeNudge.play(v, gesture, viewModel.state.value.prefs, atRest) {
            // The launcher may have moved on while the icon nudged.
            if (!isFinishing && !isDestroyed) action()
        }
    }

    // A swipe-to-open folder's tap: the first app its window shows, launched
    // from the folder's icon. A folder with nothing to launch opens instead.
    private fun launchFolderFirstItem(folder: LauncherItem, anchor: View) {
        launchFolderItem(folder, 0, anchor)
    }

    // A folder's own swipe: the app at [index] in the order the folder shows.
    // A position it no longer has opens the folder, as the tap above does.
    private fun launchFolderItem(folder: LauncherItem, index: Int, anchor: View?) {
        val member = viewModel.folderMembers(folder.id).getOrNull(index)
        if (member == null) {
            showFolderPopup(anchor ?: binding.root, folder)
            return
        }
        launchItem(member, anchor)
    }

    private fun launchSwipeAction(item: LauncherItem, action: String?, label: String?) {
        launchTarget(action ?: return, label, item.userSerial)
    }

    // userSerial: the profile for a target that names none.
    private fun launchTarget(action: String, label: String?, userSerial: Long) {
        // A launcher-action uri runs through the shared action dispatcher.
        val bound = com.jwlei.nebula.gesture.ActionShortcut.decode(action)
        // Shortcut targets are stored "pkg|shortcutId"; anything else is a
        // flattened component, as written before shortcuts were supported.
        // Either carries its app's profile ("@serial"); older ones don't,
        // and open in the swiped icon's.
        val (target, storedSerial) = com.jwlei.nebula.data.LaunchTarget.parse(action)
        val serial = storedSerial ?: userSerial
        when {
            bound != null -> actions.run(bound)
            // An intent an app's shortcut screen made (a direct dial, a route).
            com.jwlei.nebula.ui.CreatedShortcuts.isIntentUri(action) -> launchIntentUri(action, null)
            target.contains('|') -> launchShortcut(target.substringBefore('|'), target.substringAfter('|'), serial)
            else -> ComponentName.unflattenFromString(target)?.let {
                launchApp(LaunchableApp(it.packageName, it.className, label.orEmpty(), serial))
            }
        }
    }

    override fun onCanvasTap(page: Int, cellX: Int, cellY: Int, workspaceX: Float, workspaceY: Float) {
        // A tap on empty space with a resize frame up only takes the frame
        // down. Here rather than in a click listener swapped onto the canvas
        // while the frame is up: that left the page with no listener once the
        // frame was gone, and a tap no longer closed edit mode.
        if (widgets.dismissResizeFrame()) return
        if (editMode.isOpen) editMode.exit()
    }

    // Empty-home actions: Widgets, Wallpapers, Settings. Page
    // management (add/remove/reorder/default) is the pinch/overview
    // (DESKTOP_PREVIEWS); backup lives in Settings.
    // Empty-space long-press: edit mode (zoomed page, home marker,
    // the bar of actions, the widgets sheet).
    override fun onCanvasLongPress() {
        if (editMode.isOpen) {
            startPageDrag()
            return
        }
        pageSwipeGuard.onHold()
        editMode.enter()
    }

    // A long-press on a page in edit mode: the rest of the stream moves the
    // page, so the pager and the canvas let it go.
    private fun startPageDrag() {
        if (refusedHome() || !pageDrag.start()) return
        letGoOfPage()
    }

    // Nebula: what a hold on an empty spot does, for a gesture. The page still
    // has the gesture's finger down: its lift was a tap, which closes edit mode.
    private fun longPressHome() {
        letGoOfPage()
        editMode.enter()
    }

    // The views under the finger let the rest of the stream go.
    private fun letGoOfPage() {
        val now = android.os.SystemClock.uptimeMillis()
        val cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        super.dispatchTouchEvent(cancel)
        cancel.recycle()
    }

    // In edit mode a long-press on an icon, folder or widget lifts its page
    // like one on empty space: a page full of icons (an imported layout, say)
    // has no empty spot to hold. True when edit mode took the press.
    private fun liftPageFromItem(view: View, item: LauncherItem): Boolean {
        val taken = ::editMode.isInitialized && editMode.isOpen && !desktopLocked &&
            item.container == ContainerType.WORKSPACE
        // An item on a neighbouring page peeking at the edge doesn't lift the
        // page in view.
        if (taken && item.page == workspaceAdapter.realPage(binding.workspacePager.currentItem)) {
            // The page's picture is drawn as it lifts: without the press
            // highlight still on the held item.
            view.isPressed = false
            view.jumpDrawablesToCurrentState()
            startPageDrag()
        }
        return taken
    }

    // The live view rendering this page, when the pager still has one: with
    // infinite scroll, the copy that has the page's widgets, of those the one
    // nearest the one in view.
    private fun attachedPageView(page: Int): View? {
        val recycler = binding.workspacePager.getChildAt(0)
            as? androidx.recyclerview.widget.RecyclerView ?: return null
        return (0 until recycler.childCount)
            .map(recycler::getChildAt)
            .filter { child ->
                val position = recycler.getChildAdapterPosition(child)
                position != androidx.recyclerview.widget.RecyclerView.NO_POSITION &&
                    workspaceAdapter.realPage(position) == page && !workspaceAdapter.isAddPage(position)
            }
            .minWithOrNull(compareBy<View>({ !workspaceAdapter.hasWidgets(it) }, { kotlin.math.abs(it.left) }))
    }

    // The add-page slot's "+" (and a pick from the sheet made on the slot):
    // one page is asked for; the model emission carrying it closes edit mode
    // on the new page and then runs the pick (observeState).
    private fun requestEditAddPage(then: (() -> Unit)?, stay: Boolean = false) {
        val page = workspaceAdapter.realPageCount
        if (pendingEditAddPage != null || page >= LauncherRepository.MAX_PAGES ||
            refusedHome { requestEditAddPage(then, stay) }
        ) {
            return
        }
        pendingEditAddPage = PendingEditAddPage(page, then, stay)
        viewModel.addPage()
    }

    override fun onAddPageTap() = requestEditAddPage(then = null)

    // Beside the "+", the slot taps like any page's empty space.
    override fun onAddPageBackgroundTap() {
        if (editMode.isOpen) editMode.exit()
    }

    private fun setupEditMode() {
        pageDrag = com.jwlei.nebula.ui.PageDragController(
            binding.root, binding.workspacePager,
            object : com.jwlei.nebula.ui.PageDragController.Host {
                override fun pageCount(): Int = workspaceAdapter.realPageCount
                override fun currentPage(): Int = workspaceAdapter.realPage(binding.workspacePager.currentItem)
                override fun pageView(page: Int): View? = attachedPageView(page)
                override fun stage() = editMode.stage
                override fun accentColor(): Int =
                    AccentTheme.color(this@LauncherActivity, viewModel.state.value.prefs)
                override fun dots() = editMode.pageDots
                override fun animationMs(baseMs: Long): Long =
                    Animations.duration(viewModel.state.value.prefs, baseMs)
                override fun commit(from: Int, to: Int, done: () -> Unit) {
                    val before = viewModel.state.value.model
                    viewModel.movePage(from, to)
                    lifecycleScope.launch {
                        withTimeoutOrNull(FOLDER_SAVE_WAIT_MS) { viewModel.state.first { it.model !== before } }
                        binding.workspacePager.turnTo(workspaceAdapter.centerPosition(to), false)
                        editMode.onPageChanged()
                        // The moved pages rebind on the next layout pass.
                        binding.root.postDelayed(done, PAGE_REBIND_WAIT_MS)
                    }
                }
            }
        )
        editMode = com.jwlei.nebula.ui.HomeEditController(
            this, binding, viewModel,
            object : com.jwlei.nebula.ui.HomeEditController.Host {
                // Read off the pager: the model's page trails a swipe by an
                // emission, and the add-page slot is never in it.
                override fun currentPage(): Int =
                    workspaceAdapter.realPage(binding.workspacePager.currentItem)
                override fun defaultPage(): Int = viewModel.state.value.model.defaultPage
                override fun setDefaultPage(page: Int) = viewModel.setDefaultPage(page)
                override fun openWallpapers() = wallpapers.show()
                override fun openSettings() {
                    startActivity(Intent(this@LauncherActivity, SettingsActivity::class.java))
                }
                override fun openAllPages() = desktopPreviews.show(editing = true)
                override fun pickWidget(info: AppWidgetProviderInfo) = widgets.onWidgetPicked(info)
                override fun dragWidget(info: AppWidgetProviderInfo, preview: View): Boolean =
                    drag.armWidget(info, preview)
                override fun dragShortcut(target: com.jwlei.nebula.ui.ShortcutTarget, icon: View): Boolean =
                    drag.armShortcut(target, icon)
                override fun pickShortcut(target: com.jwlei.nebula.ui.ShortcutTarget) =
                    pickShortcutTarget(target)
                override fun cellSizePx(): Pair<Int, Int> = currentCellSizePx()
                override fun grid(): Pair<Int, Int> =
                    viewModel.state.value.prefs.let { it.home.gridCols to it.home.gridRows }
                override fun cancelPageDrag() = pageDrag.cancel()
                override fun beforeEnter() {
                    foldDockForEditMode()
                    // It has a padlock of its own.
                    homePadlock.show(false)
                }
                override fun restoreScrollEffect() {
                    binding.workspacePager.setPageTransformer(
                        PageTransformers.forEffect(appliedScrollEffect ?: ScrollEffect.NONE)
                    )
                    showOpenPadlocks()
                }
                override fun setAddPageSlot(show: Boolean) =
                    workspaceAdapter.setAddPageSlot(show, binding.workspacePager)
                override fun onAddPage(): Boolean =
                    workspaceAdapter.isAddPage(binding.workspacePager.currentItem)
                override fun addPageFromSlot(then: (() -> Unit)?) = requestEditAddPage(then)
                override fun addPage() = requestEditAddPage(then = null, stay = true)
                override fun pageCount(): Int = workspaceAdapter.realPageCount
                // The page before it takes its place in view, the first page
                // the page after. A page with something on it goes with an
                // Undo bar (#215).
                override fun removeCurrentPage() {
                    val page = currentPage()
                    val count = workspaceAdapter.realPageCount
                    if (!pageRemoval.tryStart(count)) return
                    val follow = { followRemovedPages(count - 1, (page - 1).coerceAtLeast(0)) }
                    if (viewModel.workspaceItems(page).isEmpty()) {
                        viewModel.removePage(page, onRemoved = follow)
                    } else {
                        removePageWithUndo(page) { follow() }
                    }
                }
            }
        )
        // Nebula: as a tap on the page's empty space (onCanvasTap).
        com.jwlei.nebula.ui.AroundPageTaps(binding.root, binding.workspacePager, editMode) {
            if (!widgets.dismissResizeFrame()) editMode.exit()
        }.attach()
    }

    override fun pickShortcutTarget(target: com.jwlei.nebula.ui.ShortcutTarget) = shortcutPlacer.pick(target)

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (com.jwlei.nebula.ui.LensSearch.answered(this, requestCode)) return
        widgets.onActivityResult(requestCode, resultCode, data)
    }

    // ---- WidgetController.Host

    override val activeResizeFrame: WidgetResizeFrame?
        get() = widgets.activeResizeFrame

    override val feedOpen: Boolean
        get() = ::feed.isInitialized && feed.isOpen

    override fun cancelGesture(cancel: MotionEvent) {
        gestureDetector.onTouchEvent(cancel)
    }

    override fun onWidgetLongPress(view: View, item: LauncherItem) {
        if (liftPageFromItem(view, item)) return
        drag.arm(view, DragPayload.ExistingItem(item.id)) { showWorkspaceItemMenu(view, item) }
    }

    override fun onSearchBarWidgetLongPress(anchor: View) = showSearchBarMenu(anchor)

    // A page's canvas has a new size, so the cell a desktop icon is fitted
    // into has one too. A dock that matches the desktop size draws that
    // fitted icon (#383), so it is built again at the new size; its
    // signature drops the rebuild when the box is unchanged, which also
    // settles the round trip through the dock's own height.
    private fun onCanvasRoomChanged() {
        if (isFinishing || isDestroyed) return
        val state = viewModel.state.value
        // A shorter dock leaves the page taller, which can make the fitted
        // icon a pixel larger again: rounding could otherwise leave the two
        // swapping that pixel back and forth for as long as the home screen
        // is up. A pixel of growth is dropped, so the swap settles on the
        // smaller icon and the dock is never the row that looks a size up.
        val grew = dockIconBoxPx(state.prefs) - drawnDockIconBox
        if (state.prefs.dock.dockMatchDesktop && (grew < 0 || grew > 1)) renderDock(state)
        if (::drawer.isInitialized) drawer.onDesktopRoomChanged()
    }

    override fun onPageBound(canvas: ViewGroup) {
        // In edit mode icons, folders and widgets neither launch, open nor
        // scroll: a tap anywhere on a page closes edit mode, a long-press
        // lifts the page (#348).
        (canvas as? com.jwlei.nebula.ui.WorkspaceCanvas)?.let { page ->
            page.itemsInert = { ::editMode.isInitialized && editMode.isOpen }
            page.onPageTap = { event -> sendWallpaperTap(page, event) }
            page.onRoomChanged = { onCanvasRoomChanged() }
            // Nebula: the drawer, search and feed as TalkBack actions on the page.
            com.jwlei.nebula.ui.HomePageActions.attach(page, actions) {
                com.jwlei.nebula.gesture.GestureDefaults.decode(viewModel.state.value.prefs.gestures.gestureBindings)
            }
        }
        widgets.onPageBound(canvas)
        finePositioning.onPageBound(canvas)
    }

    // Hands a tap on the home screen to the wallpaper (#379). A live
    // wallpaper that takes touches - a KLWP preset, say - hears nothing
    // unless the launcher sends the standard tap command, and its own
    // workaround for a launcher that doesn't (reading the touch screen
    // itself) then also fires under whatever app is on top. The position is
    // the tap's on screen, where the wallpaper draws; the command is the
    // lifted pointer's, as Launcher3 and the reference launcher send it:
    // COMMAND_TAP for the last finger up, COMMAND_SECONDARY_TAP for one of
    // several.
    private fun sendWallpaperTap(page: View, event: MotionEvent) {
        if (!wallpaperTakesTaps()) return
        val token = binding.root.windowToken ?: return
        val onScreen = IntArray(2)
        page.getLocationOnScreen(onScreen)
        val pointer = event.actionIndex
        val command = if (event.actionMasked == MotionEvent.ACTION_UP) {
            android.app.WallpaperManager.COMMAND_TAP
        } else {
            android.app.WallpaperManager.COMMAND_SECONDARY_TAP
        }
        com.jwlei.nebula.ui.WallpaperOffsets.command(
            context = this,
            token = token,
            name = command,
            x = onScreen[0] + event.getX(pointer).toInt(),
            y = onScreen[1] + event.getY(pointer).toInt()
        )
    }

    // Only a tap the home screen itself is showing for. Edit mode's own tap
    // closes edit mode, and a tap with a widget's resize frame up takes the
    // frame down (onCanvasTap): the launcher acted on those, so they are not
    // the wallpaper's. The drawer, search, the feed and the previews sit over
    // the page and take its touches themselves, and a swipe that opens one
    // cancels the page's stream mid-gesture - but one that is already coming
    // in as the finger lifts must not slip a tap through underneath it, as
    // the wallpaper's own "direct touch" mode does.
    private fun wallpaperTakesTaps(): Boolean =
        !(::editMode.isInitialized && editMode.isOpen) &&
            widgets.activeResizeFrame == null &&
            !desktopPreviews.isShowing &&
            !(::drawer.isInitialized && drawer.isVisible) &&
            !(::search.isInitialized && search.isOpen) &&
            !feedOpen

    override fun reportWidgetSize(item: LauncherItem, view: View) = widgets.reportWidgetSize(item, view)

    override fun currentCellSizePx(): Pair<Int, Int> {
        val prefs = viewModel.state.value.prefs
        // Mirrors WorkspacePagerAdapter: pages carry the desktopPadding prefs.
        val width = (binding.workspacePager.width.takeIf { it > 0 }
            ?: resources.displayMetrics.widthPixels) - dp(prefs.home.desktopPaddingH) * 2
        // Nebula: the vertical padding as the pages have it, smaller in landscape.
        val density = resources.displayMetrics.density
        val padEnds = pagePaddingVPx(prefs.home.desktopPaddingV, density, isLandscape) +
            pagePaddingVPx(com.jwlei.nebula.ui.GridRoom.pageBottom(prefs), density, isLandscape)
        val height = (binding.workspacePager.height.takeIf { it > 0 }
            ?: resources.displayMetrics.heightPixels) - padEnds
        return max(1, width / max(1, prefs.home.gridCols)) to max(1, height / max(1, prefs.home.gridRows))
    }

    companion object {
        private const val LATE_ICON_RETRIES = 3
        // Folders inside folders followed up to their outermost one.
        private const val FOLDER_CHAIN_MAX = 8
        private const val LISTENER_REBIND_CHECK_MS = 5000L
        // Longest the first frame waits for a launch's drawer action.
        private const val LAUNCH_DRAWER_HOLD_MS = 1500L
        // A safety net only: resume follows start within a few ms. Started
        // but not resumed (a see-through activity over the home screen), it
        // draws after this.
        private const val RESTART_HOLD_MS = 400L

        // Nebula: how long the wallpaper's colours have to stand, unseen.
        private const val UNSEEN_COLORS_MS = 1_000L
        private const val STATE_PAGE = "workspace_page"

        // Every live launcher activity, for closeOtherLaunchers. Main thread
        // only.
        private val liveLaunchers = mutableListOf<java.lang.ref.WeakReference<LauncherActivity>>()

        // Settings' Add card → Widget: pick and bind one onto a new feed card.
        const val EXTRA_ADD_FEED_WIDGET = "extra_add_feed_widget"

        // Same vertical bias the gesture detector uses for swipe-up/down.
        private const val DRAWER_PULL_BIAS = 1.2f
        // The band at the bottom where one-handed mode's swipe can start.
        private const val ONE_HANDED_ZONE_DP = 80f
        // How long a folder member action waits for its change to be saved.
        private const val FOLDER_SAVE_WAIT_MS = 1_000L
        private const val PAGE_REBIND_WAIT_MS = 100L
        // How long the window must have held focus for a home press to count
        // as made on the home screen.
        private const val HOME_FOCUS_SETTLE_MS = 100L

        // Undo snackbar lifetime: every Undo bar's (UndoBar).
        private const val UNDO_DURATION_MS = com.jwlei.nebula.ui.UndoBar.DURATION_MS
        private const val OVER_OVERLAYS_ELEVATION_DP = com.jwlei.nebula.ui.UndoBar.OVER_OVERLAYS_DP
        // Above the Desktop previews scrim (24dp).
        private const val OVER_PREVIEWS_ELEVATION_DP = 26f

        // The icon box item_icon declares, the padding a desktop icon keeps to
        // its cell, and what a dock icon column keeps around it instead. Kept
        // here because the dock derives its own height from them rather than
        // from a fixed bar height, and a drop's settle works out where a
        // desktop item's icon will sit from them.
        private const val ICON_BASE_DP = IconFitRoom.BASE_DP

        // Nebula: a contact with several numbers has a chat and two calls for
        // each in one app alone.
        private const val CONTACT_MENU_ROWS = 6
        // The dock keeps item_icon's vertical padding only.
        private const val ICON_ITEM_PADDING_DP = IconFitRoom.PADDING_DP
        private const val DOCK_ITEM_PADDING_V_DP = IconFitRoom.PADDING_DP
        private const val DOCK_SLOT_PADDING_V_DP = com.jwlei.nebula.ui.DockContent.SLOT_PADDING_V_DP
        // A dock page turn; Launcher3 settles a flicked page in about this.
        private const val DOCK_SLIDE_MS = 300L
        // Nebula: the dock expanding or folding, and how long a drag is held
        // over the folded dock before it expands, as long as at a page's
        // edge before the page turns.
        private const val DOCK_FOLD_MS = 200L
        private const val DOCK_HOVER_EXPAND_MS = 450L

        // The dim behind a dialog that previews on the home screen.
        private const val PREVIEW_DIALOG_DIM = 0.15f

        // Frames dockChromeWatch may drop in a row while the dock's height
        // settles.
        private const val MAX_DOCK_CHROME_HOLDS = 2

        // Landscape cap on the dock and desktop search bar, as a multiple of
        // the display's short edge: wide enough to use the extra room, narrow
        // enough that five dock icons still read as a row.
        private const val LANDSCAPE_CHROME_WIDTH = 1.35f
        private const val SIDE_BY_SIDE_GAP_DP = 16
        // Start, middle and end.
        private const val SIDE_BY_SIDE_GAPS = 3
        // The shortest bar the shared row keeps; a dock that leaves less stacks.
        private const val SHARED_BAR_MIN_DP = 200
        // Dock slots in landscape: a roomy one, and the tightest kept.
        // How far in the open padlocks stand, in the drawer clear of its scrollbar.
        private const val DOCK_SLOT_ROOMY_DP = 72
        private const val DOCK_SLOT_ROOMY_EXTRA_DP = 24
        private const val DOCK_SLOT_TIGHT_DP = 56
        private const val DOCK_SLOT_TIGHT_EXTRA_DP = 8

        private const val WALLPAPER_ZOOM_MS = 250L
    }
}
