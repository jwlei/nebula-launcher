package com.jwlei.nebula.ui

import com.jwlei.nebula.data.cells
import com.jwlei.nebula.data.fitting
import com.jwlei.nebula.data.landingColumn
import com.jwlei.nebula.data.opensOnSwipe
import com.jwlei.nebula.data.layered
import com.jwlei.nebula.data.spots
import com.jwlei.nebula.data.waiting
import com.jwlei.nebula.data.withPlaced
import com.jwlei.nebula.data.spanOf
import com.jwlei.nebula.data.Pref as Prefs
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import androidx.core.graphics.createBitmap
import androidx.core.view.doOnLayout
import androidx.core.view.doOnNextLayout
import androidx.core.view.isEmpty
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SnapHelper
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.tabs.TabLayout
import com.jwlei.nebula.R
import com.jwlei.nebula.data.AllTab
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.TopRowPins
import com.jwlei.nebula.data.TopRowPlace
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.DrawerPiece
import com.jwlei.nebula.data.GroupPick
import com.jwlei.nebula.data.IconThread
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PausedApps
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.search.AppSearchProvider
import com.jwlei.nebula.databinding.ActivityLauncherBinding
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId
import kotlin.math.abs
import kotlin.math.roundToInt

// Owns the app drawer: sheet behavior, adapter, tabs, style, search, and the
// fast scroller. LauncherActivity supplies item behavior (launch, long-press)
// and forwards state emissions.
class DrawerController(
    private val binding: ActivityLauncherBinding,
    private val viewModel: LauncherViewModel,
    // The wallpaper's blur rides the same progress as its scrim.
    private val wallpaperBlur: WindowBlur.Source,
    private val decorateIcon: (Drawable?, LaunchableApp) -> Drawable?,
    private val onAppClick: (View?, LaunchableApp) -> Unit,
    private val onAppLongPress: (View, LaunchableApp) -> Unit,
    private val onWebSearch: (String) -> Unit,
    // Empty-state "Search with" marks hand off to the same opener the overlay
    // uses, so a drawer search and a global one end up in the same place.
    private val onChipSearch: (com.jwlei.nebula.search.SearchTarget, String) -> Unit,
    // Pull to search: the search window over the drawer, which stays open
    // under it as it was (#619).
    private val onPullSearch: () -> Unit,
    // FOLDER-type groups: icon composition and tap handling live in the
    // activity, which owns FolderPopup and the icon pipeline.
    // The last argument runs once member icons it had to leave out are in;
    // null draws every member now.
    private val buildFolderIcon: (DrawerGroup, List<LaunchableApp>, (() -> Unit)?) -> Drawable,
    // A drawer folder's badge (its members' summed count), applied at bind
    // so a count moving needs no new composition.
    private val decorateFolderIcon: (Drawable, List<LaunchableApp>) -> Drawable = { icon, _ -> icon },
    private val onFolderClick: (View, DrawerGroup, List<LaunchableApp>) -> Unit,
    // A folder long-pressed: its menu, and a drag to the home screen.
    private val onFolderLongPress: (View, DrawerGroup, List<LaunchableApp>) -> Unit,
    // A tab's menu, anchored to the tab: a group tab's (its group as
    // stored), or the All tab's (null). Handed back, so a drag of the tab
    // can close it.
    private val onTabMenu: (View, DrawerGroup?) -> NebulaPopupMenu? = { _, _ -> null },
    // An empty group tab's "Select apps": the picker for that group.
    private val onSelectTabApps: (DrawerGroup) -> Unit = {},
    // A group tab's picked icon (pack, app icon or photo), null for none.
    private val customTabIcon: (DrawerGroup) -> Drawable? = { null },
    // The search bar held: its menu (Paste, Search bar settings), anchored
    // to the pill.
    private val onSearchBarLongPress: (View) -> Unit = {}
) {

    // An app's menu rows a screen reader also gets as actions on it.
    var appActions: (LaunchableApp) -> List<IconAction> = { emptyList() }

    // Nebula: a drag in the drawer takes the status bar's place, or gives it
    // back (HomeDropMark); its room stays as it is.
    var dragHidesStatusBar: (Boolean) -> Unit = {}

    // Nebula: the All tab's icon (ItemIcons.allTabIcon).
    var allTabIcon: (AllTab) -> Drawable = { TabIcons.glyph(context, TabIcons.ALL) }

    // Tab identity: null = All (or Personal when the work tab is on).
    private object WorkTab

    // The private space's own container: its apps show nowhere else in the
    // drawer, and its bar locks, unlocks and opens its settings.
    private object PrivateTab

    // Nebula: the apps just installed (NewApps), while there are any.
    private object NewTab

    // Its menu, as onTabMenu is the others'.
    var onNewTabMenu: (View) -> Unit = {}
    val newTabShown: Boolean get() = selectedTab === NewTab

    val adapter = newCellAdapter()

    // The selected tab's indicator colour, which a tab drag hides meanwhile.
    private var tabIndicatorColor = 0
    // The bar's label colour, which a tab's focus highlight takes (tabFocus).
    private var tabFocusColor = android.graphics.Color.WHITE
    // All or a group tab held and moved along the bar: its tabs in a new order.
    private val tabReorder = TabReorder(
        binding.drawerTabs,
        indicatorColor = { tabIndicatorColor },
        animationMs = { Animations.duration(viewModel.state.value.prefs, it) },
        locked = { drawerLocked },
        onRefused = ::refuseMove,
        onMoved = viewModel::arrangeTabs
    )

    // Nebula: whether an app carries the hidden mark. In the drawer's list while
    // Show hidden apps is on; in Search by index as in search.
    private fun hiddenMarked(app: LaunchableApp, inIndex: Boolean): Boolean {
        val prefs = viewModel.state.value.prefs
        val key = viewModel.hiddenKey(app)
        return if (inIndex) {
            HiddenMark.inSearch(prefs, key)
        } else {
            HiddenMark.marks(hiddenAppsShown, prefs.privacy.hiddenApps, key)
        }
    }

    private fun newCellAdapter(inIndex: Boolean = false): AppDrawerAdapter = AppDrawerAdapter(
        appCatalog = viewModel.appCatalog(),
        decorateIcon = { icon, app ->
            decorateIcon(icon, app).let { if (hiddenMarked(app, inIndex)) HiddenMark.of(context, it) else it }
        },
        decorateFolderIcon = { icon, folder ->
            decorateFolderIcon(icon, viewModel.drawerFolderBadgeApps(folder.group, folder.members))
        },
        onClick = { view, app -> onAppClick(view, app) },
        onLongPress = onAppLongPress,
        onWebSearch = { onWebSearch(binding.drawerSearch.text?.toString().orEmpty().trim()) },
        onChip = { chip, query -> onChipSearch(chip, query) },
        onFolderClick = { view, folder -> onFolderClick(view, folder.group, folder.members) },
        onFolderLongPress = { view, folder -> onFolderLongPress(view, folder.group, folder.members) }
    ).apply {
        appActions = { this@DrawerController.appActions(it) }
        onFolderTouched = { folder, down -> this@DrawerController.onFolderTouched?.invoke(folder.members.size, down) }
        // Nebula: a screen reader says "hidden" after a marked app's name,
        // "paused" after a greyed one's, and the count its badge shows.
        spokenName = { app ->
            val state = viewModel.state.value
            val name = HiddenMark.spoken(context, app.label, hiddenMarked(app, inIndex)).toString()
            val paused = state.pausedApps.isPaused(app.userSerial, app.packageName)
            val count = badgeCount(app)
            val said = context.resources.withPaused(name, paused)
            context.resources.withBadgeCount(context.resources.withNew(said, count == 0 && showsNew(app)), count)
        }
    }

    // The search field's background; mutated in place by applyStyle so the
    // config's radius/fill survive re-styles.
    // Nebula: draws the blurred wallpaper under its colour (ui/backdrop),
    // as the home bar's does.
    private val searchPill =
        com.jwlei.nebula.ui.backdrop.BackdropDrawable(SurfaceId.DRAWER_SEARCH_BAR)

    // Nebula: whether the field paints a shadow (SurfaceShadows), which
    // reaches past it, as the drawer dock's does (DrawerDockRow.casts).
    private var fieldShadowed = false

    // Either: the sheet then leaves its children unclipped, as it does while
    // a tab peeks in.
    private val sheetShadowed: Boolean get() = fieldShadowed || dockRow.casts

    private val sheetCorners = DrawerCorners(binding.drawerSheet.background.mutate() as GradientDrawable, context)

    private val behavior: BottomSheetBehavior<LinearLayout> =
        BottomSheetBehavior.from(binding.drawerSheet).apply {
            isHideable = true
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_HIDDEN
            peekHeight = 0
            keepOutWhileHidden()
        }

    // Fires as the sheet starts to open or close, a swipe's close included
    // (and again as a swipe's settles); the activity drives the wallpaper
    // zoom from it, so the two move together.
    var onOpenStateChanged: ((Boolean) -> Unit)? = null

    private val dockMore = DrawerDockOverflow { anchor, rows -> dockItems?.openMenu(anchor, rows) }

    // What the home views were to a screen reader before an open hid them;
    // empty while they show. Every open and close passes through here.
    private val homeReaderImportance = HashMap<View, Int>()

    // Open, a screen reader reads the drawer alone, and says so: the home
    // screen, its dock and widgets stay laid out behind it, only faded, and
    // its focus reached them. A pull still under the finger is neither (#605).
    private fun openStateChanged(open: Boolean) {
        val sheet = binding.drawerSheet
        if (open) {
            updatePageTitle(entering = sheet.accessibilityPaneTitle == null)
        } else {
            dockMore.close()
            sheet.accessibilityPaneTitle = null
            windowTitle = null
        }
        if (open && homeReaderImportance.isEmpty()) {
            for (view in homeViews) {
                homeReaderImportance[view] = view.importantForAccessibility
                view.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            }
        } else if (!open) {
            for ((view, importance) in homeReaderImportance) view.importantForAccessibility = importance
            homeReaderImportance.clear()
        }
        onOpenStateChanged?.invoke(open)
    }

    private val drawerPages = PageAnnouncements()
    var windowTitle: String? = null
        private set

    // Nebula: tab: the one a page swipe came to, said with its page.
    private fun updatePageTitle(entering: Boolean, tab: CharSequence? = null) {
        val pages = pagerAdapter.pages.size
        val paged = currentStyle == DrawerStyle.PAGED_GRID && binding.drawerPager.isVisible
        val page = if (paged && pages > 1) binding.drawerPager.currentItem % pages else null
        val change = drawerPages.select(page, pages, entering)
        if (change == PageAnnouncements.Change.SAME && tab == null) return
        windowTitle = if (page == null) context.getString(R.string.settings_section_drawer) else {
            context.getString(R.string.drawer_pane_title_page, page + 1, pages)
        }
        val pageText = page?.let { context.getString(R.string.page_desc, it + 1, pages) }
        binding.drawerSheet.accessibilityPaneTitle = when {
            tab != null -> listOfNotNull(tab, pageText).joinToString(", ")
            pageText != null && change == PageAnnouncements.Change.TURN -> pageText
            else -> windowTitle
        }
    }

    // A folder of this many was touched, or let go of.
    var onFolderTouched: ((Int, Boolean) -> Unit)? = null

    private var populated = false
    private var needsRefresh = false
    // A badge moved while the sheet was closed; the next open rebinds rows.
    private var badgesStale = false
    // Icons re-rendered while the sheet was closed; the list rebinds.
    private var iconsStale = false
    // The field's Date button, if on; each open brings it up to today.
    private var dateButton: android.widget.TextView? = null
    private var suppressFilterEvents = false
    // Mirrors the IME inset so a drag-dismiss knows whether there was a
    // keyboard to take down with the sheet.
    private var imeVisible = false
    // Set when a drag took the keyboard away; the sheet settling back open
    // (rather than dismissing) puts it back.
    private var imeSuspended = false
    private var swipeKeyboard: DrawerImeAnimation? = null
    // A keyboard request still waiting on the field (see showKeyboard): the
    // tries left before it gives up, and until when (uptime ms) a window
    // that had no focus yet may still pick it up when focus arrives.
    private var keyboardTriesLeft = 0
    private var keyboardFocusDeadline = 0L
    private val keyboardRetry = Runnable { tryShowKeyboard() }
    // Checks after an accepted request that the keyboard really came up, and
    // the asks it has left if not (see verifyKeyboard).
    private var keyboardChecksLeft = 0
    private val keyboardCheck = Runnable { verifyKeyboard() }
    private var transition = DrawerTransition.SLIDE_UP
    // Where the open choreography last drew everything (0 = closed, 1 =
    // open); the pull, the slides and the sheet's own drag all feed it. See
    // DrawerOpenCurve.
    private var progress = 0f
        set(value) {
            sheetCorners.open = value >= 1f
            field = value
        }
    private var progressAnimator: android.animation.ValueAnimator? = null
    // Last progress the desktop and scrim were drawn at, so a park from an
    // already-closed state leaves views something else may be animating alone.
    private var homeProgress = -1f
    // The drawer's own part of that, and the search window's hold on it
    // (holdHomeForSearch); the desktop is drawn at the larger.
    private var drawerHomeProgress = 0f
    private var searchHold = 0f
    private var searchHoldAnimator: android.animation.ValueAnimator? = null
    private val expansion = DrawerExpansion()
    private val release = SheetRelease()
    private val rows = RowCascade(binding.drawerSheet, ::risingList)
    private val moves = DrawerMoves(
        binding.drawerSheet, binding.drawerSearchRow, binding.drawerListContainer,
        DrawerGround(binding.drawerSheet, binding.dockBar, { sheetCorners.screenBottom }) {
            viewModel.state.value.prefs.dock.dockBgStyle != DockBgStyle.NONE
        },
        DrawerRun { drawFrame(progress) }
    )
    private var selectedTab: Any? = null
    // Nebula: each tab's place in the list while For every tab is on
    // (DrawerMemory.keepsEveryTab), taken as another tab is picked.
    private val tabPlaces = TabPlaces<TabPlace>()
    // The tab showing, by position, so a newly picked one knows which side
    // it slides in from; -1 before the bar has one.
    private var shownTabIndex = -1
    // +1 or -1 while a swipe's tab change is being applied, else 0 (a tap).
    private var swipeDirection = 0
    // Set while a swipe's landing picks the tab: the list is already where
    // the new tab slid in, so it changes in place (TabSwipeDrag).
    private var swipeLanding = false
    // Set while rebuildTabs picks the tab: no change the user made, no slide.
    private var rebuildingTabs = false
    private var renderedTabsKey: String? = null
    private var renderedDefaultTab: String? = null
    private var appliedStyle: List<Any?>? = null
    private var currentStyle = DrawerStyle.VERTICAL_GRID
    // The drawer's search is the search window. With the search controller
    // attached, a query swaps the drawer's list for the shared results view
    // (the top hit, tiles with the match in bold, "Search with") and the
    // field completes inline; an empty field brings the list back. Without
    // it the drawer falls back to filtering its own list.
    var externalSearch: SearchController.DrawerSearch? = null
    private var searchingExternally = false
    private var tabsHiddenForSearch = false
    // searchBarConfig.drawer: field visibility and the global-on-tap reroute.
    private var searchFieldVisible = true

    // Nebula: the Search by index buttons, one at each end of the search row
    // and of the tabs' row: the one that shows, if any (DrawerSearchRow).
    private val indexButtons = listOf(
        binding.drawerIndexButtonStart, binding.drawerIndexButtonEnd,
        binding.drawerTabsIndexStart, binding.drawerTabsIndexEnd
    )

    // BOTTOM placement: the IME would cover the field (the window never
    // resizes), so while it is up the sheet pads clear of it and the row
    // rests on the keyboard, with the list ending above the row. Below API 30
    // the keyboard's height isn't reported, so a focused field goes to the
    // top of the sheet instead and the rest moves down under it, as at TOP.
    // Moved by translation: taking the row out of the sheet would take the
    // focus, and the keyboard, too.
    private var searchAtBottom = false
    private var keyboardHeight = 0
    private var searchRowLifted = false

    private var tabSwipe: TabSwipeDrag? = null

    // Nebula's Search by index, in place of the list as search results are
    // (showSearchResults). Typing leaves it for the results; Back goes from a
    // letter to the tiles (back), and the drawer closing ends it.
    private var indexShowing = false

    // What the sheet is drawn as: Search by index may have a style of its
    // own. It is told when that changes (the system bars' icons read it).
    val surface: SurfaceId get() = if (indexShowing) SurfaceId.INDEX else SurfaceId.DRAWER
    var onSurfaceChanged: (() -> Unit)? = null

    // The app drawer button of Search by index held: a menu of these rows.
    var onIndexMenu: ((View, (NebulaPopupMenu) -> Unit) -> Unit)? = null

    private val indexPanel by lazy {
        IndexSearchPanel(binding.drawerListContainer, object : IndexSearchPanel.Host {
            override fun prefs() = viewModel.state.value.prefs
            override val hiddenShown get() = hiddenAppsShown
            override fun toggleHidden() = toggleHiddenApps()
            override fun showMenu(anchor: View, rows: (NebulaPopupMenu) -> Unit) = indexList.showMenu(anchor, rows)
            override fun letters(reveal: IndexReveal) = reveal.letters(viewModel, indexList.across())
            override fun appList(apps: LetterApps, update: Boolean, room: Int) =
                indexList.show(apps, update, room)
            override fun allApps() = showIndex(false)
            override fun close() = hide()
            override fun textColor() = Styles.resolve(context, prefs()).of(SurfaceId.INDEX).text
            override fun bottomInset() = barInsets.bottom
        })
    }

    // A letter's apps in Search by index, in a list of the drawer's own: its
    // look, columns, tap and long press. Set out on its own (IndexApps), only
    // the cells are the drawer's. widthPx: the room it has outside the drawer
    // (Nebula's IndexPiece).
    inner class IndexAppList(private val widthPx: (() -> Int)? = null) {
        private var list: RecyclerView? = null
        private val adapter by lazy { newCellAdapter(inIndex = true).apply { surface = SurfaceId.INDEX } }
        private val width: Int get() = widthPx?.invoke() ?: gridWidthPx(padded = false)
        private var restAt: Int? = null
        private var marksBy: Pair<Set<String>, Boolean>? = null
        private val restLine by lazy { RestLine(context) { it == restAt } }

        // How many apps share a row: a letter's first rows are counted in it
        // (IndexLetters).
        fun across(): Int {
            val prefs = viewModel.state.value.prefs
            val own = IndexApps.of(prefs)?.over(prefs)
            return when {
                own != null -> IndexAppsLayout.columns(context, own, width)
                currentStyle == DrawerStyle.VERTICAL_LIST -> 1
                else -> columnCount(prefs)
            }
        }

        // room: the height its rows share, when they are set on their own.
        // update: only the rows that changed are drawn again. A row whose app is
        // the same isn't, and would keep its hidden mark, or lack one: every row
        // is once what the marks go by has changed.
        fun show(letter: LetterApps, update: Boolean, room: Int): View {
            val apps = letter.items
            val prefs = viewModel.state.value.prefs
            val marks = prefs.privacy.hiddenApps to prefs.search.searchHiddenBadge
            val inPlace = update && marks == marksBy
            marksBy = marks
            val view = list ?: RecyclerView(context).apply {
                itemAnimator = null
                isNestedScrollingEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                this.adapter = this@IndexAppList.adapter
                addItemDecoration(restLine)
            }.also { list = it }
            restAt = letter.restAt
            restLine.color = Styles.resolve(context, prefs).of(SurfaceId.INDEX).text
            // The line can come or go with every row where it was.
            view.invalidate()
            val own = IndexApps.of(prefs)?.over(prefs)
            if (own == null) {
                showAsDrawer(view, apps, prefs, inPlace)
            } else {
                IndexAppsLayout(view, adapter).show(apps, own, width = width, height = room, update = inPlace)
            }
            return view
        }

        private fun showAsDrawer(view: RecyclerView, apps: List<LaunchableApp>, prefs: LauncherPrefs, update: Boolean) {
            val main = binding.drawerRecycler
            val columns = across()
            if (currentStyle == DrawerStyle.PAGED_GRID) {
                sizeIndexTiles(adapter, columns)
                view.setPadding(sidePaddingPx(), 0, sidePaddingPx(), 0)
            } else {
                adapter.displayMode = this@DrawerController.adapter.displayMode
                adapter.tileWidthPx = this@DrawerController.adapter.tileWidthPx
                adapter.tileHeightPx = this@DrawerController.adapter.tileHeightPx
                adapter.tileContentPx = this@DrawerController.adapter.tileContentPx
                adapter.tileCompactPx = this@DrawerController.adapter.tileCompactPx
                view.setPadding(main.paddingLeft, 0, main.paddingRight, 0)
            }
            widthPx?.let {
                view.setPadding(0, 0, 0, 0)
                adapter.tileWidthPx = it() / columns
            }
            lastDisplay?.let { adapter.setDisplay(it.first, it.second, it.third) }
            IndexAppsLayout(view, adapter).setColumns(columns)
            adapter.submit(
                apps, foldersFirst = prefs.drawer.drawerFoldersFirst, order = listOrder(prefs), replace = !update
            )
        }

        // For the panel it is in, in the drawer or on the home screen.
        fun showMenu(anchor: View, rows: (NebulaPopupMenu) -> Unit) {
            onIndexMenu?.invoke(anchor, rows)
        }

        @android.annotation.SuppressLint("NotifyDataSetChanged")
        fun redraw() = adapter.notifyDataSetChanged()

        // Nebula: only the rows of these apps.
        fun redraw(changed: ChangedApps) = adapter.redraw { shows(it, changed) }
    }

    private val indexList = IndexAppList()

    // The paged grid's tiles as its pages have them, at their natural
    // height: a page's rows are cut to fill it, which a letter's few apps
    // don't.
    private fun sizeIndexTiles(adapter: AppDrawerAdapter, columns: Int) {
        adapter.displayMode = AppDrawerAdapter.DisplayMode.TILE
        adapter.tileWidthPx = gridWidthPx() / columns
        adapter.tileHeightPx = 0
        adapter.tileContentPx = pageTiles.contentPx
        adapter.tileCompactPx = pageTiles.compactPx
    }

    fun showIndexSearch() = showIndex(true)

    private fun showIndex(show: Boolean) {
        if (show == indexShowing) return
        if (show) {
            // The index wins over a typed query: its results would show with
            // the tiles once a letter is picked, the keyboard over them.
            binding.drawerSearch.text?.clear()
            hideKeyboardIfShowing()
            showHiddenApps(false)
        }
        indexShowing = show
        val prefs = viewModel.state.value.prefs
        if (StyleConfig.decode(prefs.colors.styleConfig).isOwn(SurfaceId.INDEX)) {
            paintSheet(prefs)
            paintSearchRow(prefs)
            onSurfaceChanged?.invoke()
        }
        showSearchResults(show)
        if (show) {
            binding.drawerSearchResults.visibility = View.GONE
            indexPanel.show()
        } else {
            indexPanel.hide()
            // Its menu's hidden apps were among the rest: the list behind it
            // would have them alone.
            showHiddenApps(false)
        }
        updateFrequentRow()
        updateFastScrollerVisibility()
    }

    // A press while a tab swipe settles (TabSwipeDrag.settle): the settle is
    // hurried and the press held until the list has landed, then played back
    // through the window, so it reaches the tab that shows. The next swipe
    // starts from there, and a tap opens the app under it.
    private val heldTouch = HeldTouch()

    // Every touch event, before it reaches a view; true while it is held.
    fun holdTouch(ev: MotionEvent, replay: (MotionEvent) -> Unit): Boolean =
        heldTouch.take(ev) { tabSwipe?.settle?.hurry(TAB_HURRY_MS) { heldTouch.replay(replay) } == true }

    private val paged: Boolean get() = currentStyle == DrawerStyle.PAGED_GRID

    private fun tabSwipeable(): Boolean {
        val prefs = viewModel.state.value.prefs
        // Nebula: pages have a switch of their own (DrawerPageTabs), and a
        // query's are no tab's.
        val on = if (paged) {
            DrawerPageTabs.on(prefs) && binding.drawerSearch.text.isNullOrEmpty()
        } else {
            !prefs.drawer.drawerTabsNoSwipe
        }
        return on && binding.drawerTabsRow.isVisible && binding.drawerTabs.tabCount >= 2
    }

    // Nebula: whether the pager has a page that way, or a part of one still to
    // go: the swipe is the pager's until its end stands in place.
    private fun canTurnPage(delta: Int): Boolean =
        paged && binding.drawerPager.isVisible && binding.drawerPager.getChildAt(0).canScrollHorizontally(delta)

    // A sideways swipe on the list moves to the neighbouring group tab.
    // Nebula: in the paged style one past the tab's last page or before its
    // first, or anywhere on the list an empty tab shows in their place.
    private fun attachTabSwipe() {
        // From the first layout on, so the All tab's is known before the
        // first swipe. The header rides in the list in a holder of its own,
        // which is what the list stacks.
        listHeader.addOnLayoutChangeListener { header, _, _, _, _, _, _, _, _ ->
            val holder = header.parent as? View
            if (holder != null && holder.parent === binding.drawerRecycler) recordHeaderHeight(holder.height)
        }
        val pages = binding.drawerPager.getChildAt(0) as? RecyclerView
        binding.drawerRecycler.addOnItemTouchListener(
            TabSwipeDrag(
                binding.drawerListContainer,
                object : TabSwipeDrag.Host {
                    override fun swipeable() = tabSwipeable()

                    override fun canPage(delta: Int) = canTurnPage(delta)

                    override fun hasTab(delta: Int) = adjacentTab(delta) != null

                    override fun onOffset(offset: Float) = followTabSwipe(offset)

                    override fun onLanded(delta: Int) {
                        swipeLanding = true
                        selectAdjacentTab(delta)
                        swipeLanding = false
                        // In place either way, also with no change after all
                        // (the bar changed under the finger).
                        slideInTab(0)
                    }

                    override fun animate() = Animations.enabled(viewModel.state.value.prefs)

                    override fun onMoving(moving: Boolean) {
                        if (moving) {
                            // Turning the pages does the same.
                            if (paged && binding.drawerSearch.hasFocus()) hideKeyboard()
                            // A tap's slide-in cut short leaves its fade and
                            // layer, which would clip the neighbour beside it.
                            binding.drawerListContainer.alpha = 1f
                            binding.drawerListContainer.setLayerType(View.LAYER_TYPE_NONE, null)
                        }
                        showFastScroller(!moving)
                    }

                    // A sheet already on the move stays with the finger.
                    override fun holdSheet(hold: Boolean) {
                        behavior.isDraggable = !hold || behavior.state == BottomSheetBehavior.STATE_DRAGGING
                    }

                    override fun putSheetBack() {
                        if (behavior.state != BottomSheetBehavior.STATE_DRAGGING) return
                        // The list's scroll ends first: its end settles the
                        // sheet closed, and this turns it round.
                        binding.drawerRecycler.stopNestedScroll(androidx.core.view.ViewCompat.TYPE_TOUCH)
                        behavior.state = BottomSheetBehavior.STATE_EXPANDED
                    }
                }
            ).also {
                tabSwipe = it
                pages?.addOnItemTouchListener(it)
            }
        )
    }

    // The neighbouring tab's list, beside the drawer's while a swipe moves
    // it, so the tab comes in with the finger the way a home page does. A
    // list of its own in the list's container, a width to that side; the
    // sheet stops clipping the container meanwhile, so it shows there.
    private var peekList: EdgeFadeRecyclerView? = null
    private var peekAdapter: AppDrawerAdapter? = null
    private var peekIndex = -1
    // Nebula: the line under each letter's first rows, in both lists.
    private val restLines = DrawerRestLines()

    // Nebula: what each tab lists.
    private val tabList = DrawerTabList(viewModel) { hiddenAppsShown }
    // Nebula: the drawer's effect on the list and its neighbour.
    private val tabEffect = TabSwipeEffect()
    // The All tab's list header height (top row, sort strip), as last laid
    // out: with no snapshot of it, the neighbour's list starts that far
    // down, so its apps sit where they will once the tab lands.
    private var allHeaderPx = 0

    private fun followTabSwipe(offset: Float) {
        val container = binding.drawerListContainer
        val delta = if (offset < 0) 1 else -1
        val next = if (offset == 0f) null else adjacentTab(delta)
        val fraction = abs(offset) / container.width.coerceAtLeast(1)
        if (paged) pageDots.follow(offset, gone = if (next == null) 0f else fraction)
        if (next == null) {
            hideTabPeek()
            return
        }
        val peek = showTabPeek(next, delta)
        peek.translationX = delta * container.width.toFloat()
        val shown = shownPage() ?: binding.drawerRecycler
        tabEffect.follow(shown, peek, offset, delta)
        // The pager stands in for its page: over the neighbour, or under it.
        binding.drawerPager.translationZ = if (paged) shown.translationZ else 0f
        peekList?.takeIf { it === peek }?.let { cutPeekAtDock(it, next) }
        followDock(offset, next)
        footRow.follow(offset, container.width)
        moveTabIndicator(next, fraction)
    }

    // Nebula: the page in view, null while a list shows.
    private fun shownPage(): RecyclerView? {
        val pager = binding.drawerPager.takeIf { it.isVisible } ?: return null
        val pages = pager.getChildAt(0) as? RecyclerView
        return pages?.findViewHolderForAdapterPosition(pager.currentItem)?.itemView as? RecyclerView
    }

    // The neighbour's list stops at a dock it slides in with, as the list does
    // (clipListAtDock): each frame, as the dock may have only now measured.
    // The list too, the moment its tab changes, or the last tab's cut and fade
    // show for a frame on a tab with no dock. The neighbour's end pads for its
    // own tab's dock: with the list's dock room, a tab with no dock has its
    // last row past its end, faded, until the swipe lands.
    private fun cutPeekAtDock(peek: EdgeFadeRecyclerView, index: Int) {
        val docked = hasDock(index)
        // Nebula: over that dock, a favorites row at the bottom.
        footRow.place(footEdges(peek, if (docked) dockRow.reach else 0), peek = true)
        val cut = maxOf(if (docked) dockRow.reach else 0, footRow.peekCover)
        peek.bottomCut = cut
        peek.fadeBottom = context.dp(LIST_FADE_DP) + if (cut > 0) 0 else listInsetPx
        if (peek !== binding.drawerRecycler) {
            val end = peekEndPx(index)
            if (peek.paddingBottom != end) peek.setPadding(peek.paddingLeft, peek.paddingTop, peek.paddingRight, end)
        }
    }

    private fun hasDock(index: Int): Boolean {
        val dock = DrawerExtras.of(viewModel.state.value.prefs).dock
        return dock.enabled && dock.entriesFor(dockKey(binding.drawerTabs.getTabAt(index)?.tag)).isNotEmpty()
    }

    // The room that tab's list, or its pages, leave at their end.
    private fun peekEndPx(index: Int): Int = binding.drawerRecycler.paddingBottom - dockRow.space - footRow.space +
        footRow.peekSpace + if (hasDock(index)) dockRow.room else 0

    private fun showTabPeek(index: Int, delta: Int): RecyclerView {
        val peek = peekList ?: newTabPeek()
        binding.drawerSheet.clipChildren = false
        val page = if (paged) showPagePeek(index, delta) else null
        if (page != null) {
            peek.visibility = View.GONE
            peekIndex = index
            return page
        }
        if (index != peekIndex || peek.visibility != View.VISIBLE) {
            peekIndex = index
            bindTabPeek(peek, binding.drawerTabs.getTabAt(index)?.tag)
            peek.visibility = View.VISIBLE
        }
        return peek
    }

    // Nebula: the next tab's own page beside the pager, a page of the same
    // kind as the pager's: the tab's first, or its last on the way back. Null
    // for a tab with no pages, which shows its empty state in the list.
    private var pagePeek: PageHolder? = null
    private var pagePeekOf: PagePeek? = null

    // insets: the room over and under its pages.
    private data class PagePeek(val index: Int, val delta: Int, val height: Int, val insets: Pair<Int, Int>)

    private fun showPagePeek(index: Int, delta: Int): RecyclerView? {
        val holder = pagePeek ?: newPagePeek()
        val page = holder.itemView as RecyclerView
        // Each frame, as the dock it stands on may have only now measured.
        val insets = binding.drawerPager.paddingTop to peekEndPx(index)
        val now = PagePeek(index, delta, binding.drawerListContainer.height, insets)
        if (now != pagePeekOf) {
            pagePeekOf = now
            clipPages(false)
            page.layoutParams = pagePeekParams(insets)
            val inner = now.height - insets.first - insets.second
            page.isVisible = drawPagePeek(holder, binding.drawerTabs.getTabAt(index)?.tag, delta, inner)
        }
        return page.takeIf { it.isVisible }
    }

    private fun pagePeekParams(insets: Pair<Int, Int>) = android.widget.FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
    ).apply {
        topMargin = insets.first
        bottomMargin = insets.second
    }

    // An effect can draw a page out of its place (Card stack holds the one it
    // covers still), where the moving pager and its container would cut it off.
    private fun clipPages(clip: Boolean) {
        binding.drawerListContainer.clipChildren = clip
        binding.drawerPager.clipChildren = clip
        binding.drawerPager.clipToPadding = clip
    }

    // Made and its tiles inflated while the drawer is idle, as newTabPeek's.
    private fun newPagePeek(): PageHolder {
        val container = binding.drawerListContainer
        val holder = pagerAdapter.createViewHolder(container, PAGE_TYPE)
        holder.itemView.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        holder.itemView.visibility = View.GONE
        holder.prefill()
        container.addView(
            holder.itemView, container.indexOfChild(binding.drawerPager) + 1, pagePeekParams(0 to 0)
        )
        pagePeek = holder
        return holder
    }

    // Cut as syncPages will cut the tab once it is picked, in innerPx of
    // height; false when it has no pages.
    private fun drawPagePeek(holder: PageHolder, tab: Any?, delta: Int, innerPx: Int): Boolean {
        val prefs = viewModel.state.value.prefs
        val list = checkNotNull(peekAdapter)
        val columns = columnCount(prefs)
        list.setHeader(null)
        fillPeek(list, tab, columns)
        val apps = list.items()
        if (apps.isEmpty() || innerPx <= 0) return false
        // The dock's room there against here.
        val pager = binding.drawerPager
        val moreRoom = pager.paddingBottom - (binding.drawerListContainer.height - pager.paddingTop - innerPx)
        val row = peekPageRow(tab, prefs, moreRoom)
        val rowPx = row?.heightPx ?: 0
        val rows = PageRows.of(pageRows(prefs, innerPx), innerPx, rowPx)
        list.tileWidthPx = gridWidthPx() / columns
        val tiles = PageTileSizes.of(list.measureTile(binding.drawerRecycler), rows, innerPx, rowPx)
        val pages = rows.cut(apps, columns)
        val page = DrawerPageTabs.landing(pages.size, delta)
        val height = if (page == 0) tiles.firstPx else tiles.restPx
        holder.draw(PageLook(pages[page], columns, height, tiles, row.takeIf { page == 0 }))
        return true
    }

    private val peekPageFoot = newPageFoot()

    // That tab's favorites row, as pageRow has the drawer's own; null for none.
    // moreRoomPx: how much more height its rows and pages have to share.
    private fun peekPageRow(tab: Any?, prefs: LauncherPrefs, moreRoomPx: Int): AppDrawerAdapter.PageRow? {
        if (!bindPeekRows(tab, prefs, moreRoomPx) || !footHasRoom(peekRows, moreRoomPx)) return null
        val low = TopRowPlace.atBottom(prefs)
        if (low) peekRows.putIn(peekPageFoot, upward = true)
        val view = if (low) peekPageFoot.also { spacePeekRows() } else peekRowsOver(prefs)
        return AppDrawerAdapter.PageRow(view, pageRowPx(view), atFoot = low)
    }

    private fun hideTabPeek() {
        tabEffect.reset()
        if (peekIndex < 0) return
        peekIndex = -1
        peekList?.visibility = View.GONE
        if (pagePeekOf != null) {
            pagePeekOf = null
            pagePeek?.itemView?.visibility = View.GONE
            binding.drawerPager.translationZ = 0f
            clipPages(true)
        }
        tabIndicatorPoint = null
        binding.drawerSheet.clipChildren = !sheetShadowed
        dockRow.settle()
        barsOverDock.settle(dockRow.space)
        footRow.settle()
        if (paged) pageDots.settle(Animations.duration(viewModel.state.value.prefs, FAST_SCROLLER_FADE_MS))
        // The bar's indicator back under the selected tab.
        val tabs = binding.drawerTabs
        if (tabs.selectedTabPosition >= 0) tabs.setScrollPosition(tabs.selectedTabPosition, 0f, true)
    }

    private fun newTabPeek(): EdgeFadeRecyclerView {
        val recycler = binding.drawerRecycler
        val peek = EdgeFadeRecyclerView(context).apply {
            layoutParams = android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
            clipToPadding = false
            itemAnimator = null
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            // Only ever looked at: the touch stays with the drawer's list.
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            visibility = View.GONE
        }
        val adapter = newCellAdapter()
        peek.adapter = adapter
        restLines.add(peek, adapter)
        // Spare tiles made while the drawer is idle, so the neighbour doesn't
        // inflate a screenful on a swipe's first frame. A pool of its own:
        // a tile belongs to the adapter that made it.
        val columns = columnCount(viewModel.state.value.prefs)
        adapter.sizePool(peek.recycledViewPool, columns)
        if (!paged) adapter.prefillPool(peek, columns)
        binding.drawerListContainer.addView(peek, binding.drawerListContainer.indexOfChild(recycler) + 1)
        peekList = peek
        peekAdapter = adapter
        return peek
    }

    // The All tab's header as it last showed, drawn as the neighbour's: the
    // header is one view, and while another tab shows its top row is gone.
    private var allHeaderSnapshot: android.graphics.Bitmap? = null
    private val peekHeader by lazy {
        android.widget.ImageView(context).apply {
            scaleType = android.widget.ImageView.ScaleType.MATRIX
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    }

    // Taken as the All tab is left; kept as it was when it had scrolled
    // out of sight.
    private fun snapshotAllHeader() {
        val holder = listHeader.parent as? View ?: return
        if (holder.parent !== binding.drawerRecycler || holder.width <= 0 || holder.height <= 0) return
        val reuse = allHeaderSnapshot?.takeIf { it.width == holder.width && it.height == holder.height }
        val bitmap = reuse ?: createBitmap(holder.width, holder.height)
        bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
        holder.draw(android.graphics.Canvas(bitmap))
        allHeaderSnapshot = bitmap
    }

    private fun recordHeaderHeight(px: Int) {
        if (selectedTab == null) allHeaderPx = px
    }

    // The sort strip the neighbour's list draws over its apps. A group
    // tab's header is only that strip (the top row is the All tab's), and
    // the drawer's own is one view, in its list. Room left for it instead
    // came from the last laid-out header height, which a same-height header
    // never reported: the tab came in flush at the top and the strip
    // pushed its apps down once it landed (#464).
    private val peekSortBars by lazy {
        // Nebula: its rule shows under a favorites row of the tab's own.
        DrawerSortBars(context, DrawerRule(context)).apply {
            listBar.layoutParams = android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    // Nebula: the neighbour's own favorites row, while each tab has one, in
    // its list's header as the drawer's own is in listHeader. The rows are
    // bound to that tab, so nothing is remembered of the last time it showed.
    private val peekRows by lazy { DrawerTopRows(context, FrequentAppsRowView(context)) }
    private val peekRowsHeader by lazy {
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    // The neighbour's rows, filled as updateFrequentRow fills the drawer's own,
    // with every icon drawn now; false for none.
    private fun bindPeekRows(tab: Any?, prefs: LauncherPrefs, moreRoomPx: Int = 0): Boolean {
        val apps = if (tabHasRow(tab, prefs) && !isSearching()) topRowApps(prefs, tab) else emptyList()
        peekRows.show(apps.isNotEmpty())
        if (apps.isEmpty()) return false
        val columns = columnCount(prefs)
        val textColor = Styles.resolve(context, prefs).of(SurfaceId.DRAWER).text
        peekRows.bind(rowEntries(apps, draw = true), textColor, columns, rowLook(prefs, columns), gridWidthPx())
        peekRows.fit(topRowsAllowance(moreRoomPx))
        return true
    }

    // The rows over the strip, or the strip alone.
    private fun peekRowsHeader(tab: Any?, prefs: LauncherPrefs): View? {
        val strip = peekStrip(prefs)
        return if (bindPeekRows(tab, prefs)) peekRowsOver(prefs) else strip
    }

    private fun peekRowsOver(prefs: LauncherPrefs): View {
        val place = sortPlace(prefs)
        peekSortBars.show(prefs, place, topRow = true, list = true)
        val header = peekRowsHeader
        val under = peekSortBars.listBar
        peekRows.putIn(header)
        if (under.parent !== header) {
            (under.parent as? ViewGroup)?.removeView(under)
            header.addView(under)
        }
        spacePeekRows()
        return header
    }

    // The room under a tab bar at the top (spaceTopRow), and none at the foot.
    private fun spacePeekRows() {
        (peekRows.first.layoutParams as ViewGroup.MarginLayoutParams).topMargin =
            (binding.drawerFrequentRow.layoutParams as ViewGroup.MarginLayoutParams).topMargin
    }

    // Nebula: a favorites row at the bottom is no part of any header, and a
    // tab's own at the top is drawn anew, whichever tab it is.
    private fun bindPeekFavorites(tab: Any?, prefs: LauncherPrefs): View? {
        if (!TopRowPlace.atBottom(prefs)) return peekRowsHeader(tab, prefs)
        // As it does itself, with its list at a kept place away from its start.
        val atStart = keptPlace(tab, prefs)?.atStart != false
        footRow.showPeek(atStart && bindPeekRows(tab, prefs) && footHasRoom(peekRows))
        return peekStrip(prefs)
    }

    // Whether the All tab's header holds the top row (updateFrequentRow).
    private fun allTopRowShows(prefs: LauncherPrefs): Boolean =
        prefs.drawer.drawerFrequentRow && topRowApps(prefs).isNotEmpty()

    // The header a tab's list shows when it is at most the sort strip: any
    // group tab, and the All tab without its top row. Null for no strip.
    private fun peekStrip(prefs: LauncherPrefs): View? {
        // Nebula: only where the drawer's own has one (DrawerSortPlace).
        val place = sortPlace(prefs)
        if (place != DrawerSortPlace.LIST || !binding.drawerSearch.text.isNullOrBlank()) return null
        peekSortBars.show(prefs, place, topRow = false, list = true)
        peekSortBars.applyColors(Styles.resolve(context, prefs).of(SurfaceId.DRAWER).text)
        return peekSortBars.listBar
    }

    // The neighbour's header and the room left over it: the All tab's
    // header from its snapshot, else room for its top row; otherwise the
    // sort strip, drawn.
    private fun bindPeekHeader(adapter: AppDrawerAdapter, tab: Any?, prefs: LauncherPrefs): Int {
        if (TopRowPlace.atBottom(prefs) || DrawerExtras.of(prefs).topRow.perTab) {
            adapter.setHeader(bindPeekFavorites(tab, prefs))
            return 0
        }
        val snapshot = allHeaderSnapshot.takeIf { tab == null && allHeaderPx > 0 && it?.height == allHeaderPx }
        if (snapshot != null) {
            peekHeader.setImageBitmap(snapshot)
            // The holder it rides in is a FrameLayout, which measures with
            // margins.
            peekHeader.layoutParams = android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, snapshot.height
            )
        }
        val roomForTopRow = snapshot == null && tab == null && allTopRowShows(prefs)
        adapter.setHeader(
            when {
                snapshot != null -> peekHeader
                roomForTopRow -> null
                else -> peekStrip(prefs)
            }
        )
        return if (roomForTopRow) allHeaderPx else 0
    }

    // The tab's apps, laid out as the drawer's list lays them out, from the
    // top, as a tab picked shows them.
    private fun bindTabPeek(peek: EdgeFadeRecyclerView, tab: Any?) {
        // Nebula: as its own list goes (DrawerTabOrder).
        val prefs = prefsOf(tab)
        val list = binding.drawerRecycler
        val adapter = peekAdapter ?: return
        val columns = if (currentStyle == DrawerStyle.VERTICAL_GRID) columnCount(prefs) else 1
        val header = if (paged) 0.also { adapter.setHeader(null) } else bindPeekHeader(adapter, tab, prefs)
        // Nebula: with the room its own letters take, not the showing tab's.
        val room = alphabetRoomPx(tab) - alphabetRoomPx()
        val left = if (prefs.drawer.drawerScrollSide == DrawerScrollSide.LEFT) room else 0
        peek.setPadding(
            list.paddingLeft + left, list.paddingTop + header, list.paddingRight + room - left, list.paddingBottom
        )
        peek.fadeTop = list.fadeTop
        peek.fadeBottom = list.fadeBottom
        adapter.tileWidthPx = this.adapter.tileWidthPx - room / columns
        adapter.tileHeightPx = this.adapter.tileHeightPx
        adapter.tileContentPx = this.adapter.tileContentPx
        adapter.tileCompactPx = this.adapter.tileCompactPx
        val manager = peek.layoutManager as? DrawerLayoutManager
        if (manager == null || manager.spanCount != columns) {
            peek.layoutManager = DrawerLayoutManager(context, columns).apply {
                spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int): Int = adapter.spanSizeAt(position, spanCount)
                }
            }
        }
        (peek.layoutManager as? DrawerLayoutManager)?.stand(prefs)
        fillPeek(adapter, tab, columns)
        // Nebula: its rows measured as they are once it lands, over the height
        // refreshGridRows last shared: with this tab's measure its icons
        // jumped as the swipe ended.
        if (currentStyle == DrawerStyle.VERTICAL_GRID) shareGridRows(adapter, prefs, IconFitRoom.drawerHeightPx)
        // The neighbour slides in where it will land: its kept place, or the top.
        val kept = keptPlace(tab, prefs)?.list
        if (kept != null) peek.layoutManager?.onRestoreInstanceState(kept) else peek.scrollToPosition(0)
    }

    // What the tab lists, in its own order, drawn as the drawer's list is.
    private fun fillPeek(adapter: AppDrawerAdapter, tab: Any?, columns: Int) {
        val prefs = prefsOf(tab)
        adapter.displayMode = this.adapter.displayMode
        lastDisplay?.let { adapter.setDisplay(it.first, it.second, it.third) }
        val content = tabContent(tab, prefs)
        adapter.emptyState = content.emptyState
        adapter.customOrder = customOrder(tab, prefs)
        adapter.leftOut = pinsLeftOut(tab)
        adapter.letterList = letterList(prefs)
        adapter.columns = columns
        adapter.submit(content.apps, content.folders, prefs.drawer.drawerFoldersFirst, listOrder(prefs), replace = true)
    }

    // The bar's indicator slides with the swipe, as a pager's tabs do, and
    // stays put for a wrap past the end (Loop tabs).
    private fun moveTabIndicator(next: Int, fraction: Float) {
        val tabs = binding.drawerTabs
        val current = tabs.selectedTabPosition
        if (current < 0 || abs(next - current) != 1) return
        val f = fraction.coerceIn(0f, 1f)
        val point = if (next > current) current to f else next to 1f - f
        tabIndicatorPoint = point
        // The labels' highlight goes over at the halfway point with the
        // indicator, rather than only once the swipe has landed.
        tabs.setScrollPosition(point.first, point.second, true)
    }

    // Where a swipe has the indicator, while one does: tab and offset.
    private var tabIndicatorPoint: Pair<Int, Float>? = null

    // TabLayout snaps its indicator to the nearest whole tab on every layout
    // of its strip, and the highlight going over halfway lays it out: the
    // pill showed at the swipe's far tab for a frame. Put back where the
    // swipe has it, in the same layout, before that frame is drawn.
    private fun holdTabIndicatorThroughLayout() {
        val tabs = binding.drawerTabs
        tabs.getChildAt(0)?.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            tabIndicatorPoint?.let { (tab, offset) -> tabs.setScrollPosition(tab, offset, false) }
        }
    }

    // The tab that way from the selected one, or null at an end with Loop
    // tabs off. Nebula: and where the drag has turned back over the pages of
    // this one.
    private fun adjacentTab(delta: Int): Int? {
        if (canTurnPage(delta)) return null
        val tabs = binding.drawerTabs
        val current = (0 until tabs.tabCount).indexOfFirst { tabs.getTabAt(it)?.isSelected == true }
        return DrawerPageTabs.beside(current, tabs.tabCount, delta, viewModel.state.value.prefs.drawer.drawerTabsLoop)
    }

    private fun selectAdjacentTab(delta: Int) {
        val tab = adjacentTab(delta)?.let(binding.drawerTabs::getTabAt) ?: return
        // The swipe's own way, so a wrap still slides in from the side the
        // finger came from rather than from the far end.
        swipeDirection = delta
        if (paged) pageSwipe = delta
        tab.select()
        pageSwipe = 0
        if (paged && binding.drawerSheet.accessibilityPaneTitle != null) {
            updatePageTitle(entering = false, tab = tab.contentDescription ?: tab.text)
        }
    }

    // A tab the user switches to slides in from its side and fades up:
    // from the right for a later tab (or a swipe left), from the left for
    // an earlier one. Not while the drawer is still opening, a query
    // filters the list, or Nebula's animations are off.
    //
    // A swipe's tab (TabSwipeDrag) has already slid in beside the list: the
    // list takes its place and the neighbour goes.
    private fun slideInTab(direction: Int) {
        val prefs = viewModel.state.value.prefs
        val list = binding.drawerListContainer
        list.animate().cancel()
        val filtering = searchingExternally || binding.drawerSearch.text?.isNotEmpty() == true
        val still = !Animations.enabled(prefs) || progress < 1f || list.width == 0
        val inPlace = swipeLanding || direction == 0
        if (inPlace || still || filtering) {
            list.translationX = 0f
            list.alpha = 1f
            list.setLayerType(View.LAYER_TYPE_NONE, null)
            hideTabPeek()
            showFastScroller(true)
            return
        }
        showFastScroller(false)
        // A layer for the fade: without one, every frame drew the whole list
        // offscreen (about 20ms a frame on the Samsung).
        list.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        list.translationX = direction * list.width * TAB_SLIDE_FRACTION
        list.alpha = 0f
        slideInDock(direction, Animations.duration(prefs, TAB_SLIDE_MS))
        footRow.slideIn(direction, TAB_SLIDE_FRACTION, Animations.duration(prefs, TAB_SLIDE_MS))
        list.animate().setDuration(Animations.duration(prefs, TAB_SLIDE_MS))
            .setInterpolator(Motion.OUT)
            .translationX(0f).alpha(1f)
            .withEndAction {
                list.setLayerType(View.LAYER_TYPE_NONE, null)
                showFastScroller(true)
            }
            .start()
    }

    // The fast scrollbar rides in the list's container, so a tab's slide
    // would carry it sideways: gone while the list moves, back once it is
    // in place.
    private fun showFastScroller(show: Boolean) {
        for (scroller in listOf(binding.drawerFastScroller, binding.drawerAlphabetScroller)) {
            scroller.animate().cancel()
            if (show) {
                scroller.animate().alpha(1f).setInterpolator(Motion.OUT)
                    .setDuration(Animations.duration(viewModel.state.value.prefs, FAST_SCROLLER_FADE_MS))
                    .start()
            } else {
                scroller.alpha = 0f
            }
        }
    }

    // drawerPullSearch pref: dragging on past the end of the list opens the
    // search window over the drawer, as the reference launcher's Pull to
    // search opens its search window, or Search by index in the list's
    // place. Observe-only like the tab swipe: the anchor is taken the moment
    // the list stops being able to scroll further, so only the genuine
    // overscroll distance counts.
    private var pullToSearch = false
    private var pullOpensIndex = false

    // The search window is up over the drawer (pull to search), or has just
    // gone and its keyboard is still on its way down. That keyboard is the
    // window's: the drawer kept making room for it, and its list and search
    // row jumped under the window and back as it went (#619).
    private var searchOver = false
    private var searchLeaving = false

    fun coverWithSearch(covered: Boolean) {
        if (covered == searchOver) return
        searchOver = covered
        searchLeaving = !covered
    }

    private fun attachPullToSearch() {
        binding.drawerRecycler.addOnItemTouchListener(newPullToSearchListener())
    }

    // Nebula: the way a swipe over the pages went to the tab being picked, 1
    // the next and -1 the previous (DrawerPageTabs.landing); else 0.
    private var pageSwipe = 0

    // Such a swipe came in on the tab's last page. Its favorites row or its
    // dock may take their room only at the next layout, and the pages cut anew
    // for that can be one more: the last one is where it stays.
    private var onLastPage = false
    private val pagesCut = Runnable { onLastPage = false }

    private fun holdLastPage(hold: Boolean) {
        binding.drawerPager.removeCallbacks(pagesCut)
        onLastPage = hold
        if (hold) binding.drawerPager.postDelayed(pagesCut, PAGES_CUT_MS)
    }

    // Observe before the parent pager can intercept a diagonal move and
    // cancel the page's close listener. Always deliver the lift to release it.
    private val pageGuard = PageSwipeGuard(binding.drawerPager, drawer = true) {
        windowTitle != null && binding.drawerPager.isShown && !isClosing && tabSwipe?.leaving != true
    }

    fun onPageTouch(event: MotionEvent) = pageGuard.onTouch(event)

    // The paged style's swipe down to close. The sheet behavior closes the
    // other styles through their list's nested scrolls, but a page doesn't
    // scroll, and the behavior's own grab never finds the sheet under the
    // finger (the full-screen drag layer sits above it), so a swipe down on
    // the pages left the drawer open. Once a drag reads as down, the page
    // hands it to the sheet as a close pull (beginClosePull). A pull that
    // turns sideways goes back.
    // Lint can't follow the tracker into finish(), which recycles it on
    // every lift and cancel.
    @android.annotation.SuppressLint("Recycle")
    private fun newPageSwipeClose(): RecyclerView.OnItemTouchListener {
        // The slop the other styles' sheet starts at: at half of it, the dip
        // a page swipe can start with closed the drawer (#427). Zoom and Fade
        // close outright, with nothing to take back, so they wait until the
        // drag is as long as one that turns the page.
        val config = android.view.ViewConfiguration.get(context)
        val slop = config.scaledTouchSlop
        val outrightSlop = config.scaledPagingTouchSlop
        var downX = 0f
        var downY = 0f
        var pulling = false
        var velocity: android.view.VelocityTracker? = null
        // In screen coordinates: the page rides down with the sheet, so in
        // its own the finger hardly moves and every lift read as no fling.
        fun track(e: MotionEvent) {
            val screen = MotionEvent.obtain(e)
            screen.setLocation(e.rawX, e.rawY)
            velocity?.addMovement(screen)
            screen.recycle()
        }
        fun finish(rv: RecyclerView, cancelled: Boolean) {
            val tracker = velocity
            tracker?.computeCurrentVelocity(VELOCITY_UNITS_MS)
            if (pulling) endPull(tracker?.yVelocity ?: 0f, cancelled)
            pulling = false
            tracker?.recycle()
            velocity = null
            rv.parent?.requestDisallowInterceptTouchEvent(false)
        }
        return object : RecyclerView.OnItemTouchListener {
            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = e.rawX
                        downY = e.rawY
                        pulling = false
                        velocity?.recycle()
                        velocity = android.view.VelocityTracker.obtain()
                        track(e)
                    }
                    MotionEvent.ACTION_MOVE -> {
                        track(e)
                        val dx = e.rawX - downX
                        val dy = e.rawY - downY
                        val closeSlop = if (transition.slides) slop else outrightSlop
                        if (dy > closeSlop &&
                            PageSwipeGuard.isVerticalSwipe(dx, dy, closeSlop.toFloat(), pageGuard.exploring) == true &&
                            beginClosePull()
                        ) {
                            pulling = true
                            rv.parent?.requestDisallowInterceptTouchEvent(true)
                            pullTo(-dy)
                            return true
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> finish(rv, cancelled = false)
                }
                return false
            }

            override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {
                track(e)
                when (e.actionMasked) {
                    MotionEvent.ACTION_MOVE -> {
                        val dx = e.rawX - downX
                        val dy = e.rawY - downY
                        if (pulling &&
                            PageSwipeGuard.isVerticalSwipe(dx, dy, slop.toFloat(), pageGuard.exploring) == false
                        ) {
                            // The page keeps the touch until the lift. Let
                            // go of now, the hidden widget sheet (edit
                            // mode's) could take it and slide up.
                            pulling = false
                            endPull(0f)
                        }
                        if (pulling) pullTo(-dy)
                    }
                    MotionEvent.ACTION_UP -> finish(rv, cancelled = false)
                    MotionEvent.ACTION_CANCEL -> finish(rv, cancelled = true)
                }
            }

            override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) = Unit
        }
    }

    // Built per list: the paged style's pages are their own RecyclerViews, and
    // each needs its own anchor state.
    private fun newPullToSearchListener(): RecyclerView.OnItemTouchListener {
        val threshold = binding.root.resources.displayMetrics.density * PULL_TO_SEARCH_DP
        var anchorX = 0f
        var anchorY = -1f
        var armed = false
        return object : RecyclerView.SimpleOnItemTouchListener() {
            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        anchorY = -1f
                        armed = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (!pullToSearch) return false
                        if (rv.canScrollVertically(1)) {
                            // Still scrollable content below: not an overscroll.
                            anchorY = -1f
                            armed = false
                            return false
                        }
                        if (anchorY < 0f) {
                            anchorX = e.x
                            anchorY = e.y
                            return false
                        }
                        // Arm on the threshold but fire only on release,
                        // with the list let go of. Up more than sideways: a
                        // page swipe that rose on its way (the paged style's
                        // pages never scroll, so they are always at the end)
                        // turns the page, not search on.
                        val dy = anchorY - e.y
                        armed = dy > threshold && dy > abs(e.x - anchorX)
                    }
                    MotionEvent.ACTION_UP -> {
                        val fire = armed && pullToSearch && !isClosing
                        anchorY = -1f
                        armed = false
                        if (fire) {
                            if (pullOpensIndex) showIndexSearch() else onPullSearch()
                        }
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        anchorY = -1f
                        armed = false
                    }
                }
                return false
            }
        }
    }

    // The list enters DRAGGING even when the sheet consumes the whole
    // gesture. Only dismiss the keyboard independently if rows actually move.
    private fun newScrollKeyboardHider(): RecyclerView.OnScrollListener =
        object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (dy != 0 && rv.scrollState == RecyclerView.SCROLL_STATE_DRAGGING &&
                    binding.drawerSearch.hasFocus()
                ) {
                    hideKeyboard()
                }
            }
        }

    // Edge-to-edge: the sheet's background runs under the system bars while
    // everything inside it pads clear of them. Re-applied from applyStyle too,
    // because which edge the search row and tab bar sit on decides who carries
    // the bottom inset.
    private var barInsets: androidx.core.graphics.Insets = androidx.core.graphics.Insets.NONE

    // The activity pushes the window insets it resolves here directly. The
    // sheet's own listener below is left in place, but a listener installed
    // on the CoordinatorLayout root replaces that ViewGroup's dispatch to its
    // children, so the sheet cannot rely on being told: in landscape that
    // left the last column of icons running under a side navigation bar.
    fun setSystemInsets(insets: androidx.core.graphics.Insets, corners: ScreenCorners) {
        sheetCorners.screen = corners
        if (insets == barInsets) return
        barInsets = insets
        applyInsetPadding()
        // The column count is derived from the width the sheet is left with.
        appliedStyle = null
        applyStyle(viewModel.state.value.prefs)
    }

    // Swaps the drawer's list (grid or pager, and the tab bar) for the search
    // results and back.
    private fun showSearchResults(show: Boolean) {
        if (show == searchingExternally) return
        searchingExternally = show
        binding.drawerSearchResults.visibility = if (show) View.VISIBLE else View.GONE
        applyListVisibility()
        if (show) {
            if (binding.drawerTabsRow.isVisible) {
                tabsHiddenForSearch = true
                binding.drawerTabsRow.visibility = View.GONE
            }
        } else if (tabsHiddenForSearch) {
            tabsHiddenForSearch = false
            binding.drawerTabsRow.visibility = View.VISIBLE
        }
        updatePrivateBar()
        updateWorkViews()
        // Hiding the recents header before hiding the grid shifts all its
        // rows up for a frame and changes the scroll position on return.
        updateFrequentRow()
        updateFastScrollerVisibility()
    }

    // Exactly one of the three lists shows: the results while searching,
    // else the pager for the paged style, else the grid.
    private fun applyListVisibility() {
        val paged = currentStyle == DrawerStyle.PAGED_GRID
        // A paged drawer with nothing to page (an empty tab, no matches)
        // shows the flat list, where the empty state and the search rows live.
        val pagedEmpty = paged && adapter.items().isEmpty()
        binding.drawerRecycler.visibility =
            if (searchingExternally || (paged && !pagedEmpty)) View.GONE else View.VISIBLE
        binding.drawerPager.visibility =
            if (!searchingExternally && paged && !pagedEmpty) View.VISIBLE else View.GONE
        pageDots.show(viewModel.state.value.prefs)
    }

    private fun liftSearchRow() {
        val lifted = searchAtBottom && binding.drawerSearch.hasFocus() &&
            android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R
        if (lifted == searchRowLifted) return
        searchRowLifted = lifted
        applyInsetPadding()
    }

    private fun positionSearchRow() {
        val row = binding.drawerSearchRow
        // Nebula: or with the tabs over the dock (DrawerBarsOverDock).
        barsOverDock.held = row.takeIf { searchRowLifted }
        if (!searchRowLifted && row !in barsOverDock.bars) row.translationY = 0f
        barsOverDock.place(dockRow.space, barSlideMs)
        if (searchRowLifted) row.translationY = (barInsets.top - row.top).toFloat()
    }

    // Whether the list is the sheet's top child, nothing shown above it.
    private fun listOnTop(): Boolean {
        val sheet = binding.drawerSheet
        for (i in 0 until sheet.indexOfChild(binding.drawerListContainer)) {
            if (sheet.getChildAt(i).isVisible) return false
        }
        return !searchRowLifted
    }

    private var appliedListOnTop = false

    // The navigation bar's room at the list's foot, as last laid out.
    private var listInsetPx = 0

    // The list draws nothing under a dock over its foot (DrawerDockRow
    // .cover): its rows fade out into the row above it. It keeps its
    // height, so a tab with no dock and one with a dock line up; only the
    // cut moves. Its bottom fade then has no navigation bar to take in.
    private fun clipListAtDock(listInset: Int) {
        listInsetPx = listInset
        val list = binding.drawerRecycler
        // Nebula: or under a favorites row at the bottom, over that dock.
        val cover = footRow.cover(dockRow.cover)
        list.bottomCut = cover
        val inset = if (dockRow.cover > 0) 0f else listInset * if (footRow.on) footRow.gone else 1f
        list.fadeBottom = context.dp(LIST_FADE_DP) + inset.toInt()
    }

    private fun applyInsetPadding() {
        val rowBelowList = searchAtBottom && !searchRowLifted
        // Nebula: a dock or tab bar at the foot comes up over the keyboard
        // too, as a search row there does, rather than opening under it.
        val footOverKeyboard = !rowBelowList && keyboardHeight > 0 && barBelowList()
        val sheetOverKeyboard = rowBelowList || footOverKeyboard
        val keyboardInset = if (sheetOverKeyboard) keyboardHeight else 0
        // A row resting at the bottom takes the navigation bar's inset itself,
        // unless the keyboard, which covers that bar, is under it.
        val rowOnNavBar = rowRestsOnNavBar(rowBelowList, keyboardInset)
        val navUnder = if (keyboardInset > 0) 0 else barInsets.bottom
        val listInset = if (sheetOverKeyboard) 0 else barInsets.bottom
        val liftedRow = if (searchRowLifted) liftedRowPx() else 0
        // The drawer's own padding settings: the sides pull the columns in,
        // top and bottom the rows (the share-out in refreshGridRows and the
        // page cut in pageRows both measure inside it).
        val prefs = viewModel.state.value.prefs
        val sidePad = context.dp(prefs.drawer.drawerPaddingH)
        // Nebula: room for the letter column on its side, so the icons
        // don't sit under the letters.
        val letterRoom = alphabetRoomPx()
        appliedLetterRoom = letterRoom
        val roomLeft = if (prefs.drawer.drawerScrollSide == DrawerScrollSide.LEFT) letterRoom else 0
        val roomRight = letterRoom - roomLeft
        // Nebula: each end by its own (DrawerAppsRoom).
        val (topPad, bottomPad) =
            placeTabsInPadding(DrawerAppsRoom.of(prefs, tabs = binding.drawerTabsRow.isVisible), navUnder)
        // With nothing above it, the list runs up under the status bar and
        // comes to rest below it, as at the bottom (#513). Anything above the
        // list keeps the sheet's own room for the bar.
        val listOnTop = listOnTop()
        appliedListOnTop = listOnTop
        val listTopInset = if (listOnTop) barInsets.top else 0
        binding.drawerSheet.setPadding(
            barInsets.left,
            if (listOnTop) 0 else barInsets.top + liftedRow,
            barInsets.right,
            keyboardInset
        )
        // The results pad past a keyboard that covers them (the field at the
        // top), so their last rows scroll up above it: a list that nearly
        // fit couldn't be dragged otherwise (#284, #594). A field at the
        // bottom already sits the sheet above it.
        val resultsInset = if (sheetOverKeyboard) listInset else maxOf(listInset, keyboardHeight)
        val listTop = topPad + listTopInset
        padResults(listTop, context.dp(18) + resultsInset)
        // clipToPadding is false, so the list scrolls under the navigation bar
        // and comes to rest above it.
        // A dock over the list's foot adds its room there (DrawerDockRow.space).
        // So does a favorites row at the bottom (DrawerFootRow.space).
        val footRoom = dockRow.space + footRow.space
        val listEnd = context.dp(DrawerPageDots.ROOM_DP) + listInset + bottomPad + footRoom
        binding.drawerRecycler.setPadding(sidePad + roomLeft, listTop, sidePad + roomRight, listEnd)
        // A page doesn't scroll, so the paged style keeps its pages where the
        // list comes to rest, and cuts them to fit there (syncPages). The
        // sides pad each page instead (PageHolder), so a page effect still
        // runs edge to edge.
        binding.drawerPager.setPadding(0, listTop, 0, listEnd)
        // Rows fade out towards both ends of the list. The bottom fade takes
        // in the navigation bar the list scrolls under, so a row is all but
        // gone by the time it is behind the buttons.
        for (list in listOf(binding.drawerRecycler, binding.drawerSearchResults)) {
            list.fadeTop = context.dp(LIST_FADE_DP) + listTopInset
            list.fadeBottom = context.dp(LIST_FADE_DP) + listInset
        }
        // The letters and the scrollbar run on beside that row, as they do
        // beside one at the top: it comes and goes under a finger on them.
        padScrollers(topPad + listTopInset, listInset + bottomPad + dockRow.space)
        padFoot(rowOnNavBar, navUnder)
        placePadlock()
        // After the dock's own inset, which its cover takes in.
        clipListAtDock(listInset)
        positionSearchRow()
        coverFoot(keyboardHeight - keyboardInset - listInset)
    }

    // Nebula: results at their start stay there. The tabs over them go as
    // they show, and the room for the status bar moves from the sheet to the
    // list: its rows kept their place on the screen, the first ones behind the
    // status bar where there were more than fit (#27).
    private fun padResults(top: Int, bottom: Int) {
        val list = binding.drawerSearchResults
        if (list.paddingTop == top && list.paddingBottom == bottom) return
        val up = (list.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager)?.reverseLayout == true
        val atStart = !list.canScrollVertically(if (up) 1 else -1)
        list.setPadding(0, top, 0, bottom)
        if (atStart) list.scrollToPosition(0)
    }

    // Nebula: how much of the list's foot an open keyboard is over, past the
    // navigation bar's room: apps at the bottom (DrawerGrow) stand above it,
    // or a drawer that opens with the keyboard would hide the few it has.
    private var footCovered = 0

    private fun coverFoot(px: Int) {
        val now = px.coerceAtLeast(0)
        if (now == footCovered) return
        footCovered = now
        binding.drawerRecycler.requestLayout()
        val pages = binding.drawerPager.getChildAt(0) as? ViewGroup ?: return
        for (index in 0 until pages.childCount) pages.getChildAt(index).requestLayout()
    }

    // Nebula: where a list's apps, or a page's, stand while they leave room.
    private fun DrawerLayoutManager.stand(prefs: LauncherPrefs) {
        grow = DrawerGrow.shown(prefs)
        covered = { footCovered }
    }

    // Nebula: the scrollbar and the letters stop above a dock, as the list's
    // rows do. above, below: what the list keeps clear at each end.
    private fun padScrollers(above: Int, below: Int) {
        for (scroller in listOf(binding.drawerFastScroller, binding.drawerAlphabetScroller)) {
            scroller.setPadding(0, context.dp(12) + above, 0, context.dp(12) + below)
        }
    }

    // Nebula: the room the bar's page sets round it (DrawerBarRoom).
    private fun searchRowRoom(bar: DrawerSearchBarConfig) =
        DrawerBarRoom.of(bar, atBottom = searchAtBottom, lifted = searchRowLifted).let {
            val width = BarWidth.drawerBar(viewModel.state.value.prefs, BarWidth.screenDp(context))
            it.copy(side = width.drawn(it.side))
        }

    private fun searchBarConfig(): DrawerSearchBarConfig =
        SearchBarConfig.decode(viewModel.state.value.prefs.search.searchBarConfig).drawer

    private fun liftedRowPx(): Int {
        val bar = searchBarConfig()
        return context.dp(searchRowRoom(bar).rowHeight(SearchBarHeight.of(context, bar), buttons = true))
    }

    // The search row, the tab bar and the dock, each clear of the
    // navigation bar where it is the one resting on it.
    private fun padFoot(rowOnNavBar: Boolean, navUnder: Int) {
        val rowOverDock = binding.drawerSearchRow in barsOverDock.bars
        // The field, as tall as it is set, in the room set for it.
        val room = searchRowRoom(searchBarConfig())
        binding.drawerSearchRow.setPadding(
            context.dp(room.side),
            context.dp(room.top),
            context.dp(room.side),
            context.dp(room.bottom) + if (rowOnNavBar && !rowOverDock) barInsets.bottom else 0
        )
        // Nebula: outside the row where the dock is drawn under it, so that
        // the room isn't drawn between the two.
        val rowMargin = if (rowOnNavBar && rowOverDock) barInsets.bottom else 0
        marginUnder(binding.drawerSearchRow, rowMargin)
        val tabsRest = if (tabsOnNavBar()) navUnder else 0
        val tabsMargin = if (tabsOverDock()) tabsRest else 0
        binding.drawerTabsRow.setPadding(0, 0, 0, tabsRest - tabsMargin)
        barsOverDock.navUnder = if (binding.drawerTabsRow.isVisible) maxOf(rowMargin, tabsMargin) else rowMargin
        placeDockInset(navUnder)
        placeFootRow(navUnder)
    }

    // Nebula: the favorites row at the bottom, on the dock, or without one
    // clear of the navigation bar.
    private fun placeFootRow(navUnder: Int) {
        val list = binding.drawerRecycler
        val under = dockRow.cover.takeIf { it > 0 } ?: if (atFoot(footRow.view)) navUnder else 0
        footUnder = if (atFoot(footRow.view)) navUnder else 0
        footRow.place(footEdges(list, under))
    }

    // What is under that row on a tab with no dock.
    private var footUnder = 0

    // dock: that tab's, with what is under it.
    private fun footEdges(list: View, dock: Int) =
        DrawerFootRow.Edges(list.paddingLeft, list.paddingRight, under = dock.takeIf { it > 0 } ?: footUnder)

    // Nebula: the drawer dock at the foot, clear of the navigation bar. A tab
    // bar at the bottom with no tabs in it comes after the dock in the sheet
    // and shows nothing there; one a search put away is coming back.
    private fun placeDockInset(navUnder: Int) {
        dockRow.footInset = if (atFoot(dockRow.view)) navUnder else 0
    }

    private fun marginUnder(row: View, px: Int) {
        val room = row.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (room.bottomMargin == px) return
        room.bottomMargin = px
        row.layoutParams = room
    }

    private fun tabsOverDock(): Boolean = binding.drawerTabsRow in barsOverDock.bars

    // Whether the tabs' row is the lowest at the foot, over the dock or under
    // it: over the keyboard, which covers the navigation bar, with no room.
    private fun tabsOnNavBar(): Boolean {
        val sheet = binding.drawerSheet
        return sheet.indexOfChild(binding.drawerTabsRow) == sheet.childCount - 1
    }

    // Nebula: one over the dock does too, but for a tab bar under it.
    private fun rowRestsOnNavBar(rowBelowList: Boolean, keyboardInset: Int): Boolean {
        val sheet = binding.drawerSheet
        val tabs = binding.drawerTabsRow
        val tabsUnder = tabs.isVisible && sheet.indexOfChild(tabs) > sheet.indexOfChild(binding.drawerSearchRow)
        return rowBelowList && keyboardInset == 0 && !tabsUnder
    }

    // Whether nothing shows under it in the sheet but the dock.
    private fun atFoot(view: View): Boolean {
        val sheet = binding.drawerSheet
        return (sheet.indexOfChild(view) + 1 until sheet.childCount).map(sheet::getChildAt).none { below ->
            val shows = below.isVisible && below !== dockRow.view
            shows || (below === binding.drawerTabsRow && tabsHiddenForSearch)
        }
    }

    // Nebula: whether the dock, the favorites row or the tab bar shows below
    // the list, at the sheet's foot, where an open keyboard would cover it.
    private fun barBelowList(): Boolean {
        val sheet = binding.drawerSheet
        val list = sheet.indexOfChild(binding.drawerListContainer)
        return footRow.on || listOf(dockRow.view, binding.drawerTabsRow).any {
            it.isVisible && sheet.indexOfChild(it) > list
        }
    }

    // A tab bar at either end has its own room outside it, between it and the
    // search row or the screen edge, and the list its own inside it
    // (DrawerAppsRoom). navUnder: the navigation bar's, for one over the dock.
    // Returns the list's top and bottom padding.
    private fun placeTabsInPadding(room: DrawerAppsRoom.Room, navUnder: Int): Pair<Int, Int> {
        val tabs = binding.drawerTabsRow
        val sheet = binding.drawerSheet
        val outside = context.dp(room.tabs)
        val below = sheet.indexOfChild(tabs) > sheet.indexOfChild(binding.drawerListContainer)
        (tabs.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            val top = if (below) 0 else outside
            val nav = if (tabsOnNavBar() && tabsOverDock()) navUnder else 0
            val bottom = if (below) outside + nav else 0
            if (lp.topMargin != top || lp.bottomMargin != bottom) {
                lp.topMargin = top
                lp.bottomMargin = bottom
                tabs.layoutParams = lp
            }
        }
        spaceTopRow()
        return Pair(context.dp(room.over), context.dp(room.under))
    }

    // Under a tab bar the top row keeps as much room above its icons as it
    // has between its labels and the rule under it; its own padding alone
    // left them close to the tabs. The search field brings its own room.
    // Nebula: also from placeTopRows, or a row moved to the bottom kept it.
    private fun spaceTopRow() {
        val sheet = binding.drawerSheet
        val tabs = binding.drawerTabsRow
        val at = sheet.indexOfChild(tabs)
        // Nebula: with the field between them, that is what is over the row.
        val field = binding.drawerSearchRow.isVisible && sheet.indexOfChild(binding.drawerSearchRow) > at
        val underTabs = tabs.isVisible && at < sheet.indexOfChild(binding.drawerListContainer) &&
            !(field && !searchAtBottom)
        val row = binding.drawerFrequentRow
        val lp = row.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val inHeader = !TopRowPlace.atBottom(viewModel.state.value.prefs)
        val top = if (underTabs && inHeader) context.resources.getDimensionPixelSize(R.dimen.space_ms) else 0
        if (lp.topMargin == top) return
        lp.topMargin = top
        row.layoutParams = lp
    }

    // The recents row scrolls away with the app list rather than sitting
    // fixed above it, so the row and its hairline ride as the list's first,
    // full-width item. Nebula: in the paged style as the first page's
    // (pageRow), or with no row the strip alone above the pages. Built with the controller, before init: taken
    // out of the sheet on first use instead, as it once was, that could land
    // inside the sheet's view-state restore and crash it.
    // Nebula: what the Sort button picked, until the drawer closes.
    private val passingSort = PassingSort()

    // The sort picker rides in the same header, with the hairline, over the
    // list.
    // Nebula: or in the tabs' row or the search row (DrawerSortPlace).
    private val sortBars = DrawerSortBars(
        context, binding.drawerFrequentDivider,
        mapOf(
            DrawerSortPlace.TABS_START to binding.drawerTabsSortStart,
            DrawerSortPlace.TABS_END to binding.drawerTabsSortEnd,
            DrawerSortPlace.BAR_START to binding.drawerSortButtonStart,
            DrawerSortPlace.BAR_BESIDE_END to binding.drawerSortButtonEnd
        ),
        DrawerSortBars.Picker({ prefsOf(selectedTab) }, ::pickSort)
    )

    // Nebula: the top row and the ones under it, all in that header.
    private val topRows = DrawerTopRows(context, binding.drawerFrequentRow)

    // Nebula: the rows' cells as places among the pinned apps, for a drag.
    private val topRowCells by lazy {
        val prefs = { viewModel.state.value.prefs }
        val grid = TopRowGrid(topRows::shownRows) { columnCount(prefs()) }
        TopRowCells(viewModel, grid, ::dockTab) { topRowApps(prefs()) }
    }
    private val topRowsRoom = TopRowsRoom()

    private val listHeader: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        binding.drawerSheet.removeView(binding.drawerFrequentRow)
        topRows.putIn(this)
        addView(sortBars.listBar)
    }

    // The private space's header at the end of the list while the tab bar
    // is off (privateSectionActive); the list holds it, as it does the
    // header above.
    // Inflated without a parent: the recycler has no layout manager yet to
    // make its layout params.
    private val privateSection =
        com.jwlei.nebula.databinding.ViewDrawerPrivateSectionBinding.inflate(
            android.view.LayoutInflater.from(context)
        ).apply {
            root.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

    // Unlocked from the section: the list goes down to the space's apps
    // once they arrive.
    private var revealPrivateSection = false

    // Nebula: says how many apps the typed filter leaves (SearchSpeech).
    private val filterSpeech = SearchSpeech()

    // Nebula: the count an app's badge shows (ItemIcons), for its spoken name.
    var badgeCount: (LaunchableApp) -> Int = { 0 }
    var showsNew: (LaunchableApp) -> Boolean = { false }

    // Nebula: the paged style's page indicator, under its pages.
    private val pageDots = DrawerPageDots(binding.drawerPageIndicator, binding.drawerPager)

    // Nebula: the drawer dock (DrawerDockRow), with the top row: whatever
    // brings that up to date brings the dock too.
    private val dockRow = DrawerDockRow(context).apply {
        // The list pads its end for a dock over it, and stops when none: at
        // once, in the frame the dock comes or goes, unless a layout pass is
        // running, which padding can't change.
        onSpaceChanged = { if (view.isInLayout) view.post { applyInsetPadding() } else applyInsetPadding() }
        // Its empty part held: a shortcut or a widget to add.
        view.setOnLongClickListener { panel ->
            dockItems?.addMenu(panel)
            dockItems != null
        }
    }

    // Nebula: the search bar and the tabs over that dock, where they are so.
    private val barsOverDock = DrawerBarsOverDock { dockRow.view }

    // Nebula: a pull down on those rows, as the pages have it.
    private val footPull = newPageSwipeClose()

    // Nebula: the favorites row with its Position at Bottom, over a list.
    private val footRow = DrawerFootRow(
        context, topRows, peekRows,
        DrawerFootRow.Gestures(binding.drawerRecycler) { listOfNotNull(footPull, tabSwipe) }
    ).apply {
        onSpaceChanged = { if (view.isInLayout) view.post { applyInsetPadding() } else applyInsetPadding() }
        onFaded = { clipListAtDock(listInsetPx) }
        binding.drawerSheet.addView(view, binding.drawerSheet.indexOfChild(binding.drawerListContainer) + 1)
        binding.drawerRecycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) = followStart()
        })
        binding.drawerRecycler.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> followStart() }
    }

    // Nebula: that row there only while the list stands at its start.
    private fun followStart() {
        val list = binding.drawerRecycler
        if (!footRow.on || list.isEmpty()) return
        val slop = android.view.ViewConfiguration.get(context).scaledTouchSlop / 2
        val away = FootRest.of(list, footRow.space).away(footRow.away, slop)
        if (away == footRow.away) return
        val prefs = viewModel.state.value.prefs
        val fades = isVisible && progress >= 1f && Animations.enabled(prefs)
        footRow.leave(away, if (fades) Animations.duration(prefs, Motion.MEDIUM_MS) else 0L)
    }

    // Nebula: and with Horizontal pages, in the first of them (PageHolder).
    private val pageFoot = newPageFoot()

    private fun newPageFoot() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    init {
        binding.drawerSearchField.background = searchPill
        binding.drawerRecycler.clipToPadding = false
        // Park once laid out: the first layout measures the sheet (column
        // counts read its width), then it waits expanded-and-GONE for the
        // first open or pull.
        binding.drawerSheet.doOnLayout {
            if (!isVisible && !isPulling && binding.drawerSheet.isVisible) parkSheet()
        }
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.drawerSheet) { _, insets ->
            val bars = insets.getInsets(
                androidx.core.view.WindowInsetsCompat.Type.systemBars() or
                    androidx.core.view.WindowInsetsCompat.Type.displayCutout()
            )
            if (bars != barInsets) {
                barInsets = bars
                applyInsetPadding()
            }
            insets
        }
        binding.drawerRecycler.adapter = adapter
        restLines.add(binding.drawerRecycler, adapter)
        // Nebula: the list's own order without a drag, for a screen reader.
        ListMoveActions.attach(binding.drawerRecycler, ::orderKey, ::moveInOrder)
        // Full-list rebinds shouldn't cross-fade every tile. The view cache
        // stays at its default: a cached tile serves only its own position
        // again, so a deep one (24) held the tiles a fling scrolled away
        // back from the pool, and the rows coming in inflated new ones.
        binding.drawerRecycler.itemAnimator = null
        binding.drawerRecycler.addOnScrollListener(newScrollKeyboardHider())
        watchGridHeight()
        // Pages are cut to the pager's height (syncPages), which can change
        // after the cut; posted, so the re-cut isn't made inside a layout.
        // Their rows share out the height inside its padding, so any change
        // to that (a padding setting, an inset) re-cuts them too.
        binding.drawerPager.addOnLayoutChangeListener { pager, _, _, _, _, _, _, _, _ ->
            val inner = pager.height - pager.paddingTop - pager.paddingBottom
            claimPageRow(binding.drawerPager.currentItem, 0f)
            if (currentStyle != DrawerStyle.PAGED_GRID || inner <= 0 || inner == cutHeight) {
                return@addOnLayoutChangeListener
            }
            // Nebula: before the frame, not posted: rows of the old height
            // showed for a frame or two, and the top row placed by them.
            pager.beforeDraw {
                val now = pager.height - pager.paddingTop - pager.paddingBottom
                val recut = currentStyle == DrawerStyle.PAGED_GRID && now > 0 && now != cutHeight
                if (recut) syncPages()
                recut
            }
        }
        // The top row takes one app per grid column, counted from the sheet's
        // width. A rotation reaches the row before the sheet's new layout, so
        // it kept the old count (five portrait columns stretched over a
        // landscape row); a change of width counts again.
        binding.drawerSheet.addOnLayoutChangeListener { sheet, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left == oldRight - oldLeft) return@addOnLayoutChangeListener
            sheet.post { updateFrequentRow() }
        }
        // Nebula: and how many rows of them fit, by the height they share with
        // the list, before a frame shows too many.
        binding.drawerSheet.addOnLayoutChangeListener { sheet, _, _, _, _, _, _, _, _ ->
            topRowsRoom.onLaidOut()
            val shares = currentStyle == DrawerStyle.PAGED_GRID || TopRowPlace.atBottom(viewModel.state.value.prefs)
            if ((topRows.several || shares) && topRowVisible) sheet.beforeDraw { fitTopRows() }
        }
        // A page effect leaves the pages out of view see-through, kept so in
        // the pager's cache; with the effect gone nothing put them back, and a
        // page swiped to came up blank (as on the home screen, #374).
        (binding.drawerPager.getChildAt(0) as? RecyclerView)?.addOnChildAttachStateChangeListener(
            object : RecyclerView.OnChildAttachStateChangeListener {
                override fun onChildViewAttachedToWindow(view: View) {
                    if (appliedPageEffect == ScrollEffect.NONE) PageTransformers.resetTransforms(view)
                }

                override fun onChildViewDetachedFromWindow(view: View) = Unit
            }
        )
        // Nebula: with animations on, a page settles as the pager has it.
        (binding.drawerPager.getChildAt(0) as? RecyclerView)?.let { pages ->
            val snap = pages.onFlingListener as? SnapHelper ?: return@let
            PageLanding.attach(pages, snap, { Animations.enabled(viewModel.state.value.prefs) }, snap::onFling)
        }
        // Paging is the paged style's scrolling, so it does the same.
        binding.drawerPager.registerOnPageChangeCallback(
            object : androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
                // Open, a screen reader says the new page (#613).
                override fun onPageSelected(position: Int) {
                    val sheet = binding.drawerSheet
                    // Nebula: a page swipe to another tab says both at once.
                    if (sheet.accessibilityPaneTitle != null && pageSwipe == 0) {
                        updatePageTitle(entering = false)
                    }
                }

                override fun onPageScrolled(position: Int, positionOffset: Float, positionOffsetPixels: Int) =
                    claimPageRow(position, positionOffset)

                override fun onPageScrollStateChanged(state: Int) {
                    if (state == androidx.viewpager2.widget.ViewPager2.SCROLL_STATE_DRAGGING &&
                        binding.drawerSearch.hasFocus()
                    ) {
                        hideKeyboard()
                    }
                    // A swipe can take a spare page; the next is built now.
                    if (state == androidx.viewpager2.widget.ViewPager2.SCROLL_STATE_IDLE && spareTiles > 0) {
                        stockSparePages(spareTiles)
                    }
                }
            }
        )
        PageTransformers.attachImmediateJumpSync(binding.drawerPager)
        attachTabSwipe()
        attachPullToSearch()
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.drawerSearchRow) { row, insets ->
            val raw = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.ime()).bottom
            if (raw == 0) searchLeaving = false
            // The search window's keyboard, not one for the drawer's field.
            val windowKeyboard = (searchOver || searchLeaving) && !binding.drawerSearch.hasFocus()
            val ime = if (windowKeyboard) 0 else raw
            imeVisible = ime > 0
            // A quick Back can hide the keyboard before the first verification.
            // Once it appeared, a later dismissal must stick.
            if (imeVisible && keyboardChecksLeft > 0) {
                keyboardChecksLeft = 0
                binding.drawerSearch.removeCallbacks(keyboardCheck)
            }
            if (ime != keyboardHeight) {
                keyboardHeight = ime
                applyInsetPadding()
            }
            insets
        }
        // ime() insets only report from API 30 on, so a focused field stands
        // in for them below that (the lift is a no-op from 30 on).
        binding.drawerSearch.setOnFocusChangeListener { _, _ -> liftSearchRow() }
        binding.drawerSheet.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> positionSearchRow() }
        // A bar shown or hidden above the list (the tab bar while searching,
        // the private space or work bar, the top row) moves who sits under
        // the status bar: the list, or that bar.
        binding.drawerSheet.addOnLayoutChangeListener { sheet, _, _, _, _, _, _, _, _ ->
            if (listOnTop() != appliedListOnTop) sheet.post(::applyInsetPadding)
        }
        // The lifted row is drawn in the padding that makes room for it.
        binding.drawerSheet.clipToPadding = false
        // The search results keep the keyboard up under a drag, as the
        // reference launcher's search does: they pad past it, so the rows
        // behind it (the Search with engines last) scroll up into reach while
        // typing (#594). The app list still sends it away.
        binding.drawerSearch.doAfterTextChanged { text ->
            if (suppressFilterEvents) return@doAfterTextChanged
            val query = text?.toString().orEmpty()
            val external = externalSearch
            if (external != null) {
                // Keep the grid or the last complete list in place until
                // this query can replace it in one layout pass. Nebula:
                // Search by index too, which stays up as the list does.
                if (query.isBlank() && !indexShowing) showSearchResults(false)
                external.query(query) {
                    showIndex(false)
                    showSearchResults(true)
                }
            } else {
                if (query.isNotBlank()) showIndex(false)
                adapter.filter(query)
                syncPages()
                // Nebula: how many it left, for a screen reader.
                if (query.isBlank()) {
                    filterSpeech.clear()
                } else {
                    filterSpeech.found(binding.drawerRecycler, adapter.shownKeys().size)
                }
                updateFastScrollerVisibility()
                updateFrequentRow()
            }
        }
        // The field is one text line tall inside the 56dp pill, so a tap on
        // the pill around it, or on the magnifier, landed on nothing and
        // brought no keyboard (#169). The whole pill answers like the field.
        // The pill's buttons take their own taps.
        binding.drawerSearchField.setOnClickListener { showKeyboard() }
        watchFieldTaps()
        // A long press on the pill, or on the field while it is empty, opens
        // the bar's menu (#217). With text in the field the press stays the
        // system's: word selection, copy, cut.
        binding.drawerSearchField.setOnLongClickListener { onSearchBarLongPress(it); true }
        // Nebula: the pill's 36dp buttons answer over 48dp (IndexInBar).
        TouchRoom.attach(binding.drawerSearchField) { fieldButtons() }
        TouchRoom.attachBar(binding.drawerSearchRow, binding.drawerSearchField) { fieldButtons() }
        binding.drawerSearch.setOnLongClickListener {
            if (!binding.drawerSearch.text.isNullOrEmpty()) return@setOnLongClickListener false
            onSearchBarLongPress(binding.drawerSearchField)
            true
        }
        // A keyboard asked for while the window had no focus (#165) goes up
        // once focus arrives. So does one the window got focus back on
        // shortly after the ask: the window is adjustNothing, and a window
        // that regains focus without resizing has the system take its
        // keyboard down (#225). Kept on the tree only while the field is in
        // a window, like every tree listener here.
        val focusWatch = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus && keyboardFocusDeadline > 0L) {
                val inTime = SystemClock.uptimeMillis() <= keyboardFocusDeadline
                keyboardFocusDeadline = 0L
                if (inTime) {
                    cancelKeyboardRequest()
                    keyboardTriesLeft = KEYBOARD_TRIES
                    binding.drawerSearch.post(keyboardRetry)
                }
            }
        }
        binding.drawerSearch.watchTreeWhileInWindow(
            add = { addOnWindowFocusChangeListener(focusWatch) },
            remove = { removeOnWindowFocusChangeListener(focusWatch) },
        )
        // The behavior hangs its own keyboard animation on the sheet at its
        // first layout, and that sets the sheet's translation on every frame
        // the keyboard moves: to nothing here, as the sheet keeps clear of
        // the keyboard by padding (its insets listener). It wiped the
        // translation that holds Zoom and Fade in place, so the drawer shook
        // under a swipe down that dropped the keyboard. A layout pass mid
        // drag gets the hold re-applied too, before the frame draws.
        binding.drawerSheet.addOnLayoutChangeListener { sheet, _, _, _, _, _, _, _, _ ->
            if (!sheetImeCallbackCleared) {
                sheetImeCallbackCleared = true
                androidx.core.view.ViewCompat.setWindowInsetsAnimationCallback(sheet, null)
            }
            if (!transition.slides && isInPlaceDragging()) holdInPlace(sheet)
        }
        behavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) {
                release.onState(newState)
                when (newState) {
                    // A swipe-down dismissal never routes through hide(), so
                    // the keyboard has to follow the finger from here or it
                    // outlives the sheet and sits over the workspace.
                    BottomSheetBehavior.STATE_DRAGGING -> beginKeyboardDismissal()
                    BottomSheetBehavior.STATE_EXPANDED -> {
                        if (!expansion.onExpanded(bottomSheet.isVisible)) return
                        // The drag settled back open instead of dismissing.
                        setProgress(1f, translate = false)
                        finishSwipeKeyboard(open = true)
                        if (imeSuspended) {
                            imeSuspended = false
                            if (viewModel.state.value.prefs.drawer.drawerAutoKeyboard) showKeyboard()
                        }
                        if (!transition.slides) dragInPlace(bottomSheet, 1f)
                        openStateChanged(true)
                    }
                    BottomSheetBehavior.STATE_HIDDEN -> {
                        imeSuspended = false
                        // Also the drag-dismiss reset. Deferred to the settled
                        // state because the filter rebinds the whole list, and
                        // that used to land mid exit-animation.
                        resetSearch()
                        // A drag-dismiss is the only way the sheet reaches
                        // HIDDEN; park it again so the next open (or pull)
                        // has nothing to settle.
                        parkSheet()
                        openStateChanged(false)
                    }
                }
            }

            // The behavior's own drag-dismiss moves the sheet by layout
            // offset, so only the content, desktop and scrim follow from
            // here; everything else that moves the sheet drives progress
            // itself.
            override fun onSlide(bottomSheet: View, slideOffset: Float) {
                if (!isVisible || isPulling || progressAnimator != null) return
                val state = behavior.state
                if (state != BottomSheetBehavior.STATE_DRAGGING &&
                    state != BottomSheetBehavior.STATE_SETTLING
                ) return
                // Material's slideOffset reaches zero at its collapsed
                // position, which can be above the bottom navigation inset.
                // Use the sheet's actual travel, as the opening pull does.
                val open = if (transition.slides) {
                    (1f - bottomSheet.top / sheetHeight()).coerceIn(0f, 1f)
                } else {
                    slideOffset.coerceIn(0f, 1f)
                }
                // Nebula: with animations off, or None, it is there at once;
                // with a closing of its own it goes on by that.
                val prefs = viewModel.state.value.prefs
                val animated = transition.settles(Animations.enabled(prefs))
                val own = DrawerClosing.of(prefs) != DrawerClosing.SAME
                val end = release.end(state, progress, open, animated && !own)
                if (end != null && !animated) {
                    land(end)
                } else if (end == SheetRelease.End.CLOSED) {
                    leaveDragged(bottomSheet)
                } else {
                    // Let go and on its way down. One that comes back up says
                    // so as it settles open (STATE_EXPANDED).
                    if (state == BottomSheetBehavior.STATE_SETTLING && open < progress) openStateChanged(false)
                    if (transition.slides) {
                        setProgress(open, translate = false)
                    } else {
                        dragInPlace(bottomSheet, open)
                    }
                }
            }
        })
        // Nebula: a hardware keyboard's Enter too, and the arrow keys through
        // the results, as in the search window (SearchKeys).
        binding.drawerSearch.setOnEditorActionListener { _, actionId, event ->
            SearchKeys.onEditorAction(actionId, event) {
                externalSearch?.submit() ?: adapter.firstVisibleApp()?.let { onAppClick(null, it) }
            }
        }
        SearchKeys.attach(binding.drawerSearch, binding.drawerSearchResults)
        indexButtons.forEach { button -> button.setOnClickListener { showIndexSearch() } }
        holdTabIndicatorThroughLayout()
        binding.drawerTabs.slides = { Animations.enabled(viewModel.state.value.prefs) }
        binding.drawerTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                tabIndicatorPoint = null
                val direction = swipeDirection.takeIf { it != 0 }
                    ?: Integer.signum(tab.position - shownTabIndex)
                val slide = !rebuildingTabs && shownTabIndex >= 0 && direction != 0
                swipeDirection = 0
                shownTabIndex = tab.position
                if (selectedTab == null) snapshotAllHeader()
                // A rebuilt bar (a group or the work tab coming or going, a
                // tab's icon) selects the tab already showing again: its
                // list stays where it was (#432).
                val sameTab = rebuildingTabs && sameTab(tab.tag, selectedTab)
                if (!sameTab) keepTabPlace()
                holdLastPage(pageSwipe < 0)
                selectedTab = tab.tag
                fitLetterRoom()
                cutPeekAtDock(binding.drawerRecycler, tab.position)
                // Another tab's list replaces this one outright, from its top.
                submit(replace = !sameTab)
                updateFastScrollerVisibility()
                // Nebula: and its rows are measured from its own longest
                // label, as the paged style's are when the pages are cut.
                if (!sameTab) refreshGridRows(viewModel.state.value.prefs)
                // submit() has cut the pages; only a query filters again.
                val query = binding.drawerSearch.text?.toString().orEmpty()
                if (query.isNotEmpty()) {
                    adapter.filter(query)
                    syncPages()
                }
                // Nebula: the paged style's first page too, once the pages are
                // cut: its pager kept the page the last tab was left on.
                if (!sameTab) showTabPlace(query.isEmpty())
                if (slide) slideInTab(direction)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit

            // A tap on the tab already showing opens its menu, as holding
            // it does.
            override fun onTabReselected(tab: TabLayout.Tab) {
                openTabMenu(tab)
            }
        })
        binding.drawerPrivateLock.setOnClickListener {
            viewModel.privateSpace()?.let { viewModel.setPrivateSpaceLocked(!it.locked) }
        }
        binding.drawerPrivateSettings.setOnClickListener {
            startSender(viewModel.appCatalog().privateSpaceSettings())
        }
        binding.drawerPrivateInstall.setOnClickListener {
            startSender(viewModel.appCatalog().privateSpaceInstall())
        }
        privateSection.privateSectionLock.setOnClickListener {
            viewModel.privateSpace()?.let { space ->
                revealPrivateSection = space.locked
                viewModel.setPrivateSpaceLocked(!space.locked)
            }
        }
        privateSection.privateSectionSettings.setOnClickListener {
            startSender(viewModel.appCatalog().privateSpaceSettings())
        }
        privateSection.privateSectionInstall.setOnClickListener {
            startSender(viewModel.appCatalog().privateSpaceInstall())
        }
        binding.drawerWorkTurnOff.setOnClickListener { viewModel.setWorkPaused(true) }
        binding.drawerWorkTurnOn.setOnClickListener { viewModel.setWorkPaused(false) }
        binding.drawerFastScroller.attach(binding.drawerRecycler, binding.drawerFastScrollBubble)
        binding.drawerFastScroller.sections = { adapter.fastScrollSections() }
        binding.drawerFastScroller.animationMs = { Animations.duration(viewModel.state.value.prefs, it) }
        // Nebula: ticks at each letter under the letter column's switch.
        binding.drawerFastScroller.haptics = { viewModel.state.value.prefs.drawer.drawerAlphabetHaptic }
        // The thumb drags the list as a finger would, and drops the keyboard too.
        binding.drawerFastScroller.onDragStart = { if (binding.drawerSearch.hasFocus()) hideKeyboard() }
        binding.drawerFastScroller.onTap = sortBars::tap
        // Nebula: the letter column, the scroller's other style.
        binding.drawerAlphabetScroller.attach(binding.drawerRecycler)
        binding.drawerAlphabetScroller.sections = { adapter.fastScrollSections() }
        binding.drawerAlphabetScroller.withNew = { adapter.sectionsWith(viewModel.state.value.unopened) }
        binding.drawerAlphabetScroller.animationMs = { Animations.duration(viewModel.state.value.prefs, it) }
        binding.drawerAlphabetScroller.onDragStart = { if (binding.drawerSearch.hasFocus()) hideKeyboard() }
    }

    // The in-place transitions leave the sheet at STATE_EXPANDED while it is
    // closed, so both accessors gate on the view being on screen as well.
    val isExpanded: Boolean
        get() = binding.drawerSheet.isVisible &&
            behavior.state == BottomSheetBehavior.STATE_EXPANDED

    // True while the sheet is on screen AT ALL, including drag/settle
    // transitions. Home gestures must gate on this, not isExpanded: during a
    // closing swipe the state leaves EXPANDED while the finger is still down,
    // and the swipe-down binding would fire the notification shade over a
    // half-closed drawer.
    val isVisible: Boolean
        get() = binding.drawerSheet.isVisible &&
            behavior.state != BottomSheetBehavior.STATE_HIDDEN

    // forSearch: opened to type in (the home bar), keyboard setting or not.
    // instant: up at once, with no slide or fade (an action from another app,
    // which the window's own animation brings in).
    fun open(forSearch: Boolean = false, instant: Boolean = false) {
        val prefs = viewModel.state.value.prefs
        prepareContent(prefs)
        if (isPulling) return
        // A slide closing is turned round where it is (slideIn starts from
        // the current progress). Nebula: a zoom or fade closing too.
        val turnRound = isClosing
        isClosing = false
        if (!isVisible || turnRound) {
            if (transition.slides || moves.run.leaving) {
                slideIn(prefs, forSearch, instant)
            } else {
                revealInPlace(prefs, instant)
                if (wantsKeyboard(prefs, forSearch)) showKeyboard()
            }
        }
    }

    // Everything an open needs ready before the sheet shows: list current,
    // scroll parked. Shared by open() and the finger pull.
    private fun prepareContent(prefs: LauncherPrefs) {
        dateButton?.text = SearchBarButtons.dateText(context)
        // Neighbour and spare pages for the paged style (stockSparePages).
        if (spareTiles > 0) stockSparePages(spareTiles)
        // Usage orders shift with every launch; those changes no longer
        // re-emit state, so refresh the ordering as the drawer opens.
        val sort = prefsOf(selectedTab).drawer.drawerSort
        val byUsage = sort == DrawerSort.MOST_USED || sort == DrawerSort.RECENTLY_USED
        if (!populated || needsRefresh || byUsage) {
            populated = true
            needsRefresh = false
            submit()
        } else {
            // Launch counts move between opens without a state emission.
            updateFrequentRow()
        }
        // submit() diffs by app, and an app whose badge or icon moved is the
        // same app: its row would keep the old one until recycled.
        if (badgesStale || iconsStale) {
            badgesStale = false
            iconsStale = false
            notifyContentChanged()
        }
        // By default the drawer reopens at the top; the remember pref keeps the
        // previous scroll (the sheet is only hidden, never torn down).
        // The tab too: without remember the drawer opens on the default tab.
        // Nebula: the tab and the scroll are kept apart (DrawerMemory).
        forgetPosition(DrawerMemory.of(prefs), prefs)
    }

    // Remember position off: the default tab and the top again, in place, for
    // a drawer left open behind an app when the screen turns off (#275).
    // Nobody sees it, and the tab change takes no slide.
    fun resetPosition() {
        dropPassingSort()
        val prefs = viewModel.state.value.prefs
        forgetPosition(DrawerMemory.of(prefs), prefs)
    }

    // The default tab unless the tab is kept, the top and no kept places
    // unless the scroll is.
    private fun forgetPosition(memory: DrawerMemory, prefs: LauncherPrefs) {
        if (!memory.keepsTab) showDefaultTab(prefs)
        if (!memory.keepsEveryTab) tabPlaces.clear()
        if (!memory.keepsScroll) scrollToStart()
    }

    // Nebula: a tab's place, kept as another is picked: the list's scroll
    // state, and the paged style's page from its first.
    // atStart: whether the list stood at its start.
    private class TabPlace(val list: android.os.Parcelable?, val page: Int, val atStart: Boolean)

    // The one a tab comes back at; null for its start.
    private fun keptPlace(tab: Any?, prefs: LauncherPrefs): TabPlace? =
        tabPlaces.of(dockKey(tab)).takeIf { DrawerMemory.of(prefs).keepsEveryTab }

    private fun keepTabPlace() {
        if (!DrawerMemory.of(viewModel.state.value.prefs).keepsEveryTab) return
        val page = if (currentStyle == DrawerStyle.PAGED_GRID) {
            // Wrapped: with infinite scroll the pager can sit a copy before
            // the first, and the last page was kept as -1, then shown as 0.
            Math.floorMod(
                binding.drawerPager.currentItem - pagerAdapter.firstPosition(),
                pagerAdapter.pages.size.coerceAtLeast(1)
            )
        } else {
            0
        }
        val list = binding.drawerRecycler.layoutManager?.onSaveInstanceState()
        val atStart = binding.drawerRecycler.computeVerticalScrollOffset() <= 0
        tabPlaces.keep(dockKey(selectedTab), TabPlace(list, page, atStart))
    }

    // The tab just picked at its kept place, else at the top. A search's
    // results start at the top: the place was in the whole list. A page
    // swipe's tab doesn't use its place: the tabs' pages are one row then,
    // and the page next to the one left is its first or its last.
    private fun showTabPlace(unfiltered: Boolean) {
        val place = keptPlace(selectedTab, viewModel.state.value.prefs)?.takeIf { pageSwipe == 0 && unfiltered }
        // Nebula: the favorites row as it stands there, with no fade.
        footRow.leave(away = place?.atStart == false, durationMs = 0L)
        if (place == null) {
            scrollToStart()
            return
        }
        place.list?.let { binding.drawerRecycler.layoutManager?.onRestoreInstanceState(it) }
        if (currentStyle != DrawerStyle.PAGED_GRID) return
        val pages = pagerAdapter.pages.size
        val target = pagerAdapter.firstPosition() + place.page.coerceIn(0, (pages - 1).coerceAtLeast(0))
        if (binding.drawerPager.currentItem != target) binding.drawerPager.setCurrentItem(target, false)
    }

    // The list's top, and the paged style's first page: its pages are a
    // pager of their own, which kept the page it was left on (#395).
    private fun scrollToStart() {
        binding.drawerRecycler.scrollToPosition(0)
        binding.drawerAlphabetScroller.forget()
        if (currentStyle != DrawerStyle.PAGED_GRID) return
        // Nebula: or its last, for a page swipe back from the tab after it.
        val first = pagerAdapter.firstPosition() + DrawerPageTabs.landing(pagerAdapter.pages.size, pageSwipe)
        if (binding.drawerPager.currentItem != first) binding.drawerPager.setCurrentItem(first, false)
    }

    // Selects the tab the drawer opens on (startTab) with no slide; a no-op
    // when the bar is hidden or that tab already shows.
    private fun showDefaultTab(prefs: LauncherPrefs) {
        val tabs = binding.drawerTabs
        if (binding.drawerTabsRow.visibility != View.VISIBLE || tabs.tabCount == 0) return
        val target = startTab(prefs)
        if (target == tabs.selectedTabPosition) return
        rebuildingTabs = true
        try {
            tabs.getTabAt(target)?.select()
        } finally {
            rebuildingTabs = false
        }
    }

    // Nebula: the place of that tab in the bar as it stands (DrawerTabSet).
    private fun startTab(prefs: LauncherPrefs): Int {
        val tabs = binding.drawerTabs
        val slots = (0 until tabs.tabCount).map { slotOf(tabs.getTabAt(it)?.tag) }
        return DrawerTabSet.opensOn(slots, prefs.drawer.drawerDefaultTab) { it.id }
    }

    private fun slotOf(tag: Any?): DrawerTabSlot<DrawerGroup> = when (tag) {
        null -> DrawerTabSlot.All
        is DrawerGroup -> DrawerTabSlot.Group(tag)
        WorkTab -> DrawerTabSlot.Work
        NewTab -> DrawerTabSlot.New
        else -> DrawerTabSlot.Private
    }

    // The field takes focus only along with the keyboard: focused without it,
    // a cursor blinks in a field nobody is typing in. A hidden or global-on-tap
    // field never takes focus.
    //
    // A phone in landscape overrides even that explicit ask: the keyboard
    // would cover the whole app list (DrawerKeyboardRoom). A tablet in
    // landscape is tall enough and keeps it (#472). The field stays
    // focusable - one tap still brings the keyboard up.
    private fun wantsKeyboard(prefs: LauncherPrefs, forSearch: Boolean = false): Boolean =
        searchTypable && (prefs.drawer.drawerAutoKeyboard || forSearch) &&
            DrawerKeyboardRoom.hasRoom(isLandscape(), context.resources.configuration.screenHeightDp)

    // instant: close with no animation at all, whatever the transition and the
    // animation prefs say. For a close nobody is watching - the screen has
    // just turned off - where the next thing the user sees is the unlock.
    fun hide(instant: Boolean = false) {
        imeSuspended = false
        isPulling = false
        if (!instant && isVisible && transition.slides) {
            beginKeyboardDismissal()
        } else {
            hideKeyboard()
        }
        val sheet = binding.drawerSheet
        if (sheet.isVisible && behavior.state != BottomSheetBehavior.STATE_HIDDEN) {
            val prefs = viewModel.state.value.prefs
            val own = !instant && DrawerClosing.of(prefs) != DrawerClosing.SAME
            if (transition.slides || own) slideOut(prefs, instant) else dismissInPlace(prefs, instant)
        } else {
            // Already off screen (onNewIntent, onStop, or mid drag-dismiss,
            // whose STATE_HIDDEN callback parks and resets on its own).
            resetSearch()
        }
    }

    // Nebula: a swipe let go with animations off, or None, ends as Back or an open does.
    private fun land(end: SheetRelease.End) {
        val closed = end == SheetRelease.End.CLOSED
        // Closed, it is parked first: hide() would leave the behavior sliding
        // the sheet back up unseen, and an open right after showed it.
        if (closed) expansion.parking()
        behavior.settle(binding.drawerSheet, BottomSheetBehavior.STATE_EXPANDED, instant = true)
        if (closed) hide(instant = true)
    }

    // Nebula: a swipe down let go, with a closing of its own (DrawerClosing):
    // the sheet is parked as land parks it, but stays where the finger left
    // it, and goes on from there.
    private fun leaveDragged(sheet: View) {
        val down = if (transition.slides) (sheet.top - expandedTop(sheet)).toFloat() else 0f
        expansion.parking()
        behavior.settle(sheet, BottomSheetBehavior.STATE_EXPANDED, instant = true)
        sheet.translationY = down
        imeSuspended = false
        slideOut(viewModel.state.value.prefs)
    }

    // ---- Finger pull (swipe-up on the workspace) --------------------------
    //
    // The sheet is parked expanded and GONE while closed, in every transition
    // mode, so a pull can put it on screen instantly at any offset: the
    // activity's swipe tracker calls beginPull once the gesture reads as a
    // swipe-up, pullTo per move, endPull on the lift.
    //
    // The others have no position for a finger to hold: the swipe opens
    // the drawer outright, and pullTo/endPull stay no-ops while the
    // activity's pull swallows the rest of the stream.

    var isPulling = false
        private set

    // The sheet is sliding shut (a close, or a let-go pull settling closed).
    // A swipe up or an open in that time catches it where it is and brings it
    // back: they were dropped until it had gone, and the Home press after a
    // cancelled pull did nothing.
    var isClosing = false
        private set

    // Where the pull started: 0, or the progress of a sheet caught closing.
    private var pullBase = 0f

    // Nebula: the pull began on an open drawer (beginClosePull).
    private var pullsShut = false

    // x, y: where in the window the swipe began.
    fun beginPull(x: Float, y: Float) {
        if (isPulling) return
        if (!transition.slides) {
            if (!isVisible) moves.startAt(x, y)
            open()
            return
        }
        val prefs = viewModel.state.value.prefs
        isPulling = true
        pullsShut = false
        // Nebula: one going its own way is caught by where it is.
        val leaving = moves.run.leaving
        pullBase = when {
            leaving -> (1f - binding.drawerSheet.translationY / sheetHeight()).coerceIn(0f, 1f)
            isClosing -> progress
            else -> 0f
        }
        if (isClosing) rows.hold() else beginRows(prefs)
        isClosing = false
        prepareContent(prefs)
        val sheet = binding.drawerSheet
        sheet.animate().cancel()
        progressAnimator?.cancel()
        ensureParkedExpanded()
        if (leaving) {
            moves.here().catch(Animations.duration(prefs, CATCH_MS))
        } else {
            sheet.alpha = 1f
            sheet.scaleX = 1f
            sheet.scaleY = 1f
        }
        setProgress(pullBase)
        sheet.visibility = View.VISIBLE
        if (wantsKeyboard(prefs) && Animations.enabled(prefs)) startSwipeKeyboard(opening = true)
    }

    private fun startSwipeKeyboard(opening: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || swipeKeyboard != null) return
        val field = binding.drawerSearch
        if (opening && (imeVisible || !field.requestFocus())) return
        cancelKeyboardRequest()
        val animation = DrawerImeAnimation(field)
        swipeKeyboard = animation
        animation.move(progress)
        animation.start(opening)
    }

    private fun beginKeyboardDismissal() {
        if (swipeKeyboard != null || !binding.drawerSearch.hasFocus()) return
        if (imeVisible && transition.slides) startSwipeKeyboard(opening = false)
        if (swipeKeyboard == null) {
            imeSuspended = imeVisible || Build.VERSION.SDK_INT < Build.VERSION_CODES.R
            hideKeyboard()
        }
    }

    // distance = how far the finger has travelled upward since the pull began.
    fun pullTo(distance: Float) {
        if (!isPulling) return
        setProgress((pullBase + distance / sheetHeight()).coerceIn(0f, 1f))
    }

    // A swipe down on the open sheet, as a pull run backwards: the sheet
    // rides the finger from fully open, and endPull settles it either way.
    // The paged style's (newPageSwipeClose); the other styles' lists close
    // through the sheet behavior. Zoom, Fade and None have no position to
    // hold, so the swipe closes them outright, as Back does.
    fun beginClosePull(): Boolean {
        val open = isVisible && !isPulling && !isClosing
        val slides = open && transition.slides
        if (open && !slides) hide()
        if (slides) {
            beginKeyboardDismissal()
            isPulling = true
            pullsShut = true
            pullBase = 1f
            binding.drawerSheet.animate().cancel()
            progressAnimator?.cancel()
            if (moves.run.on) moves.here().catch(Animations.duration(viewModel.state.value.prefs, CATCH_MS))
        }
        return slides
    }

    // velocityY in px/s, negative = upward. A fling decides; otherwise the
    // half-way point does. A cancelled stream always settles closed.
    fun endPull(velocityY: Float, cancelled: Boolean = false) {
        if (!isPulling) return
        isPulling = false
        val prefs = viewModel.state.value.prefs
        val sheet = binding.drawerSheet
        val height = sheetHeight()
        val minFling = android.view.ViewConfiguration.get(context).scaledMinimumFlingVelocity * 4f
        val open = when {
            cancelled -> false
            velocityY < -minFling -> true
            velocityY > minFling -> false
            else -> sheet.translationY < height / 2f
        }
        // The sheet carries on from the finger's own speed rather than
        // leaping into a fixed slide (SwipeSettle).
        val nominal = Animations.duration(prefs, SwipeSettle.NOMINAL_MS)
        if (open) {
            val settle = SwipeSettle.of(sheet.translationY, -velocityY, nominal)
            // A cancelled close should leave a manually dismissed keyboard down.
            val requestKeyboard = if (pullsShut) imeSuspended else wantsKeyboard(prefs)
            if (swipeKeyboard == null && requestKeyboard) showKeyboard()
            imeSuspended = false
            animateProgress(1f, settle.durationMs, settle) {
                finishSwipeKeyboard(open = true)
            }
            rows.play(Animations.factor(prefs))
            openStateChanged(true)
        } else {
            imeSuspended = false
            slideOut(prefs, settle = SwipeSettle.of(height - sheet.translationY, velocityY, nominal))
        }
    }

    // The laid-out height, or the parent's before the sheet's first layout
    // (it starts GONE, and a GONE child is never measured).
    private fun sheetHeight(): Float {
        val height = binding.drawerSheet.height
        return (if (height > 0) height else binding.root.height).coerceAtLeast(1).toFloat()
    }

    private fun ensureParkedExpanded() {
        if (behavior.state != BottomSheetBehavior.STATE_EXPANDED) {
            expansion.parking()
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    // ---- Open choreography ------------------------------------------------
    //
    // One progress value (0 = closed, 1 = open) drives everything an open
    // touches, on the measured open curve (DrawerOpenCurve): the sheet's
    // translation and its content's alpha for the slide and the pull, and the
    // desktop's fade-and-drift plus the wallpaper scrim in every mode. The
    // pull sets it per move, the slides animate it, and the sheet behavior's
    // own drag-dismiss feeds it from onSlide.

    private val homeViews: List<View> by lazy {
        listOf(
            binding.workspacePager, binding.dockBar, binding.pageIndicator, binding.homePadlock.root,
            binding.dockSwipeIndicator, binding.desktopSearchBar, binding.desktopSearchWidget
        )
    }

    // translate: the sheet rides on progress (the slide and the pull); off
    // when the sheet moves on its own. content: the children below the
    // search row fade in late; off for the in-place modes, which fade the
    // whole sheet instead.
    private fun setProgress(p: Float, translate: Boolean = true, content: Boolean = true) {
        progress = p
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) swipeKeyboard?.move(p)
        if (translate) binding.drawerSheet.translationY = (1f - p) * sheetHeight()
        if (content) applyContentAlpha(DrawerOpenCurve.contentAlpha(p))
        if (isPulling && !pullsShut) rows.follow(p)
        drawFrame(p)
    }

    // Nebula: and the end of a run that has got there, after the home screen
    // was drawn by it.
    private fun drawFrame(p: Float) {
        moves.frame(transition, p)
        // A run may change the home screen with the progress standing still.
        if (moves.run.on) homeProgress = -1f
        applyHome(p)
        if (moves.run.over(p)) moves.run.stop()
    }

    private fun animateProgress(
        to: Float,
        duration: Long,
        interpolator: android.view.animation.Interpolator,
        translate: Boolean = true,
        content: Boolean = true,
        end: (() -> Unit)? = null
    ) {
        progressAnimator?.cancel()
        val sheet = binding.drawerSheet
        if (translate) sheet.animate().cancel()
        if (duration == 0L) {
            setProgress(to, translate, content)
            end?.invoke()
            return
        }
        if (translate) {
            // The sheet itself rides a RenderThread animator, as it always
            // did: the keyboard coming up with the drawer stalls the main
            // thread for a few frames, and a main-thread animator held the
            // sheet short of the top and then dropped it there in one jump.
            // The desktop, scrim and content are cheap to catch up.
            sheet.animate().translationY((1f - to) * sheetHeight())
                .setDuration(duration)
                .setInterpolator(interpolator)
                .start()
        }
        progressAnimator = android.animation.ValueAnimator.ofFloat(progress, to).apply {
            this.duration = duration
            this.interpolator = interpolator
            addUpdateListener { setProgress(it.animatedValue as Float, translate = false, content) }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                private var cancelled = false

                override fun onAnimationCancel(animation: android.animation.Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: android.animation.Animator) {
                    if (progressAnimator === animation) progressAnimator = null
                    if (!cancelled) end?.invoke()
                }
            })
            start()
        }
    }

    // The desktop fades out and drifts up under the rising sheet.
    private fun applyHome(p: Float) {
        drawerHomeProgress = p
        drawHome()
    }

    // Keep the desktop faded and the wallpaper dimmed while the search
    // window is up, even when pull to search closes the drawer under it.
    fun holdHomeForSearch(hold: Boolean) {
        val target = if (hold) 1f else 0f
        searchHoldAnimator?.cancel()
        searchHoldAnimator = null
        val prefs = viewModel.state.value.prefs
        if (searchHold == target || !Animations.enabled(prefs)) {
            searchHold = target
            drawHome()
            return
        }
        searchHoldAnimator = android.animation.ValueAnimator.ofFloat(searchHold, target).apply {
            duration = Animations.duration(prefs, SEARCH_HOLD_MS)
            interpolator = Motion.OUT
            addUpdateListener { animator ->
                searchHold = animator.animatedValue as Float
                drawHome()
            }
            start()
        }
    }

    private fun drawHome() {
        val p = maxOf(drawerHomeProgress, searchHold)
        // The search window can fade in or out over a fully open drawer
        // without moving the desktop at all.
        val scrim = binding.drawerScrim
        // Nebula: as dark as Wallpaper dim sets it.
        val dim = viewModel.state.value.prefs.drawer.drawerBgDim
        scrim.alpha = DrawerOpenCurve.scrimAlpha(drawerHomeProgress, dim, searchHold)
        if (p == homeProgress) return
        homeProgress = p
        binding.workspacePager.fadeWithOverhang()
        moves.drawHome(homeViews, transition, drawerHomeProgress, searchHold)
        // Keep intercepting taps through the sheet even at zero opacity.
        scrim.forceHasOverlappingRendering(false)
        scrim.visibility = if (p > 0f) View.VISIBLE else View.GONE
        wallpaperBlur.setProgress(p)
    }

    // Everything on the sheet but the search row: the row rides the sheet's
    // top edge from the first pixel, the rest arrives once it is well up.
    private fun applyContentAlpha(alpha: Float) {
        val sheet = binding.drawerSheet
        for (i in 0 until sheet.childCount) {
            val child = sheet.getChildAt(i)
            if (child !== binding.drawerSearchRow) child.alpha = alpha
        }
    }

    // SLIDE_UP open: the parked sheet slides in along the same choreography
    // as the finger pull, under the animation speed pref.
    private fun slideIn(prefs: LauncherPrefs, forSearch: Boolean, instant: Boolean = false) {
        val sheet = binding.drawerSheet
        sheet.animate().cancel()
        ensureParkedExpanded()
        // Nebula: one going its own way (DrawerClosing) turns round where it is.
        val back = moves.run.leaving
        if (back) {
            moves.here().back(progress)
        } else {
            sheet.alpha = 1f
            sheet.scaleX = 1f
            sheet.scaleY = 1f
        }
        if (sheet.visibility != View.VISIBLE) {
            setProgress(0f)
            beginRows(prefs)
        }
        sheet.visibility = View.VISIBLE
        val duration = if (instant) 0L else Animations.duration(prefs, transition.openMs)
        if (wantsKeyboard(prefs, forSearch)) {
            if (duration > 0L) startSwipeKeyboard(opening = true)
            if (swipeKeyboard == null) showKeyboard()
        }
        animateProgress(1f, duration, Motion.OUT, translate = !back, content = !back) {
            finishSwipeKeyboard(open = true)
        }
        rows.play(if (instant) 0f else Animations.factor(prefs))
        // The sheet never changes state here, so the callback that normally
        // announces an open never fires.
        openStateChanged(true)
    }

    // Nebula: Rows rise, on a drawer that was closed.
    private fun beginRows(prefs: LauncherPrefs) {
        if (transition == DrawerTransition.ROWS_RISE && Animations.enabled(prefs)) rows.begin()
    }

    // The list whose rows come up: the page in view in the paged style.
    private fun risingList(): ViewGroup? {
        val pager = binding.drawerPager
        return when {
            indexShowing -> null
            pager.visibility != View.VISIBLE -> binding.drawerRecycler
            else -> (pager.getChildAt(0) as? RecyclerView)
                ?.findViewHolderForAdapterPosition(pager.currentItem)?.itemView as? ViewGroup
        }
    }

    // settle: the close is a let-go pull's, which comes to rest its own way.
    private fun slideOut(prefs: LauncherPrefs, instant: Boolean = false, settle: SwipeSettle? = null) {
        binding.drawerSheet.animate().cancel()
        rows.hold()
        isClosing = !instant
        openStateChanged(false)
        // Nebula: or its own way, but for a pull up let go before it had
        // opened the drawer: that goes back down.
        val closing = DrawerClosing.of(prefs)
        val own = closing != DrawerClosing.SAME && !instant && (settle == null || pullsShut)
        if (own) moves.here().leave(closing, progress)
        animateProgress(
            0f,
            when {
                instant -> 0L
                own -> Animations.duration(prefs, closing.ms)
                settle != null -> settle.durationMs
                else -> Animations.duration(prefs, transition.closeMs)
            },
            settle.takeIf { !own } ?: Motion.OUT,
            translate = !own, content = !own
        ) {
            isClosing = false
            // Release the drawer's input connection before GONE clears
            // focus, even if Android declined control of the IME.
            resetSearch()
            parkSheet()
        }
    }

    // Back with a query in the field: the query goes, and its watcher
    // brings the full list back. True when there was one.
    // Back in the open drawer: a letter of Search by index goes back to its
    // tiles, else a typed query is cleared; false when the drawer should close.
    fun back(): Boolean = (indexShowing && indexPanel.back()) || clearQuery()

    fun clearQuery(): Boolean {
        if (binding.drawerSearch.text.isNullOrEmpty()) return false
        binding.drawerSearch.text?.clear()
        // From the top, as the drawer opened: the results' scroll carried over.
        binding.drawerRecycler.scrollToPosition(0)
        binding.drawerAlphabetScroller.forget()
        return true
    }

    // An open drawer kept for an action sent from another app (Search by
    // index, Open drawer): back to how an open starts, query and index gone.
    fun startOver() = resetSearch()

    // Clears the query once the sheet is off screen, so the next open starts
    // on the full list.
    private fun resetSearch() {
        showIndex(false)
        // The All tab's hidden-apps peek ends with the drawer, as a query does.
        showHiddenApps(false)
        dropPassingSort()
        // Only the drawer's own keyboard. The window has one IME, and when
        // the drawer closed for global search (its Search button, pull to
        // search) the overlay's field has taken it by now; hiding it for the
        // window here closed the keyboard search had just opened.
        if (binding.drawerSearch.hasFocus()) hideKeyboard()
        if (binding.drawerSearch.text.isNullOrEmpty()) return
        suppressFilterEvents = true
        binding.drawerSearch.text?.clear()
        suppressFilterEvents = false
        externalSearch?.query("")
        showSearchResults(false)
        adapter.filter("")
        syncPages()
        updateFastScrollerVisibility()
        updateFrequentRow()
    }

    // Closed-state parking, every mode: the sheet stays expanded (nothing to
    // settle on the next open, and a pull can place it anywhere instantly)
    // and leaves the screen by going GONE.
    private fun parkSheet() {
        finishSwipeKeyboard(open = false)
        rows.reset()
        moves.reset()
        val sheet = binding.drawerSheet
        sheet.animate().cancel()
        progressAnimator?.cancel()
        sheet.alpha = 1f
        sheet.scaleX = 1f
        sheet.scaleY = 1f
        sheet.translationX = 0f
        sheet.translationY = 0f
        ensureParkedExpanded()
        sheet.visibility = View.GONE
        // Whatever path closed it: the desktop is back, the scrim is gone,
        // and the content is opaque again for a mode that shows it at once.
        progress = 0f
        applyContentAlpha(1f)
        applyHome(0f)
    }

    // The openings that slide nothing close under a swipe down the way they
    // close on Back: in place, fading (and growing, for Zoom) with the
    // finger, not sliding down (#294). The behavior still moves the sheet by layout offset;
    // the translation holds it where it was opened. None fades with the
    // finger too, as nothing else would show how far the swipe has come.
    private fun dragInPlace(sheet: View, open: Float) {
        holdInPlace(sheet)
        moves.place(transition, open)
        setProgress(open, translate = false, content = false)
    }

    // Cancels the behavior's layout offset, so the sheet stays where it was
    // opened while the finger drags it.
    private fun holdInPlace(sheet: View) {
        sheet.translationY = -(sheet.top - expandedTop(sheet)).toFloat()
    }

    private fun expandedTop(sheet: View): Int =
        ((sheet.parent as? View)?.height ?: sheet.height).minus(sheet.height).coerceAtLeast(0)

    private var sheetImeCallbackCleared = false

    private fun isInPlaceDragging(): Boolean {
        val state = behavior.state
        return isVisible && !isPulling && progressAnimator == null &&
            (state == BottomSheetBehavior.STATE_DRAGGING || state == BottomSheetBehavior.STATE_SETTLING)
    }

    private fun revealInPlace(prefs: LauncherPrefs, instant: Boolean = false) {
        val sheet = binding.drawerSheet
        sheet.animate().cancel()
        // Nebula: one caught closing comes back from where it had got to.
        val caught = sheet.isVisible
        ensureParkedExpanded()
        sheet.translationY = 0f
        // Default pivot is the view centre, which is what ZOOM wants.
        if (!caught) {
            moves.place(transition, 0f)
            moves.frame(transition, 0f)
        }
        sheet.visibility = View.VISIBLE
        val duration = if (instant) 0L else Animations.duration(prefs, transition.openMs)
        if (duration == 0L) {
            moves.place(transition, 1f)
        } else if (!transition.cuts) {
            sheet.animate().alpha(1f).scaleX(1f).scaleY(1f).translationX(0f)
                .setDuration(duration)
                .setInterpolator(Motion.OUT)
                .start()
        }
        // The sheet fades in whole, so only the desktop and scrim follow.
        animateProgress(
            1f, duration, Motion.OUT,
            translate = false, content = false
        )
        // The sheet never changes state here, so the callback that normally
        // announces an open never fires.
        openStateChanged(true)
    }

    private fun dismissInPlace(prefs: LauncherPrefs, instant: Boolean = false) {
        val sheet = binding.drawerSheet
        sheet.animate().cancel()
        val finish = Runnable {
            isClosing = false
            parkSheet()
            resetSearch()
        }
        openStateChanged(false)
        val duration = if (instant) 0L else Animations.duration(prefs, transition.closeMs)
        // Nebula: closing, as a slide out is: the fading sheet takes no
        // touches, and a swipe up or an open turns it round (open).
        isClosing = duration != 0L
        val framed = duration == 0L || transition.cuts
        animateProgress(
            0f, duration, Motion.OUT,
            translate = false, content = false,
            end = if (framed) finish::run else null
        )
        if (!framed) {
            val away = moves.at(transition, 0f)
            sheet.animate().alpha(away.alpha)
                .scaleX(away.scale)
                .scaleY(away.scale)
                .translationX(away.x)
                .setDuration(duration)
                .setInterpolator(Motion.OUT)
                .withEndAction(finish)
                .start()
        }
    }

    // Nebula: a tap on the field's text asks for the keyboard as one on the
    // pill does, retries and all (showKeyboard), where it had Android's one
    // request (upstream #695). Not a click listener: the tap that gives the
    // field its focus is no click. Only watched, the tap stays the field's.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private fun watchFieldTaps() {
        val taps = android.view.GestureDetector(
            context,
            object : android.view.GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapUp(e: MotionEvent): Boolean = false.also { showKeyboard() }
            }
        )
        binding.drawerSearch.setOnTouchListener { _, event -> false.also { taps.onTouchEvent(event) } }
    }

    // Moves the closed sheet between the two parking schemes when the pref
    // changes; a drawer that is open keeps what it has until it closes.
    private fun applyTransition(prefs: LauncherPrefs) {
        val next = prefs.drawer.drawerTransition
        if (next == transition) return
        val wasOpen = isVisible
        transition = next
        // Every mode parks the same way; only the open/close pictures differ.
        if (!wasOpen) parkSheet()
    }

    // The request is not made once and trusted. The keyboard only listens for
    // the field once the window has focus and the field's input connection
    // has started, and both land a moment after the focus is asked for; how
    // long a moment is the phone's business. One post was enough on the
    // test phones, while on others the request went in too early, was
    // dropped, and the drawer opened focused with no keyboard until a tap on
    // the field (#165). So it waits for window focus if there is none, and
    // retries a few frames apart until the field is the one being served.
    private fun showKeyboard() {
        if (!searchFieldVisible) return
        if (!binding.drawerSearch.hasFocus()) binding.drawerSearch.requestFocus()
        cancelKeyboardRequest()
        keyboardTriesLeft = KEYBOARD_TRIES
        keyboardFocusDeadline = SystemClock.uptimeMillis() + KEYBOARD_FOCUS_WAIT_MS
        binding.drawerSearch.post(keyboardRetry)
    }

    private fun tryShowKeyboard() {
        val field = binding.drawerSearch
        // The drawer closed, or a drag or tap took the focus, meanwhile.
        if (!isVisible || !field.hasFocus() || keyboardTriesLeft <= 0) return
        val imm = field.context.getSystemService(InputMethodManager::class.java)
        if (!field.hasWindowFocus() || imm == null) {
            keyboardFocusDeadline = SystemClock.uptimeMillis() + KEYBOARD_FOCUS_WAIT_MS
            return
        }
        keyboardTriesLeft--
        val lastTry = keyboardTriesLeft == 0
        // An explicit request (flags 0), as a tap on the field makes. The
        // implicit kind is one a keyboard may turn down - the platform's do
        // whenever the phone reports a hardware keyboard of any sort - and
        // then the drawer opened focused with no keyboard, a second tap on
        // the field away from typing (#87). The last try asks whatever
        // isActive says, in case a phone never reports the field as served.
        val shown = (imm.isActive(field) || lastTry) && imm.showSoftInput(field, 0)
        if (!shown && !lastTry) {
            field.postDelayed(keyboardRetry, KEYBOARD_RETRY_MS)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !imeVisible) {
            keyboardChecksLeft = KEYBOARD_CHECKS
            field.postDelayed(keyboardCheck, KEYBOARD_CHECK_MS)
        }
    }

    // Some keyboards take the request, say yes, and stay down: on an
    // Infinix (Android 14) the drawer still opened focused with no keyboard
    // after the retries above, until a tap on the field (#184). So a moment
    // later the window's own insets are asked whether a keyboard is
    // actually up, and if not it is asked for again through the window's
    // insets controller - the path the system bars use, which such keyboards
    // follow - and through the input method once more. ime() insets report
    // only from API 30 on, so older phones keep the plain request.
    //
    // A window that already asked for the keyboard treats another ask as a
    // no-op, even when the keyboard never came (#225). So the last ask first
    // withdraws the window's request and makes it fresh a frame later.
    private fun verifyKeyboard() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) return
        val field = binding.drawerSearch
        val ime = android.view.WindowInsets.Type.ime()
        val up = field.rootWindowInsets?.isVisible(ime) != false
        if (up || !keyboardStillWanted(field)) return
        keyboardChecksLeft--
        val controller = field.windowInsetsController
        val ask = {
            if (keyboardStillWanted(field, asking = true)) {
                controller?.show(ime)
                field.context.getSystemService(InputMethodManager::class.java)?.showSoftInput(field, 0)
            }
        }
        if (keyboardChecksLeft > 0) {
            ask()
            field.postDelayed(keyboardCheck, KEYBOARD_CHECK_MS)
        } else {
            controller?.hide(ime)
            field.post(ask)
        }
    }

    // The drawer is still open with the field focused in a focused window,
    // and the check has asks left (or is making its last one).
    private fun keyboardStillWanted(field: View, asking: Boolean = false): Boolean =
        isVisible && field.hasFocus() && field.hasWindowFocus() && (asking || keyboardChecksLeft > 0)

    private fun finishSwipeKeyboard(open: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val animation = swipeKeyboard ?: return
        swipeKeyboard = null
        val show = open && binding.drawerSearch.hasFocus()
        if (!animation.finish(show) && show) showKeyboard()
    }

    private fun cancelKeyboardRequest() {
        finishSwipeKeyboard(open = false)
        keyboardTriesLeft = 0
        keyboardFocusDeadline = 0L
        binding.drawerSearch.removeCallbacks(keyboardRetry)
        keyboardChecksLeft = 0
        binding.drawerSearch.removeCallbacks(keyboardCheck)
    }

    // The field takes typing (not hidden): the bar menu offers Paste only then.
    val searchTypable: Boolean get() = searchFieldVisible

    // The bar menu's Paste: the text into the field as one line, the
    // keyboard up to go on typing.
    fun pasteIntoSearch(text: CharSequence) {
        val field = binding.drawerSearch
        field.setText(text.toString().replace(Regex("\\s+"), " ").trim())
        field.setSelection(field.length())
        showKeyboard()
    }

    // Takes the keyboard down from outside - the item menu opens over it
    // otherwise. A no-op when it isn't up, so callers don't have to ask first.
    fun hideKeyboardIfShowing() {
        if (imeVisible || binding.drawerSearch.hasFocus()) hideKeyboard()
    }

    // Nebula: before a menu: only where the menu can't keep it up (MenuKeyboard).
    fun hideKeyboardForMenu() {
        if (MenuKeyboard.under(binding.root) == 0) hideKeyboardIfShowing()
    }

    private fun hideKeyboard() {
        cancelKeyboardRequest()
        binding.drawerSearch.clearFocus()
        binding.root.context.getSystemService(InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(binding.drawerSearch.windowToken, 0)
        imeVisible = false
        keyboardHeight = 0
        applyInsetPadding()
        liftSearchRow()
    }

    fun focusSearch() {
        if (searchFieldVisible) binding.drawerSearch.requestFocus()
    }

    // The private keyboard setting covers the drawer's own field too, not
    // just the search overlay's. Set on every state change, well before the
    // field can take focus, so the flag is in place when the input
    // connection starts. Never the keyboard's full-screen text box (a
    // phone in landscape): it would cover the results that filter live.
    private fun applyImeOptions(prefs: LauncherPrefs) {
        val target = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI or
            EditorInfo.IME_FLAG_NO_FULLSCREEN or
            (if (prefs.search.searchPrivateKeyboard) EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING else 0)
        if (binding.drawerSearch.imeOptions != target) binding.drawerSearch.imeOptions = target
    }

    // Called on every state emission from the activity's collector.
    fun onState(state: LauncherUiState) {
        applyStyle(state.prefs)
        applyImeOptions(state.prefs)
        pullToSearch = state.prefs.drawer.drawerPullSearch != com.jwlei.nebula.ui.DrawerPullSearch.OFF
        pullOpensIndex = state.prefs.drawer.drawerPullSearch == com.jwlei.nebula.ui.DrawerPullSearch.INDEX
        val drawerScale = drawnIconScale(state.prefs)
        lastDisplay = Triple(drawerScale, state.prefs.drawer.drawerLabels, state.prefs)
        // A tile's content height follows the icon size and the labels.
        if (adapter.setDisplay(drawerScale, state.prefs.drawer.drawerLabels, state.prefs)) refreshGridRows(state.prefs)
        rebuildTabs(state.prefs)
        endEmptyPeek()
        drawTabDots(state)
        // Nebula: the letters' dots too: an app opened lays nothing out.
        if (binding.drawerAlphabetScroller.isShown) binding.drawerAlphabetScroller.refresh()
        // Apps pausing or turning back on greys or restores their icons
        // in the list and the recents row alike.
        val pausedChanged = state.pausedApps != lastPaused
        lastPaused = state.pausedApps
        if (pausedChanged) {
            frequentRowKey = null
            dockRow.invalidate()
        }
        val iconsChanged = state.iconGeneration != lastIconGeneration || pausedChanged
        lastIconGeneration = state.iconGeneration
        if (populated && !isVisible && !isPulling) {
            // Closed: nothing shows, so the rebuild waits for an idle moment
            // (or the next open, if that comes first). Every settings and
            // layout write used to rebuild the whole list right here.
            needsRefresh = true
            if (iconsChanged) iconsStale = true
            refreshWhenIdle()
        } else if (populated) {
            submit()
            // The app list is unchanged when only an override moved, so DiffUtil
            // won't rebind; force it so the re-rendered icons show immediately.
            if (iconsChanged) rebindRows()
            // Nebula: submit() has cut the pages anew where they differ.
            if (iconsChanged) syncPages()
        } else {
            needsRefresh = true
            if (state.apps.isNotEmpty()) populateWhenIdle()
        }
    }

    private var populateQueued = false

    // The list's first build (sort, folders, diff) waited for the first open,
    // on the tap; once the apps are known it is done in the main thread's
    // first idle moment instead (#277). The sheet is GONE, so nothing lays
    // out until it opens; later changes still wait for an open.
    private fun populateWhenIdle() {
        if (populateQueued) return
        populateQueued = true
        android.os.Looper.myQueue().addIdleHandler {
            populateQueued = false
            if (!populated && !isVisible && !isPulling) {
                populated = true
                needsRefresh = false
                submit()
            }
            false
        }
    }

    private var refreshQueued = false
    private var frequentRowLate = false
    private var lateIconsQueued = false

    // A rebuild for late icons: whatever is still missing then is drawn at
    // once, so it can't ask again. When the cache couldn't hold every
    // folder's icons (more members with Prioritize first icon), each round
    // missed again and the folders redrew without end (#289).
    private var lateRebuild = false

    // A drawer folder's member icons came in after its icon was built: the
    // list is built again, now from the cache, once for a burst of them.
    private fun onLateIcons() {
        if (lateIconsQueued) return
        lateIconsQueued = true
        binding.root.post {
            lateIconsQueued = false
            if (!populated) return@post
            if (isVisible || isPulling) {
                lateRebuild = true
                try {
                    submit()
                } finally {
                    lateRebuild = false
                }
            } else {
                // Closed: the next open builds it, from a warmer cache.
                needsRefresh = true
            }
        }
    }

    // A closed drawer's rebuild after a state change, in the main thread's
    // next idle moment, so an open finds it done. New icons rebind every row,
    // as onState's own refresh does.
    @android.annotation.SuppressLint("NotifyDataSetChanged")
    private fun refreshWhenIdle() {
        if (refreshQueued) return
        refreshQueued = true
        android.os.Looper.myQueue().addIdleHandler {
            refreshQueued = false
            val closed = !isVisible && !isPulling
            if (populated && needsRefresh && closed) {
                needsRefresh = false
                submit()
                if (iconsStale) {
                    iconsStale = false
                    adapter.notifyDataSetChanged()
                }
                syncPages()
            }
            false
        }
    }

    // The same apps, drawn anew (an icon, a badge, a paused app, the
    // palette): the list's rows, and an open letter's in Search by index.
    @android.annotation.SuppressLint("NotifyDataSetChanged")
    private fun rebindRows() {
        adapter.notifyDataSetChanged()
        if (indexShowing) indexList.redraw()
    }

    fun notifyContentChanged() {
        rebindRows()
        syncPages()
        // The recents row's icons carry badges too, and its key can't see a
        // count move. Nebula: nor can the drawer dock's.
        frequentRowKey = null
        dockRow.invalidate()
        updateFrequentRow()
    }

    // A badge count moved. Drawer rows carry badges (the activity's
    // decorateIcon applies them), but a closed sheet has nothing to show: mark
    // it instead, and prepareContent rebuilds on the next open. That is the
    // case that mattered - the counts flow replays on every return to the home
    // screen, and this used to rebuild the whole list each time, while hidden.
    // Nebula: or some apps' icons changed. On an open sheet only what shows
    // one of these apps is drawn again, where it is: a press on an app was
    // lost with its page to any notification.
    fun redrawApps(changed: ChangedApps) {
        // A closed sheet's badges are for the next open, which draws all.
        val topRows = (isVisible || changed.icons) && topRowsShow(changed)
        if (topRows) {
            frequentRowKey = null
            dockRow.invalidate()
        }
        if (isVisible) {
            val wanted = { item: Any -> shows(item, changed) }
            adapter.redraw(wanted)
            if (indexShowing) indexList.redraw(changed)
            if (currentStyle == DrawerStyle.PAGED_GRID) {
                pagerAdapter.redraw({ page -> page.any(wanted) }) { holder, _ -> holder.redraw(wanted) }
            }
            if (topRows) updateFrequentRow()
        } else if (changed.icons) {
            // The rebuild waiting for an idle moment takes them (refreshWhenIdle).
            iconsStale = true
        } else {
            // Only the rows' badges: the list itself is unchanged.
            badgesStale = true
        }
    }

    // Nebula: a folder by every app its badge counts, those of the folders
    // inside it too, which its icon shows.
    private fun shows(item: Any, changed: ChangedApps): Boolean =
        AppDrawerAdapter.shows(item, changed) { viewModel.drawerFolderBadgeApps(it.group, it.members) }

    // Nebula: whether the recents row or the drawer dock shows one of these.
    private fun topRowsShow(changed: ChangedApps): Boolean {
        val prefs = viewModel.state.value.prefs
        val dock = com.jwlei.nebula.data.DrawerExtras.of(prefs).dock
        return tabHasRow(selectedTab, prefs) && topRowApps(prefs).any(changed::has) ||
            dock.enabled && dock.entriesFor(dockTab).any { dockEntryShows(it, changed) }
    }

    private fun dockEntryShows(key: String, changed: ChangedApps): Boolean {
        val app = com.jwlei.nebula.data.DrawerDock.appOf(key)
            ?.let(com.jwlei.nebula.data.AppIconSource::appOf)
        val folder = com.jwlei.nebula.data.DrawerDock.folderOf(key)
            ?.let { id -> viewModel.drawerFolderGroups().firstOrNull { it.id == id } }
            ?.let { viewModel.drawerFolderBadgeApps(it, viewModel.drawerFolderApps(it)) }
        // A shortcut's cell carries no badge.
        val shortcut = com.jwlei.nebula.data.DrawerDock.shortcutOf(key)?.takeIf { changed.icons }
        return app?.let(changed::has) == true ||
            shortcut?.let { (serial, pkg) -> changed.hasPackage(pkg, serial) } == true ||
            folder?.let(changed::onFolderOf) == true
    }

    private fun workTabActive(): Boolean = viewModel.workTabActive()

    // Shown unless the system hides the locked space's entry point.
    private fun privateTabActive(): Boolean = DrawerTabSet.shows(viewModel.privateSpace())

    // Nebula: what there is to put on tabs, and whether the private space
    // is a section of the list rather than a tab (DrawerTabSet).
    private fun tabsHave(groups: List<DrawerGroup> = viewModel.drawerTabGroups()) =
        DrawerTabSet.Has(
            groups.isNotEmpty(), workTabActive(), privateTabActive(), new = viewModel.newApps().isNotEmpty()
        )

    private fun privateSectionActive(prefs: LauncherPrefs): Boolean =
        !hiddenAppsShown && DrawerTabSet.privateSection(prefs, tabsHave(), currentStyle == DrawerStyle.PAGED_GRID)

    private fun updatePrivateSection() {
        val space = viewModel.privateSpace() ?: return
        privateSection.privateSectionInstall.visibility = if (space.locked) View.GONE else View.VISIBLE
        privateSection.privateSectionSettings.visibility =
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.BAKLAVA) View.VISIBLE else View.GONE
        privateSection.privateSectionLock.setText(
            if (space.locked) R.string.private_space_unlock else R.string.private_space_lock
        )
    }

    // After an unlock from the section: its header to the top of the list,
    // with the apps under it, once they are in the list.
    private fun revealPrivateSectionIfDue() {
        if (!revealPrivateSection) return
        val space = viewModel.privateSpace()
        val shown = space != null && privateSectionActive(viewModel.state.value.prefs)
        // Still locked, or the apps not listed yet: wait for the next submit.
        val waiting = shown && (space?.locked != false || viewModel.privateApps().isEmpty())
        if (waiting) return
        revealPrivateSection = false
        val position = adapter.privateSectionPosition()
        if (shown && position >= 0) {
            binding.drawerRecycler.post {
                (binding.drawerRecycler.layoutManager as? GridLayoutManager)?.scrollToPositionWithOffset(position, 0)
            }
        }
    }

    private fun updatePrivateBar() {
        val bar = binding.drawerPrivateBar
        val space = viewModel.privateSpace()
        if (selectedTab !== PrivateTab || space == null || searchingExternally) {
            bar.visibility = View.GONE
            return
        }
        bar.visibility = View.VISIBLE
        binding.drawerPrivateStatus.setText(
            if (space.locked) R.string.private_space_locked else R.string.private_space_unlocked
        )
        binding.drawerPrivateInstall.visibility = if (space.locked) View.GONE else View.VISIBLE
        binding.drawerPrivateSettings.visibility =
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.BAKLAVA) View.VISIBLE else View.GONE
        binding.drawerPrivateLock.setText(
            if (space.locked) R.string.private_space_unlock else R.string.private_space_lock
        )
    }

    // The Work tab's controls: a button that pauses work apps above them,
    // or, while they are paused, the card that turns them back on in their
    // place.
    private fun updateWorkViews() {
        val shown = WorkTabView.of(
            onWorkTab = selectedTab === WorkTab,
            searching = searchingExternally,
            paused = viewModel.workPaused()
        )
        binding.drawerWorkBar.visibility = if (shown == WorkTabView.PAUSE_BUTTON) View.VISIBLE else View.GONE
        val card = if (shown == WorkTabView.PAUSED_CARD) View.VISIBLE else View.GONE
        if (binding.drawerWorkPaused.visibility != card) {
            binding.drawerWorkPaused.visibility = card
            updateFastScrollerVisibility()
        }
    }

    private fun startSender(sender: android.content.IntentSender?) {
        sender ?: return
        val activity = binding.root.context as? android.app.Activity ?: return
        runLogged("start intent sender") { PendingStarts.start(activity, sender) }
    }

    private fun appsForTab(tab: Any?): List<LaunchableApp> = tabList.apps(dockKey(tab))

    // The same tab by what it shows: a rebuilt bar holds new group objects.
    private fun sameTab(a: Any?, b: Any?): Boolean =
        if (a is DrawerGroup && b is DrawerGroup) a.id == b.id else a === b

    // The tab holds the group as it was when the bar was built, and picking
    // its apps doesn't rebuild the bar: read the members from what is stored,
    // or an app just added leaves All without showing up here.
    private fun storedTab(tab: DrawerGroup): DrawerGroup =
        viewModel.drawerTabGroups().firstOrNull { it.id == tab.id } ?: tab

    // Nebula: the group tab showing, null on the main list: where New folder goes.
    val groupShown: DrawerGroup? get() = (selectedTab as? DrawerGroup)?.let(::storedTab)

    private fun submit(replace: Boolean = false) {
        val tab = selectedTab
        val prefs = prefsOf(tab)
        val content = tabContent(tab, prefs)
        adapter.emptyState = content.emptyState
        val section = tab == null && privateSectionActive(prefs)
        if (section) updatePrivateSection()
        adapter.setPrivateSection(
            if (section) privateSection.root else null,
            if (section) viewModel.privateApps() else emptyList()
        )
        adapter.customOrder = customOrder(tab, prefs)
        adapter.leftOut = pinsLeftOut(tab)
        adapter.letterList = letterList(prefs)
        adapter.submit(content.apps, content.folders, prefs.drawer.drawerFoldersFirst, listOrder(prefs), replace)
        revealPrivateSectionIfDue()
        // The first apps make a tile measurable. Nebula: and apps come or
        // gone can change the longest label the rows are measured from (an
        // empty tab's first ones); a tab just picked measures after this.
        val relabelled = !replace && adapter.measuredFrom != gridMeasuredFrom
        if (adapter.tileHeightPx == 0 || relabelled) refreshGridRows(prefs)
        updatePrivateBar()
        updateWorkViews()
        // Nebula: as the list's own diff has it, but for another tab's.
        syncPages(changedOnly = !replace)
        updateFrequentRow()
        if (indexShowing) indexPanel.refresh()
    }

    // Nebula: the prefs a tab's list goes by, All's or the other tabs' own
    // (DrawerTabOrder), with the sort picked for now (PassingSort). Only to lay
    // a list out: what is stored starts from the state's. The other tabs' are
    // kept, as a swipe asks for them each frame.
    private fun prefsOf(tab: Any?): LauncherPrefs {
        val prefs = viewModel.state.value.prefs
        val key = dockKey(tab)
        if (key == null) {
            val all = allPrefs?.takeIf { (from, _) -> from === prefs }
                ?: (prefs to passingSort.over(prefs, null)).also { allPrefs = it }
            return all.second
        }
        val kept = otherTabsPrefs?.takeIf { (from, _) -> from === prefs }
            ?: (prefs to passingSort.over(prefs, key)).also { otherTabsPrefs = it }
        return kept.second
    }

    private fun pickSort(sort: DrawerSort) {
        passingSort.pick(viewModel.state.value.prefs, dockTab, sort)
        sortAnew()
        scrollToStart()
    }

    private fun dropPassingSort() {
        if (passingSort.clear()) sortAnew()
    }

    // The showing tab's list in the order it goes by now, with the letters or
    // the scrollbar that order has.
    private fun sortAnew() {
        forgetTabPrefs()
        fitLetterRoom()
        if (populated) submit(replace = true)
        updateFastScrollerVisibility()
        if (populated) refreshGridRows(viewModel.state.value.prefs)
        showSortButton()
    }

    private fun forgetTabPrefs() {
        allPrefs = null
        otherTabsPrefs = null
    }

    private var otherTabsPrefs: Pair<LauncherPrefs, LauncherPrefs>? = null
    private var allPrefs: Pair<LauncherPrefs, LauncherPrefs>? = null

    // Nebula: another tab picked, whose letters take another room: before its
    // apps are laid out in it.
    private fun fitLetterRoom() {
        if (alphabetRoomPx() == appliedLetterRoom) return
        applyInsetPadding()
        if (currentStyle != DrawerStyle.VERTICAL_GRID) return
        adapter.tileWidthPx = gridWidthPx() / columnCount(viewModel.state.value.prefs)
    }

    // The room the list was last given for the letters (applyInsetPadding).
    private var appliedLetterRoom = 0

    private class TabContent(
        val apps: List<LaunchableApp>,
        val folders: List<AppDrawerAdapter.FolderEntry>,
        val emptyState: AppDrawerAdapter.EmptyState?
    )

    // What a tab lists: the drawer's list for the tab showing, and the
    // neighbour beside it while a swipe moves the list (bindTabPeek).
    private fun tabContent(tab: Any?, prefs: LauncherPrefs): TabContent {
        val key = dockKey(tab)
        val folders = tabList.folders(key).map { group ->
            val members = viewModel.drawerFolderApps(group)
            AppDrawerAdapter.FolderEntry(
                group, buildFolderIcon(group, members, ::onLateIcons.takeUnless { lateRebuild }), members
            )
        }
        val apps = tabList.beside(key, folders.map { it.group }, prefs)
        val emptyState = (tab as? DrawerGroup)?.let { group ->
            val surface = Styles.resolve(binding.root.context, prefs).of(SurfaceId.DRAWER)
            AppDrawerAdapter.EmptyState(
                binding.root.context.getString(R.string.drawer_tab_empty),
                binding.root.context.getString(R.string.select_apps),
                // On the drawer's colours, as its labels, tabs and scrubber are.
                withAlpha(surface.text, TAB_TEXT_ALPHA),
                surface.accent
            ) { onSelectTabApps(storedTab(group)) }
        }
        return TabContent(apps, folders, emptyState)
    }

    // Nebula: a tab's own order, under the Custom sort. A drag's new one
    // holds until both its writes are in, so the list never shows the old.
    private fun customOrder(tab: Any?, prefs: LauncherPrefs): List<String>? {
        val stored = com.jwlei.nebula.data.DrawerExtras.of(prefs).orderOf(dockKey(tab))
        val custom = prefs.drawer.drawerSort == DrawerSort.CUSTOM
        draggedOrder?.let { (key, keys) ->
            if (custom && stored == keys) draggedOrder = null
            if (key == dockKey(tab)) return keys
        }
        return stored.takeIf { custom }
    }

    // The tab's key and the order a drag left it in, until stored.
    private var draggedOrder: Pair<String?, List<String>>? = null

    // Nebula: an item held in the list rearranges it (DrawerReorderDrag);
    // null where there is no order to change: a search or Search by index.
    // In a locked drawer it only goes on to the home screen (DrawerHomeDrag).
    // Whatever is locked, the item lifts, and the place it is let go at says
    // which lock is asked for: the drawer's in the drawer, home's on the plate.
    // Held in the drawer dock, it moves along the dock, off it, or into a
    // tab (DrawerDockDrag).
    fun reorderDrag(anchor: View): LiveDragController.WindowDrag? {
        val rows = dragRows()
        val root = binding.root as ViewGroup
        val home = homeMark(goesHome(anchor, rows.area))
        val inDock = anchor.isDescendantOf(dockRow.cellsRow)
        // Nebula: asked once for the drag, not at each step of it.
        val dockRules by lazy(LazyThreadSafetyMode.NONE) {
            DrawerDockPanels.rules(context, viewModel.state.value.prefs)
        }
        return when {
            !listsPlainly() -> null
            drawerLocked -> DrawerHomeDrag(root, home) {
                // Once the drag has ended, which closes the menus.
                root.post(::refuseMove)
            }.takeIf { home.open || inDock }
            // Nebula: a pinned app moves among the top rows' pins. First: in
            // the list's styles the rows are in the list's own header.
            inTopRow(anchor) -> TopRowDrag(topRowCells, root, home, ::offerUndoUnpin)
            anchor.isDescendantOf(rows.area) ->
                listDrag(rows, home, arranges = ::dragArranges)
            inDock -> DrawerDockDrag(
                DrawerDockDrag.Parts(dockRow.cellsRow, root, dockColumns(), ::tabAt, home) { key, column ->
                    dockTakes(key, column, dockRules)
                },
                ::onDockDrop
            )
            else -> null
        }
    }

    private fun listDrag(rows: DrawerDragRows, home: HomeDropMark, arranges: () -> Boolean): DrawerReorderDrag {
        val dockRules by lazy(LazyThreadSafetyMode.NONE) {
            DrawerDockPanels.rules(context, viewModel.state.value.prefs)
        }
        val dock = DrawerReorderDrag.Dock({ dockRow.view }) { dockCellFor(it, dockRules) }
        val ways = DrawerReorderDrag.Ways(dock, home, reorderTabs, arranges)
        return DrawerReorderDrag(rows, adapter, binding.root as ViewGroup, ways, ::onReorderDrop)
    }

    // Nebula: the list as the place an app held in this folder's open card can
    // be let go in, with the card's way home (DrawerFolderDrag). Null where the
    // list shown is none an app is put in: a search, the New, Work and Private
    // tabs, and the hidden apps alone. The rows make room only under a custom
    // order: another sort places the app itself. asked: as the card's folder is
    // to change after Lock drawer was asked for and opened.
    internal fun folderExit(folder: DrawerGroup, home: HomeDropMark, asked: () -> Unit): DrawerFolderDrag.InList? {
        val takes = selectedTab == null || selectedTab is DrawerGroup
        if (!takes || !listsPlainly() || onlyHidden) return null
        return DrawerFolderDrag.InList(
            enter = { app, rawX, rawY ->
                listDrag(dragRows(), home) { dragArranges && customSorted }.takeUnless { drawerLocked }
                    ?.also { it.enter(app, folder, rawX, rawY) }
            },
            // Once the drag has ended, which closes the menus.
            refused = { app ->
                binding.root.post {
                    DrawerLock.refused(context, viewModel) {
                        asked()
                        folderDrop.out(app, folder, groupShown)
                    }
                }
            }
        )
    }

    private val customSorted: Boolean get() = prefsOf(selectedTab).drawer.drawerSort == DrawerSort.CUSTOM

    // Nebula: the plate at the drawer's top that is the way home, for an item of
    // the drawer's own or of a folder open over it (DrawerFolderDrag).
    fun homeMark(goesHome: Boolean = true): HomeDropMark {
        val look = HomeDropMark.Look(
            motion = { Animations.enabled(viewModel.state.value.prefs) },
            accent = { Styles.resolve(context, viewModel.state.value.prefs).of(SurfaceId.DRAWER).accent },
            hideBar = { dragHidesStatusBar(it) }
        )
        val way = when {
            !goesHome -> HomeDropMark.Way.NONE
            viewModel.state.value.prefs.home.desktopLocked -> HomeDropMark.Way.LOCKED
            else -> HomeDropMark.Way.OPEN
        }
        return HomeDropMark(binding.root as ViewGroup, binding.drawerSheet, dragRows().area, look, way)
    }

    // Nebula: one of the drawer's own that can go on the home screen: all in
    // the list and the top rows, and in the dock its apps and folders.
    private fun goesHome(anchor: View, list: View): Boolean = when {
        inTopRow(anchor) || anchor.isDescendantOf(list) -> true
        anchor.isDescendantOf(dockRow.cellsRow) ->
            DrawerDockDrag.keyOf(dockRow.cellsRow, anchor)?.let(DrawerDockDrag::goesFurther) == true
        else -> false
    }

    // The pages, or the list, which an empty tab shows in their place.
    private fun dragRows(): DrawerDragRows {
        if (binding.drawerPager.visibility != View.VISIBLE) return ListDragRows(binding.drawerRecycler, adapter)
        return PageDragRows(
            binding.drawerPager,
            pages = { pagerAdapter.pages.size },
            motion = { Animations.scrollPages(viewModel.state.value.prefs) },
            cut = { syncPages(changedOnly = true) }
        )
    }

    // The tab bar's tab under a point on the screen, and where it is; All's
    // tag is Unit.
    private fun tabAt(rawX: Float, rawY: Float): Pair<Any, android.graphics.Rect>? {
        val tabs = binding.drawerTabs.takeIf { it.isShown } ?: return null
        return (0 until tabs.tabCount).firstNotNullOfOrNull { index ->
            val tab = tabs.getTabAt(index) ?: return@firstNotNullOfOrNull null
            val at = IntArray(2).also(tab.view::getLocationOnScreen)
            val rect = android.graphics.Rect(at[0], at[1], at[0] + tab.view.width, at[1] + tab.view.height)
            if (rect.contains(rawX.toInt(), rawY.toInt())) (tab.tag ?: Unit) to rect else null
        }
    }

    // The tab bar to a drag in the list (DrawerReorderDrag.Tabs): All and
    // the group tabs, which an app moves between. Nebula: and out of New.
    private val reorderTabs = object : DrawerReorderDrag.Tabs {
        override fun at(rawX: Float, rawY: Float): DrawerReorderDrag.TabSpot? =
            tabAt(rawX, rawY)?.first?.takeIf { it !== NewTab }?.let { tag -> spot(tag.takeUnless { it == Unit }) }

        override fun covers(rawX: Float, rawY: Float): Boolean = tabAt(rawX, rawY) != null

        override fun shown(): DrawerReorderDrag.TabSpot? = spot(selectedTab)

        override fun listsFolders(): Boolean =
            if (selectedTab == null) !onlyHidden && !viewModel.allHidesFolders() else selectedTab is DrawerGroup

        override fun select(spot: DrawerReorderDrag.TabSpot) {
            binding.drawerTabs.getTabAt(spot.index)?.select()
        }

        private fun spot(tag: Any?): DrawerReorderDrag.TabSpot? {
            val tabs = binding.drawerTabs
            val index = (0 until tabs.tabCount).firstOrNull { sameTab(tabs.getTabAt(it)?.tag, tag) }
            val view = index?.let { tabs.getTabAt(it)?.view }
            val movable = tag == null || tag is DrawerGroup || tag === NewTab
            return if (index == null || view == null || !movable) null
            else DrawerReorderDrag.TabSpot(view, index, (tag as? DrawerGroup)?.let(::storedTab))
        }
    }

    val undo = DrawerUndo(binding.root)

    // Add to > Tab and a drag held over a tab both move an app this way.
    val tabMove = TabMove(context, viewModel, undo)

    private val dockDrop = DrawerDockDrop(context, viewModel, undo) { dockItems?.takeOff(it) }

    private val folderDrop = DrawerFolderDrop(context, viewModel, undo)

    private fun onDockDrop(drop: DrawerDockDrag.Drop) = dockDrop.made(drop, dockTab, dockColumns())

    // Nebula: whether an entry of the dock let go at a column goes there.
    private fun dockTakes(key: String, column: Int, rules: com.jwlei.nebula.data.DrawerDockRules): Boolean {
        val dock = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock
        return dock.withPlaced(dockTab, key, column, dockColumns(), rules) != dock
    }

    // An app's or folder's key, while the drawer's order may be changed:
    // under letters it isn't, since an order of its own would end them, nor
    // with Custom order by dragging off.
    // The holder is the list's, or one of its pages'.
    private fun orderKey(holder: RecyclerView.ViewHolder): String? {
        val key = (holder.bindingAdapter as? AppDrawerAdapter)?.itemKeyAt(holder.bindingAdapterPosition)
        return key.takeIf { !drawerLocked && !adapter.headed && dragArranges }
    }

    // The All tab showing the hidden apps alone.
    private val onlyHidden: Boolean get() = tabList.onlyHidden(dockTab)

    // Not among the hidden apps alone: an order of those few would be stored
    // as the whole list's.
    private val dragArranges: Boolean
        get() = DrawerExtras.of(viewModel.state.value.prefs).dragOrder && !onlyHidden

    // As a drag's drop would, one place over in the order shown.
    private fun moveInOrder(key: String, delta: Int): Boolean {
        val movable = canReorder() && !adapter.headed
        val keys = if (movable) ListMoveActions.moved(adapter.shownKeys(), key, delta) else null
        keys?.let { onReorderDrop(DrawerReorderDrag.Drop.Reordered(it)) }
        return keys != null
    }

    private fun canReorder(): Boolean = listsPlainly() && !drawerLocked

    // Neither a search nor Search by index over the tab's list.
    private fun listsPlainly(): Boolean =
        isExpanded && binding.drawerSearch.text.isNullOrBlank() && !indexShowing

    // The padlock, for what was pulled in a locked drawer.
    private fun refuseMove() {
        DrawerLock.refused(context, viewModel)
    }

    private val drawerLocked: Boolean get() = DrawerLock.on(viewModel.state.value.prefs)

    private fun View.isDescendantOf(ancestor: View): Boolean {
        var at: android.view.ViewParent? = parent
        while (at != null) {
            if (at === ancestor) return true
            at = at.parent
        }
        return false
    }

    private fun onReorderDrop(drop: DrawerReorderDrag.Drop) {
        val extras = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs)
        val tab = dockKey(selectedTab)
        // Nebula: the tab's own, where All's is another (DrawerTabOrder).
        val sort = prefsOf(selectedTab).drawer.drawerSort
        val stored = DrawerTabOrder.shown(viewModel.state.value.prefs, tab).drawer.drawerSort
        when (drop) {
            is DrawerReorderDrag.Drop.Reordered -> {
                val keys = adapter.wholeOrder(drop.keys)
                draggedOrder = tab to keys
                val before = extras.orderOf(tab)
                viewModel.setTabSort(tab, DrawerSort.CUSTOM) { withOrder(tab, keys) }
                // Said when the drag starts a custom order, not on each
                // drag within one; the sort may already be Custom from an
                // order since reset.
                // Nebula: back to the stored sort: one picked for now is over.
                if (passingSort.clear()) forgetTabPrefs()
                if (before == null || sort != DrawerSort.CUSTOM || stored != DrawerSort.CUSTOM) {
                    offerUndoCustom(tab, stored, before)
                }
            }
            is DrawerReorderDrag.Drop.NewFolder -> folderDrop.together(drop.held, drop.onto, groupShown)
            is DrawerReorderDrag.Drop.IntoFolder -> folderDrop.into(drop.held, drop.folder)
            is DrawerReorderDrag.Drop.ToDock -> dropOnDock(extras.dock, tab, drop)
            is DrawerReorderDrag.Drop.ToTab -> {
                placeWhereLetGo(tab, drop.keys)
                tabMove.move(drop.app, drop.from, drop.to)
            }
            is DrawerReorderDrag.Drop.OutOfFolder -> {
                placeWhereLetGo(tab, drop.keys)
                folderDrop.out(drop.app, drop.from, drop.to)
            }
        }
    }

    // An app new to a tab, where it was let go under a custom order; otherwise
    // the tab's sort places it, as it does among the hidden apps alone.
    private fun placeWhereLetGo(tab: String?, shown: List<String>) {
        if (!customSorted || onlyHidden) return
        val keys = adapter.wholeOrder(shown)
        draggedOrder = tab to keys
        viewModel.editDrawerExtras { withOrder(tab, keys) }
    }

    // The drag made a custom order: said so, with Undo back to the sort
    // and the order there were before it.
    // Nebula: an app dragged off the favorites row.
    private fun offerUndoUnpin(key: String, back: () -> Unit) {
        val app = viewModel.visibleApps().firstOrNull { TopRowPins.keyOf(it) == key } ?: return
        undo.offer(context.getString(R.string.top_row_unpinned, app.label), onUndo = back)
    }

    private fun offerUndoCustom(tab: String?, sort: DrawerSort, before: List<String>?) {
        undo.offer(context.getString(R.string.custom_order_set), onUndone = ::offerDragOrderOff) {
            draggedOrder = null
            viewModel.setTabSort(tab, sort) { withOrder(tab, before) }
        }
    }

    // Who undid the order a drag made may not want drags to make one (#73).
    private fun offerDragOrderOff() {
        undo.ask(R.string.drag_order_turn_off, R.string.turn_off) {
            viewModel.editDrawerExtras { copy(dragOrder = false) }
        }
    }

    private fun dropOnDock(
        dock: com.jwlei.nebula.data.DrawerDock,
        tab: String?,
        drop: DrawerReorderDrag.Drop.ToDock
    ) {
        val key = dockKeyOf(drop)
        // Nebula: a full dock says so while the item is held over it, and
        // takes no drop (DrawerReorderDrag.overDock).
        if (key == null || dock.holds(tab, key)) return
        val rules = DrawerDockPanels.rules(context, viewModel.state.value.prefs)
        val at = dockColumnAt(drop)
        viewModel.addToDrawerDock(tab, key, dockColumns(), rules, at)
        if (at != null && dock.cells(tab, dockColumns()).getOrNull(at) != null) OverlapHint.tell(context, viewModel)
    }

    private fun dockKeyOf(drop: DrawerReorderDrag.Drop.ToDock): String? =
        drop.app?.let { com.jwlei.nebula.data.DrawerDock.appKey(it.userSerial, it.packageName, it.className) }
            ?: drop.folder?.let { com.jwlei.nebula.data.DrawerDock.folderKey(it.id) }

    // The cell of the dock dropOnDock puts it in, on the screen, for the
    // drag to outline; null with no room.
    private fun dockCellFor(
        drop: DrawerReorderDrag.Drop.ToDock,
        rules: com.jwlei.nebula.data.DrawerDockRules
    ): android.graphics.Rect? {
        val columns = dockColumns()
        val dock = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock
        return dockKeyOf(drop)?.let { dock.landingColumn(dockTab, it, columns, rules, dockColumnAt(drop)) }
            ?.let { DropOutline.columnRect(dockRow.cellsRow, columns, it) }
    }

    // The dock's column under the finger.
    private fun dockColumnAt(drop: DrawerReorderDrag.Drop.ToDock): Int {
        val row = dockRow.cellsRow
        return columnAt(row, dockColumns(), drop.rawX - IntArray(2).also(row::getLocationOnScreen)[0])
    }

    private fun listOrder(prefs: LauncherPrefs) = AppDrawerAdapter.Order.of(prefs.drawer.drawerSort)

    // Nebula: how a tab's list goes by its letters, the one showing's and a
    // swiped one's alike.
    private fun letterList(prefs: LauncherPrefs) = tabList.letters(prefs)

    // The top row above the list: All tab only, hidden while a query
    // filters, rebound only when its membership or the icons change.
    private var frequentRowKey: String? = null
    // Last icon generation the list was bound at; a change means per-app
    // icons moved even though the app list is identical (DiffUtil would skip).
    private var lastIconGeneration = -1
    private var lastPaused = PausedApps()


    // Its entries' key for the tab showing (DrawerDock.scopeOf).
    val dockTab: String? get() = dockKey(selectedTab)

    private fun dockKey(tab: Any?): String? = when (tab) {
        null -> null
        WorkTab -> DOCK_WORK
        PrivateTab -> DOCK_PRIVATE
        NewTab -> com.jwlei.nebula.data.NewApps.NEW_TAB
        is DrawerGroup -> tab.id
        else -> null
    }

    // The drawer's columns, so the dock's menus know when it is full.
    fun dockColumns(): Int = columnCount(viewModel.state.value.prefs)

    private fun updateDock() {
        val prefs = viewModel.state.value.prefs
        val dock = com.jwlei.nebula.data.DrawerExtras.of(prefs).dock
        val keys = dock.entriesFor(dockTab)
        if (!dock.enabled || isSearching() || keys.isEmpty()) {
            dockAwayToSearch = dock.enabled && isSearching()
            slidingBar(prefs, dockAwayToSearch) { dockRow.hide() }
            return
        }
        placeDock(prefs)
        val cells = dockCells(prefs, dock)
        // Nebula: icons not rendered yet come in off the main thread, and the
        // row is built again once they are, any still missing then drawn at
        // once, so it can't ask again: as the top row's (updateFrequentRow).
        val late = ItemIcons.LateIcons().takeUnless { dockLate }
        dockLate = false
        val key = keys.joinToString() + "|${dock.places.hashCode()}" +
            "|${cells.columns}|$lastIconGeneration|${cells.look.iconSizePx}" +
            "|${styleKey(prefs)}|${dock.labels}|${viewModel.drawerFolderGroups().hashCode()}" +
            "|${dock.gestures.hashCode()}|${dock.swipeOpen.hashCode()}" +
            "|${DrawerDockKey.of(viewModel.state.value, AppLock.unlocked())}|$dockLateRounds"
        val entries = { dockEntries(dockTab, cells.columns, late).also { startDockLate(late) } }
        slidingBar(prefs, dockAwayToSearch) { dockRow.show(prefs, dock, entries, cells, key) }
        dockAwayToSearch = false
        clipSheet()
        // Nebula: those past the columns behind a "+n" (widgets have no menu row).
        val waiting = dock.waiting(dockTab, cells.columns)
            .filter { com.jwlei.nebula.data.DrawerDock.widgetOf(it) == null }
        dockRow.showOverflow(waiting.size) { anchor ->
            dockMore.show(anchor, dockEntries(waiting))
        }
    }

    // Typing takes the dock away, and a search bar over it (DrawerBarsOverDock)
    // slides down to the keyboard, and back up when the dock is there again.
    private var dockAwayToSearch = false
    private var barSlideMs = 0L

    private fun slidingBar(prefs: LauncherPrefs, slides: Boolean, change: () -> Unit) {
        barSlideMs = if (slides) Animations.duration(prefs, Motion.MEDIUM_MS) else 0L
        change()
        barSlideMs = 0L
    }

    private var dockLate = false
    // Part of the row's key: icons that came in are nothing else in it.
    private var dockLateRounds = 0

    private fun startDockLate(late: ItemIcons.LateIcons?) {
        late?.start(viewModel.appCatalog()) {
            dockLate = true
            dockLateRounds++
            updateDock()
        }
    }

    // The dock's cells: the drawer's columns, its icon box at the dock's
    // own size, and labels when both the drawer and the dock have them.
    private fun dockCells(prefs: LauncherPrefs, dock: com.jwlei.nebula.data.DrawerDock): DrawerDockRow.Cells {
        val columns = columnCount(prefs)
        val (iconSizePx, labelScale) = frequentRowSizes(prefs, columns)
        // Nebula: a dock made narrow keeps its icons in their cells.
        val inFrom = context.dp(DrawerDockWidth.margin(prefs, DrawerDockWidth.of(context, prefs)))
        val dockIconPx = (iconSizePx * dock.iconScale / PERCENT).toInt().let {
            if (inFrom <= 0) it else minOf(
                it, (gridWidthPx(padded = false) - 2 * (sidePaddingPx() + inFrom)) / columns.coerceAtLeast(1)
            )
        }.coerceAtLeast(1)
        val look = FrequentAppsRowView.CellLook(dockIconPx) { label ->
            LabelStyler.apply(label, prefs, onWallpaper = false, context = LabelContext.DRAWER)
            // On the dock's colours, with the Label color over them as on the drawer's.
            val surface = Styles.resolve(context, prefs).of(SurfaceId.DRAWER_DOCK)
            label.setTextColor(labelColorOn(surface.text, surface.textPicked, prefs.labels.labelColor))
            if (labelScale != 1f) label.setTextSize(TypedValue.COMPLEX_UNIT_PX, label.textSize * labelScale)
            label.visibility = if (prefs.drawer.drawerLabels && dock.labels) View.VISIBLE else View.GONE
        }
        return DrawerDockRow.Cells(columns, look, sidePaddingPx())
    }

    // Nebula: a tab's cells, as many as the columns hold: side by side with
    // its empty ones, or each at its column, the lowest first, where some lie
    // over each other (DrawerDockLayers).
    private fun dockEntries(
        tab: String?,
        columns: Int,
        late: ItemIcons.LateIcons? = null
    ): List<FrequentAppsRowView.Entry> {
        val dock = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock
        if (!dock.layered(tab)) {
            return dockEntries(dock.entriesFor(tab).take(dock.fitting(tab, columns)), late)
        }
        val spots = dock.spots(tab).filter { it.end <= columns }
        return dockEntries(spots.map { it.key }, late)
            .onEachIndexed { index, entry -> entry.column = spots[index].column }
    }

    // Its cells for the keys given: apps and the drawer's folders, each
    // acting as it does in the list. late: takes the icons not rendered yet,
    // their places left empty; without it they are drawn at once.
    private fun dockEntries(
        keys: List<String>,
        late: ItemIcons.LateIcons? = null
    ): List<FrequentAppsRowView.Entry> {
        val apps = viewModel.appsForPicking().associateBy(viewModel::hiddenKey)
        val folders = viewModel.drawerFolderGroups().associateBy { it.id }
        val dock = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock
        return keys.map { key ->
            com.jwlei.nebula.data.DrawerDock.appOf(key)?.let(apps::get)?.let { app ->
                FrequentAppsRowView.Entry(
                    app.label,
                    decorateIcon(dockIcon(app, late), app),
                    onLongPress = { view -> onAppLongPress(view, app) }
                ) { view -> onAppClick(view, app) }.apply {
                    hideLabel = app.hideLabel
                    onBound = { view -> dockItems?.bindGestures(view, key, app.userSerial) }
                }
            } ?: com.jwlei.nebula.data.DrawerDock.folderOf(key)?.let(folders::get)?.let { group ->
                val members = viewModel.drawerFolderApps(group)
                // Nebula: Swipe to open folder, as a home folder's: a tap
                // opens its first app, whose icon it wears until it has its
                // own or is set to show its preview, and a swipe up the folder.
                val first = members.firstOrNull()?.takeIf { dock.opensOnSwipe(key) }
                val shows = FolderLooks.swipeIcon(viewModel.state.value.prefs, viewModel.groupFolderLook(group.id))
                val covered = !group.hasCustomIcon && shows == com.jwlei.nebula.data.SwipeIcon.FIRST_APP
                FrequentAppsRowView.Entry(
                    group.shownLabel,
                    dockFolderIcon(group, members, cover = first?.takeIf { covered }, late),
                    onLongPress = { view -> onFolderLongPress(view, group, members) }
                ) { view ->
                    if (first != null) onAppClick(view, first) else onFolderClick(view, group, members)
                }.apply {
                    onBound = { view ->
                        val open = { onFolderClick(view, group, members) }
                        dockItems?.bindGestures(view, key, 0L, open, opensOnSwipe = first != null)
                    }
                }
            } ?: otherDockEntry(key) ?: emptyDockCell()
        }.onEachIndexed { index, entry -> entry.key = keys[index] }
    }

    // An app's icon from the cache; one not there yet goes to late, or is
    // drawn at once without it.
    private fun dockIcon(app: LaunchableApp, late: ItemIcons.LateIcons?): Drawable? {
        val catalog = viewModel.appCatalog()
        val cached = catalog.cachedIcon(app)
        if (cached == null) late?.add(app, null)
        return cached ?: if (late == null) catalog.iconFor(app) else null
    }

    // A folder's: the app it opens on a tap (cover), or its preview, with gaps
    // for the apps not rendered yet. They go to late too, so the row is built
    // again once, when all of them are in: the apps the preview draws, not
    // every app in the folder, which the whole row then waited for. Its badge
    // is the folder's, every app's in it, in either icon.
    private fun dockFolderIcon(
        group: DrawerGroup,
        members: List<LaunchableApp>,
        cover: LaunchableApp?,
        late: ItemIcons.LateIcons?
    ): Drawable? {
        val inside = viewModel.drawerFolderBadgeApps(group, members)
        val icon = if (cover != null) {
            dockIcon(cover, late)
        } else {
            if (late != null && !group.hasCustomIcon) {
                ItemIcons.drawerPreviewApps(context, viewModel, group, members).forEach { dockIcon(it, late) }
            }
            buildFolderIcon(group, members, late?.let { {} })
        }
        return icon?.let { decorateFolderIcon(it, inside) }
    }

    // A cell left empty ("x x o x"), or one whose app is gone: it keeps the
    // ones after it in their columns.
    private fun emptyDockCell() = FrequentAppsRowView.Entry("", null, content = View(context)) {}

    // Nebula: what else a dock holds, through the activity: an app's
    // shortcut, a widget one row tall. Null when the activity has none.
    interface DockItems {
        fun shortcutIcon(serial: Long, packageName: String, shortcutId: String): android.graphics.drawable.Drawable?
        fun openShortcut(view: View, serial: Long, packageName: String, shortcutId: String)
        fun widgetView(appWidgetId: Int): View?

        // Its menu (Remove from drawer dock).
        fun entryMenu(view: View, key: String)

        // Nebula: held: that menu, and a drag along the dock once the finger
        // moves (DrawerDockDrag).
        fun entryHeld(view: View, key: String)

        // Off the dock, with its Undo.
        fun takeOff(key: String)

        // The dock's empty part held: add a shortcut or a widget.
        fun addMenu(view: View)

        // Its "+n" tapped: a menu of these rows.
        fun openMenu(anchor: View, rows: (NebulaPopupMenu) -> Unit): NebulaPopupMenu

        // An app's or a folder's cell, just built: its own swipes and double
        // tap (DrawerDock.gestures), run as a home dock icon's are.
        // openFolder: what opens a folder's card, for its Open folder action
        // and, opensOnSwipe, for its swipe up.
        fun bindGestures(
            view: View,
            key: String,
            userSerial: Long,
            openFolder: (() -> Unit)? = null,
            opensOnSwipe: Boolean = false
        )
    }

    // Whether the view is one of the dock's cells, or in one: an app is in
    // the list too, and only its dock icon has gestures to edit.
    fun inDock(view: View): Boolean =
        generateSequence(view.parent) { it.parent }.any { it === dockRow.view }

    var dockItems: DockItems? = null

    private fun otherDockEntry(key: String): FrequentAppsRowView.Entry? {
        val items = dockItems ?: return null
        val dock = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock
        // A private app's shortcut leaves its cell empty until the unlock, as
        // the app itself does: its name can be a chat's.
        return com.jwlei.nebula.data.DrawerDock.shortcutOf(key)?.takeUnless { (serial, pkg) ->
            PackageLock.hides(viewModel.state.value.prefs, serial, pkg)
        }?.let { (serial, pkg, id) ->
            FrequentAppsRowView.Entry(
                dock.names[key].orEmpty(),
                items.shortcutIcon(serial, pkg, id),
                onLongPress = { view -> items.entryHeld(view, key) }
            ) { view -> items.openShortcut(view, serial, pkg, id) }
        } ?: widgetEntry(items, dock, key)
    }

    private fun widgetEntry(
        items: DockItems,
        dock: com.jwlei.nebula.data.DrawerDock,
        key: String
    ): FrequentAppsRowView.Entry? {
        val id = com.jwlei.nebula.data.DrawerDock.widgetOf(key) ?: return null
        // One whose app is gone keeps its columns, as the dock lays them
        // out, and says so: a press opens its menu, to take it off.
        val content = items.widgetView(id) ?: missingWidget().apply { setOnClickListener { items.entryMenu(it, key) } }
        content.setOnLongClickListener { view ->
            items.entryHeld(view, key)
            true
        }
        return FrequentAppsRowView.Entry(
            context.getString(R.string.widget), null, content = content, span = dock.spanOf(key)
        ) {}
    }

    private fun missingWidget(): View = android.widget.TextView(context).apply {
        text = context.getString(R.string.card_widget_unavailable)
        gravity = android.view.Gravity.CENTER
        maxLines = 2
        setTextSize(TypedValue.COMPLEX_UNIT_SP, MISSING_WIDGET_TEXT_SP)
        setTextColor(Styles.resolve(context, viewModel.state.value.prefs).of(SurfaceId.DRAWER_DOCK).text)
    }

    // A tab swipe carries a dock kept per tab with the list (DrawerDockRow
    // .follow); one shared by every tab stays where it is.
    private fun followDock(offset: Float, next: Int?) {
        val prefs = viewModel.state.value.prefs
        val dock = com.jwlei.nebula.data.DrawerExtras.of(prefs).dock
        val slides = dock.enabled && dock.perTab
        val own = dock.entriesFor(dockTab)
        if (next == null || offset == 0f || !slides) {
            dockRow.settle()
            barsOverDock.settle(dockRow.space)
            return
        }
        val tab = dockKey(binding.drawerTabs.getTabAt(next)?.tag)
        val keys = dock.entriesFor(tab)
        if (keys.isEmpty() && own.isEmpty()) return
        // From a tab with no dock the panel was hidden, perhaps never placed
        // in the sheet: put it up empty, so the next tab's row has somewhere
        // to come in from the first frame rather than once the swipe lands.
        if (own.isEmpty() && dockRow.view.visibility != View.VISIBLE) {
            placeDock(prefs)
            dockRow.show(prefs, dock, { emptyList() }, dockCells(prefs, dock), EMPTY_DOCK)
        }
        val pageWidth = binding.drawerListContainer.width
        val passing = when {
            own.isEmpty() -> DrawerDockRow.Passing.FROM_EMPTY
            keys.isEmpty() -> DrawerDockRow.Passing.TO_EMPTY
            else -> DrawerDockRow.Passing.DOCK_TO_DOCK
        }
        dockRow.follow(offset, pageWidth, passing, "$tab|${keys.joinToString()}|${dock.places[dock.scopeOf(tab)]}") {
            dockEntries(tab, columnCount(prefs))
        }
        if (!searchRowLifted) {
            barsOverDock.swipe(
                from = dockRow.space, to = if (keys.isEmpty()) 0 else dockRow.room,
                fraction = abs(offset) / pageWidth.coerceAtLeast(1)
            )
        }
    }

    // A tab picked: a dock kept per tab slides its row in with the list.
    private fun slideInDock(direction: Int, durationMs: Long) {
        val dock = com.jwlei.nebula.data.DrawerExtras.of(viewModel.state.value.prefs).dock
        if (dock.enabled && dock.perTab) dockRow.slideIn(direction, TAB_SLIDE_FRACTION, durationMs)
    }

    // Right after the list, before the bars at the bottom, whichever of them
    // are drawn over it (DrawerBarsOverDock).
    private fun placeDock(prefs: LauncherPrefs) {
        val sheet = binding.drawerSheet
        val view = dockRow.view
        val list = sheet.indexOfChild(binding.drawerListContainer)
        val anchor = barsInOrder(prefs).second.firstOrNull { sheet.indexOfChild(it) > list }
        val at = sheet.indexOfChild(view)
        val wanted = anchor?.let { sheet.indexOfChild(it) - (if (at in 0 until sheet.indexOfChild(it)) 1 else 0) }
            ?: (sheet.childCount - if (at >= 0) 1 else 0)
        if (at == wanted) return
        if (at >= 0) sheet.removeView(view)
        sheet.addView(view, anchor?.let { sheet.indexOfChild(it) } ?: sheet.childCount)
        sheet.post { applyInsetPadding() }
    }

    // Nebula: whether something stands in for the app list: a query's results
    // once they are in, the list filtered to it, or Search by index.
    private fun isSearching(): Boolean {
        val queried = if (externalSearch != null) searchingExternally else !binding.drawerSearch.text.isNullOrBlank()
        return queried || indexShowing
    }

    private fun updateFrequentRow() {
        updateDock()
        bindFrequentRow()
        relistForRow()
        recutForRow()
    }

    private fun bindFrequentRow() {
        val prefs = viewModel.state.value.prefs
        val searching = isSearching()
        // The top row: the recently opened apps, labelled, one per grid
        // column.
        val columns = columnCount(prefs)
        val apps = if (tabHasRow(selectedTab, prefs) && !searching) topRowApps(prefs) else emptyList()
        if (apps.isEmpty()) {
            setFrequentRowVisible(false, list = !searching)
            return
        }
        setFrequentRowVisible(true, list = true)
        val textColor = Styles.resolve(context, prefs).of(SurfaceId.DRAWER).text
        // The icon box the list under it draws (AppDrawerAdapter.sizeIcon):
        // the style's base icon at the drawer's icon scale, kept inside one
        // column, so the row's icons match the list's at any size.
        val (iconSizePx, labelScale) = frequentRowSizes(prefs, columns)
        val key = apps.joinToString { "${it.userSerial}/${it.packageName}/${it.className}" } +
            "|$columns|$textColor|$lastIconGeneration|$iconSizePx|$labelScale|${styleKey(prefs)}" +
            "|${TopRowPlace.atBottom(prefs)}"
        if (key == frequentRowKey) return
        frequentRowKey = key
        // Long-pressed, each is a drawer icon like any other: its menu, and a
        // drag to the home screen.
        // Icons not rendered yet come in off the main thread, and the row
        // is built again once they are.
        val catalog = viewModel.appCatalog()
        val lateRound = frequentRowLate
        frequentRowLate = false
        if (!lateRound) {
            val missing = apps.filter { catalog.cachedIcon(it) == null }
            IconThread.renderAll(catalog, missing.map { it to null }) {
                frequentRowKey = null
                frequentRowLate = true
                updateFrequentRow()
            }
        }
        // The round after late icons draws any still missing now, so it can't
        // ask again (#289).
        topRows.bind(rowEntries(apps, draw = lateRound), textColor, columns, rowLook(prefs, columns), gridWidthPx())
        fitTopRows()
        footRow.refresh()
    }

    // draw: an icon not rendered yet is, now; else its place is empty.
    private fun rowEntries(apps: List<LaunchableApp>, draw: Boolean): List<FrequentAppsRowView.Entry> {
        val catalog = viewModel.appCatalog()
        return apps.map { app ->
            FrequentAppsRowView.Entry(
                app.label,
                decorateIcon(catalog.cachedIcon(app) ?: catalog.iconFor(app).takeIf { draw }, app),
                onLongPress = { view -> onAppLongPress(view, app) }
            ) { view ->
                onAppClick(view, app)
            }.apply {
                hideLabel = app.hideLabel
                actions = {
                    // Pin is among the app's own too, while its menu has it.
                    (appActions(app) + topRowCells.suggestedActions(binding.root, app) +
                        topRowCells.moveActions(binding.root, app))
                        .distinctBy { it.id }
                }
            }
        }
    }

    private fun rowLook(prefs: LauncherPrefs, columns: Int): FrequentAppsRowView.CellLook {
        val (iconSizePx, labelScale) = frequentRowSizes(prefs, columns)
        return FrequentAppsRowView.CellLook(iconSizePx) { label ->
            LabelStyler.apply(label, prefs, onWallpaper = false, context = LabelContext.DRAWER)
            if (labelScale != 1f) label.setTextSize(TypedValue.COMPLEX_UNIT_PX, label.textSize * labelScale)
            label.visibility = if (prefs.drawer.drawerLabels) View.VISIBLE else View.GONE
        }
    }

    // Nebula: as many as its rows hold: the pinned apps, then the newest.
    private fun topRowApps(prefs: LauncherPrefs, tab: Any? = selectedTab): List<LaunchableApp> =
        tabList.row(dockKey(tab), prefs, columnCount(prefs))

    private fun tabHasRow(tab: Any?, prefs: LauncherPrefs): Boolean = tabList.hasRow(dockKey(tab), prefs)

    // Nebula: whose row an app is pinned to now, by its dock's key: the tab
    // showing, or All with the drawer closed.
    val rowTab: String? get() = dockTab.takeIf { isVisible }

    // Nebula: whether the tab showing has the row, and the app is one it can
    // show. Never with the drawer closed, as for an app held on the home screen.
    fun rowTakes(app: LaunchableApp): Boolean {
        val prefs = viewModel.state.value.prefs
        if (!isVisible || !tabHasRow(selectedTab, prefs)) return false
        return !DrawerExtras.of(prefs).topRow.perTab || app in tabList.rowPool(dockTab)
    }

    // Nebula: whether the view is one of the top rows' cells (TopRowMenu).
    fun inTopRow(view: View): Boolean = generateSequence(view.parent) { it.parent }
        .any { it === binding.drawerFrequentRow || it === topRows.more }

    // Nebula: as many top rows as leave the list the room of two of its own
    // under them; true when that is another number than showed.
    private fun fitTopRows(): Boolean {
        val fitted = topRows.fit(topRowsAllowance()).also { if (it) footRow.refresh() }
        val moved = placeTopRows().also { if (it) showSortButton() }
        relistForRow()
        return recutForRow() || moved || fitted
    }

    // Nebula: the pinned apps a tab's list leaves to its row
    // (TopRowPins.leftOut): the ones that row has the room to show.
    private fun pinsLeftOut(tab: Any?): Set<String> {
        val prefs = viewModel.state.value.prefs
        val places = if (topRowsHaveRoom()) topRows.fitting * columnCount(prefs) else 0
        return tabList.leftToRow(dockKey(tab), prefs, columnCount(prefs), places)
    }

    // The list anew when what it leaves out is another: a pin or its room came
    // or went. Once: the list has no say in either.
    private fun relistForRow() {
        val listing = populated && !relisting && !isSearching()
        if (!listing || pinsLeftOut(selectedTab) == adapter.leftOut) return
        relisting = true
        submit()
        relisting = false
    }

    private var relisting = false

    // Nebula: the rows where they go: in the list's header, over its foot, or
    // at either end of the first page. True when they came or went over the
    // foot or in the page, which have to have room for them.
    private fun placeTopRows(): Boolean {
        val low = TopRowPlace.atBottom(viewModel.state.value.prefs)
        val paged = currentStyle == DrawerStyle.PAGED_GRID
        if (!low) topRows.putIn(listHeader) else if (paged) topRows.putIn(pageFoot, upward = true)
        spaceTopRow()
        val shows = topRowVisible && topRowsHaveRoom()
        topRows.show(shows)
        val was = pageRowShows
        pageRowShows = paged && shows
        return footRow.show(low && !paged && shows) || was != pageRowShows
    }

    private var pageRowShows = false

    // Over the list's apps, in its header, the rows need none of their own.
    private fun topRowsHaveRoom(): Boolean {
        val prefs = viewModel.state.value.prefs
        val shares = TopRowPlace.atBottom(prefs) || currentStyle == DrawerStyle.PAGED_GRID
        return !shares || footHasRoom(topRows)
    }

    // Whether those rows at the bottom, or in the first page, leave the list
    // room at all.
    private fun footHasRoom(rows: DrawerTopRows, moreRoomPx: Int = 0): Boolean = TopRows.leavesList(
        sharedHeightPx() + moreRoomPx, rows.heightAtFoot(context), minTileHeightPx(viewModel.state.value.prefs)
    )

    private fun topRowsAllowance(moreRoomPx: Int = 0): Int {
        val listRow = minTileHeightPx(viewModel.state.value.prefs)
        return TopRows.allowance(sharedHeightPx() + moreRoomPx, sortBars.listBar.height, listRow)
    }

    // The height the rows and the list have between them.
    private fun sharedHeightPx(): Int {
        val paged = currentStyle == DrawerStyle.PAGED_GRID
        val list = if (paged) binding.drawerPager else binding.drawerRecycler
        // The pages are cut to the height a keyboard leaves them, and the rows
        // over them with it; a list keeps its rows and scrolls.
        // At the bottom they stand on the keyboard, over what it leaves.
        val low = TopRowPlace.atBottom(viewModel.state.value.prefs)
        val keyboardUp = !paged && !low && (imeVisible || keyboardHeight > 0 || searchRowLifted)
        // The list's padding has their own room in it there.
        return topRowsRoom.of(
            headerAndListHeight() - list.paddingTop - list.paddingBottom + footRow.space,
            binding.drawerSheet.width, keyboardUp
        )
    }

    // Nebula: what the sheet's other bars leave the list and the header, in it
    // or over it. Not added up from those two: a header too tall for the sheet
    // leaves the list 0 and pushes the bars after it out.
    private fun headerAndListHeight(): Int {
        val sheet = binding.drawerSheet
        val bars = (0 until sheet.childCount).map(sheet::getChildAt).filter {
            it !== listHeader && it !== binding.drawerListContainer && it.isVisible
        }
        return sheet.height - sheet.paddingTop - sheet.paddingBottom - bars.sumOf {
            val margins = it.layoutParams as ViewGroup.MarginLayoutParams
            it.height + margins.topMargin + margins.bottomMargin
        }
    }

    // The label prefs LabelStyler reads for the drawer (its style too) and the
    // badge prefs decorateIcon reads, so a change to any of them rebinds the
    // recents row.
    private fun styleKey(prefs: LauncherPrefs): String =
        listOf(
            prefs.colors.styleConfig, prefs.labels.labelSize, prefs.labels.labelColor, prefs.labels.labelShadow,
            prefs.labels.labelFont, prefs.labels.labelShadowColor, prefs.labels.labelShadowStrength,
            prefs.labels.labelSingleLine, LabelStyler.evenRows(LabelContext.DRAWER, prefs),
            prefs.labels.labelConfig, prefs.drawer.drawerLabels,
            prefs.badge.badges, prefs.badge.badgeStyle, prefs.badge.badgeApps,
            prefs.badge.badgeColor, prefs.badge.badgePosition, prefs.badge.badgeScale, prefs.badge.badgeTextColor,
            prefs.badge.badgeCornerRadius, prefs.badge.badgeOutline, prefs.badge.badgeOnCorner
        ).joinToString("/")

    // A launch was recorded while open - most often from the drawer itself,
    // kept open behind the app. The row's key skips a rebind if its apps
    // didn't move.
    fun refreshFrequentRow() = updateFrequentRow()

    // The strip and its rule are one unit: a bare divider above the list
    // reads as a stray line. The list's sort button shows with or without
    // them (list: no query is filtering the list).
    // The top row's icon box and label scale. With Rows set, a short row
    // shrinks the grid's icons and labels (DrawerTileFit); the row takes the
    // same fit, or it stood over the list with bigger icons than the apps
    // under it (#268).
    private fun frequentRowSizes(prefs: LauncherPrefs, columns: Int): Pair<Int, Float> {
        val tileLook = if (currentStyle == DrawerStyle.VERTICAL_GRID) adapter.tileLook(context) else null
        if (tileLook != null) {
            return tileLook.drawnIconPx to tileLook.fit.labelScale
        }
        val baseDp = if (currentStyle == DrawerStyle.VERTICAL_LIST) ROW_ICON_DP else TILE_ICON_DP
        val iconSizePx = (context.dp(baseDp) * drawnIconScale(prefs)).toInt()
            .coerceAtMost((gridWidthPx() / columns - context.dp(TILE_SIDE_PADDING_DP)).coerceAtLeast(1))
        return iconSizePx to 1f
    }

    private fun setFrequentRowVisible(visible: Boolean, list: Boolean) {
        topRowVisible = visible
        placeTopRows()
        sortsList = list
        showSortButton()
    }

    // Nebula: where it goes now, and the list's header with or without it.
    private fun showSortButton() {
        val prefs = prefsOf(selectedTab)
        val room = currentStyle != DrawerStyle.PAGED_GRID || pageRowShows
        val rowInHeader = topRowVisible && room && !TopRowPlace.atBottom(prefs)
        sortBars.show(prefs, sortPlace(prefs), topRow = rowInHeader, list = sortsList)
        // The bar's last button, which its date is lined up by, may have changed.
        alignSearchBarDate(binding.drawerSearchField, binding.drawerSearchIcon.layoutParams.width)
        headerVisible = rowInHeader || sortBars.listBar.isVisible
        placeListHeader()
    }

    private fun sortPlace(prefs: LauncherPrefs): DrawerSortPlace =
        DrawerSortPlace.of(prefs, hasTabs = binding.drawerTabs.tabCount > 0)

    private var topRowVisible = false
    private var sortsList = false
    private var headerVisible = false

    private fun placeListHeader() {
        val header = listHeader
        val sheet = binding.drawerSheet
        // In the list, and Nebula: in the first page, it takes the side padding
        // there; over the pages it takes the same itself, so the sort button
        // lines up with the columns.
        val inPage = pageRow() === header
        val side = if (currentStyle == DrawerStyle.PAGED_GRID && !inPage) sidePaddingPx() else 0
        header.setPadding(side, 0, side, 0)
        if (currentStyle == DrawerStyle.PAGED_GRID) {
            adapter.setHeader(null)
            if (inPage) {
                if (header.parent === sheet) sheet.removeView(header)
            } else if (header.parent !== sheet) {
                (header.parent as? ViewGroup)?.removeView(header)
                sheet.addView(header, sheet.indexOfChild(binding.drawerListContainer))
            }
        } else {
            if (header.parent === sheet) sheet.removeView(header)
            adapter.setHeader(if (headerVisible) header else null)
            if (!headerVisible) recordHeaderHeight(0)
        }
    }

    // The All tab and the group tabs have a menu; the work and private tabs
    // have nothing in it to edit. A tab held while another shows becomes the
    // one showing first, so the list under the menu is the one it edits.
    private fun openTabMenu(tab: TabLayout.Tab): Boolean {
        val tag = tab.tag
        if (tag != null && tag !is DrawerGroup && tag !== NewTab) return false
        if (!tab.isSelected) tab.select()
        // The tab holds its group as it was when the bar was built.
        val group = (tag as? DrawerGroup)?.let { held ->
            viewModel.drawerTabGroups().firstOrNull { it.id == held.id } ?: held
        }
        val menu = if (tag === NewTab) null.also { onNewTabMenu(tab.view) } else onTabMenu(tab.view, group)
        // Moved while still held, the tab leaves its menu to be dragged.
        if (menu != null) tabReorder.arm(tab.view) { menu.dismiss() }
        return true
    }

    // The All tab's Show hidden apps: its list has the hidden apps alone until
    // the menu puts them away, none is left, Search by index opens or the
    // drawer closes, and its name carries a star meanwhile. In Search by
    // index, whose menu turns it on as well, they are among the rest.
    var hiddenAppsShown = false
        private set

    // Nebula: the last one unhidden or uninstalled: back to the usual list.
    private fun endEmptyPeek() {
        if (hiddenAppsShown && !hasHiddenApps) showHiddenApps(false)
    }

    val hasHiddenApps: Boolean get() = viewModel.appsHidden().isNotEmpty()

    fun toggleHiddenApps() = showHiddenApps(!hiddenAppsShown)

    private fun showHiddenApps(show: Boolean) {
        if (show == hiddenAppsShown) return
        hiddenAppsShown = show
        val tabs = binding.drawerTabs
        val prefs = viewModel.state.value.prefs
        (0 until tabs.tabCount).mapNotNull { tabs.getTabAt(it) }.firstOrNull { it.tag == null }
            ?.let { labelTab(it, allTabLabel(prefs), prefs.drawer.drawerTabContent, allTabSpoken(prefs)) }
        drawTabDots(viewModel.state.value)
        if (populated) listAnew(prefs) else needsRefresh = true
    }

    // On All it is another list, from its top, as a tab picked is.
    private fun listAnew(prefs: LauncherPrefs) {
        val onAll = selectedTab == null
        submit(replace = onAll)
        if (!onAll || indexShowing) return
        updateFastScrollerVisibility()
        refreshGridRows(prefs)
        scrollToStart()
    }

    // Nebula: on every state, as an app joining a tab doesn't rebuild the bar.
    private fun drawTabDots(state: LauncherUiState) {
        val tabs = binding.drawerTabs
        val inFolder by lazy(LazyThreadSafetyMode.NONE) { viewModel.offMainList() }
        val dotted = TabDots.on((0 until tabs.tabCount).map { tabs.getTabAt(it)?.tag }, state.unopened) { tab ->
            appsForTab(tab).filterNot { tab == null && inFolder(GroupPick.App(it)) }.map(viewModel::hiddenKey)
        }
        TabDots.draw(tabs, dotted, state.prefs)
    }

    // Icon only: the name stays as the tab's description, for TalkBack and
    // the tooltip.
    private fun labelTab(tab: TabLayout.Tab, label: String, content: DrawerTabContent, spoken: String = label) {
        tab.text = if (content.showsLabel) label else null
        tab.contentDescription = spoken
    }

    // What a group tab's picked icon is, so picking another rebuilds the bar.
    private fun iconKey(group: DrawerGroup): String =
        if (group.hasCustomIcon) "${group.iconPack}/${group.iconName}/${group.iconBase64?.hashCode()}" else ""

    // The same for All, with its name and place, which the groups' part of the
    // key doesn't have.
    private fun allKey(prefs: LauncherPrefs, groups: List<DrawerGroup>): String {
        val all = DrawerExtras.of(prefs).allTab
        val icon = "${all.iconPack}/${all.iconName}/${all.iconBase64?.hashCode()}/${all.iconRaw}"
        return "${all.placeAmong(groups.map { it.id })}:${all.name}:$icon"
    }

    private fun allTabLabel(prefs: LauncherPrefs): String =
        DrawerTabSet.allName(context, prefs) + if (hiddenAppsShown) "*" else ""

    // The star in words: read out it is "All star", or just "All".
    private fun allTabSpoken(prefs: LauncherPrefs): String {
        val name = DrawerTabSet.allName(context, prefs)
        return when {
            !hiddenAppsShown -> name
            DrawerExtras.of(prefs).allTab.name.isEmpty() -> context.getString(R.string.drawer_all_hidden_shown)
            else -> context.getString(R.string.drawer_tab_hidden_shown, name)
        }
    }

    // The bar's tabs in order (DrawerTabSlot): the group tabs (none while the
    // bar is off) with All in its place among them, Work, Private. Added
    // unselected; see rebuildTabs.
    // The tab the user is on is kept by its tag, not its place, so a tab
    // moving along the bar stays the one shown.
    private fun addTabs(
        groups: List<DrawerGroup>,
        prefs: LauncherPrefs,
        set: DrawerTabSet.Tabs
    ) {
        val tabs = binding.drawerTabs
        val context = binding.root.context
        val content = prefs.drawer.drawerTabContent
        val allTab = DrawerExtras.of(prefs).allTab
        fun add(tag: Any?, label: String, spoken: String = label, icon: () -> Drawable) {
            val tab = tabs.newTab().also { it.tag = tag }
            labelTab(tab, label, content, spoken)
            if (content.showsIcon) tab.icon = icon()
            tabs.addTab(tab, false)
        }
        val allAt = allTab.placeAmong(groups.map { it.id })
        val slots = DrawerTabSlot.order(set.all, groups, set.work, set.private, allAt) +
            listOfNotNull(DrawerTabSlot.New.takeIf { set.new })
        slots.forEach { slot ->
            when (slot) {
                DrawerTabSlot.All -> add(null, allTabLabel(prefs), allTabSpoken(prefs)) { allTabIcon(allTab) }
                is DrawerTabSlot.Group -> add(slot.group, slot.group.name) {
                    DrawerTabSet.groupIcon(context, slot.group, customTabIcon(slot.group))
                }
                DrawerTabSlot.Work ->
                    add(WorkTab, context.getString(R.string.drawer_work)) { TabIcons.glyph(context, TabIcons.WORK) }
                DrawerTabSlot.Private ->
                    add(PrivateTab, context.getString(R.string.drawer_private)) {
                        TabIcons.glyph(context, TabIcons.PRIVATE)
                    }
                DrawerTabSlot.New ->
                    add(NewTab, context.getString(R.string.drawer_new)) { TabIcons.glyph(context, TabIcons.NEW) }
            }
        }
        pressTabs(prefs)
    }

    private fun rebuildTabs(prefs: LauncherPrefs) {
        val tabBarMode = prefs.drawer.drawerTabBar
        val groups = viewModel.drawerTabGroups()
        val workTab = workTabActive()
        // Private space apps need their own container: with no other tabs
        // they get a section at the end of the list, except in the paged
        // style, where their tab keeps the bar up with All beside it.
        // Nebula: the tabs as DrawerTabSet has them; null for no bar.
        val tabSet = DrawerTabSet.of(prefs, tabsHave(groups), currentStyle == DrawerStyle.PAGED_GRID)
        val privateTab = tabSet?.private == true
        val hideAll = tabSet?.all == false
        val key = "${tabBarMode.name}|${groups.joinToString { "${it.id}:${it.name}:${it.order}:${iconKey(it)}" }}|" +
            "$workTab|$privateTab|$hideAll|${tabSet?.new}|${allKey(prefs, groups)}|" +
            "${prefs.drawer.drawerDefaultTab}|${prefs.drawer.drawerTabContent.name}"
        if (key == renderedTabsKey) return
        renderedTabsKey = key
        // A dragged tab and the ones it moved stay offset until here, where
        // the bar comes back in the order they show.
        tabReorder.reset()
        // Read before the tabs go: selecting one below overwrites it.
        val previous = selectedTab
        // A newly picked default tab shows straight away; any other rebuild
        // (a group added, renamed or moved, the work tab coming or going)
        // keeps the tab the user is on.
        val defaultChanged = prefs.drawer.drawerDefaultTab != renderedDefaultTab
        renderedDefaultTab = prefs.drawer.drawerDefaultTab

        val tabs = binding.drawerTabs
        tabs.removeAllTabs()
        // NONE hides the bar outright; with tabs unreachable the drawer must
        // show the All list, so the selection resets too.
        if (tabSet == null) {
            showTabsRow(prefs)
            applyInsetPadding()
            shownTabIndex = -1
            if (selectedTab != null) showAllAlone(prefs)
            return
        }

        // Added unselected: the one-argument addTab selects the first tab
        // it adds, and the listener then overwrote selectedTab mid-rebuild,
        // so every rebuild landed on the default tab.
        addTabs(
            if (tabSet.groups) groups else emptyList(), prefs, tabSet
        )
        showTabsRow(prefs)
        applyInsetPadding()
        wireTabViews()

        // The tab the user was on, else the one the drawer opens on.
        fun indexOf(match: (Any?) -> Boolean): Int? =
            (0 until tabs.tabCount).firstOrNull { match(tabs.getTabAt(it)?.tag) }
        val kept = if (defaultChanged) null else when (previous) {
            is DrawerGroup -> indexOf { it is DrawerGroup && it.id == previous.id }
            WorkTab -> indexOf { it === WorkTab }
            PrivateTab -> indexOf { it === PrivateTab }
            NewTab -> indexOf { it === NewTab }
            else -> indexOf { it == null }
        }
        val target = kept ?: startTab(prefs)
        rebuildingTabs = true
        try {
            tabs.getTabAt(target)?.select()
        } finally {
            rebuildingTabs = false
        }
        shownTabIndex = target
        selectedTab = tabs.getTabAt(target)?.tag
        if (tabSwipeable()) {
            peekList ?: newTabPeek()
            if (paged) pagePeek ?: newPagePeek()
        }
    }

    // The last tab beside All went, and with it the bar, while it showed (the
    // New tab emptied, the last group deleted). As All picked on the bar: its
    // list in place of the tab's, which else kept the row that was on top, and
    // from its own top.
    private fun showAllAlone(prefs: LauncherPrefs) {
        selectedTab = null
        fitLetterRoom()
        if (populated) submit(replace = true)
        updateFastScrollerVisibility()
        if (!populated) return
        refreshGridRows(prefs)
        showTabPlace(binding.drawerSearch.text.isNullOrEmpty())
    }

    // Held, a tab opens its menu. Every view, reused ones too: TabLayout
    // pools them, and a reused one keeps the listener of the tab it had.
    private fun wireTabViews() {
        val tabs = binding.drawerTabs
        for (i in 0 until tabs.tabCount) {
            val tab = tabs.getTabAt(i) ?: continue
            tab.view.setOnLongClickListener { openTabMenu(tab) }
            tabReorder.watch(tab.view)
            tab.view.foreground = tabFocus()
        }
    }

    // A tab's keyboard focus and pointer hover highlight, in the bar's label
    // colour so it shows on a light drawer as on a dark one. A tab has no
    // press ripple (tabRippleColor): the indicator already marks it (#588).
    private fun tabFocus(): android.graphics.drawable.Drawable? =
        androidx.appcompat.content.res.AppCompatResources.getDrawable(context, R.drawable.focus_icon)
            ?.mutate()?.apply { setTint(tabFocusColor) }

    // Nebula: the search row and the tabs' row, those above the apps and those
    // below, each from the top down (DrawerStack). A search bar turned off is
    // out of the way at the top.
    private fun barsInOrder(prefs: LauncherPrefs): Pair<List<View>, List<View>> {
        val order = DrawerStack.of(prefs)
        val apps = order.indexOf(DrawerPiece.APPS)
        val views = mapOf(DrawerPiece.SEARCH to binding.drawerSearchRow, DrawerPiece.TABS to binding.drawerTabsRow)
        val above = order.take(apps).mapNotNull(views::get)
        val below = order.drop(apps).mapNotNull(views::get)
        val hidden = listOfNotNull(binding.drawerSearchRow.takeUnless { searchFieldVisible })
        val off = hidden.toSet()
        return Pair(hidden + (above - off), below - off)
    }

    // Moves the two rows to their places in the sheet, first in it or last.
    // Visibility (incl. NONE) is rebuildTabs' job.
    private fun placeBars(prefs: LauncherPrefs) {
        val sheet = binding.drawerSheet
        val (above, below) = barsInOrder(prefs)
        val placed = above.withIndex().all { (at, bar) -> sheet.indexOfChild(bar) == at } &&
            below.withIndex().all { (at, bar) -> sheet.indexOfChild(bar) == sheet.childCount - below.size + at }
        if (!placed) {
            (above + below).forEach(sheet::removeView)
            above.forEachIndexed { at, bar -> sheet.addView(bar, at) }
            below.forEach(sheet::addView)
        }
        val over = DrawerStack.overDock(prefs)
        barsOverDock.bars = below.filter {
            (if (it === binding.drawerSearchRow) DrawerPiece.SEARCH else DrawerPiece.TABS) in over
        }
    }

    // Reconfigures layout manager, cell sizing, background, and scrubber when
    // the drawer-affecting prefs change; guarded so emissions are cheap.
    private fun applyStyle(prefs: LauncherPrefs) {
        val key = DrawerStyleKey.of(prefs, iconScale(prefs))
        if (key == appliedStyle) return
        appliedStyle = key

        applyTransition(prefs)
        sheetCorners.follow = DrawerExtras.of(prefs).drawerScreenCorners

        val sheet = binding.drawerSheet
        val tabs = binding.drawerTabs
        // The tabs' row, with the Search by index button: what moves in the sheet.
        val tabBar = binding.drawerTabsRow

        val barPlacement = DrawerSearchRow.fieldPlacement(prefs)
        searchFieldVisible = barPlacement != DrawerBarPlacement.HIDDEN
        searchAtBottom = barPlacement.atBottom
        if (!searchAtBottom) searchRowLifted = false
        // Hidden, the bar takes its whole row with it: the row's own padding
        // stayed behind as a strip the list couldn't use (#513).
        binding.drawerSearchRow.visibility =
            if (searchFieldVisible) View.VISIBLE else View.GONE
        placeIndexButtons(prefs)

        placeBars(prefs)

        paintSearchRow(prefs)

        val resolvedForBar = Styles.resolve(context, prefs).of(SurfaceId.DRAWER)
        val density = context.resources.displayMetrics.density
        // The icon sits before the label (Label and icon), keeping the bar one
        // line tall.
        tabs.isInlineLabel = true
        tabFocusColor = resolvedForBar.text
        for (i in 0 until tabs.tabCount) tabs.getTabAt(i)?.view?.foreground = tabFocus()
        tabs.tabGravity = when (prefs.drawer.drawerTabAlign) {
            DrawerTabAlign.START -> TabLayout.GRAVITY_START
            DrawerTabAlign.CENTER -> TabLayout.GRAVITY_CENTER
        }
        tabBar.centered = prefs.drawer.drawerTabAlign == DrawerTabAlign.CENTER
        tabs.fit = DrawerExtras.of(prefs).tabFit
        // The group tabs follow the drawer palette too, labels and glyphs alike.
        tabIndicatorColor = tabs.dress(prefs.drawer.drawerTabStyle, resolvedForBar.text, resolvedForBar.accent)
        pressTabs(prefs)
        // The paused Work tab's card and the pause button, on the drawer's colours.
        binding.drawerWorkPausedTitle.setTextColor(resolvedForBar.text)
        binding.drawerWorkPausedBody.setTextColor(withAlpha(resolvedForBar.text, TAB_TEXT_ALPHA))
        binding.drawerWorkTurnOff.setTextColor(resolvedForBar.text)
        privateSection.privateSectionTitle.setTextColor(resolvedForBar.text)
        privateSection.privateSectionInstall.setTextColor(resolvedForBar.text)
        privateSection.privateSectionSettings.setTextColor(resolvedForBar.text)
        privateSection.privateSectionLock.setTextColor(resolvedForBar.text)
        // The Private tab's own bar, as the tab-less section above.
        binding.drawerPrivateStatus.setTextColor(withAlpha(resolvedForBar.text, TAB_TEXT_ALPHA))
        binding.drawerPrivateInstall.setTextColor(resolvedForBar.text)
        binding.drawerPrivateSettings.setTextColor(resolvedForBar.text)
        binding.drawerPrivateLock.setTextColor(resolvedForBar.text)
        applyInsetPadding()

        currentStyle = prefs.drawer.drawerStyle
        val recycler = binding.drawerRecycler

        when (currentStyle) {
            DrawerStyle.VERTICAL_GRID -> {
                adapter.displayMode = AppDrawerAdapter.DisplayMode.TILE
                val columns = columnCount(prefs)
                adapter.tileWidthPx = gridWidthPx() / columns
                adapter.columns = columns
                adapter.sizePool(recycler.recycledViewPool, columns)
                adapter.prefillPool(recycler, columns)
                refreshGridRows(prefs)
                // Nebula: before the first layout there is no height to share
                // out; watchGridHeight does it after that one.
                setListLayout(
                    recycler,
                    DrawerLayoutManager(context, columns, adapter::isLetterAt).apply {
                        spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                            override fun getSpanSize(position: Int): Int =
                                adapter.spanSizeAt(position, columns)
                        }
                    }
                )
            }
            DrawerStyle.VERTICAL_LIST -> {
                adapter.tileHeightPx = 0
                adapter.displayMode = AppDrawerAdapter.DisplayMode.ROW
                adapter.columns = 1
                // One column: a list, with the grid's scrollbar arithmetic.
                setListLayout(recycler, DrawerLayoutManager(context, 1, adapter::isLetterAt))
            }
            DrawerStyle.PAGED_GRID -> {
                adapter.tileHeightPx = 0
                adapter.displayMode = AppDrawerAdapter.DisplayMode.TILE
                // The flat list only shows here when there is nothing to
                // page: the empty state or the search rows, all full-width.
                setListLayout(recycler, DrawerLayoutManager(context, 1))
            }
        }
        (recycler.layoutManager as? DrawerLayoutManager)?.stand(prefs)
        applyListVisibility()
        placeListHeader()
        applyPageEffect(if (paged && Animations.pageEffects(prefs)) drawerEffect(prefs) else ScrollEffect.NONE)
        // Nebula: and between tabs, as the home screen's turns its pages;
        // the old effect's leftovers off first.
        tabEffect.reset()
        tabEffect.use(if (Animations.pageEffects(prefs)) drawerEffect(prefs) else ScrollEffect.NONE)
        syncPages()
        adapter.notifyDataSetChanged()

        val resolvedDrawer = Styles.resolve(context, prefs).of(SurfaceId.DRAWER)
        // Fast scrollbar: the thumb and its letter bubble follow the accent
        // (or a fixed color from the pref, "Scroll accent color"), the
        // track the drawer text at Launcher3's 30/255.
        (binding.drawerFrequentDivider.background?.mutate() as? GradientDrawable)
            ?.setColor((0x33 shl 24) or (resolvedDrawer.text and 0xFFFFFF))
        sortBars.applyColors(resolvedDrawer.text)
        restLines.refresh(resolvedDrawer.text)
        val scrubber = LabelStyler.parseColor(prefs.drawer.drawerScrubberColor, resolvedDrawer.accent)
        binding.drawerFastScroller.setColors(
            thumb = scrubber,
            track = (FAST_SCROLL_TRACK_ALPHA shl 24) or (resolvedDrawer.text and 0xFFFFFF),
            bubbleText = FastScrollMath.bubbleInk(scrubber)
        )
        // The letters in the drawer's text colour (or their own), the one
        // the list is at in the scroller's.
        binding.drawerAlphabetScroller.setColors(
            letter = LabelStyler.parseColor(prefs.drawer.drawerAlphabetColor, resolvedDrawer.text),
            highlight = scrubber,
            bubbleText = FastScrollMath.bubbleInk(scrubber),
            dot = BadgeLook.colorFor(BadgeStyle.DOTS, prefs, iconColor = null)
        )
        binding.drawerAlphabetScroller.look = AlphabetLook.of(prefs)
        // Nebula: hides until used, as the letters do.
        binding.drawerFastScroller.hideAtRest = prefs.drawer.drawerAlphabetAutoHide
        placeFastScroller(prefs.drawer.drawerScrollSide == DrawerScrollSide.LEFT)
        paintSheet(prefs)

        updateFastScrollerVisibility()
    }

    // Nebula: a press on a tab, or a button beside them, fills its pill.
    private fun pressTabs(prefs: LauncherPrefs) {
        val color = Styles.resolve(context, prefs).of(SurfaceId.DRAWER).text
        binding.drawerTabs.press(color)
        listOf(
            binding.drawerTabsIndexStart, binding.drawerTabsIndexEnd,
            binding.drawerTabsSortStart, binding.drawerTabsSortEnd
        ).forEach { TabPill.press(it, color) }
    }

    // The one that shows, and the row it may have to itself.
    private fun placeIndexButtons(prefs: LauncherPrefs) {
        // Nebula: apart from inside the bar (IndexInBar, paintFieldButtons).
        val field = IndexInBar.beside(prefs)
        val tabs = DrawerSearchRow.besideTabs(prefs)
        val shown = listOf(
            field == DrawerIndexButton.START, field == DrawerIndexButton.END,
            tabs == DrawerIndexButton.START, tabs == DrawerIndexButton.END
        )
        indexButtons.zip(shown) { button, show -> button.visibility = if (show) View.VISIBLE else View.GONE }
        showTabsRow(prefs)
    }

    // The tabs' row, while it has tabs or the Search by index button. Search
    // keeps it away until it is done (showSearchResults).
    private fun showTabsRow(prefs: LauncherPrefs) {
        val filled = DrawerTabsRow.shows(prefs, hasTabs = binding.drawerTabs.tabCount > 0)
        if (searchingExternally) tabsHiddenForSearch = filled
        binding.drawerTabsRow.visibility = if (filled && !searchingExternally) View.VISIBLE else View.GONE
        // The Sort button comes into the row and leaves it with the row.
        if (populated && sortBars.place != sortPlace(prefs)) showSortButton()
    }

    // Nebula: the sheet's background, border and blur, and the search row's
    // colours, apart from applyStyle: they change with Search by index
    // (surface) as well as with the prefs.
    private fun paintSheet(prefs: LauncherPrefs) {
        // Mutate the shape's color rather than replacing the background, so
        // the drawer's current corners (DrawerCorners) survive.
        val resolved = Styles.resolve(context, prefs).of(surface)
        // Nebula: or the wallpaper gradient picked for it, and its border.
        com.jwlei.nebula.ui.theme.SheetPaint.paint(binding.drawerSheet, resolved, surface)
        // Elevation shadow under a translucent sheet reads as muddy, so it
        // goes, but not the elevation: touches go to the highest view first,
        // and at 0 the home search bar's shadow (4dp) put it over the sheet,
        // taking the taps on the drawer dock above it.
        val shadow = if (resolved.surface ushr 24 < 250) Color.TRANSPARENT else Color.BLACK
        binding.drawerSheet.elevation = SHEET_ELEVATION_DP * context.resources.displayMetrics.density
        binding.drawerSheet.outlineAmbientShadowColor = shadow
        binding.drawerSheet.outlineSpotShadowColor = shadow
        wallpaperBlur.setStrength(
            com.jwlei.nebula.ui.backdrop.BackdropStrength.of(prefs, surface),
            opaque = resolved.surface ushr 24 == 0xFF
        )
    }

    private fun paintSearchRow(prefs: LauncherPrefs) {
        val searchConfig = SearchBarConfig.decode(prefs.search.searchBarConfig).drawer
        val styles = Styles.resolve(context, prefs)
        // Field styling (C7): filled pill vs outline, radius, start icon.
        val resolvedField = styles.fieldOn(surface)
        val density = context.resources.displayMetrics.density
        val barHeight = SearchBarHeight.of(context, searchConfig)
        val fieldParams = binding.drawerSearchField.layoutParams
        // Rounded as the layout file's own height is.
        val fieldHeight = (barHeight * density).roundToInt()
        if (fieldParams.height != fieldHeight) {
            fieldParams.height = fieldHeight
            binding.drawerSearchField.layoutParams = fieldParams
        }
        searchPill.cornerRadius = SearchBarHeight.corner(searchConfig, barHeight) * density
        val glass = searchConfig.pane
        binding.drawerSearchField.background = if (glass == null) {
            searchPill
        } else {
            GlassPillDrawable(glass, searchPill.cornerRadius)
        }
        castFieldShadow(prefs, glass == null && searchConfig.filled)
        if (searchConfig.filled) {
            searchPill.setColor(resolvedField.surface)
            // Nebula: the Bars border (SurfaceBorder), none by default.
            com.jwlei.nebula.ui.theme.SurfaceBorder.apply(searchPill, resolvedField.outline, density)
        } else {
            searchPill.setColor(android.graphics.Color.TRANSPARENT)
            searchPill.setStroke(
                (2 * density).toInt(),
                (0x5A shl 24) or (resolvedField.text and 0xFFFFFF)
            )
        }
        // The magnifier on the left is fixed, in the drawer's text colour.
        binding.drawerSearchIcon.visibility = View.VISIBLE
        binding.drawerSearchIcon.setImageResource(R.drawable.ic_search)
        binding.drawerSearchIcon.imageTintList =
            android.content.res.ColorStateList.valueOf(SearchBarButtons.iconTint(resolvedField.text))
        // The field isn't on a Material card, so its text follows its own style.
        binding.drawerSearch.setTextColor(resolvedField.text)
        binding.drawerSearchGhost.setTextColor((0x80 shl 24) or (resolvedField.text and 0xFFFFFF))
        binding.drawerSearchGhost.typeface = binding.drawerSearch.typeface
        // The empty field's text can be turned off, as the home bar's; the
        // field keeps its name for TalkBack either way.
        binding.drawerSearch.hint = if (searchConfig.hint) context.getString(R.string.drawer_search_hint) else null
        binding.drawerSearch.contentDescription =
            if (searchConfig.hint) null else context.getString(R.string.drawer_search_hint)
        binding.drawerSearch.setHintTextColor((0x8A shl 24) or (resolvedField.text and 0xFFFFFF))
        binding.drawerSearch.highlightColor =
            (0x40 shl 24) or (resolvedField.accent and 0xFFFFFF)
        // Nebula: the Search by index button, in the colour of a tab not
        // selected.
        val indexTint = android.content.res.ColorStateList.valueOf(withAlpha(styles.of(surface).text, TAB_TEXT_ALPHA))
        indexButtons.forEach { it.imageTintList = indexTint }
        paintFieldButtons(prefs, resolvedField.text)
    }

    // Nebula: the field's shadow, painted round a filled field (filled) and
    // never round glass or an outline; the row and the sheet let it reach
    // past their bounds.
    private fun castFieldShadow(prefs: LauncherPrefs, filled: Boolean) {
        val field = com.jwlei.nebula.ui.backdrop.CastShadow
            .painted(binding.drawerSearchField, prefs, SurfaceId.DRAWER_SEARCH_BAR)?.takeIf { filled }
        searchPill.shadow = field
        binding.drawerSearchRow.clipChildren = field == null
        fieldShadowed = field != null
        clipSheet()
    }

    // The sheet clips its children unless a shadow reaches past one, or a
    // tab peeks in beside the list.
    private fun clipSheet() {
        if (peekList?.visibility != View.VISIBLE) binding.drawerSheet.clipChildren = !sheetShadowed
    }

    private fun paintFieldButtons(prefs: LauncherPrefs, color: Int) {
        val density = context.resources.displayMetrics.density
        // Header action buttons (C10): inside the field, at its right end,
        // rebuilt on every paint; previous ones are tagged for removal.
        val field = binding.drawerSearchField
        val actionTag = FIELD_BUTTON_TAG
        for (index in field.childCount - 1 downTo 0) {
            if (field.getChildAt(index).tag == actionTag) field.removeViewAt(index)
        }
        val actionButtons = SearchBarButtons.decode(prefs.drawer.drawerActionButtons)
        // Nebula: then Search by index, inside the bar (IndexInBar), and the
        // Sort button, whichever tab shows (DrawerSortPlace).
        val nebulas = listOfNotNull(
            if (IndexInBar.inside(prefs)) IndexInBar.view(context, color) { showIndexSearch() } else null,
            sortBars.barButton.takeIf { sortPlace(prefs) == DrawerSortPlace.BAR_END }
                ?.also { IndexInBar.tint(it, color) }
        )
        // Buttons carry their own touch padding, so the field's end inset shrinks.
        val endDp = if (actionButtons.isEmpty() && nebulas.isEmpty()) FIELD_END_DP else FIELD_END_WITH_BUTTONS_DP
        field.setPaddingRelative(
            field.paddingStart, field.paddingTop,
            (endDp * density).toInt(),
            field.paddingBottom
        )
        dateButton = null
        actionButtons.forEach { button ->
            lateinit var view: View
            view = SearchBarButtons.view(context, button, color) {
                SearchBarButtons.run(view, button, viewModel.state.value.prefs)
            }
            view.tag = actionTag
            val size = (SearchBarButtons.BUTTON_DP * density).toInt()
            val width = if (button == SearchBarChip.DATE) ViewGroup.LayoutParams.WRAP_CONTENT else size
            field.addView(view, LinearLayout.LayoutParams(width, size))
            if (button == SearchBarChip.DATE) dateButton = view as android.widget.TextView
        }
        nebulas.forEach { view ->
            val size = (SearchBarButtons.BUTTON_DP * density).toInt()
            view.tag = actionTag
            field.addView(view, LinearLayout.LayoutParams(size, size))
        }
        alignSearchBarDate(field, binding.drawerSearchIcon.layoutParams.width)
    }

    // Nebula: the buttons inside the search pill, for their touch room.
    private fun fieldButtons(): List<View> {
        val field = binding.drawerSearchField
        return (0 until field.childCount).map(field::getChildAt).filter { it.tag == FIELD_BUTTON_TAG }
    }

    // A new layout manager starts at the list's top. A style pass comes with
    // no change of style too: the system bars' insets or the window size
    // moving, the wallpaper's colours. With the drawer kept behind an app,
    // the kept scroll jumped to the top on the way back (#432), so the old
    // manager's place goes to the new one.
    private fun setListLayout(recycler: RecyclerView, manager: RecyclerView.LayoutManager) {
        val kept = recycler.layoutManager?.onSaveInstanceState()
        recycler.layoutManager = manager
        if (kept != null) manager.onRestoreInstanceState(kept)
    }

    // Re-applies colors after an out-of-band style invalidation (wallpaper
    // palette change) that no prefs emission announces.
    fun invalidateStyle() {
        appliedStyle = null
        applyStyle(viewModel.state.value.prefs)
        if (indexShowing) {
            indexPanel.refresh()
            rebindRows()
        }
    }

    // The fast scrollbar rides the list: none over search results, or over
    // the paged style's pages. A list not sorted by name keeps it, moving
    // item by item without a letter.
    // Nebula: the open padlock at the list's top right, as the home screen's is
    // at the screen's: under the status bar, or under what stands over the list,
    // and beside a scrollbar on that side.
    private fun placePadlock() {
        val padlock = binding.drawerPadlock.root
        val scrollers = listOf<View>(binding.drawerFastScroller, binding.drawerAlphabetScroller)
        val beside = scrollers.any {
            it.isVisible && (it.layoutParams as android.widget.FrameLayout.LayoutParams).gravity ==
                android.view.Gravity.END
        }
        val top = if (appliedListOnTop) barInsets.top else 0
        val end = context.dp(if (beside) PADLOCK_BESIDE_SCROLL_DP else PADLOCK_END_DP)
        val params = padlock.layoutParams as ViewGroup.MarginLayoutParams
        if (params.topMargin == top && params.marginEnd == end) return
        params.topMargin = top
        params.marginEnd = end
        padlock.layoutParams = params
    }

    private fun updateFastScrollerVisibility() {
        val prefs = prefsOf(selectedTab)
        val searchEmpty = binding.drawerSearch.text.isNullOrBlank()
        val show = prefs.drawer.drawerFastScroller && searchEmpty && !indexShowing &&
            prefs.drawer.drawerStyle != DrawerStyle.PAGED_GRID &&
            binding.drawerWorkPaused.visibility != View.VISIBLE
        // Nebula: the letter column stands in for the scrollbar, on a list
        // in name order.
        val letters = AlphabetLook.lettered(prefs)
        binding.drawerFastScroller.visibility = if (show && !letters) View.VISIBLE else View.GONE
        binding.drawerAlphabetScroller.visibility = if (show && letters) View.VISIBLE else View.GONE
        if (show && !letters) binding.drawerFastScroller.updateThumb()
        if (show && letters) binding.drawerAlphabetScroller.refresh()
        placePadlock()
    }

    // Nebula: the scrollbar, its letter bubble and the letter column on
    // the side the pref picks. Left and right are the screen's, as the list's
    // room for the column (applyInsetPadding) and the views' own drawing
    // (onLeft) are: in a right-to-left language the screen's left is the end.
    private fun placeFastScroller(left: Boolean) {
        val rtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val atStart = (if (left) DrawerScrollSide.LEFT else DrawerScrollSide.RIGHT).atStart(rtl)
        val edge = if (atStart) android.view.Gravity.START else android.view.Gravity.END
        for (view in listOf(binding.drawerFastScroller, binding.drawerAlphabetScroller)) {
            val params = view.layoutParams as android.widget.FrameLayout.LayoutParams
            if (params.gravity != edge) {
                params.gravity = edge
                view.layoutParams = params
            }
        }
        binding.drawerFastScroller.onLeft = left
        binding.drawerAlphabetScroller.onLeft = left
        val bubble = binding.drawerFastScrollBubble
        val params = bubble.layoutParams as android.widget.FrameLayout.LayoutParams
        val margin = context.resources.getDimensionPixelSize(R.dimen.space_ml)
        params.gravity = android.view.Gravity.TOP or edge
        params.marginStart = if (atStart) margin else 0
        params.marginEnd = if (atStart) 0 else margin
        bubble.layoutParams = params
        bubble.setBackgroundResource(
            if (left) R.drawable.bg_fast_scroll_bubble_start else R.drawable.bg_fast_scroll_bubble
        )
    }

    // Width the grid actually gets: the sheet once it has been laid out,
    // else the window. In landscape the two differ by the side insets, and
    // sizing off the raw display width there hands out a column that lives
    // under the navigation bar. The drawer's side padding comes off both
    // edges, unless `padded` is false: the column count is taken without
    // it, so padding pulls the columns in rather than dropping one.
    private fun gridWidthPx(padded: Boolean = true): Int {
        val sides = if (padded) 2 * sidePaddingPx() + alphabetRoomPx() else 0
        val laidOut = binding.drawerSheet.width - binding.drawerSheet.paddingLeft -
            binding.drawerSheet.paddingRight
        if (laidOut > 0) return (laidOut - sides).coerceAtLeast(1)
        val metrics = context.resources.displayMetrics
        return (metrics.widthPixels - barInsets.left - barInsets.right - sides).coerceAtLeast(1)
    }

    private fun sidePaddingPx(): Int = context.dp(viewModel.state.value.prefs.drawer.drawerPaddingH)

    // Nebula: the letter column's room beside a tab's list (AlphabetLook.roomDp).
    private fun alphabetRoomPx(tab: Any? = selectedTab): Int = context.dp(AlphabetLook.roomDp(prefsOf(tab)))

    // Columns for the current window (DrawerColumns): the grid's width
    // without the drawer's padding, and the portrait window the sheet is
    // already clear of the side insets in.
    private fun columnCount(prefs: LauncherPrefs): Int {
        val metrics = context.resources.displayMetrics
        val portraitWidth = minOf(metrics.widthPixels, metrics.heightPixels)
            .minus(barInsets.left + barInsets.right)
            .coerceAtLeast(1)
        val window = DrawerColumns.Window(
            gridWidthPx(padded = false), portraitWidth, metrics.density,
            com.jwlei.nebula.data.DeviceProfile.isWide(context), isLandscape()
        )
        return DrawerColumns.count(prefs, window)
    }

    // For search's app tiles, which line up with the drawer's grid.
    fun columns(): Int = columnCount(viewModel.state.value.prefs)

    fun tileLook(): AppDrawerAdapter.TileLook = when (currentStyle) {
        DrawerStyle.VERTICAL_GRID -> adapter.tileLook(context)
        DrawerStyle.PAGED_GRID -> pageTiles.let { adapter.tileLook(context, it.restPx, it.contentPx, it.compactPx) }
        DrawerStyle.VERTICAL_LIST -> adapter.tileLook(context, row = 0, baseDp = ROW_ICON_DP)
    }

    // The drawer's own icon size, or the desktop's when it follows that.
    // This is the size asked for: the grid is laid out against it, so a
    // home cell shrinking an icon never moves the drawer's columns or rows.
    private fun iconScale(prefs: LauncherPrefs): Float = DrawerColumns.iconScale(prefs)

    // The size the drawer DRAWS an icon at: while it follows the desktop,
    // the desktop's drawn icon, which a cell too small for the size has
    // shrunk (IconFitRoom). One Icon size value is then one icon size on
    // the home screen, in the dock and here, labels or no labels (#383).
    private fun drawnIconScale(prefs: LauncherPrefs): Float {
        val scale = iconScale(prefs)
        if (!prefs.drawer.drawerMatchDesktop) return scale
        val box = (context.dp(IconFitRoom.BASE_DP) * scale).toInt()
        val fit = IconFitRoom.desktopFit(
            prefs.home.gridCols, prefs.home.gridRows, box, context.dp(IconFitRoom.PADDING_DP)
        )
        return scale * fit
    }

    // The desktop's cell changed size while the prefs did not, so the icon
    // the drawer draws changed with it (#383).
    fun onDesktopRoomChanged() {
        val prefs = viewModel.state.value.prefs
        if (!prefs.drawer.drawerMatchDesktop) return
        // Nebula: the pages' icons too: cut before the desktop's first layout,
        // they kept the size asked for until the next change of a setting.
        val scale = drawnIconScale(prefs)
        lastDisplay = Triple(scale, prefs.drawer.drawerLabels, prefs)
        if (!adapter.setDisplay(scale, prefs.drawer.drawerLabels, prefs)) return
        refreshGridRows(prefs)
        if (populated) syncPages()
    }

    private fun isLandscape(): Boolean =
        context.resources.configuration.orientation ==
            android.content.res.Configuration.ORIENTATION_LANDSCAPE

    // A landscape row count the user set (#472), used as it is, unlike the
    // portrait count standing in for it.
    private fun landRowsSet(prefs: LauncherPrefs): Boolean = isLandscape() && prefs.drawer.drawerRowsLand > 0

    // The row count set for the current window; 0 for Auto.
    private fun setRows(prefs: LauncherPrefs): Int =
        if (landRowsSet(prefs)) prefs.drawer.drawerRowsLand else prefs.drawer.drawerRows

    // The window rotated or was resized under a live drawer. Column counts,
    // page cuts and inset padding are all measured against it, and none of
    // them are announced by a prefs emission.
    fun onWindowResized() {
        // Nebula: one top row until the new window's height is known.
        topRowsRoom.onResized()
        fitTopRows()
        appliedStyle = null
        applyStyle(viewModel.state.value.prefs)
        applyInsetPadding()
        binding.drawerSheet.doOnLayout {
            appliedStyle = null
            applyStyle(viewModel.state.value.prefs)
            if (indexShowing) indexPanel.refresh()
        }
    }

    // Paged style: the flat list, cut into fixed rows x columns pages. Real
    // page views are what let the page effect and the wrap-around work; the
    // flat adapter still holds the filtered list and pages mirror it.
    private inner class DrawerPagerAdapter : RecyclerView.Adapter<PageHolder>() {
        var pages: List<List<Any>> = emptyList()
        var infinite = false
        var columns = 4

        override fun getItemCount(): Int = when {
            pages.isEmpty() -> 0
            infinite && pages.size > 1 -> pages.size * INFINITE_LOOPS
            else -> pages.size
        }

        // Nebula: some of the pages drawn again: one attached where it is, by
        // redraw, so a press on an app there holds; the others as they come back.
        fun redraw(wanted: (List<Any>) -> Boolean, redraw: (holder: PageHolder, page: Int) -> Unit) {
            val hits = pages.indices.filterTo(HashSet()) { wanted(pages[it]) }
            val outer = binding.drawerPager.getChildAt(0) as? RecyclerView
            if (hits.isEmpty() || outer == null) return
            val attached = (0 until outer.childCount).mapNotNull { index ->
                val holder = outer.getChildViewHolder(outer.getChildAt(index)) as? PageHolder
                holder?.takeIf { it.bindingAdapterPosition != RecyclerView.NO_POSITION }
            }
            attached.forEach { holder ->
                val page = holder.bindingAdapterPosition % pages.size
                if (page in hits) redraw(holder, page)
            }
            // A range, not each: wrapping round, there are thousands.
            val first = attached.minOfOrNull { it.bindingAdapterPosition } ?: itemCount
            val last = attached.maxOfOrNull { it.bindingAdapterPosition } ?: itemCount
            if (first > 0) notifyItemRangeChanged(0, first)
            if (last + 1 < itemCount) notifyItemRangeChanged(last + 1, itemCount - last - 1)
        }

        // Where the first page is. Wrapping works by starting deep inside a
        // repeated list, so the first page has somewhere to scroll back to.
        fun firstPosition(): Int = if (infinite && pages.size > 1) pages.size * (INFINITE_LOOPS / 2) else 0

        fun cut() = DrawerPageCut(pages.size, firstPosition())

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageHolder {
            val recycler = RecyclerView(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                // Nebula: the list's own, for where a page's apps stand (stand).
                layoutManager = DrawerLayoutManager(parent.context, columns)
                itemAnimator = null
                isNestedScrollingEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                clipToPadding = false
                addOnItemTouchListener(newPullToSearchListener())
                addOnItemTouchListener(newPageSwipeClose())
                addOnScrollListener(newScrollKeyboardHider())
            }
            GridItems.on(recycler)
            ListMoveActions.attach(recycler, ::orderKey, ::moveInOrder)
            return PageHolder(recycler)
        }

        override fun onBindViewHolder(holder: PageHolder, position: Int) {
            // A recycled page can carry the page effect's transform from
            // another position; see WorkspacePagerAdapter.onBindViewHolder.
            PageTransformers.resetTransforms(holder.itemView)
            holder.bind(position % pages.size)
        }

        // A page put away in the pool hands its tiles to its own tile pool
        // now. Left on it, the next page bound into it inflated a fresh set:
        // the old ones only reached the pool after that layout (#340).
        override fun onViewRecycled(holder: PageHolder) = holder.releaseTiles()
    }

    // Nebula: what a page is drawn from, one of the pager's or the next tab's
    // (drawPagePeek). rowPx: how tall its rows are.
    private class PageLook(
        val apps: List<Any>,
        val columns: Int,
        val rowPx: Int,
        val tiles: PageTileSizes,
        val row: AppDrawerAdapter.PageRow?
    )

    private inner class PageHolder(private val recycler: RecyclerView) :
        RecyclerView.ViewHolder(recycler) {

        private val pageAdapter = newCellAdapter().also { recycler.adapter = it }

        init {
            // Nebula: the favorites row takes the page's width.
            (recycler.layoutManager as DrawerLayoutManager).apply {
                foot = pageAdapter::isFootAt
                spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int): Int = pageAdapter.spanSizeAt(position, spanCount)
                }
            }
            // A page's worth of spare tiles: a page bound to another slice
            // kept five and inflated the rest.
            pageAdapter.sizePool(recycler.recycledViewPool, columnCount(viewModel.state.value.prefs))
        }

        fun bind(page: Int) {
            val row = cutRow?.takeIf { page == 0 }
                ?.let { AppDrawerAdapter.PageRow(it, cutRowPx, atFoot = it === pageFoot) }
            val rowPx = if (page == 0) pageTiles.firstPx else pageTiles.restPx
            draw(PageLook(pagerAdapter.pages[page], pagerAdapter.columns, rowPx, pageTiles, row))
        }

        fun draw(look: PageLook) {
            (recycler.layoutManager as DrawerLayoutManager).apply { stand(viewModel.state.value.prefs) }
                .spanCount = look.columns
            val side = sidePaddingPx()
            if (recycler.paddingLeft != side || recycler.paddingRight != side) recycler.setPadding(side, 0, side, 0)
            pageAdapter.displayMode = AppDrawerAdapter.DisplayMode.TILE
            pageAdapter.tileWidthPx = gridWidthPx() / look.columns
            pageAdapter.tileHeightPx = look.rowPx
            pageAdapter.tileContentPx = look.tiles.contentPx
            pageAdapter.tileCompactPx = look.tiles.compactPx
            lastDisplay?.let { pageAdapter.setDisplay(it.first, it.second, it.third) }
            pageAdapter.submitPage(look.apps, look.row)
        }

        // A page's worth of tiles, for one that is in no pager (newPagePeek).
        fun prefill() = pageAdapter.prefillPool(recycler, columnCount(viewModel.state.value.prefs))

        fun claimRow() = pageAdapter.claimPageRow(recycler)

        fun redraw(wanted: (Any) -> Boolean) = pageAdapter.redraw(wanted)

        fun releaseTiles() {
            if (recycler.childCount > 0) recycler.swapAdapter(pageAdapter, true)
        }

        // See stockSparePages.
        fun stockTile(target: Int): Boolean = pageAdapter.stockTile(recycler, target)
    }

    private val pagerAdapter by lazy { DrawerPagerAdapter() }

    // Nebula: the favorites row as part of the first page, null while it isn't
    // one: with another style, or a tab without it. At the top it is the list's
    // whole header, the strip under the row with it, as in the other styles.
    private fun pageRow(): View? = when {
        !pageRowShows || currentStyle != DrawerStyle.PAGED_GRID -> null
        TopRowPlace.atBottom(viewModel.state.value.prefs) -> pageFoot
        else -> listHeader
    }

    private fun pageRowPx(row: View? = pageRow()): Int {
        if (row == null) return 0
        val width = View.MeasureSpec.makeMeasureSpec(gridWidthPx(), View.MeasureSpec.EXACTLY)
        row.measure(width, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        return row.measuredHeight
    }

    // The row, and its height, the pages were last cut for.
    private var cutRow: View? = null
    private var cutRowPx = 0

    // The pages cut anew when the row came, went or is another height; true
    // when they were.
    private fun recutForRow(): Boolean {
        val cut = currentStyle == DrawerStyle.PAGED_GRID && pagerAdapter.pages.isNotEmpty()
        if (!cut || (pageRow() === cutRow && pageRowPx() == cutRowPx)) return false
        syncPages()
        return true
    }

    // The first page has the row's one view while any of it shows (looping
    // round two pages, it is on both sides of the other).
    private fun claimPageRow(position: Int, offset: Float) {
        val pages = pagerAdapter.pages.size
        if (cutRow == null || pages == 0) return
        val at = if (position % pages != 0 && offset > 0f) position + 1 else position
        if (at % pages != 0) return
        val outer = binding.drawerPager.getChildAt(0) as? RecyclerView
        (outer?.findViewHolderForAdapterPosition(at) as? PageHolder)?.claimRow()
    }

    private var appliedPageEffect: ScrollEffect? = null

    // The paged drawer's page effect. The old one's leftovers (alpha,
    // rotation) come off the pages laid out now; the rest on attach.
    private fun applyPageEffect(effect: ScrollEffect) {
        if (effect == appliedPageEffect) return
        appliedPageEffect = effect
        (binding.drawerPager.getChildAt(0) as? RecyclerView)?.let { pages ->
            for (index in 0 until pages.childCount) PageTransformers.resetTransforms(pages.getChildAt(index))
        }
        binding.drawerPager.setPageTransformer(PageTransformers.forEffect(effect))
    }

    // The pages beside the one in view are built and bound while it sits
    // still, as the home pager's are. Built on demand, the next page
    // inflated a whole page of tiles on the swipe's first frame, and with
    // more icons than the icon cache holds, each one rendered after the page
    // had already slid in: a page of blank icons until the swipe ended
    // (#340). Spare pages, their tiles inflated, wait in the pager's pool for
    // the pages a swipe brings in. Both are built while the main thread is
    // idle, a tile at a time, as the list's spare tiles are
    // (AppDrawerAdapter.prefillPool), and the neighbours only once the
    // drawer has settled open: the pager has no pages before the first open,
    // and binding two then slowed it.
    private var sparePage: PageHolder? = null
    private var stockingSpares = false
    private var spareTiles = 0

    private fun stockSparePages(tiles: Int) {
        spareTiles = tiles
        val outer = binding.drawerPager.getChildAt(0) as? RecyclerView ?: return
        if (stockingSpares) return
        stockingSpares = true
        android.os.Looper.myQueue().addIdleHandler {
            val more = currentStyle == DrawerStyle.PAGED_GRID && outer.isAttachedToWindow &&
                outer.adapter === pagerAdapter && (stockSpareStep(outer) || !bindNeighbours())
            if (!more) {
                stockingSpares = false
                sparePage = null
            }
            more
        }
    }

    // One tile into the spare page being built, or that page into the pool
    // once full. False when the pool holds enough spares.
    private fun stockSpareStep(outer: RecyclerView): Boolean {
        val pool = outer.recycledViewPool
        val page = sparePage
            ?: if (pool.getRecycledViewCount(PAGE_TYPE) < SPARE_PAGES) {
                pagerAdapter.createViewHolder(outer, PAGE_TYPE).also { sparePage = it }
            } else {
                return false
            }
        if (!page.stockTile(spareTiles)) {
            pool.putRecycledView(page)
            sparePage = null
        }
        return sparePage != null || pool.getRecycledViewCount(PAGE_TYPE) < SPARE_PAGES
    }

    // False to wait: the drawer is still opening. A closed drawer gives up;
    // the next open asks again (prepareContent).
    private fun bindNeighbours(): Boolean {
        val pager = binding.drawerPager
        val settled = isExpanded && !isPulling && progressAnimator == null && !rows.running && progress >= 1f
        if (settled && pager.offscreenPageLimit != 1) pager.offscreenPageLimit = 1
        return settled || !isVisible
    }

    // A page's rows share out its height, as the vertical grid's rows share
    // out the list's (refreshGridRows): the row height and the tile it fits
    // (DrawerTileFit), 0 before the pager has a height. The rows sat at the
    // tiles' own height before, bunched at the top of the page (#505).
    private var pageTiles = PageTileSizes()
    // The pager height and what else the tile was measured for last.
    private var cutHeight = 0
    private var pageTileKey: List<Any?>? = null
    // The setDisplay arguments the flat adapter last got, replayed onto every
    // page adapter as it binds.
    private var lastDisplay: Triple<Float, Boolean, LauncherPrefs>? = null

    // Nebula: what the pages were last cut and drawn by, beside their apps.
    private var pagesLook: List<Any?>? = null
    private val pageCutWait = PageCutWait()

    // Re-cuts the pages from the flat list. Cheap enough to call after every
    // change to that list; a no-op unless the paged style is showing.
    // Nebula: changedOnly: cut as they were, only the pages whose apps differ
    // are drawn again, each where it is.
    private fun syncPages(changedOnly: Boolean = false) {
        if (currentStyle != DrawerStyle.PAGED_GRID) return
        val pager = binding.drawerPager
        // No matches means no pages: the flat list shows instead, so the
        // empty state has somewhere to render (applyListVisibility). Set
        // first: a pager hidden since the start has no height to wait for.
        applyListVisibility()
        if (pager.height == 0 && adapter.items().isNotEmpty()) {
            // Nebula: the next layout, never this one: laid out with no height
            // (all of it under a taller header), doOnLayout ran this at once,
            // again and again.
            if (pageCutWait.begin(changedOnly)) pager.doOnNextLayout { syncPages(pageCutWait.end()) }
            return
        }
        val prefs = viewModel.state.value.prefs
        val columns = columnCount(prefs)
        cutRow = pageRow()
        cutRowPx = pageRowPx()
        val inner = pager.height - pager.paddingTop - pager.paddingBottom
        val rows = PageRows.of(pageRows(prefs, inner), inner, cutRowPx)
        fitPageRows(rows, columns)
        val pages = rows.cut(adapter.items(), columns)
        // Nebula: read before the new pages, which make it another page.
        val was = pagerAdapter.cut()
        val position = pager.currentItem
        pagerAdapter.columns = columns
        // Nebula: not while a swipe past the last page goes on to a tab.
        pagerAdapter.infinite = DrawerPageTabs.pagesLoop(prefs, hasTabs = binding.drawerTabs.tabCount > 0)
        val before = pagerAdapter.pages
        val look = listOf(
            columns, pages.size, pagerAdapter.infinite, sidePaddingPx(), lastDisplay,
            pageTiles, rows, cutRow, cutRowPx
        )
        val sameCut = look == pagesLook
        pagesLook = look
        pagerAdapter.pages = pages
        if (pager.adapter !== pagerAdapter) {
            pager.adapter = pagerAdapter
        } else if (changedOnly && sameCut) {
            val differ = pages.filterIndexed { page, apps -> !AppDrawerAdapter.lookAlike(before[page], apps) }.toSet()
            pagerAdapter.redraw({ it in differ }) { holder, page -> holder.bind(page) }
        } else {
            pagerAdapter.notifyDataSetChanged()
        }
        val target = if (onLastPage) pages.lastIndex else pagerAdapter.cut().positionAfter(was, position)
        if (pages.isNotEmpty() && target != pager.currentItem) pager.setCurrentItem(target, false)
        pageDots.show(prefs, pages.size)
        if (pages.size > 1) stockSparePages(rows.rest * columns)
    }

    // Rows a page holds. 0 keeps the original derive-from-height behavior. A
    // portrait row count standing in for landscape (its own left at Auto),
    // and a landscape count too many for the window, are held to the rows
    // that fit: pages taller than the pager silently lose their last row.
    // A row is a tile's height: at least the minimum item_drawer_app
    // declares, never less. A tile's icon box grows with the icon size
    // (AppDrawerAdapter), and the row with it; a smaller icon leaves the
    // tile at its minimum.
    private fun minTileHeightPx(prefs: LauncherPrefs): Int {
        val iconGrowth = (context.dp(TILE_ICON_DP) * (iconScale(prefs) - 1f)).roundToInt().coerceAtLeast(0)
        return context.dp(TILE_MIN_HEIGHT_DP) + iconGrowth
    }

    // The vertical grid with Rows set: the list's height shared out between
    // them (DrawerTileFit.rowHeight), as the paged style cuts its pages, so
    // more rows sit closer together. A row too short for its tile fits the
    // tile into it: the padding goes, then the label's second line, then
    // icon and label shrink. Auto (and anything not yet measurable) keeps
    // tiles at their own height.
    private fun refreshGridRows(prefs: LauncherPrefs) {
        if (currentStyle != DrawerStyle.VERTICAL_GRID) return
        val height = gridRowsHeight()
        if (height > 0) IconFitRoom.drawerHeightPx = height
        gridMeasuredFrom = adapter.measuredFrom
        if (!shareGridRows(adapter, prefs, height)) return
        // The top row takes the tiles' fit (updateFrequentRow).
        frequentRowKey = null
        updateFrequentRow()
    }

    // The label the rows were last measured from; null for an empty tab.
    private var gridMeasuredFrom: String? = null

    // The list's rows sharing `height` out, measured from its own longest
    // label; true when that changed its tiles. An empty tab has none to
    // measure and leaves them as they were: the search window's tiles
    // follow them (AppDrawerAdapter.tileLook).
    private fun shareGridRows(list: AppDrawerAdapter, prefs: LauncherPrefs, height: Int): Boolean {
        // A portrait count standing in for landscape keeps the floor.
        val floored = isLandscape() && !landRowsSet(prefs)
        return list.shareRows(binding.drawerRecycler, setRows(prefs), height, floored)
    }

    // The height the rows share out. A keyboard pushing the list up (a
    // search field at the bottom, or the lifted row before API 30) shrank
    // every row while it showed, and they stayed shrunk once it went
    // (#268): the rows take the height the list has without it.
    private fun gridRowsHeight(): Int {
        val recycler = binding.drawerRecycler
        gridInnerHeightPx = recycler.height - recycler.paddingTop - recycler.paddingBottom
        // Nebula: with the room of a favorites row at the bottom, which stands
        // in the way of the rows as one at the top does: that row takes its
        // icons' size from the tiles, which would take theirs from its height.
        val laidOut = gridInnerHeightPx + footRow.space
        val keyboardUp = imeVisible || keyboardHeight > 0 || searchRowLifted
        // The height kept is one screen's: turned with the keyboard up, the
        // rows took the other orientation's height.
        if (recycler.width != keyboardFreeWidthPx) keyboardFreeHeightPx = 0
        if (!keyboardUp && laidOut > 0) {
            keyboardFreeHeightPx = laidOut
            keyboardFreeWidthPx = recycler.width
        }
        return if (keyboardUp && keyboardFreeHeightPx > 0) keyboardFreeHeightPx else laidOut
    }

    // The list's height inside its padding when refreshGridRows last ran,
    // and the last one taken with no keyboard up.
    private var gridInnerHeightPx = 0
    private var keyboardFreeHeightPx = 0
    private var keyboardFreeWidthPx = 0

    // The rows share out the list's height, so they follow it: insets,
    // tab and private bars, the window. A refresh only ran on a setting
    // change before, so a height taken mid-change stayed until the next
    // one, a sort change for instance (#268).
    // Nebula: posted, never from inside the layout: the list drops a layout
    // asked for there, and its tiles kept their own height (upstream #652).
    private fun watchGridHeight() {
        val recycler = binding.drawerRecycler
        recycler.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val inner = recycler.height - recycler.paddingTop - recycler.paddingBottom
            if (inner > 0 && inner != gridInnerHeightPx && currentStyle == DrawerStyle.VERTICAL_GRID) {
                gridInnerHeightPx = inner
                recycler.post { refreshGridRows(viewModel.state.value.prefs) }
            }
        }
    }

    // inner: the pager's height inside its padding, which keeps the navigation
    // bar's strip.
    private fun pageRows(prefs: LauncherPrefs, inner: Int): Int {
        // Or the count runs a row past the page.
        val rowHeight = minTileHeightPx(prefs)
        val fits = (inner / rowHeight).coerceAtLeast(2)
        if (landRowsSet(prefs)) return minOf(prefs.drawer.drawerRowsLand, fits)
        return prefs.drawer.drawerRows.takeIf { it > 0 }
            ?.let { if (isLandscape()) minOf(it, fits) else it }
            ?: fits.coerceAtLeast(3)
    }

    // The row height a page of `rows` shares out of the pager's height, and
    // the tile measured into it, as refreshGridRows does for the vertical
    // grid. A row too short for its tile fits the tile into it.
    // Nebula: the first page's share what its favorites row leaves.
    private fun fitPageRows(rows: PageRows, columns: Int) {
        val pager = binding.drawerPager
        val inner = pager.height - pager.paddingTop - pager.paddingBottom
        cutHeight = inner
        val width = gridWidthPx() / columns
        // The tab's longest label too: kept from a tab of short names, the
        // measure left another tab's two-line labels cut.
        val key = listOf(inner, rows, cutRowPx, width, lastDisplay, adapter.measuredFrom)
        if (key == pageTileKey && pageTiles.contentPx > 0) return
        // The flat list's tiles take the page's column width to be measured;
        // in this style it only shows full-width rows.
        adapter.tileWidthPx = width
        val measured = if (inner > 0 && rows.rest > 0) adapter.measureTile(binding.drawerRecycler) else null
        pageTileKey = key.takeIf { measured != null }
        pageTiles = PageTileSizes.of(measured, rows, inner, cutRowPx)
    }


    private val context: Context get() = binding.root.context

    private companion object {
        // The open padlock from the list's side, and past a scrollbar there.
        const val PADLOCK_END_DP = 4
        const val PADLOCK_BESIDE_SCROLL_DP = 32

        // showKeyboard's retries: up to ten, 50ms apart (half a second in
        // all), and how long after the ask a window that gets focus (back)
        // asks again.
        const val KEYBOARD_TRIES = 10
        const val KEYBOARD_RETRY_MS = 50L
        const val KEYBOARD_FOCUS_WAIT_MS = 1500L
        // verifyKeyboard: how long after an accepted request the insets are
        // read (past the keyboard's first animation frame), and how many
        // more asks a keyboard that stayed down gets.
        const val KEYBOARD_CHECK_MS = 400L
        const val KEYBOARD_CHECKS = 2
        // Launcher3's MAX_TRACK_ALPHA.
        const val FAST_SCROLL_TRACK_ALPHA = 30
        // The icon box and the minimum height item_drawer_app declares.
        const val TILE_ICON_DP = 48
        const val TILE_MIN_HEIGHT_DP = 98
        // The icon box item_drawer_app_row declares.
        const val ROW_ICON_DP = 40
        // The search field's end inset alone, and beside its action buttons
        // (36dp, padded), which sit inside it.
        const val FIELD_END_DP = 16
        private const val FIELD_BUTTON_TAG = "drawer-action-button"
        // How far in from the list's top and bottom edges its rows fade.
        const val LIST_FADE_DP = EdgeFadeRecyclerView.EDGE_DP
        const val FIELD_END_WITH_BUTTONS_DP = 4
        // item_drawer_app's 4dp side padding, both sides.
        const val TILE_SIDE_PADDING_DP = 8
        // A switched-to tab's list starts a quarter of its width aside and
        // settles in this long (before the animation speed pref).
        const val TAB_SLIDE_FRACTION = 0.25f
        const val TAB_SLIDE_MS = 160L
        // How long a press waits for a tab swipe's settle, at most.
        const val TAB_HURRY_MS = 80L
        const val SHEET_ELEVATION_DP = 12f
        // A swiped-to tab's list fades up from here as it settles.
        const val FAST_SCROLLER_FADE_MS = 150L
        // Nebula: the frames a swiped-to tab's pages take to find their cut.
        const val PAGES_CUT_MS = 250L
        const val PERCENT = 100f
        // An unselected tab's label.
        const val TAB_TEXT_ALPHA = 0xB3
        // The drawer dock's keys for the Work and private space tabs.
        const val DOCK_WORK = DrawerDockTabs.WORK
        const val DOCK_PRIVATE = DrawerDockTabs.PRIVATE
        // The panel put up empty for a swipe from a tab with no dock.
        const val EMPTY_DOCK = "empty"
        // A drawer-dock widget whose app is gone: its words in place.
        const val MISSING_WIDGET_TEXT_SP = 12f

        fun withAlpha(color: Int, alpha: Int): Int = androidx.core.graphics.ColorUtils.setAlphaComponent(color, alpha)
        // Repeats of the real page list that stand in for a wrap-around.
        const val INFINITE_LOOPS = 200
        // The pager's one view type, and how many built pages wait in its
        // pool: the pages it holds at rest and in a swipe (the one in view,
        // its neighbours, the next one in) come out of these.
        const val PAGE_TYPE = 0
        const val SPARE_PAGES = 3
        // The search window's plate opens in 160 ms; the desktop goes with it.
        const val SEARCH_HOLD_MS = 160L
        // Nebula: what a closing had changed, once a finger catches it.
        const val CATCH_MS = 120L
        const val PULL_TO_SEARCH_DP = 56f
        const val VELOCITY_UNITS_MS = 1000
    }
}

// The closed drawer is parked expanded and GONE. Its settle can finish
// after the sheet has been shown again, and a later EXPANDED while still
// parked must never fade the desktop behind an absent drawer (#665).
internal class DrawerExpansion {
    private var parkingPending = false

    fun parking() {
        parkingPending = true
    }

    fun onExpanded(visible: Boolean): Boolean {
        val opened = visible && !parkingPending
        parkingPending = false
        return opened
    }
}
