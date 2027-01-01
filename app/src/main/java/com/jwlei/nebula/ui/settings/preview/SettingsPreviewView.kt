package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.ui.DockFrame
import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.children
import androidx.core.view.doOnNextLayout
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.DrawerPiece
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.BadgeLook
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DrawerTabSet
import com.jwlei.nebula.ui.DrawerTabSlot
import com.jwlei.nebula.ui.markLocked
import com.jwlei.nebula.ui.newApps
import com.jwlei.nebula.ui.topRowApps
import com.jwlei.nebula.ui.FolderIconDrawable
import com.jwlei.nebula.ui.FolderPreviewStyle
import com.jwlei.nebula.ui.FolderTile
import com.jwlei.nebula.ui.IconFitRoom
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelStyler
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.SearchBarButtons
import com.jwlei.nebula.ui.alignSearchBarDate
import com.jwlei.nebula.ui.SearchBarChip
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarView
import com.jwlei.nebula.ui.cellSize
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.settings.Measure
import com.jwlei.nebula.ui.settings.PreviewKind
import com.jwlei.nebula.ui.backdrop.BackdropDrawable.StageMap
import com.jwlei.nebula.ui.textSizeOf
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId

// Renders one PreviewKind from a LauncherPrefs snapshot. bind() rebuilds the
// tree and resolves surface colors (committed prefs only); tick() runs on
// every slider drag frame and may only mutate cheap view properties - no
// inflation, no Styles.resolve, no drawable construction.
class SettingsPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    // Nebula: how many rows the folder window has room for.
    private val folderFit by lazy { FolderRowsFit(context) }

    // One stop for a screen reader: "Preview", not every sample label in
    // the fake home screen it draws.
    init {
        contentDescription = context.getString(com.jwlei.nebula.R.string.a11y_preview)
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    private var kind: PreviewKind? = null

    // Nebula: the surfaces drawing the blurred wallpaper (ui/backdrop), set
    // to each slider frame's strength by tick().
    private val blurs = mutableListOf<Pair<com.jwlei.nebula.ui.backdrop.BackdropDrawable, SurfaceId>>()
    // Where on the screen this preview stands (stageBackdrop); null for a
    // preview that draws the picture at its own place, or none.
    private var stageMap: StageMap? = null

    // Nebula: the card this preview is pinned in, which then carries the
    // wallpaper's picture, edge to edge, and is what stands for the screen;
    // null while the preview is on its own (a colour sheet's).
    var pane: PreviewPane? = null
    private val screen: View get() = strip?.screen ?: dockColumn?.takeIf { inPart } ?: pane ?: this

    // Nebula: the screen it shows is narrower than its card (ScreenPart): the
    // wallpaper and the blurs then stand on what is laid out as wide as the
    // screen is.
    internal var inPart = false
        set(value) {
            if (field == value) return
            field = value
            val all = blurs.map { it.first } + listOf(wallpaper, searchBar?.background)
            all.filterIsInstance<com.jwlei.nebula.ui.backdrop.BackdropDrawable>().forEach {
                it.stage = screen
                it.invalidateSelf()
            }
        }
    private var wallpaper: Drawable? = null
        set(value) {
            field = value
            pane?.let { it.picture = value } ?: run { background = value }
        }

    // Nebula: whether the dock comes with a plate that names the style's text
    // and accent in their colours (a general style's sheet): the dock itself
    // has no accent, and text only with its labels on.
    var showsInks = false

    // Nebula: whether it stands in a colour sheet's frame (PreviewFrame),
    // which the Theme page's samples then fill (ThemeSamples.framed).
    var framed = false

    // Nebula: the screen the drawer's preview fills, all of it (ScreenSample);
    // null for a page's or a sheet's, which are only as tall as they need be.
    internal var whole: ScreenSample.Window? = null

    // The drawer's previews paint the drawer's own surface edge to edge,
    // so the pinned card shows that one colour rather than a strip of it on
    // the card's (SettingsActivity sizes the card around them).
    val fillsPane: Boolean
        get() = kind == PreviewKind.DRAWER || kind == PreviewKind.INDEX || kind == PreviewKind.DOCK ||
            kind == PreviewKind.FEED ||
            (kind == PreviewKind.SEARCH && searchFillsScreen) || homeScrims || kind == PreviewKind.EDIT ||
            // Nebula: a corner of its window runs off the card (FolderRoom).
            kind == PreviewKind.FOLDER || barByEdge

    // Nebula: the Home strip's shades lie along the card's edges.
    private var homeScrims = false

    // The full-screen search window, which paints the whole card rather
    // than sitting in it with a band of the card above and below (#334).
    private var searchFillsScreen = false

    // The dock's card is as tall as the dock and a strip of wallpaper above
    // it, not the card's usual minimum, which left most of it empty (#334).
    // Nebula: so too the feed's, whose shade covers the card.
    val keepsPaneHeight: Boolean
        get() = fillsPane && kind != PreviewKind.DOCK && kind != PreviewKind.FEED && kind != PreviewKind.SEARCH_BAR

    private val iconViews = mutableListOf<PreviewIcon>()
    // The icons', the drawer's and the dock's icon size bars tick this view
    // as they move (see onMeasure).
    private var keepsLargestIconRoom = false
    private val labelViews = mutableListOf<TextView>()
    private val slotViews = mutableListOf<View>()
    private var surfaceBg: android.graphics.drawable.Drawable? = null
    // Nebula: the dock preview's bar, for its border (SurfaceBorder.apply).
    private var dockBar: View? = null
    private var dockColumn: DockPreviewColumn? = null
    private val dockRowsChange = DockRowsChange()
    // Nebula: the Theme page's general samples.
    private var themeSamples: ThemeSamples? = null
    private var indexPreview: IndexPreview? = null
    // What it shows, kept as a changed setting builds it anew.
    private val indexPage = IndexPreviewPage()
    private var indexChips: PreviewChips? = null
    // Nebula: the Widgets page's grid and sample widget.
    private var widgetGrid: WidgetGridPreview? = null
    // Nebula: the widget a widget's page shows in place of the sample, set
    // before each bind (null on any other page), and its view.
    var widget: ShownWidget? = null
    // Nebula: the folder a folder's page shows in place of the sample, set
    // before each bind (null on any other page), how it opens there, and
    // its card's own blur, kept out of the shared blurs (tickBlurs).
    var folder: ShownFolder? = null
    private var folderOpening = com.jwlei.nebula.data.FolderLook()
    private var folderOwnBlur: com.jwlei.nebula.ui.backdrop.BackdropDrawable? = null
    // Nebula: what the folder preview was built from, so a bar that changes
    // its column count (Columns, the icon size) builds it again.
    private var folderBuilt: Pair<LauncherViewModel, FolderSample.Grid>? = null
    private var folderLongestLabel = ""
    private var widgetPage: WidgetPagePreview? = null
    private var listPreview: HomeListPreview? = null
    // Nebula: whether that shows a picked letter; its page is set before each bind.
    val listPage = ListPreviewPage()
    // Nebula: the part of the drawer its preview is about, its page set as
    // the list's is, and the drawer with as much of it as there is room for.
    internal val drawerPage = DrawerPreviewPage()
    private var drawerStack: DrawerPreviewStack? = null
    // Folder preview: the open window's card, its background and its title, so
    // a tick can move radius, shadow and the name without rebuilding.
    private var folderCard: View? = null
    private var folderCardBg: android.graphics.drawable.Drawable? = null
    private var folderTitleView: TextView? = null
    // Nebula: the card and its icon, and the room they are drawn in.
    private var folderStage: FolderStage? = null
    private var folderRoom: FolderRoom? = null
    // Nebula: the closed icon and its view, for the size of its apps.
    private var folderIcon: Pair<ImageView, FolderIconDrawable>? = null
    // Search preview: the result rows keyed by the toggle that owns them, so a
    // tick can show and hide them without rebuilding the window.
    // Nebula: whether the Search page's preview shows a query typed, kept
    // as a changed setting builds it anew, and its chips.
    private val searchPage = SearchPreviewPage()
    private var searchChips: PreviewChips? = null
    private var searchPreview: SearchPreview? = null
    private var searchFrame: FitWidthFrame? = null
    // Desktop search bar preview: the bar itself, and the surface it wears,
    // resolved once at bind so a slider frame only re-applies the config.
    private var searchBar: SearchBarView? = null
    // Nebula: what stands by the bar on its own page.
    private var barStage = BarStage.ALONE
    // Its own side margin, and what the arrow takes at its end (sideBar).
    private var barSide = 0
    private var arrowRoom = 0
    private val barByEdge: Boolean
        get() = kind == PreviewKind.SEARCH_BAR && (barStage == BarStage.DOCK || barStage == BarStage.STATUS_BAR)
    private var searchBarSurface: com.jwlei.nebula.ui.theme.ResolvedSurface? = null
    // Drawer field preview: the field's pill and start icon, on the drawer's
    // own surface (searchBarSurface holds the DRAWER colours for it).
    private var drawerField: View? = null
    private var drawerFieldPill: GradientDrawable? = null
    private var drawerFieldIcon: ImageView? = null
    // App drawer preview: the grid row or list rows the padding bars move,
    // and the list's icons, which have a box of their own.
    private var drawerItems: View? = null

    // Nebula: the tab shown, and on its whole screen that tab's list and what
    // hears of the tabs as they are drawn: their names, the one shown, and what
    // a tap on one does.
    private val drawerTabs = DrawerPreviewTabs()
    private var drawerTab: String? = null
    private var drawerList: DrawerListSample? = null
    var onTabs: (List<CharSequence>, Int, (Int) -> Unit) -> Unit = { _, _, _ -> }
    val tabBar: View? get() = drawerTabsView

    // Nebula: on the whole screen, what the room under the apps is under.
    private var drawerFoot: View? = null

    // Nebula: the favorites row under the whole screen's list, with the rule
    // over it (drawerLowSide).
    private var drawerLow: View? = null
    // The drawer's tab bar, null without one, and whether it sits below the
    // list: the vertical padding goes outside it (applyDrawerPadding).
    private var drawerTabsView: View? = null
    private var drawerTabsBelow = false
    private val listIconViews = mutableListOf<PreviewIcon>()
    // Nebula: the drawer dock under the list, null while it is off, and its
    // icons, sized from the drawer's by the dock's own scale.
    private var drawerDock: DrawerDockPreview? = null
    private val drawerDockIcons = mutableListOf<PreviewIcon>()
    // Nebula: the letter column, whose height bar ticks it.
    private var drawerLetters: com.jwlei.nebula.ui.AlphabetScrollerView? = null
    private var drawerSearchOnTop = false
    // Nebula: the headings over its apps, whose size bar ticks them; null
    // while the list has none.
    private var drawerHeadings: PreviewLetters? = null
    // Home strip: the row its padding bar insets.
    private var homeRow: View? = null
    // Dock: whether its background runs to the edges with square bottom
    // corners (behind the navigation bar, or not inset).
    // Folder window: its cells, re-sized as the icon size bar moves, the rows
    // they are in, the column count they were laid out for, and the app count by the name.
    private val folderCells = mutableListOf<LinearLayout>()
    private val folderRows = mutableListOf<LinearLayout>()
    private var folderColumnCount = 0
    // Where the card was built with its name.
    private var folderNamePlace: com.jwlei.nebula.ui.FolderNamePlace? = null
    private var folderNameRow: View? = null
    private var folderCountView: View? = null
    // Icons & labels: the badged icon, re-badged as the badge bars move,
    // and the icon that wears the swipe mark.
    private var badgeIcon: ImageView? = null
    private var badgeRaw: Drawable? = null
    private var badgeLetter = ""
    private var badgeIconColor: Int? = null
    private var swipeIcon: ImageView? = null
    // Nebula: the app whose icon shows what Old-style icons does, kept once found.
    private val sampleKinds = SampleKinds()
    // Nebula: the long-press menu, its room set again as the padding moves.
    private var popupMenu: com.jwlei.nebula.ui.NebulaPopupMenu? = null
    // Nebula: whether that menu is a short one, for its scroll hint to show.
    private val menuHint = PreviewMenuHint()

    // Back to the menu as it is unlocked, a while after Show locked actions changed.
    private val menuUnlocked = Runnable {
        menuHint.settle()
        bound?.takeIf { kind == PreviewKind.ICON_ROW && isAttachedToWindow }
            ?.let { (prefs, viewModel) -> bind(PreviewKind.ICON_ROW, prefs, viewModel) }
    }
    // Nebula: the few rows it has at rest, how many are left out of them,
    // and what holds it to the room.
    private val menuPick = PreviewMenuPick()
    private val menuSpeed = PreviewMenuSpeed()
    private var menuLeftOut = 0
    private var menuFrame: FitWidthFrame? = null

    // Nebula: whose shade and blur the Folders page's folder stands on.
    private val folderPlace = PreviewFolderPlace()
    // Nebula: what of its folder it shows, by the row changed last.
    private val folderLead = PreviewFolderLead()

    // Nebula: the row that changed that menu's look just now, 0 for none.
    val changedMenuRow: Int get() = menuHint.changedRow

    // Base RGB plus any explicit style-config alpha, captured at bind so a
    // tick can recombine the surface color without re-resolving.

    // Nebula: the Settings look page's window.
    private var settingsWindow: SettingsWindowPreview? = null
    // Nebula: the Feed page's miniature.
    private var feedPreview: FeedPreview? = null
    // Nebula: the Edit mode page's bar of buttons.
    private var editPreview: EditModePreview? = null

    // Nebula: the Theme preview's tap on a sample, set by its row.
    var onSample: ((com.jwlei.nebula.ui.theme.SurfaceGroup) -> Unit)? = null

    // Nebula: what it was last built from.
    private var bound: Pair<LauncherPrefs, LauncherViewModel>? = null

    // Nebula: enlarged by a tap (PreviewSize), or on no page: it shows all it
    // has, where the kinds that show less at rest leave some out.
    var enlarged = false
        set(value) {
            if (field == value) return
            field = value
            dockColumn?.enlarged = value
            val shown = kind?.takeIf { it in LESS_AT_REST } ?: return
            bound?.let { (prefs, viewModel) -> bind(shown, prefs, viewModel) }
        }
    private val showsAll: Boolean get() = pane == null || enlarged

    // The height its page has for it at rest, in px.
    private val restRoom: Int
        get() = PreviewRoom.rest(resources.displayMetrics) -
            (pane?.run { paddingTop + paddingBottom } ?: 0)

    fun bind(kind: PreviewKind, prefs: LauncherPrefs, viewModel: LauncherViewModel) {
        this.kind = kind
        bound = prefs to viewModel
        followMenu(prefs.takeIf { kind == PreviewKind.ICON_ROW })
        dockRowsChange.follow(prefs.takeIf { kind == PreviewKind.DOCK })
        removeAllViews()
        forget()
        keepsLargestIconRoom = kind in ICON_SIZE_BARS

        when (kind) {
            PreviewKind.ICON_ROW, PreviewKind.ICONS ->
                buildIconRow(prefs, viewModel, menu = kind == PreviewKind.ICON_ROW)
            PreviewKind.HOME -> buildHome(prefs, viewModel)
            PreviewKind.WIDGETS -> buildWidgets(prefs)
            PreviewKind.DOCK -> buildDock(prefs, viewModel)
            PreviewKind.FOLDER -> buildFolder(prefs, viewModel)
            PreviewKind.DRAWER -> buildDrawer(prefs, viewModel)
            PreviewKind.SEARCH -> buildSearch(prefs, viewModel)
            PreviewKind.SEARCH_BAR -> buildSearchBar(prefs, viewModel)
            PreviewKind.INDEX -> buildIndex(prefs, viewModel)
            PreviewKind.LIST -> listPreview = HomeListPreview(context, viewModel, listPage, ::listRoom).also {
                addView(it, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            }
            PreviewKind.THEME, PreviewKind.SETTINGS, PreviewKind.FEED -> buildTheme(kind, viewModel)
            PreviewKind.EDIT -> buildEdit(viewModel)
        }
        stageBackdrop(kind, prefs)
        tick(prefs)
        restageEnd()
    }

    // prefs: what the menu is to draw, null for another page's preview.
    private fun followMenu(prefs: LauncherPrefs?) {
        menuHint.follow(prefs)
        removeCallbacks(menuUnlocked)
        if (menuHint.locked) postDelayed(menuUnlocked, MarkFade.HOLD_MS)
        if (prefs == null) return menuPick.leave()
        menuSpeed.follow(
            menuHint.animates, com.jwlei.nebula.ui.Animations.enabled(prefs), PreviewSpeed.of(context, prefs)
        )
    }

    // Nebula: a preview of a surface that blurs stands for the screen round
    // it. The wallpaper's picture fills it, rather than the window's own
    // wallpaper (the part behind the settings page's top, under the status
    // bar), and each blur draws its part of the picture where the surface
    // is on the home screen: the dock's from the screen's foot. Without a
    // picture the window's wallpaper still shows through.
    private fun stageBackdrop(kind: PreviewKind, prefs: LauncherPrefs) {
        val map = when (kind) {
            PreviewKind.DOCK -> StageMap.BOTTOM
            // The icons' row stands on the wallpaper with its popup menu.
            PreviewKind.HOME, PreviewKind.WIDGETS, PreviewKind.FOLDER, PreviewKind.THEME,
            PreviewKind.ICON_ROW, PreviewKind.ICONS, PreviewKind.LIST, PreviewKind.FEED,
            PreviewKind.EDIT -> StageMap.CENTER
            PreviewKind.SEARCH_BAR -> when (
                com.jwlei.nebula.ui.SearchBarPlacement.fromName(
                    SearchBarConfig.decode(prefs.search.searchBarConfig).desktop.placement
                )
            ) {
                com.jwlei.nebula.ui.SearchBarPlacement.TOP -> StageMap.TOP
                com.jwlei.nebula.ui.SearchBarPlacement.DOCK_ABOVE,
                com.jwlei.nebula.ui.SearchBarPlacement.DOCK_BELOW,
                // Nebula: the persistent bar sits at the screen's foot too.
                com.jwlei.nebula.ui.SearchBarPlacement.PERSISTENT -> StageMap.BOTTOM
                else -> StageMap.CENTER
            }
            else -> {
                standOnDrawerSide(kind, prefs)
                return
            }
        }
        stageMap = map
        // The Home and Widgets previews' own background already draws the
        // picture, and the Theme preview's box its own.
        if (kind != PreviewKind.HOME && kind != PreviewKind.WIDGETS && kind != PreviewKind.THEME) {
            wallpaper = com.jwlei.nebula.ui.backdrop.BackdropDrawable(
                SurfaceId.HOME, clearToo = true, unblurred = true
            ).apply {
                setColor(android.graphics.Color.TRANSPARENT)
                strength = 0
                stage = screen
                stageMap = map
            }
        }
        blurs.forEach { (drawable, _) ->
            drawable.stage = screen
            drawable.stageMap = map
        }
    }

    // Nebula: a preview of the drawer's side, pinned, stands on the window's
    // wallpaper, blurred (SettingsActivity.showPreviewBlur): the drawer's
    // dim goes over it, or the floating search window's backdrop. A colour
    // sheet's frame draws its own (PreviewFrame).
    private fun standOnDrawerSide(kind: PreviewKind, prefs: LauncherPrefs) {
        if (pane == null) return
        val scrim = com.jwlei.nebula.ui.settings.PreviewBehind.scrim(kind, prefs)
        // None at all (Wallpaper dim at 0) takes the last one off.
        wallpaper = scrim.takeIf { it != android.graphics.Color.TRANSPARENT }?.toDrawable()
    }

    // Nebula: the drawer's dim follows its slider (Wallpaper dim).
    private fun tickDim(prefs: LauncherPrefs) {
        kind?.takeIf { it in com.jwlei.nebula.ui.settings.PreviewFrame.ON_DRAWER }
            ?.let { standOnDrawerSide(it, prefs) }
    }

    // Nebula: the Theme page's samples, or the Settings look page's window,
    // or the Feed page's miniature.
    private fun buildTheme(kind: PreviewKind, viewModel: LauncherViewModel) {
        settingsWindow = null
        if (kind == PreviewKind.FEED) return buildFeed(viewModel)
        if (kind == PreviewKind.THEME) {
            val samples = ThemeSamples(context, this, onSample, framed).also { themeSamples = it }
            samples.build().let { addView(it, it.layoutParams) }
        } else {
            val window = SettingsWindowPreview(context).also { settingsWindow = it }
            window.prefs = { viewModel.state.value.prefs }
            addView(window)
        }
    }

    // Nebula: the feed in miniature (FeedPreview), its cards' blurs staged
    // as the others' are, its bar's as the search bar's (tickBlurs).
    private fun buildFeed(viewModel: LauncherViewModel) {
        val feed = FeedPreview(context, FeedPreviewCards.names(context, viewModel), dims = !framed)
        feed.blurs.forEach { blurs += it to SurfaceId.CARDS }
        feedPreview = feed
        searchBar = feed.bar
        addView(feed, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    // Nebula: the foot of edit mode, with as many pages as the home screen has.
    private fun buildEdit(viewModel: LauncherViewModel) {
        val home = viewModel.state.value.model
        val pages = home.pageCount.coerceAtLeast(1)
        val edit = EditModePreview(context, pages, home.defaultPage.coerceIn(0, pages - 1)).also { editPreview = it }
        addView(edit, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    // The pinned card reuses this view across pages: everything the last
    // page's preview held goes.
    private fun forget() {
        background = null
        // Nebula: a sheet's border on some sides only (tickSheet).
        foreground = null
        wallpaper = null
        homeScrims = false
        statusBand = null
        // Nebula: the Home strip's random apps last while it is shown.
        homeSeed = homeSeed.takeIf { kind == PreviewKind.HOME }
        forgetFolder()
        blurs.clear()
        stageMap = null
        iconViews.clear()
        labelViews.clear()
        slotViews.clear()
        surfaceBg = null
        dockBar = null
        dockColumn = null
        themeSamples = null
        indexPreview = null
        indexChips = null
        listPreview = null
        widgetGrid = null
        widgetPage = null
        searchFillsScreen = false
        searchChips = null
        searchPreview = null
        searchBar = null
        searchBarSurface = null
        drawerField = null
        drawerFieldPill = null
        drawerFieldIcon = null
        drawerItems = null
        drawerFoot = null
        drawerLow = null
        drawerTabsView = null
        drawerStack = null
        listIconViews.clear()
        drawerLetters = null
        drawerHeadings = null
        homeRow = null
        badgeIcon = null
        badgeRaw = null
        swipeIcon = null
        popupMenu = null
        menuFrame = null
        searchFrame = null
        feedPreview = null
        editPreview = null
    }

    private fun forgetFolder() {
        if (kind != PreviewKind.FOLDER || folder != null) folderPlace.leave()
        if (kind != PreviewKind.FOLDER) folderLead.leave()
        folderCard = null
        folderCardBg = null
        folderTitleView = null
        folderStage = null
        folderRoom = null
        folderIcon = null
        folderOwnBlur = null
        folderBuilt = null
        folderCells.clear()
        folderRows.clear()
        folderColumnCount = 0
        folderNameRow = null
        folderCountView = null
    }

    fun tick(prefs: LauncherPrefs) {
        when (kind) {
            PreviewKind.ICON_ROW, PreviewKind.ICONS -> {
                // Nebula: the size the desktop draws, its cell's fit taken in.
                sizeIcons(prefs.icons.iconScale * desktopDrawnFit(prefs))
                styleIconLabels(prefs)
                tickIconMarks(prefs)
                popupMenu?.room = com.jwlei.nebula.ui.PopupRoom.of(prefs)
                // Nebula: its shadow follows the bars too, as built (bindIcons).
                popupMenu?.shadow = com.jwlei.nebula.ui.theme.SurfaceShadows.of(prefs, SurfaceId.POPUP)
            }
            PreviewKind.HOME, PreviewKind.WIDGETS -> tickHome(prefs)
            PreviewKind.DOCK -> tickDock(prefs)
            PreviewKind.FOLDER -> tickFolder(prefs)
            PreviewKind.DRAWER -> tickDrawer(prefs)
            // Nebula: built whole by bind (SearchPreview); its page's sliders
            // are what is behind it.
            PreviewKind.SEARCH -> tickDim(prefs)
            PreviewKind.SEARCH_BAR -> if (barStage == BarStage.DOCK) tickDock(prefs) else tickSearchBar(prefs)
            PreviewKind.INDEX -> {
                tickSheet(prefs, SurfaceId.INDEX)
                // Its tiles are made anew, and their blurs with them.
                blurs.removeAll { (_, surface) -> surface == SurfaceId.INDEX_TILE }
                indexPage.follow(prefs)
                indexChips?.show(indexPage.showsApps)
                indexPreview?.show(prefs)
            }
            PreviewKind.LIST, PreviewKind.THEME, PreviewKind.SETTINGS, PreviewKind.FEED, PreviewKind.EDIT -> {
                listPreview?.show(prefs)
                themeSamples?.tick(prefs)
                settingsWindow?.refresh()
                feedPreview?.show(prefs)
                editPreview?.show(prefs)
            }
            null -> Unit
        }
        tickDim(prefs)
        tickBlurs(prefs)
    }

    private fun tickSearchBar(prefs: LauncherPrefs) {
        val bar = searchBar ?: return
        val config = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        // None leaves the strip empty, as the drawer's Hidden does.
        val none = com.jwlei.nebula.ui.SearchBarPlacement.fromName(config.placement) ==
            com.jwlei.nebula.ui.SearchBarPlacement.NONE
        val height = com.jwlei.nebula.ui.SearchBarHeight.of(context, config)
        bar.visibility = if (none || barStage == BarStage.NOWHERE) INVISIBLE else VISIBLE
        searchBarSurface?.let {
            bar.apply(config, it, com.jwlei.nebula.ui.theme.SurfaceShadows.of(prefs, SurfaceId.SEARCH_BAR), height)
        }
        barSide = homeBarSide(prefs)
        sideBar()
        val room = bar.layoutParams as? LayoutParams ?: return
        room.height = dp(height)
        room.topMargin = dp(BarStage.aloneMarginDp(height))
        room.bottomMargin = room.topMargin
        if (barStage == BarStage.STATUS_BAR) {
            statusBand?.show(prefs)
            // Nebula: what its gap and height leave of the largest is under
            // it, so the card keeps its height as a slider moves.
            val gap = com.jwlei.nebula.ui.SearchBarGap.top(config)
            room.topMargin = dp(BarStage.topMarginDp(gap))
            room.bottomMargin = dp(BarStage.footMarginDp(gap, height))
        }
        bar.layoutParams = room
    }

    // Nebula: the stretch of the screen a spacing bar sets, marked over the
    // picture while the bar moves (MeasureMark).
    // The Home strip has only the room at its row's sides: for a stretch at
    // the top or the foot of the home screen it shows that end in its place
    // for as long as the mark does (endStage).
    // prefs: what the preview shows now, the bar's value in them.
    private var measureMark: MeasureMark? = null
    private var measurePrefs: LauncherPrefs? = null
        set(value) {
            field = value
            seenEdges = value?.let { SeenEdges.of(context, it) }
        }

    // What of them has an edge to see, worked out once a step.
    private var seenEdges: SeenEdges? = null

    // Nebula: where the stretch is in this picture as prefs has it, for the
    // whole screen, which marks it itself (ScreenSample).
    internal fun bandsOf(measure: Measure, prefs: LauncherPrefs): List<Band> {
        measurePrefs = prefs
        return measureInPicture(measure).orEmpty()
    }

    fun measuring(measure: Measure, prefs: LauncherPrefs) {
        measurePrefs = prefs
        (measureMark ?: MeasureMark(this, ::fadeEnd).also { measureMark = it }).show(measure)
        stageEnd(measure, prefs)
        placeMeasure()
    }

    // The bar is let go: the mark stays a moment and fades, at once with
    // animations off.
    fun measured(prefs: LauncherPrefs) {
        measureMark?.fade(com.jwlei.nebula.ui.Animations.duration(prefs, com.jwlei.nebula.ui.Motion.MEDIUM_MS))
    }

    // On this preview's own picture where that has the stretch, else on the
    // end of the home screen shown over it. Nothing where neither has it.
    private fun placeMeasure() {
        val mark = measureMark
        val measure = mark?.measure
        val prefs = measurePrefs
        if (mark == null || measure == null || prefs == null) return
        val lit = measureInPicture(measure) ?: endStage?.let { endBand(measure, it, prefs) }?.let(::listOf)
        mark.place(lit.orEmpty())
    }

    // The Home strip has the room at its row's sides, at the strip's scale of
    // the screen (fitHomeIcons); the search bar's page the bar's distance
    // from the status bar; a page with the dock what is by the dock.
    private fun measureInPicture(measure: Measure): List<Band>? {
        barBands(measure)?.let { return it }
        val sides = kind == PreviewKind.HOME && measure == Measure.GRID_SIDES
        val barTop = barByEdge && barStage == BarStage.STATUS_BAR && measure == Measure.BAR_TOP
        val strip = homeRow?.parent as? View
        val band = statusBand
        val bar = searchBar
        return when {
            sides && strip != null -> BandPlace.sides(
                strip.left.toFloat(), strip.right.toFloat(), (homeRow?.paddingLeft ?: 0).toFloat(),
                strip.top.toFloat(), strip.bottom.toFloat()
            )
            barTop && band != null && bar != null && bar.isVisible ->
                listOf(
                    BandPlace.across(0f, width.toFloat(), band.bottom.toFloat(), bar.top.toFloat())
                        .copy(near = seenEdges?.status != true, far = seenEdges?.bar != true)
                )
            // No grid stands over the dock of a page of its own.
            measure != Measure.GRID_BOTTOM -> footBand(measure, this)?.let(::listOf)
            else -> null
        }
    }

    // A page's own bar, and the drawer's spacing (BarBands).
    private fun barBands(measure: Measure): List<Band>? = when (measure) {
        Measure.BAR_WIDTH, Measure.BAR_HEIGHT ->
            pageBar(measure)?.let { BarBands.bar(measure, it, seen = pageBarSeen()) }
        Measure.DRAWER_BAR -> drawerField?.takeIf { it.isShown && it.width > 0 }?.let { field ->
            BarBands.drawerBar(
                drawnBand(field.parent as View), drawnBand(field), atTop = drawerSearchOnTop, seen = pageBarSeen()
            )
        }
        Measure.DRAWER_DOCK -> drawerDock?.panel?.takeIf { it.isShown && it.width > 0 }?.let { panel ->
            val gap = (panel.layoutParams as? MarginLayoutParams)?.bottomMargin ?: 0
            BarBands.underDock(drawnBand(panel), gap * drawnScale(panel))
        }
        Measure.DRAWER_SIDES, Measure.DRAWER_TOP, Measure.DRAWER_BOTTOM, Measure.DRAWER_TABS ->
            measurePrefs?.let(::drawerAround)?.let { BarBands.drawer(measure, it) }
        else -> null
    }

    // The bar whose page this is, as it is seen: without a background a dock is
    // its icons' room, and behind the navigation bar it ends over that bar. The
    // drawer's search bar is as wide as its row, the buttons beside it too.
    private fun pageBar(measure: Measure): Band? {
        val drawer = kind == PreviewKind.DRAWER
        val field = drawerField?.takeIf { drawerPage.about == DrawerPart.SEARCH }
        val row = field?.parent as? View
        val dock = drawerDock?.panel
        val bar = dockBar
        return when {
            drawer && field != null && row != null && measure == Measure.BAR_WIDTH -> drawnBand(row, padded = true)
            drawer && field != null -> drawnBand(field)
            drawer && dock != null -> drawnBand(dock, padded = dock.background == null, ends = false)
            kind == PreviewKind.DOCK && bar != null ->
                drawnBand(bar, padded = bar.background == null, ends = false, foot = dockNavFoot)
            kind == PreviewKind.SEARCH_BAR -> searchBar?.takeIf { it.isVisible }?.let { drawnBand(it) }
            else -> null
        }
    }

    // Whether that bar has edges of its own to see (SeenEdges).
    private fun pageBarSeen(): Boolean {
        val prefs = measurePrefs ?: return false
        val bar = when {
            kind == PreviewKind.DOCK -> SurfaceId.DOCK
            kind == PreviewKind.SEARCH_BAR -> SurfaceId.SEARCH_BAR
            drawerField != null && drawerPage.about == DrawerPart.SEARCH -> SurfaceId.DRAWER_SEARCH_BAR
            else -> SurfaceId.DRAWER_DOCK
        }
        val bare = bar == SurfaceId.DRAWER_DOCK && drawerDock?.panel?.background == null
        return !bare && SeenEdges.shows(context, prefs, bar)
    }

    // Where a view is drawn here. padded: without its padding, at its sides,
    // and at its ends too with ends. foot: what of its lower end is left out.
    private fun drawnBand(view: View, padded: Boolean = false, ends: Boolean = padded, foot: Int = 0): Band {
        val sides = if (padded) view.paddingLeft to view.paddingRight else 0 to 0
        val over = if (ends) view.paddingTop else 0
        val under = foot + if (ends) view.paddingBottom else 0
        val upper = drawnAt(view, sides.first.toFloat(), over.toFloat())
        val lower = drawnAt(view, (view.width - sides.second).toFloat(), (view.height - under).toFloat())
        return Band(upper.x, upper.y, lower.x, lower.y)
    }

    private fun drawerAround(prefs: LauncherPrefs): BarBands.Drawer? {
        val items = drawerItems?.takeIf { it.width > 0 } ?: return null
        val apps = drawnBand(items, padded = true).let { rows ->
            drawerFoot?.let { rows.copy(bottom = drawnBand(it).bottom) } ?: rows
        }
        val tabs = drawerTabsView?.takeIf { it.isShown && it.height > 0 }?.let { drawnBand(it) }
        val scale = drawnScale(items)
        return BarBands.Drawer(
            apps = apps,
            tabs = tabs,
            tabsBelow = drawerTabsBelow,
            room = com.jwlei.nebula.ui.DrawerAppsRoom.of(prefs, tabs != null).let {
                BarBands.Room(
                    side = dp(prefs.drawer.drawerPaddingH) * scale, over = dp(it.over) * scale,
                    under = dp(it.under) * scale, outside = dp(it.tabs) * scale
                )
            }
        )
    }

    private fun endStretch(measure: Measure, frame: EndFrame, prefs: LauncherPrefs): Stretch? =
        if (frame.end == HomeEnd.FOOT) {
            frame.picture.footNow()?.let { MeasureBands.atFoot(measure, it) }
        } else {
            MeasureBands.atHead(measure, frame.picture.headNow(prefs))
        }

    private fun endBand(measure: Measure, frame: EndFrame, prefs: LauncherPrefs): Band? =
        if (frame.end == HomeEnd.FOOT) footBand(measure, frame.picture) else headBand(measure, frame.picture, prefs)

    // A stretch at the foot of a picture that placeDock laid out, from the
    // numbers it laid it out with: of is this preview or the end over it.
    // They are heights over the screen's bottom, which the dock's column
    // ends on.
    private fun footBand(measure: Measure, of: SettingsPreviewView): Band? {
        val column = of.dockColumn
        val foot = of.footNow()
        val stretch = foot?.let { MeasureBands.atFoot(measure, it) }
        if (column == null || stretch == null) return null
        val borders = seenEdges?.let { it.atFoot(foot) }.orEmpty()
        val upper = drawnAt(column, 0f, (column.height - stretch.to).toFloat())
        val lower = drawnAt(column, column.width.toFloat(), (column.height - stretch.from).toFloat())
        return Band(
            upper.x, upper.y, lower.x, lower.y,
            near = !SeenEdges.isOn(stretch.to, borders), far = !SeenEdges.isOn(stretch.from, borders)
        )
    }

    // And one at the top of the end over this preview (placeHead).
    private fun headBand(measure: Measure, of: SettingsPreviewView, prefs: LauncherPrefs): Band? =
        MeasureBands.atHead(measure, of.headNow(prefs))?.let { stretch ->
            val borders = seenEdges?.let { it.atHead(of.headNow(prefs)) }.orEmpty()
            val upper = drawnAt(of, 0f, stretch.from.toFloat())
            val lower = drawnAt(of, of.width.toFloat(), stretch.to.toFloat())
            Band(
                upper.x, upper.y, lower.x, lower.y,
                near = !SeenEdges.isOn(stretch.from, borders), far = !SeenEdges.isOn(stretch.to, borders)
            )
        }

    // Nebula: the end of the home screen the Home strip shows in its place
    // for a measure there: a preview of its own, drawn by what draws the
    // dock's and the search bar's pages (showEnd), fitted into the strip's
    // size so the card keeps its height (EndFrame).
    private var endStage: EndFrame? = null

    // Made for the end that has measure, or moved on to prefs.
    private fun stageEnd(measure: Measure, prefs: LauncherPrefs) {
        val wanted = HomeEnd.of(measure).takeIf { kind == PreviewKind.HOME }
        val viewModel = bound?.second
        if (wanted == null || viewModel == null) return unstageEnd()
        val staged = endStage?.takeIf { it.end == wanted }
        if (staged != null) {
            staged.picture.tickEnd(prefs)
        } else {
            unstageEnd()
            val frame = EndFrame(context, wanted, SettingsPreviewView(context))
            endStage = frame
            reachCardEdge(true)
            addView(frame, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            frame.picture.showEnd(wanted, prefs, viewModel, strip = this)
        }
        endStage?.let { it.hold(endStretch(measure, it, prefs)?.length ?: 0, it.picture.endCut) }
        fadeEnd(1f)
    }

    // A bind takes every view out and builds the strip anew: the end goes
    // back over it.
    private fun restageEnd() {
        val frame = endStage ?: return
        if (kind != PreviewKind.HOME) return unstageEnd()
        if (frame.parent == null) addView(frame, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        fadeEnd(frame.alpha)
    }

    // shown: how much of the mark shows, 0 to 1. The end shows as much, the
    // strip under it the rest, and with the mark gone the strip is back.
    private fun fadeEnd(shown: Float) {
        val frame = endStage ?: return
        if (shown <= 0f) return unstageEnd()
        frame.alpha = shown
        children.forEach { if (it !== frame) it.alpha = 1f - shown }
    }

    private fun unstageEnd() {
        val frame = endStage ?: return
        endStage = null
        reachCardEdge(false)
        removeView(frame)
        children.forEach { it.alpha = 1f }
    }

    // Whether what is shown may run into the card's padding, up to its edge.
    private fun reachCardEdge(reaches: Boolean) {
        val card = pane ?: return
        clipChildren = !reaches
        card.clipChildren = !reaches
    }

    // Nebula: this preview as an end of the home screen, for a strip to show
    // (endStage): null for a preview of a kind. The foot is the Dock page's
    // picture with the home screen's own dock switch and navigation bar,
    // the top the search bar page's under the status bar, and each has the
    // grid's row at that end (endRow), as far from the rest as the home
    // screen keeps it.
    private var end: HomeEnd? = null

    // The preview it lies over, whose card stands for the screen here too.
    private var strip: SettingsPreviewView? = null
    private var endRow: View? = null

    // How much of that row may be past the card's edge: half its icons.
    private var endCut = 0

    // The layout's numbers the foot was last placed with, at a dock so tall.
    private var footSpec: ((Int) -> com.jwlei.nebula.ui.BottomChrome.Spec)? = null

    // strip's random apps are its own too, on a home page with none.
    internal fun showEnd(
        end: HomeEnd,
        prefs: LauncherPrefs,
        viewModel: LauncherViewModel,
        strip: SettingsPreviewView
    ) {
        this.end = end
        this.strip = strip
        kind = if (end == HomeEnd.FOOT) PreviewKind.DOCK else PreviewKind.SEARCH_BAR
        bound = prefs to viewModel
        removeAllViews()
        forget()
        homeSeed = strip.homeSeed
        val row = endRow(prefs, viewModel).also { endRow = it }
        if (end == HomeEnd.FOOT) {
            buildDock(prefs, viewModel)
            dockColumn?.addView(row, 0, matchWidth())
        } else {
            buildHead(prefs, viewModel)
            addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP))
        }
        (parent as? EndFrame)?.background = endGround(end, prefs)
        tickEnd(prefs)
    }

    // The home screen's wallpaper as that end has it, over the whole card and
    // under what stands there, whose blurs are of the same part of it.
    private fun endGround(end: HomeEnd, prefs: LauncherPrefs): Drawable {
        val map = if (end == HomeEnd.FOOT) StageMap.BOTTOM else StageMap.TOP
        val ground = com.jwlei.nebula.ui.backdrop.BackdropDrawable(SurfaceId.HOME, clearToo = true, unblurred = true)
        ground.setColor(Styles.resolve(context, prefs).of(SurfaceId.HOME).surface)
        blurs += ground to SurfaceId.HOME
        stageMap = map
        blurs.forEach { (drawable, _) ->
            drawable.stage = screen
            drawable.stageMap = map
        }
        return ground
    }

    internal fun tickEnd(prefs: LauncherPrefs) {
        tick(prefs)
        if (end == HomeEnd.HEAD) placeHead(prefs)
    }

    // The home page's icons nearest this end in a row, at the size the home
    // screen draws them and its room at the sides. Without their labels: the
    // row is there for where the grid ends.
    private fun endRow(prefs: LauncherPrefs, viewModel: LauncherViewModel): View {
        val row = newRow()
        val box = (dp(ICON_BASE_DP) * prefs.icons.iconScale * desktopDrawnFit(prefs)).toInt()
        endCut = box / 2
        homeRowSamples(viewModel, homeColumns(prefs), last = end == HomeEnd.FOOT).forEach { sample ->
            val icon = ImageView(context).apply { setImageDrawable(sample?.second) }
            row.addView(icon, LinearLayout.LayoutParams(0, box, 1f))
        }
        val side = dp(prefs.home.desktopPaddingH)
        row.setPadding(side, 0, side, 0)
        return row
    }

    // The top of the home screen: the status bar, and under it the search
    // bar where the home screen has it there (buildSearchBar).
    private fun buildHead(prefs: LauncherPrefs, viewModel: LauncherViewModel) {
        if (com.jwlei.nebula.ui.HomeEnds.barAtTop(prefs)) return buildSearchBar(prefs, viewModel)
        statusBand = StatusBand(context).also {
            addView(it, LayoutParams(LayoutParams.MATCH_PARENT, dp(StatusBand.HEIGHT_DP), Gravity.TOP))
        }
    }

    private fun headNow(prefs: LauncherPrefs): com.jwlei.nebula.ui.HomeEnds.Head {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        return com.jwlei.nebula.ui.HomeEnds.head(
            prefs, resources.displayMetrics.density, dp(StatusBand.HEIGHT_DP),
            com.jwlei.nebula.ui.SearchBarHeight.of(context, bar)
        )
    }

    // The bar and the grid's first row where the home screen's layout has
    // them under the status bar, with none of the room the bar's own page
    // keeps under it.
    private fun placeHead(prefs: LauncherPrefs) {
        val head = headNow(prefs)
        statusBand?.show(prefs)
        searchBar?.let { bar ->
            val room = bar.layoutParams as? LayoutParams ?: return@let
            room.topMargin = head.bar?.first ?: room.topMargin
            room.bottomMargin = 0
            bar.layoutParams = room
        }
        endRow?.let { row ->
            val room = row.layoutParams as? LayoutParams ?: return@let
            room.topMargin = head.grid
            row.layoutParams = room
        }
    }

    // The foot as it is laid out now, the dock as tall as it stands.
    private fun footNow(): MeasureBands.Foot? {
        val dockTall = dockBar?.takeIf { it.visibility != GONE }?.height ?: 0
        return footSpec?.invoke(dockTall)?.let { MeasureBands.foot(it, com.jwlei.nebula.ui.BottomChrome.layout(it)) }
    }

    // At an end the foot is the home screen's whole one: no dock where that
    // is off, a bar alone at the bottom, nothing over the two but the grid's
    // last row, and that as far over them as the layout has it (under them
    // where the grid runs behind the dock).
    private fun placeFoot(bar: View, slot: com.jwlei.nebula.ui.BottomChrome.BarSlot?) {
        val foot = footNow() ?: return
        bar.visibility = if (foot.dock != null) VISIBLE else GONE
        (bar.layoutParams as? MarginLayoutParams)?.topMargin = 0
        searchBar?.let { search ->
            val room = search.layoutParams as? MarginLayoutParams ?: return@let
            room.topMargin = 0
            if (slot == com.jwlei.nebula.ui.BottomChrome.BarSlot.BOTTOM) {
                search.visibility = VISIBLE
                room.bottomMargin = foot.bar?.from ?: 0
            }
            search.layoutParams = room
        }
        endRow?.let { row ->
            val room = row.layoutParams as? MarginLayoutParams ?: return@let
            room.bottomMargin = foot.grid - maxOf(foot.dock?.to ?: 0, foot.bar?.to ?: 0)
            row.layoutParams = room
        }
        bar.requestLayout()
    }

    // The mark follows the picture as a tick lays it out anew. An end over
    // the strip covers the card, its picture where the strip is.
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        endStage?.let { frame ->
            val card = pane ?: this
            val x = if (card === this) 0 else left
            val y = if (card === this) 0 else top
            frame.strip.set(x, y, x + right - left, y + bottom - top)
            frame.layout(-x, -y, card.width - x, card.height - y)
        }
        placeMeasure()
    }

    override fun dispatchDraw(canvas: android.graphics.Canvas) {
        super.dispatchDraw(canvas)
        measureMark?.draw(canvas)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        measureMark?.drop()
    }

    // The Home strip, or the Widgets page's grid, on the home screen's
    // background, its opacity following the slider.
    private fun tickHome(prefs: LauncherPrefs) {
        com.jwlei.nebula.ui.theme.SurfaceShapes.setColor(
            wallpaper, Styles.resolve(context, prefs).of(SurfaceId.HOME).surface
        )
        widgetPage?.let {
            it.show(prefs)
            return
        }
        val grid = widgetGrid
        if (grid != null) {
            grid.show(prefs)
            return
        }
        statusBand?.show(prefs)
        styleLabels(prefs, visible = prefs.labels.showLabels, onWallpaper = true)
        fitHomeIcons(prefs)
    }

    // Nebula: background as a surface that draws the blurred wallpaper
    // under its colour, its strength following tick().
    // pointed: one that can carry an arrow outside its bounds (a folder's
    // card with Show arrow, PointedDrawable).
    private fun blurred(background: Drawable, surface: SurfaceId, pointed: Boolean = false): Drawable {
        val plain = background as? GradientDrawable ?: return background
        val drawable = if (pointed) {
            com.jwlei.nebula.ui.backdrop.PointedDrawable.from(plain, surface)
        } else {
            com.jwlei.nebula.ui.backdrop.BackdropDrawable.from(plain, surface)
        }
        return drawable.also { blurs += it to surface }
    }

    private fun tickBlurs(prefs: LauncherPrefs) {
        blurs.forEach { (drawable, surface) ->
            drawable.strength = com.jwlei.nebula.ui.backdrop.BackdropStrength.picture(prefs, surface)
        }
        stageMap?.let { listPreview?.standOn(screen, it) }
        (searchBar?.background as? com.jwlei.nebula.ui.backdrop.BackdropDrawable)?.let { bar ->
            bar.strength = com.jwlei.nebula.ui.backdrop.BackdropStrength.of(prefs, SurfaceId.SEARCH_BAR)
            // The bar may have taken a new background this tick.
            stageMap?.let {
                bar.stage = screen
                bar.stageMap = it
            }
        }
    }

    // The prefs the Home strip was last fitted for, refitted once the strip
    // has its width.
    private var homePrefs: LauncherPrefs? = null

    // Nebula: its page was left.
    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible) return
        folderPlace.leave()
        folderLead.leave()
        folderRoom?.lead = folderLead.now
        dockRowsChange.follow(null)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val prefs = homePrefs ?: return
        if (kind != PreviewKind.HOME || w == oldw) return
        // Not mid-layout: the fit resizes the icons.
        post {
            styleLabels(prefs, visible = prefs.labels.showLabels, onWallpaper = true)
            fitHomeIcons(prefs)
        }
    }

    // The desktop shrinks an icon that needs more room than its cell into
    // it (WorkspaceCanvas.IconFit): icon and label by the same scale, the
    // label on one line. The strip does the same against the desktop's cell
    // (IconFitRoom), so it shows the size the home screen will draw rather
    // than big icons running into each other. Before the home screen has
    // been laid out, the cell is the display's width shared by the columns.
    private fun fitHomeIcons(prefs: LauncherPrefs) {
        homePrefs = prefs
        val box = (dp(ICON_BASE_DP) * prefs.icons.iconScale).toInt()
        val padH = dp(prefs.home.desktopPaddingH)
        val screen = resources.displayMetrics.widthPixels
        val cell = homeCell(prefs)
        // The desktop's side padding, at the strip's scale of the screen.
        val strip = width - paddingLeft - paddingRight
        val inset = if (strip > 0) (padH.toLong() * strip / screen).toInt() else 0
        homeRow?.let { row -> if (row.paddingLeft != inset) row.setPadding(inset, 0, inset, 0) }
        // The strip's slots, a little narrower than the cells (the card is
        // inset from the screen's edges), hold the icons too, or neighbours
        // touch.
        val slot = (strip - 2 * inset).takeIf { it > 0 }?.let { cellSize(it, homeColumns(prefs)) } ?: cell.first
        val fit = IconFitRoom.desktopFitScale(minOf(cell.first, slot), cell.second, box, dp(HOME_ITEM_PADDING_DP))
        sizeIcons(prefs.icons.iconScale * fit)
        if (fit >= 1f) return
        for (label in labelViews) {
            label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, label.textSize * fit)
            LabelStyler.capLines(label, 1)
        }
    }

    // The desktop's cell, its width and height in px.
    private fun homeCell(prefs: LauncherPrefs): Pair<Int, Int> {
        val padH = dp(prefs.home.desktopPaddingH)
        val density = resources.displayMetrics.density
        val ends = com.jwlei.nebula.ui.pagePaddingVPx(prefs.home.desktopPaddingV, density, false) +
            com.jwlei.nebula.ui.pagePaddingVPx(com.jwlei.nebula.ui.GridRoom.pageBottom(prefs), density, false)
        return IconFitRoom.desktopCell(prefs.home.gridCols, prefs.home.gridRows, padH, ends)
            ?: (cellSize(resources.displayMetrics.widthPixels - 2 * padH, prefs.home.gridCols) to Int.MAX_VALUE)
    }

    // Every preview sizes its icon boxes, as the surfaces it shows do, so a
    // label sits below its icon at any size instead of over a scaled one.
    // That relays the preview out, which is still cheap enough for a tick: a
    // few views.
    private fun sizeIcons(scale: Float) {
        val box = (dp(ICON_BASE_DP) * scale).toInt()
        for (icon in iconViews) icon.box = box
    }

    // The drawer's and the dock's icon size bars tick this view as they move,
    // and a sized box relays the strip out. So those previews keep the
    // height the largest size would take and centre their strip in it, as
    // the Home strip keeps a fixed height: dragging a bar never moves the
    // list under the finger.
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val told = toldRoom(heightMeasureSpec)
        super.onMeasure(widthMeasureSpec, told)
        if (!keepsLargestIconRoom) return
        // The tallest icon sets the strip's height. Slots split the width
        // unevenly by a pixel, so boxes held inside them can differ by one.
        val shown = iconViews.filter { it.isShown }
        val side = shown.maxOfOrNull { it.measuredHeight } ?: return
        // The dock and the drawer are drawn at the screen's width and shrunk
        // into the card, so the room their icons may still take shrinks
        // too; unscaled, a bigger icon made the whole card shorter (#334).
        val shrink = shown.firstOrNull()?.let(::drawnScale) ?: 1f
        // Nebula: half of it, the rest of the card's height left to the icons
        // to grow into, so the card is not as tall as the largest size wants.
        // Never past the page's room, or the whole would be drawn smaller for it.
        val growth = (((dp(ICON_BASE_DP) * MAX_ICON_SCALE).toInt() - side) * shrink * ROOM_SHARE).toInt()
            .coerceAtMost((PreviewRoom.inSpec(told) ?: Int.MAX_VALUE) - measuredHeight)
            .coerceAtLeast(0)
        if (growth > 0) {
            setMeasuredDimension(measuredWidth, resolveSize(measuredHeight + growth, heightMeasureSpec))
        }
    }

    // Nebula: how much taller it would be with more room than it was given,
    // where it fills the room in a way of its own (PreviewPane.whole).
    val cutOff: Int
        get() = widgetGrid?.cutOff ?: widgetPage?.cutOff ?: feedPreview?.cutOff ?: folderRoom?.cutOff
            ?: indexPreview?.let { (it.cutOff * drawnScale(it.view)).toInt() }
            ?: drawerStack?.let { (it.cutOff * drawnScale(it)).toInt() }
            ?: listPreview?.cutOff
            ?: menuFrame?.lacks(menuLeftOut * dp(LEFT_OUT_DP))
            ?: searchFrame?.let { it.squeezed + (searchPreview?.leftOut ?: 0) * dp(LEFT_OUT_DP) }
            ?: dockColumn?.let { (it.cutOff * drawnScale(it)).toInt() } ?: 0

    // Nebula: the height in it of what its card folded to a strip shows; null
    // for its top. The search bar itself where something stands by it. The
    // dock's bottom row, which the first icons are, and the
    // drawer's first apps where no search bar is at its top: a letter or a
    // tab over them had the strip to itself.
    val stripMiddle: Int?
        get() = when {
            barByEdge -> searchBar
            dockColumn != null -> iconViews.firstOrNull()
            drawerStack != null && !drawerSearchOnTop -> listIconViews.firstOrNull() ?: iconViews.firstOrNull()
            else -> null
        }?.let { drawnAt(it, 0f, it.height / 2f).y.toInt() }

    // Nebula: where in it the left and right edges of the phone's screen are,
    // for a preview laid out as wide as that; null for another.
    internal val screenEdges: Pair<Float, Float>?
        get() = dockColumn?.let { drawnAt(it, 0f, 0f).x to drawnAt(it, it.width.toFloat(), 0f).x }

    // Nebula: its card is a strip, or no more. The drawer's letters are then
    // out of the arrow's way, which is in the same corner.
    internal fun onStrip(folded: Boolean) {
        drawerLetters?.visibility = if (folded) INVISIBLE else VISIBLE
        if (folded) {
            onFolded()
        } else if (arrowRoom != 0) {
            arrowRoom = 0
            sideBar()
        }
    }

    // Nebula: on the strip the arrow is level with the search bar of the bar's
    // own page, which ends short of it there. As the strip is laid out, so
    // for the next layout.
    internal fun keepBarOffArrow() {
        val bar = searchBar?.takeIf { kind == PreviewKind.SEARCH_BAR && it.width > 0 } ?: return
        val drawn = drawnAt(bar, bar.width.toFloat(), 0f).x - drawnAt(bar, 0f, 0f).x
        val wanted = BarStage.arrowRoom(dp(BarStage.ARROW_REACH_DP), scaleX * drawn / bar.width)
        // A pixel is rounding, which would lay it out over and over.
        if (kotlin.math.abs(wanted - arrowRoom) <= 1) return
        arrowRoom = wanted
        post(::sideBar)
    }

    // The bar's margins at the sides (BarStage.sides).
    private fun sideBar() {
        // The feed's bar has the feed's own.
        val bar = searchBar?.takeIf { kind != PreviewKind.FEED } ?: return
        val room = bar.layoutParams as? MarginLayoutParams ?: return
        val (left, right) = BarStage.sides(barSide, arrowRoom, layoutDirection == LAYOUT_DIRECTION_RTL)
        room.leftMargin = left
        room.rightMargin = right
        bar.layoutParams = room
    }

    // Nebula: its card folds to a strip, with the dock at its real size.
    private fun onFolded() {
        dockRowsChange.fold()
        dockColumn?.rowsChanged = false
    }

    // Nebula: its card is on its way between its two sizes (PreviewPane).
    var resizing = false
        set(value) {
            field = value
            feedPreview?.resizing = value
            indexPreview?.resizing = value
            dockColumn?.resizing = value
        }

    // Nebula: a finger's tap is its card's, which tells it from a swipe
    // (PreviewPane.onTap). A key's or a screen reader's clicks it here.
    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: android.view.MotionEvent): Boolean = pane == null && super.onTouchEvent(event)

    // Nebula: the height its card has for it (PreviewRoom.inSpec); on its own
    // it has none, though a sheet that scrolls tells its height the same way.
    private fun toldRoom(heightMeasureSpec: Int): Int =
        if (pane == null && MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) 0 else heightMeasureSpec

    // Nebula: the List's room at rest, null where it shows all it has.
    private fun listRoom(): Int? = if (showsAll) null else restRoom

    // How much a view is shrunk on screen by the frames between it and
    // this preview.
    private fun drawnScale(view: View): Float {
        var scale = 1f
        var current: View? = view
        while (current != null && current !== this) {
            scale *= current.scaleY
            current = current.parent as? View
        }
        return scale
    }

    // Nebula: where a point of a view in this preview is drawn in it. Its
    // frames shrink from their top left corner.
    private fun drawnAt(view: View, x: Float, y: Float): android.graphics.PointF {
        val at = android.graphics.PointF(x, y)
        var current: View? = view
        while (current != null && current !== this) {
            at.set(current.left + at.x * current.scaleX, current.top + at.y * current.scaleY)
            current = current.parent as? View
        }
        return at
    }

    // Nebula: on Icons and labels, the default labels it sets.
    private fun styleIconLabels(prefs: LauncherPrefs) {
        val sets = kind == PreviewKind.ICONS
        styleLabels(
            if (sets) com.jwlei.nebula.ui.LabelConfig.defaultsOnHome(prefs) else prefs,
            visible = sets || prefs.labels.showLabels, onWallpaper = true
        )
    }

    // Previews sit on the settings surface, so by default a label's color
    // follows the theme to stay legible; the Home screen's sits on the
    // wallpaper and takes the home screen's own light default. The drawer,
    // folder and dock previews draw their surface, so their labels take its
    // text color, as the real ones do (LabelStyler).
    private fun styleLabels(
        prefs: LauncherPrefs,
        visible: Boolean,
        onWallpaper: Boolean = false,
        context: LabelContext = LabelContext.DESKTOP
    ) {
        // Nebula: with no wallpaper under them, the home's labels follow the plate (PlateLabels).
        val onPicture = onWallpaper && PlateLabels.wallpaperShown(framed)
        val plate = if (onWallpaper && !onPicture && context == LabelContext.DESKTOP) labelPlate(prefs) else null
        for (label in labelViews) {
            label.visibility = if (visible) VISIBLE else GONE
            LabelStyler.apply(label, prefs, onPicture, context)
            plate?.let { label.setTextColor(PlateLabels.on(it, label.currentTextColor)) }
        }
    }

    // Nebula: what a colour sheet's home labels stand on: its page under the
    // tint the preview draws for the wallpaper.
    private fun labelPlate(prefs: LauncherPrefs): Int {
        val tint = (wallpaper as? android.graphics.drawable.GradientDrawable)?.color?.defaultColor ?: 0
        val page = com.jwlei.nebula.ui.settings.StyleStage.sheetPage(getContext(), prefs)
        return com.jwlei.nebula.ui.theme.ContrastRatio.over(tint, page)
    }

    // Nebula: the home screen behind the expanded dock, darkened and blurred
    // as the Dock page's Behind the expanded dock says (DockBehind), with
    // what draws it behind the Folders preview's folder (tickFolderBehind).
    // Only while the preview shows the expanded dock; no blur where the
    // phone has none.
    private fun tickDockBehind(prefs: LauncherPrefs) {
        val behind = dockRowsChange.expanded
        (wallpaper as? com.jwlei.nebula.ui.backdrop.BackdropDrawable)?.apply {
            setColor(
                if (behind) {
                    com.jwlei.nebula.ui.FolderBehind.shade(com.jwlei.nebula.ui.DockBehind.dim(prefs))
                } else {
                    android.graphics.Color.TRANSPARENT
                }
            )
            strength = if (behind && com.jwlei.nebula.ui.HomeBehind.canBlur) {
                FolderBackdrop.strength(com.jwlei.nebula.ui.DockBehind.blur(prefs))
            } else {
                0
            }
        }
    }

    private fun tickDock(prefs: LauncherPrefs) {
        tickSurface(prefs, SurfaceId.DOCK)
        // Nebula: its shadow, as the dock paints it (CastShadow).
        (surfaceBg as? com.jwlei.nebula.ui.backdrop.BackdropDrawable)?.shadow =
            com.jwlei.nebula.ui.backdrop.CastShadow.painted(this, prefs, SurfaceId.DOCK)
        // The radius bar ticks here too, in placeDock (roundDock).
        dockPrefs = prefs
        dockRowsChange.follow(prefs)
        dockColumn?.rowsChanged = dockRowsChange.shown
        tickDockBehind(prefs)
        tickDockSearch(prefs)
        dockBar?.let { bar ->
            placeDock(bar, prefs)
            com.jwlei.nebula.ui.theme.SurfaceBorder.apply(
                bar, Styles.resolve(context, prefs).of(SurfaceId.DOCK).outline, resources.displayMetrics.density
            )
        }
        // Nebula: the folded dock, or the expanded one while its rows are
        // what is being set (DockRowsChange). A rank is counted by the
        // columns alone, so the bottom rows are the first slots.
        val drawn = dockRowsChange.rows(prefs)
        val perPage = com.jwlei.nebula.data.DockRows.perPage(prefs.dock.dockCount, drawn)
        (dockBar as? com.jwlei.nebula.ui.DockGridLayout)?.apply {
            columns = prefs.dock.dockCount.coerceAtLeast(1)
            rows = drawn
            foldRows = com.jwlei.nebula.data.DockRows.shown(prefs)
            rowGap = dp(com.jwlei.nebula.ui.DockRowStack.gapDp(prefs))
        }
        slotViews.forEachIndexed { index, slot ->
            slot.visibility = if (index < perPage) VISIBLE else GONE
        }
        sizeIcons(
            if (prefs.dock.dockMatchDesktop) {
                prefs.icons.iconScale * desktopDrawnFit(prefs)
            } else {
                prefs.dock.dockIconScale
            }
        )
        // The dock's own switch alone, as on the real dock, and its colour:
        // the background's text, else the wallpaper's light default.
        styleLabels(prefs, visible = prefs.dock.dockLabels, onWallpaper = true, context = LabelContext.DOCK)
    }

    // Every surface that follows the desktop size draws the desktop's DRAWN
    // icon, which a cell too small for the icon size has shrunk
    // (LauncherActivity.desktopDrawnIconBoxPx, #383), so those previews
    // shrink by the same scale. 1 before the home screen has been laid out.
    private fun desktopDrawnFit(prefs: LauncherPrefs): Float {
        val cell = IconFitRoom.desktopCell(prefs.home.gridCols, prefs.home.gridRows) ?: return 1f
        return IconFitRoom.desktopFitScale(
            cell.first, cell.second, (dp(ICON_BASE_DP) * prefs.icons.iconScale).toInt(), dp(HOME_ITEM_PADDING_DP)
        )
    }

    // Nebula: the dock's corners as the home screen draws them, the screen's
    // own at its bottom behind the navigation bar (DockShape.radii).
    private fun roundDock(prefs: LauncherPrefs, edges: com.jwlei.nebula.ui.DockShape.Edges) {
        val bg = surfaceBg as? GradientDrawable ?: return
        val radii = com.jwlei.nebula.ui.DockShape.radii(prefs, edges, screenCorners(), dockRadiusPx(prefs, edges))
        // The expanded dock's are the folded one's.
        val folded = (dockBar as? com.jwlei.nebula.ui.DockGridLayout)?.foldedHeight ?: 0
        val r = if (dockRowsChange.expanded) com.jwlei.nebula.ui.DockShape.heldToFolded(radii, folded) else radii
        // GradientDrawable wants each corner twice, [TL, TL, TR, TR, ...].
        bg.cornerRadii = r.flatMap { listOf(it, it) }.toFloatArray()
    }

    private fun dockRadiusPx(prefs: LauncherPrefs, edges: com.jwlei.nebula.ui.DockShape.Edges): Float =
        com.jwlei.nebula.ui.DockPlate.homeRadiusPx(
            prefs, resources.displayMetrics.density,
            com.jwlei.nebula.ui.DockPill.squareBottom(prefs, edges.toBottom)
        )

    // The screen's bottom corners, none until the preview is on screen.
    private fun screenCorners(): com.jwlei.nebula.ui.ScreenCorners =
        com.jwlei.nebula.ui.ScreenCorners.of(rootWindowInsets)

    private fun tickFolder(prefs: LauncherPrefs) {
        val scale = com.jwlei.nebula.ui.FolderLooks.iconScale(prefs)
        folderBuilt?.let { (viewModel, _) ->
            if (folderLaidOutAnew(prefs, viewModel)) return bind(PreviewKind.FOLDER, prefs, viewModel)
        }
        folderRoom?.lead = folderLead.follow(prefs, folder?.look)
        // The cells grow with the icon size as the window's do, and Nebula's
        // folder padding is room around each icon in them (FolderPopup.cellPadPx).
        val padH = com.jwlei.nebula.ui.FolderPopup.cellPadPx(context, prefs.folders.folderPaddingH)
        val padV = com.jwlei.nebula.ui.FolderPopup.cellPadPx(context, prefs.folders.folderPaddingV)
        val spacing = com.jwlei.nebula.ui.FolderSpacing.of(prefs)
        val cardH = dp(spacing.cardPadH)
        folderCard?.setPadding(cardH, dp(spacing.cardPadV), cardH, dp(spacing.cardPadBottom))
        if (folderColumnCount > 0) {
            // Nebula: held inside the screen with the card's padding, as the window's grid is.
            val cell = com.jwlei.nebula.ui.FolderPopup
                .gridWidthPx(context, folderColumnCount, FolderTile.of(prefs), padH, cardH) / folderColumnCount
            val inset = dp(HOME_ITEM_PADDING_DP)
            val tileH = com.jwlei.nebula.ui.FolderPopup.tilePadPx(inset, padH)
            val tileV = com.jwlei.nebula.ui.FolderPopup.tilePadPx(inset, padV)
            folderCells.forEach { view ->
                view.setPadding(tileH, tileV, tileH, tileV)
                if (view.layoutParams.width != cell) {
                    view.layoutParams.width = cell
                    view.requestLayout()
                }
            }
        }
        sizeIcons(scale)
        folderStage?.homeIconPx = folderIconPx(prefs)
        folderIcon?.let { (view, icon) ->
            icon.setAppSize(prefs)
            view.invalidate()
        }
        styleLabels(prefs, visible = prefs.folders.folderLabels, context = LabelContext.FOLDER)
        placeFolderLabels(prefs)
        folderNameRow?.visibility = if (prefs.folders.folderShowName) VISIBLE else GONE
        folderCountView?.visibility = if (prefs.folders.folderShowCount) VISIBLE else GONE
        val glass = com.jwlei.nebula.data.GlassPrefs.folder(prefs)
        folderCard?.elevation = if (prefs.folders.folderShadow && glass == null) {
            dp(FOLDER_ELEVATION_DP).toFloat()
        } else {
            0f
        }
        // Radius rides the style config, so the slider lands here too, as
        // the window reads it (a folder drawn as another surface keeps the
        // stock card's); so do its opacity and border.
        val folder = Styles.resolve(context, prefs).of(SurfaceId.FOLDER)
        val radiusPx = folderCornerPx(folder)
        (folderCardBg as? GradientDrawable)?.cornerRadius = radiusPx
        com.jwlei.nebula.ui.theme.SurfaceShapes.setColor(folderCardBg, folder.surface)
        val card = folderCard
        if (card != null) {
            wearGlass(card, glass, radiusPx)
            folderStage?.let {
                it.cornerPx = radiusPx.toInt()
                it.point()
            }
            com.jwlei.nebula.ui.theme.SurfaceBorder.apply(card, folder.outline, resources.displayMetrics.density)
        } else {
            com.jwlei.nebula.ui.theme.SurfaceBorder.apply(folderCardBg, folder, resources.displayMetrics.density)
        }
        tickFolderBehind(prefs)
    }

    // Nebula: the box the folder's icon has where it is kept: an icon's on the
    // home screen, or in the drawer.
    private fun folderIconPx(prefs: LauncherPrefs): Int {
        val inDrawer = folder?.over == com.jwlei.nebula.ui.FolderOver.DRAWER
        val scale =
            if (inDrawer && !prefs.drawer.drawerMatchDesktop) prefs.drawer.drawerIconScale
            else prefs.icons.iconScale * desktopDrawnFit(prefs)
        return (dp(ICON_BASE_DP) * scale).toInt()
    }

    // The apps' labels on the side of their icons the window has them.
    private fun placeFolderLabels(prefs: LauncherPrefs) {
        val labelAt = com.jwlei.nebula.ui.FolderLabelAt.of(prefs)
        folderCells.forEach(labelAt::dress)
        folderRows.forEach { it.gravity = labelAt.rowGravity }
    }

    // Whether the folder's card must be built again: its columns or rows
    // changed, or its name moved.
    private fun folderLaidOutAnew(prefs: LauncherPrefs, viewModel: LauncherViewModel): Boolean {
        val opening = com.jwlei.nebula.ui.settings.FolderStyleRows.opening(prefs, folder?.look)
        return folderBuilt?.second != folderGrid(prefs, opening, viewModel) || folderNamePlace != namePlaceOf(prefs)
    }

    // Nebula: its columns, and no more rows than its window has room for.
    private fun folderGrid(
        prefs: LauncherPrefs,
        opening: com.jwlei.nebula.data.FolderLook,
        viewModel: LauncherViewModel
    ): FolderSample.Grid = FolderSample.grid(context, prefs, opening, folder?.apps?.size) { columns ->
        val overDock = folder?.over != com.jwlei.nebula.ui.FolderOver.DRAWER
        val shown = FolderRowsFit.Folder(prefs, opening, folderLongestLabel, overDock)
        folderFit.of(shown, columns, viewModel.appCatalog())
    }

    // The name's place, as the window has it (FolderPopup.show).
    private fun namePlaceOf(prefs: LauncherPrefs) = com.jwlei.nebula.ui.FolderNamePlace.of(
        folderOpening, com.jwlei.nebula.data.DrawerExtras.of(prefs).folderLargeTitle, prefs.folders.folderShowName
    )

    // The card's corners: the style's, or none for an immersive card, which
    // is the screen, square to its edges.
    private fun folderCornerPx(folder: com.jwlei.nebula.ui.theme.ResolvedSurface): Float =
        if (folderOpening.fillsScreen) 0f else FolderBackdrop.cornerDp(folder) * resources.displayMetrics.density

    // Nebula: what lies behind the open folder, as FolderBehind draws it:
    // the wallpaper darkened and blurred by the Folders page's settings, for
    // the way it opens; and a folder's own card blur, on its page. The
    // Folders page's folder is one on the home screen, until one of the
    // drawer's bars moves (PreviewFolderPlace).
    private fun tickFolderBehind(prefs: LauncherPrefs) {
        val over = folder?.over ?: folderPlace.follow(prefs)
        (wallpaper as? com.jwlei.nebula.ui.backdrop.BackdropDrawable)?.apply {
            setColor(FolderBackdrop.shade(prefs, folderOpening.mode(prefs.folders.folderMode), over))
            strength = FolderBackdrop.blur(context, prefs, over)
        }
        val own = folderOwnBlur ?: return
        own.strength = folder?.blur
        own.stage = screen
        own.stageMap = StageMap.CENTER
    }

    // The folder card's glass in place of its colour and blur, as the window
    // wears it; off, the card's own (blurred) background comes back.
    private fun wearGlass(card: View, glass: com.jwlei.nebula.data.PaneGlass?, radiusPx: Float) {
        val current = card.background as? com.jwlei.nebula.ui.GlassPillDrawable
        when {
            glass == null -> if (card.background !== folderCardBg) card.background = folderCardBg
            current?.pane != glass || current.radius != radiusPx ->
                card.background = com.jwlei.nebula.ui.GlassPillDrawable(
                    glass, radiusPx,
                    edgePx = com.jwlei.nebula.ui.FolderPopup.GLASS_EDGE_DP * resources.displayMetrics.density
                )
        }
    }

    // Nebula: the surface's colour again (the drawer's, Search by index's, the
    // dock's), as the screen itself has it: from Styles, so a surface that
    // follows its kind's style, the mode showing (light or dark), Material
    // You and a wallpaper gradient all show as they will.
    private fun tickSurface(prefs: LauncherPrefs, surface: SurfaceId) {
        val resolved = Styles.resolve(context, prefs).of(surface)
        com.jwlei.nebula.ui.theme.SurfaceGradients.fill(
            surfaceBg as? GradientDrawable, surface, resolved.surface
        )
    }

    // Nebula: the drawer's or Search by index's sheet, edge to edge, its
    // colour and border as the sheet has them (SheetPaint).
    private fun tickSheet(prefs: LauncherPrefs, surface: SurfaceId) {
        com.jwlei.nebula.ui.theme.SheetPaint.paint(this, Styles.resolve(context, prefs).of(surface), surface)
    }

    private fun tickDrawer(prefs: LauncherPrefs) {
        tickSheet(prefs, SurfaceId.DRAWER)
        drawerPage.follow(prefs)
        drawerStack?.let {
            it.needed = drawerPage.needed(prefs)
            holdDrawerField(it, prefs)
            it.place = { applyDrawerPadding(prefs) }
            it.requestLayout()
        }
        val scale = if (prefs.drawer.drawerMatchDesktop) {
            prefs.icons.iconScale * desktopDrawnFit(prefs)
        } else {
            prefs.drawer.drawerIconScale
        }
        sizeIcons(scale)
        val listBox = (dp(DRAWER_LIST_ICON_DP) * scale).toInt()
        for (icon in listIconViews) icon.box = listBox
        // The list always names its rows; the switch is the grid's.
        val list = prefs.drawer.drawerStyle == com.jwlei.nebula.ui.DrawerStyle.VERTICAL_LIST
        styleLabels(prefs, visible = list || prefs.drawer.drawerLabels, context = LabelContext.DRAWER)
        applyDrawerPadding(prefs)
        styleDrawerField(prefs)
        drawerDock?.let { dock ->
            dock.tick(prefs)
            // Nebula: from the list's row icon in the list style, as the dock
            // sizes its cells (DrawerController.frequentRowSizes).
            val base = if (list) listBox else (dp(ICON_BASE_DP) * scale).toInt()
            val dockBox = (base * dock.iconScale(prefs)).toInt()
            for (icon in drawerDockIcons) icon.box = dockBox
        }
        drawerLetters?.look = letterLook(prefs)
        drawerHeadings?.tick(prefs)
        drawerList?.tick(scale, drawerListPrefs(prefs))
    }

    // A few icons as the home screen draws them, one badged and one with a
    // swipe mark. With menu, as far apart as there, beside the long-press menu
    // with its notification, an app shortcut and its rows, all of it shrunk as
    // one to fit; without, a row of them across the card (IconSamples). Every
    // setting on the page shows.
    private fun buildIconRow(prefs: LauncherPrefs, viewModel: LauncherViewModel, menu: Boolean) {
        if (!menu) {
            val samples = sampleApps(viewModel, IconSamples.COUNT, pickSamples(viewModel))
            addView(markedIcons(viewModel, samples), stripParams())
            return
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
        }
        val apps = sampleApps(viewModel, ICON_ROW_APPS + 1)
        val icons = markedIcons(viewModel, apps.take(ICON_ROW_APPS))
        val wrap = LinearLayout.LayoutParams.WRAP_CONTENT
        row.addView(icons, LinearLayout.LayoutParams(ICON_ROW_APPS * homeCell(prefs).first, wrap))
        row.addView(popupPreview(prefs, apps), LinearLayout.LayoutParams(wrap, wrap))
        // As tall at rest however few rows there are, so it stays put.
        val frame = FitWidthFrame(context, keepsHeight = false, fitsRoom = true, fillsRoom = !showsAll)
        frame.addView(row, LayoutParams(wrap, wrap))
        menuFrame = frame
        addView(frame, stripParams().apply {
            // Under the pill.
            if (menuSpeed.offersNormal) topMargin += dp(MENU_SPEED_ROOM_DP)
        })
        SpeedPill.addTo(this, menuSpeed)
    }

    // Nebula: the Icons and labels page's apps, one with an old-style icon
    // and one that Themed icons changes among them once found (SampleKinds).
    private fun pickSamples(viewModel: LauncherViewModel): List<LaunchableApp> {
        val apps = viewModel.visibleApps()
        sampleKinds.find(viewModel, apps) {
            if (kind == PreviewKind.ICONS && isAttachedToWindow) {
                bind(PreviewKind.ICONS, viewModel.state.value.prefs, viewModel)
            }
        }
        return IconSamples.arrange(apps, sampleKinds.oldStyle, sampleKinds.themed) { it.label }
    }

    private fun markedIcons(viewModel: LauncherViewModel, apps: List<Pair<LaunchableApp, Drawable>>): LinearLayout {
        val icons = newRow()
        apps.forEachIndexed { index, (app, icon) ->
            // Two label lines, as item_icon.xml has them (LabelStyler).
            icons.addView(iconColumn(icon, app.label, labelLines = 2), slotParams())
            val image = iconViews.last()
            when (index) {
                IconSamples.BADGED -> {
                    badgeIcon = image
                    badgeRaw = icon
                    badgeLetter = app.label.take(1).toString()
                    badgeIconColor = dominantColor(viewModel, app)
                }
                IconSamples.MARKED -> swipeIcon = image
            }
        }
        return icons
    }

    // Nebula: the menu's rows, or those it has while locked (PreviewMenuHint).
    private fun menuRows(prefs: LauncherPrefs): PreviewMenuRows.Shown {
        val rows = PreviewMenuRows.of(
            prefs.menu.popupItemsHome,
            notifications = com.jwlei.nebula.ui.PopupExtraRow.NOTIFICATIONS in
                com.jwlei.nebula.ui.PopupMenus.of(prefs).home
        )
        if (!menuHint.locked) return rows
        return PreviewMenuRows.locked(rows, prefs.menu.lockedLook == com.jwlei.nebula.ui.LockedLook.HIDDEN)
    }

    // Nebula: the ones it marks.
    private fun lockedRows(): Set<PreviewMenuRows.Row> = if (menuHint.locked) PreviewMenuRows.blocked else emptySet()

    // The long-press menu as the popup settings build it, with the rows a
    // home app's menu has (PreviewMenuRows); inert.
    private fun popupPreview(prefs: LauncherPrefs, apps: List<Pair<LaunchableApp, Drawable>>): View {
        val menu = com.jwlei.nebula.ui.NebulaPopupMenu(
            context, Styles.resolve(context, prefs).of(SurfaceId.POPUP), speed = 0f,
            cardBackground = prefs.menu.popupCardBg, style = prefs.menu.popupStyle,
            groupShortcuts = prefs.menu.popupGroupShortcuts
        )
        // Its blur follows its colour sheet and stands on the stage, as
        // the other surfaces' do (tickBlurs, stageBackdrop).
        menu.previewBlurs = { blurs += it to SurfaceId.POPUP }
        menu.actionIcons = prefs.menu.popupActionIcons
        menu.room = com.jwlei.nebula.ui.PopupRoom.of(prefs)
        menu.shadow = com.jwlei.nebula.ui.theme.SurfaceShadows.of(prefs, SurfaceId.POPUP)
        menu.arrow = com.jwlei.nebula.data.DrawerExtras.of(prefs).menuArrow
        menu.zone = com.jwlei.nebula.ui.MenuZone.of(prefs)
        menu.zoneDivider = com.jwlei.nebula.data.DrawerExtras.of(prefs).menuContextDivider
        menu.hint = com.jwlei.nebula.ui.MenuHintLook.of(prefs)
        menu.entrance.look = com.jwlei.nebula.ui.MenuAnimation.of(prefs)
        popupMenu = menu
        menu.lockedLook = prefs.menu.lockedLook
        val all = menuRows(prefs)
        // One less under the speed pill, which takes about a row's room.
        val room = if (menuSpeed.offersNormal) PreviewMenuPick.ROWS - 1 else PreviewMenuPick.ROWS
        val few = menuPick.few(all, room, menuHint.locked)
        val shown = if (showsAll) all else few
        menuLeftOut = all.rows.size - shown.rows.size
        if (shown.notification) {
            menu.addNotification(
                apps.firstOrNull()?.first?.label?.toString().orEmpty(),
                context.getString(R.string.preview_popup_notification)
            ) {}
        }
        shown.rows.forEach { row ->
            if (row == PreviewMenuRows.Row.ADD_TO) {
                menu.addFold(context.getString(row.label), row.icon) {
                    PreviewMenuRows.addTo.forEach { add(context.getString(it), R.drawable.ic_menu_add) {} }
                }
            } else {
                val action = menu.addRow(context.getString(row.label), row.icon, row.place) {}
                if (row in lockedRows()) menu.markLocked(action)
            }
        }
        if (shown.shortcut) {
            menu.addShortcut(context.getString(R.string.search_demo_shortcut), apps.lastOrNull()?.second?.copied()) {}
        }
        menuSpeed.play = { menu.entrance.preview(it) }
        return menu.previewView(hintShown = menuHint.shown).apply {
            // A new Menu animation is played once.
            if (menuHint.changedRow == R.string.menu_animation && com.jwlei.nebula.ui.Animations.enabled(prefs)) {
                menu.entrance.preview(menuSpeed.factor)
            }
            isClickable = false
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
    }

    // The badge and the swipe mark, re-drawn as the badge bars move.
    private fun tickIconMarks(prefs: LauncherPrefs) {
        val raw = badgeRaw
        if (raw != null) {
            badgeIcon?.setImageDrawable(
                if (prefs.badge.badges) {
                    val style = com.jwlei.nebula.ui.BadgeStyle.effective(prefs)
                    val face = if (style == com.jwlei.nebula.ui.BadgeStyle.DYNAMIC) {
                        BadgeLook.samplePicture(badgeLetter, SAMPLE_FACE_PX)
                    } else {
                        null
                    }
                    BadgeLook(prefs, resources.displayMetrics.density)
                        .wrap(raw.copied(), SAMPLE_COUNT, badgeIconColor, face)
                } else {
                    raw
                }
            )
        }
        swipeIcon?.foreground = if (prefs.icons.iconSwipeIndicator) {
            // Nebula: the home screen's colour for it (SwipeIndicatorDrawable.colorFor).
            com.jwlei.nebula.ui.SwipeIndicatorDrawable(
                resources.displayMetrics.density,
                com.jwlei.nebula.ui.SwipeIndicatorDrawable.colorFor(context, prefs)
            )
        } else {
            null
        }
    }

    // one height whatever the settings, so dragging a bar never moves the
    // list under the finger.
    // The bar as the home screen shows it, over the wallpaper, at its real
    // height and side inset; its buttons stay inert here.
    // Nebula: on its page with the dock or the status bar it stands by
    // (BarStage), the dock's as the Dock page has it.
    private fun buildSearchBar(prefs: LauncherPrefs, viewModel: LauncherViewModel) {
        barStage = BarStage.of(prefs, onPage = pane != null || end != null)
        if (barStage == BarStage.DOCK) return buildDock(prefs, viewModel)
        if (barStage == BarStage.STATUS_BAR) {
            statusBand = StatusBand(context).also {
                addView(it, LayoutParams(LayoutParams.MATCH_PARENT, dp(StatusBand.HEIGHT_DP), Gravity.TOP))
            }
        }
        searchBarSurface = Styles.resolve(context, prefs).of(SurfaceId.SEARCH_BAR)
        val bar = SearchBarView(context).apply {
            interactive = false
            isClickable = false
            isLongClickable = false
            // A picture of the bar: its buttons do nothing here, and are no
            // stops for a screen reader.
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        searchBar = bar
        addView(
            bar,
            // Its height and margins come with each tick (tickSearchBar).
            LayoutParams(LayoutParams.MATCH_PARENT, dp(SEARCH_BAR_HEIGHT_DP))
        )
    }

    // The field itself: start icon, hint and the drawer's action buttons,
    // styled by styleDrawerField.
    private fun newDrawerField(
        prefs: LauncherPrefs,
        surface: com.jwlei.nebula.ui.theme.ResolvedSurface
    ): View {
        searchBarSurface = surface
        val pill = com.jwlei.nebula.ui.backdrop.BackdropDrawable(SurfaceId.DRAWER_SEARCH_BAR)
            .also { blurs += it to SurfaceId.DRAWER_SEARCH_BAR }
        val field = com.jwlei.nebula.ui.SearchPill(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(SEARCH_BAR_INSET_DP), 0, dp(SEARCH_BAR_INSET_DP), 0)
            background = pill
        }
        val icon = ImageView(context).apply { setImageResource(R.drawable.ic_search) }
        field.addView(icon, LinearLayout.LayoutParams(dp(DRAWER_ICON_DP), dp(DRAWER_ICON_DP)).apply {
            marginEnd = dp(DRAWER_ICON_GAP_DP)
        })
        field.addView(TextView(context).apply {
            if (SearchBarConfig.decode(prefs.search.searchBarConfig).drawer.hint) setText(R.string.drawer_search_hint)
            textSize = DRAWER_HINT_SP
            maxLines = 1
            setTextColor((DRAWER_HINT_ALPHA shl 24) or (surface.text and 0xFFFFFF))
        }, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        // The drawer's action buttons, inside the field as the drawer has them.
        val buttons = SearchBarButtons.decode(prefs.drawer.drawerActionButtons)
        buttons.forEach { button ->
            val width = if (button == SearchBarChip.DATE) LayoutParams.WRAP_CONTENT else dp(DRAWER_BUTTON_DP)
            field.addView(
                SearchBarButtons.view(context, button, surface.text, onClick = null),
                LinearLayout.LayoutParams(width, dp(DRAWER_BUTTON_DP))
            )
        }
        // Nebula: then Search by index and Sort, as the drawer has them
        // (IndexInBar, DrawerSortPlace).
        val bar = com.jwlei.nebula.ui.IndexInBar
        val nebulas = listOfNotNull(
            if (bar.inside(prefs)) bar.view(context, surface.text, onClick = null) else null,
            bar.glyph(context, R.drawable.glyph_sort).also { bar.tint(it, surface.text) }.takeIf {
                sortInSearchRow(prefs) == com.jwlei.nebula.ui.DrawerSortPlace.BAR_END
            }
        )
        nebulas.forEach { field.addView(it, LinearLayout.LayoutParams(dp(DRAWER_BUTTON_DP), dp(DRAWER_BUTTON_DP))) }
        if (buttons.isNotEmpty() || nebulas.isNotEmpty()) {
            field.setPaddingRelative(dp(SEARCH_BAR_INSET_DP), 0, dp(DRAWER_BUTTON_END_DP), 0)
        }
        alignSearchBarDate(field, dp(DRAWER_ICON_DP))
        drawerField = field
        drawerFieldPill = pill
        drawerFieldIcon = icon
        return field
    }

    // Nebula: the room set round the field, as the drawer lays its row out
    // (DrawerController.padFoot).
    private fun padDrawerField(row: View, prefs: LauncherPrefs) {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).drawer
        val room = com.jwlei.nebula.ui.DrawerBarRoom.of(bar, atBottom = !drawerSearchOnTop)
        val width = com.jwlei.nebula.ui.BarWidth.drawerBar(prefs, com.jwlei.nebula.ui.BarWidth.screenDp(context))
        val side = dp(width.drawn(room.side))
        row.setPadding(side, dp(room.top), side, dp(room.bottom))
    }

    // Nebula: while the preview is about the field, it stands at the card's
    // edge, which is the screen's, and the room its sliders can still take is
    // kept free.
    private fun holdDrawerField(stack: DrawerPreviewStack, prefs: LauncherPrefs) {
        val row = drawerField?.parent as? LinearLayout
        val held = row != null && DrawerPart.SEARCH in stack.needed
        stack.gravity = when {
            !held -> Gravity.CENTER_VERTICAL
            drawerSearchOnTop -> Gravity.TOP
            else -> Gravity.BOTTOM
        }
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).drawer
        val height = com.jwlei.nebula.ui.SearchBarHeight.of(context, bar)
        stack.spare = if (row == null || !held) 0 else dp(
            com.jwlei.nebula.ui.DrawerBarRoom.spare(bar, !drawerSearchOnTop, height, buttons = row.childCount > 1)
        )
    }

    private fun styleDrawerField(prefs: LauncherPrefs) {
        (drawerField?.parent as? View)?.let { padDrawerField(it, prefs) }
        val surface = searchBarSurface ?: return
        val config = SearchBarConfig.decode(prefs.search.searchBarConfig).drawer
        val density = resources.displayMetrics.density
        val height = com.jwlei.nebula.ui.SearchBarHeight.of(context, config)
        drawerField?.let { field ->
            field.layoutParams?.takeIf { it.height != dp(height) }?.let {
                it.height = dp(height)
                field.layoutParams = it
            }
        }
        val corner = com.jwlei.nebula.ui.SearchBarHeight.corner(config, height) * density
        val glass = config.pane
        drawerField?.background = if (glass == null) {
            drawerFieldPill
        } else {
            com.jwlei.nebula.ui.GlassPillDrawable(glass, corner)
        }
        drawerFieldPill?.apply {
            cornerRadius = corner
            if (config.filled) {
                setColor(surface.surface)
                // Nebula: the Bars border, as the drawer draws it.
                com.jwlei.nebula.ui.theme.SurfaceBorder.apply(this, surface.outline, density)
            } else {
                setColor(android.graphics.Color.TRANSPARENT)
                setStroke(dp(2), (DRAWER_STROKE_ALPHA shl 24) or (surface.text and 0xFFFFFF))
            }
        }
        // Nebula: the drawer's magnifier tint (SearchBarButtons.iconTint).
        drawerFieldIcon?.imageTintList =
            android.content.res.ColorStateList.valueOf(SearchBarButtons.iconTint(surface.text))
        // Nebula: its shadow round a filled field, as the drawer paints it.
        (drawerFieldPill as? com.jwlei.nebula.ui.backdrop.BackdropDrawable)?.shadow =
            com.jwlei.nebula.ui.backdrop.CastShadow.painted(this, prefs, SurfaceId.DRAWER_SEARCH_BAR)
                ?.takeIf { glass == null && config.filled }
    }

    private fun buildHome(prefs: LauncherPrefs, viewModel: LauncherViewModel) {
        // Unblurred: at no blur it is the wallpaper's picture as taken.
        wallpaper = com.jwlei.nebula.ui.backdrop.BackdropDrawable(
            SurfaceId.HOME, clearToo = true, unblurred = true
        ).apply {
            setColor(Styles.resolve(context, prefs).of(SurfaceId.HOME).surface)
            blurs += this to SurfaceId.HOME
        }
        val row = newRow()
        homeRowSamples(viewModel, homeColumns(prefs)).forEach { sample ->
            if (sample == null) {
                // An empty cell keeps its column, as on the home screen.
                row.addView(View(context), slotParams())
                return@forEach
            }
            val (label, icon) = sample
            val column = iconColumn(icon ?: 0.toDrawable(), label, labelLines = 2)
            val pad = dp(HOME_ITEM_PADDING_DP)
            column.setPadding(pad, pad, pad, pad)
            // An icon's shadow falls outside its box (fitHomeIcons keeps
            // the box inside the slot); show all of it.
            column.clipToPadding = false
            row.addView(column, slotParams())
        }
        addEdgeShade(com.jwlei.nebula.ui.EdgeShade.of(prefs))
        homeRow = row
        // The row sits in the middle of the strip, above the page indicator
        // when there is one (#365); its icons keep a common top, as on the
        // home screen, whatever their labels' lines.
        val indicated = prefs.home.pageIndicatorStyle != com.jwlei.nebula.ui.IndicatorStyle.NONE
        val middle = FrameLayout(context).apply {
            clipChildren = false
            clipToPadding = false
            setPadding(0, 0, 0, if (indicated) dp(HOME_INDICATOR_DP) else 0)
            addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL))
        }
        // Nebula: under the status bar, whose room stays when it is hidden,
        // as the wallpaper shows there then.
        addView(middle, LayoutParams(LayoutParams.MATCH_PARENT, dp(HOME_HEIGHT_DP)).apply {
            topMargin = dp(StatusBand.HEIGHT_DP)
        })
        statusBand = StatusBand(context).also {
            addView(it, LayoutParams(LayoutParams.MATCH_PARENT, dp(StatusBand.HEIGHT_DP), Gravity.TOP))
        }
        // The page indicator under the icons, always shown here (auto-hide
        // would leave nothing to look at), on the first of a few pages.
        if (indicated) {
            val indicator = com.jwlei.nebula.ui.PageIndicatorView(context)
            // Nebula: the user's own home page, as far as these few pages go.
            indicator.home = com.jwlei.nebula.ui.PageIndicatorView.HomePage(
                viewModel.state.value.model.defaultPage.coerceIn(0, HOME_PREVIEW_PAGES - 1),
                com.jwlei.nebula.data.DrawerExtras.of(prefs).indicatorHome
            )
            indicator.configure(
                prefs.home.pageIndicatorStyle, HOME_PREVIEW_PAGES, false,
                LabelStyler.parseColor(
                    prefs.home.pageIndicatorColor.ifEmpty { prefs.labels.labelColor },
                    context.getColor(R.color.onWallpaper)
                ),
                0f
            )
            addView(indicator, LayoutParams(LayoutParams.MATCH_PARENT, dp(HOME_INDICATOR_DP), Gravity.BOTTOM))
        }
    }

    // The edge scrims under everything else, as the home screen has them, at
    // the strip's ends.
    private fun addEdgeShade(shade: com.jwlei.nebula.ui.EdgeShade) {
        homeScrims = shade != com.jwlei.nebula.ui.EdgeShade.NONE
        fun scrim(drawable: Int, gravity: Int) = addView(
            View(context).apply { setBackgroundResource(drawable) },
            LayoutParams(LayoutParams.MATCH_PARENT, dp(HOME_SCRIM_DP), gravity)
        )
        if (shade.top) scrim(R.drawable.scrim_top, Gravity.TOP)
        if (shade.bottom) scrim(R.drawable.scrim_bottom, Gravity.BOTTOM)
    }

    // Nebula: the Widgets page's grid and sample widget on the home
    // screen's wallpaper, as the Home preview stands on it.
    private fun buildWidgets(prefs: LauncherPrefs) {
        wallpaper = com.jwlei.nebula.ui.backdrop.BackdropDrawable(
            SurfaceId.HOME, clearToo = true, unblurred = true
        ).apply {
            setColor(Styles.resolve(context, prefs).of(SurfaceId.HOME).surface)
            blurs += this to SurfaceId.HOME
        }
        // Nebula: a widget's page shows that widget, the sample (no lines)
        // only where it can't be shown.
        val shown = widget
        val page = shown?.let { WidgetPagePreview.of(context, it, screen) }
        if (page != null) {
            widgetPage = page
            addView(page, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            return
        }
        val grid = WidgetGridPreview(context).also { widgetGrid = it }
        grid.lines = shown == null
        // Nebula: its plate blurs as the Widgets look's does.
        blurs += grid.plate to SurfaceId.WIDGETS
        addView(grid, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    // Nebula: no more columns than the home grid can have (GridLimits).
    private fun homeColumns(prefs: LauncherPrefs): Int =
        prefs.home.gridCols.coerceAtMost(com.jwlei.nebula.data.GridLimits.desktop(prefs))
            .coerceIn(HOME_MIN_COLS, HOME_MAX_COLS)

    // Nebula: the person's home page's top row of icons (HomeRow), or with
    // none there a few apps at random, the same ones while the page is open.
    private var homeSeed: Long? = null
    private var statusBand: StatusBand? = null

    private fun homeRowSamples(
        viewModel: LauncherViewModel,
        columns: Int,
        last: Boolean = false
    ): List<Pair<String, Drawable?>?> {
        val samples = ItemSamples(context, viewModel)
        val home = viewModel.workspaceItems(viewModel.state.value.model.defaultPage)
        val row = if (last) HomeRow.lastRow(home, columns) else HomeRow.firstRow(home, columns)
        if (row.isNotEmpty()) return row.map { item -> item?.let(samples::of) }
        val seed = homeSeed ?: kotlin.random.Random.nextLong().also { homeSeed = it }
        val picked = HomeRow.random(viewModel.visibleApps(), HomeRow.RANDOM_APPS, seed).map(samples::of)
        return List(columns) { picked.getOrNull(it) }
    }

    // The dock as the home screen lays it out, at the screen's width and
    // shrunk into the card, at its foot over the wallpaper: its background
    // floating clear of the navigation bar, resting on it (not inset), or
    // running under it (behind nav), and the dock's own padding inside.
    private fun buildDock(prefs: LauncherPrefs, viewModel: LauncherViewModel) {
        val resolved = Styles.resolve(context, prefs).of(SurfaceId.DOCK)
        // Nebula: in rows as the dock has them (DockRows).
        val bar = com.jwlei.nebula.ui.DockGridLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            clipChildren = false
        }
        dockBar = bar
        // The expanded dock's corners go by the folded one's height, known
        // once it is laid out (roundDock).
        bar.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            dockPrefs?.takeIf { dockRowsChange.expanded }?.let { roundDock(it, dockEdges(it)) }
        }
        dockBackground(prefs, resolved, dockEdges(prefs))?.let { plain ->
            val drawable = blurred(plain, SurfaceId.DOCK)
            surfaceBg = drawable
            bar.background = drawable
            com.jwlei.nebula.ui.theme.SurfaceBorder.apply(bar, resolved.outline, resources.displayMetrics.density)
        }
        // Every slot the dock can have, Big grid's included; binding shows
        // dockCount of them.
        val slots = com.jwlei.nebula.data.GridLimits.DOCK_BIG * com.jwlei.nebula.data.DockRows.MAX
        val own = ownDock(prefs, viewModel)
        val apps by lazy { sampleApps(viewModel, slots) }
        repeat(slots) { index ->
            val (label, icon) = dockSlot(index, own) { apps } ?: return@repeat
            // The whole slot width is available to the icon, as in the dock.
            // Two label lines, as item_icon.xml has them (LabelStyler).
            val column = iconColumn(icon, label, labelLines = 2, keepInsideSlot = true)
            val padV = dp(DOCK_SLOT_PADDING_V_DP + DOCK_ITEM_PADDING_V_DP)
            column.setPadding(0, padV, 0, padV)
            slotViews += column
            bar.addView(column, slotParams())
        }
        addDockContent(bar, side = 0, bottom = 0, inks = if (showsInks) inkPlate(prefs, resolved) else null)
        addDockSearchBar(bar)
        placeDock(bar, prefs)
        // The screen's corners are known once the preview is on screen; by
        // then a tick may have brought newer prefs.
        bar.post { if (dockBar === bar) placeDock(bar, dockPrefs ?: prefs) }
    }

    // What of the dock's foot is behind the navigation bar.
    private var dockNavFoot = 0

    // The prefs the dock was last placed for.
    private var dockPrefs: LauncherPrefs? = null

    private fun homeBarSide(prefs: LauncherPrefs): Int = dp(
        com.jwlei.nebula.ui.theme.SurfaceSpacing.barSide(prefs, com.jwlei.nebula.ui.BarWidth.screenDp(context))
    )

    // Nebula: the dock page's search bar in its look and side inset.
    private fun tickDockSearch(prefs: LauncherPrefs) {
        val bar = searchBar ?: return
        val look = Styles.resolve(context, prefs).of(SurfaceId.SEARCH_BAR)
        val cast = com.jwlei.nebula.ui.theme.SurfaceShadows.of(prefs, SurfaceId.SEARCH_BAR)
        val config = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        val height = com.jwlei.nebula.ui.SearchBarHeight.of(context, config)
        bar.apply(config, look, cast, height)
        bar.layoutParams?.height = dp(height)
        barSide = homeBarSide(prefs)
        sideBar()
    }

    // Nebula: the home search bar where it sits beside the dock (above or
    // under it), inert, so its slot moves the dock as on the home screen.
    private fun addDockSearchBar(bar: View) {
        val content = bar.parent as? LinearLayout ?: return
        val search = SearchBarView(context).apply {
            interactive = false
            isClickable = false
            isLongClickable = false
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            visibility = GONE
        }
        searchBar = search
        content.addView(search, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(SEARCH_BAR_HEIGHT_DP)))
    }

    // The dock's edges as the home screen works them out, with the search
    // bar's slot beside a dock that is on (the preview always shows it).
    private fun dockEdges(prefs: LauncherPrefs): com.jwlei.nebula.ui.DockShape.Edges =
        com.jwlei.nebula.ui.DockShape.edgesWhenOn(prefs)

    private fun dockBarSlot(prefs: LauncherPrefs): com.jwlei.nebula.ui.BottomChrome.BarSlot? {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        return com.jwlei.nebula.ui.DockShape.slot(
            com.jwlei.nebula.ui.DockShape.barPlacement(prefs, bar), dockEnabled = dockShown(prefs)
        )
    }

    // Nebula: a page's dock is there to look at whatever its switch says; an
    // end of the home screen has it as the home screen does.
    private fun dockShown(prefs: LauncherPrefs): Boolean = end == null || prefs.dock.dockEnabled

    // The dock's margins and padding as the home screen works them out
    // (LauncherActivity.dockFrame), on build and as a bar moves.
    private fun placeDock(bar: View, prefs: LauncherPrefs) {
        val spacing = com.jwlei.nebula.ui.theme.SurfaceSpacing
        val bg = prefs.dock.dockBgStyle != DockBgStyle.NONE
        // Nebula: the edges, corners and search bar as the home screen has
        // them (DockShape, BottomChrome).
        val slot = dockBarSlot(prefs)
        val edges = com.jwlei.nebula.ui.DockShape.edges(prefs, slot, sideBySide = false)
        val behindNav = edges.behindNav
        val density = resources.displayMetrics.density
        val screen = com.jwlei.nebula.ui.BarWidth.screenDp(context)
        val frame = DockFrame.of(prefs, density, edgeToEdge = edges.toBottom, behindNav = behindNav, screen)
        // Nebula: on a page, nothing of the dock lies under the arrow in the
        // card's corner (PreviewFold.ROOM_DP); the empty foot of its slots
        // counts as room, a search bar under it has none. A colour sheet's
        // preview has no arrow.
        val nav = if (pane == null) {
            navBarInset()
        } else {
            val below = slot == com.jwlei.nebula.ui.BottomChrome.BarSlot.BELOW_DOCK
            val foot = if (below) 0 else DOCK_SLOT_PADDING_V_DP + DOCK_ITEM_PADDING_V_DP
            maxOf(navBarInset(), dp(com.jwlei.nebula.ui.settings.PreviewFold.ROOM_DP - foot))
        }
        val cornerRoom = dockCornerRoom(prefs, edges, frame)
        val searchConfig = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        val barHeight = com.jwlei.nebula.ui.SearchBarHeight.of(context, searchConfig)
        val iconInset = frame.padTop + cornerRoom + dp(DOCK_SLOT_PADDING_V_DP + DOCK_ITEM_PADDING_V_DP)
        dockNavFoot = if (behindNav) nav else 0
        showNavBand(prefs)
        val padBottom = frame.padBottom + dockNavFoot
        bar.setPadding(frame.padSide, frame.padTop + cornerRoom, frame.padSide, padBottom)
        // Nebula: what stands over the foot counts only at an end of the home
        // screen (showEnd); a page's own picture has nothing there.
        val page = com.jwlei.nebula.ui.HomeEnds.page(prefs, density).takeIf { end != null }
        fun spec(dockHeight: Int) =
            com.jwlei.nebula.ui.BottomChrome.Spec(
                density = density, landscape = false, navInset = nav, dockEnabled = dockShown(prefs),
                dockOverlay = page?.dockOverlay == true,
                dockBehindNav = behindNav, dockFullBleed = edges.fullBleed,
                dockMargin = dp(spacing.dockBottomMargin(prefs)),
                dockHeight = dockHeight,
                dockIconInset = iconInset,
                dockBare = !bg, slot = slot,
                arrowWanted = page?.arrowWanted == true, arrowHeight = 0, indicatorOn = page?.indicatorOn == true,
                pagePadding = page?.padding ?: 0, pageRoomSet = page?.roomSet == true,
                barGap = com.jwlei.nebula.ui.SearchBarGap.dockPx(searchConfig, density),
                barHeight = barHeight,
                barGapUnder = com.jwlei.nebula.ui.SearchBarGap.dockPx(searchConfig, density, under = true),
                dockIconFoot = frame.padBottom + dp(DOCK_SLOT_PADDING_V_DP + DOCK_ITEM_PADDING_V_DP),
                barFoot = com.jwlei.nebula.ui.SearchBarFoot.px(searchConfig, density)
            )
        // Nothing stands on the dock here, so its height is left out: the bar
        // above it is placed from its top. The mark has it at its height.
        val chrome = com.jwlei.nebula.ui.BottomChrome.layout(spec(0))
        footSpec = ::spec
        (bar.layoutParams as? MarginLayoutParams)?.let { params ->
            params.leftMargin = frame.margin
            params.rightMargin = frame.margin
            bar.layoutParams = params
        }
        val gap = chrome.barBottom - chrome.dockBottom + if (bg) 0 else iconInset
        placeDockSearch(bar, slot, chrome, spareOver(prefs, slot, gap, barHeight))
        roundDock(prefs, edges)
        if (end != null) placeFoot(bar, slot)
    }

    // The phone's navigation bar as it is now, over the foot of the picture.
    private fun showNavBand(prefs: LauncherPrefs) {
        val column = dockColumn ?: return
        val band = column.foreground as? NavBand ?: NavBand(context).also { column.foreground = it }
        val insets = androidx.core.view.ViewCompat.getRootWindowInsets(this) ?: return
        val bars = androidx.core.view.WindowInsetsCompat.Type.navigationBars()
        // Buttons take taps; the gesture handle doesn't.
        val taps = androidx.core.view.WindowInsetsCompat.Type.tappableElement()
        band.show(prefs, tall = insets.getInsets(bars).bottom, buttons = insets.getInsets(taps).bottom > 0)
    }

    // On the bar's own page what its height and, over the dock, its gap (in
    // px) leave of the largest is over them both, so the card keeps its
    // height as a slider moves.
    private fun spareOver(
        prefs: LauncherPrefs,
        slot: com.jwlei.nebula.ui.BottomChrome.BarSlot?,
        gap: Int,
        barHeight: Int
    ): Int {
        if (kind != PreviewKind.SEARCH_BAR) return 0
        val thinner = dp(BarStage.spareDp(barHeight))
        val nearer = if (slot == com.jwlei.nebula.ui.BottomChrome.BarSlot.ABOVE_DOCK) {
            (dp(com.jwlei.nebula.ui.SearchBarGap.dockMax(prefs)) - gap).coerceAtLeast(0)
        } else {
            0
        }
        return thinner + nearer
    }

    // Nebula: the room a behind-nav dock keeps its end icons clear of its
    // rounded top corners with, as the home screen does (DockShape.cornerRoomPx).
    private fun dockCornerRoom(
        prefs: LauncherPrefs,
        edges: com.jwlei.nebula.ui.DockShape.Edges,
        frame: DockFrame.Frame
    ): Int {
        if (!com.jwlei.nebula.ui.DockShape.screenCornered(prefs, edges, screenCorners())) return 0
        val width = resources.displayMetrics.widthPixels
        val count = prefs.dock.dockCount.coerceAtLeast(1)
        val scale = if (prefs.dock.dockMatchDesktop) {
            prefs.icons.iconScale * desktopDrawnFit(prefs)
        } else {
            prefs.dock.dockIconScale
        }
        val slotWidth = (width - 2 * frame.padSide) / count
        val box = IconFitRoom.dockBoxPx((dp(ICON_BASE_DP) * scale).toInt(), slotWidth.coerceAtLeast(1))
        val iconTop = frame.padTop + dp(DOCK_SLOT_PADDING_V_DP + DOCK_ITEM_PADDING_V_DP)
        return com.jwlei.nebula.ui.DockShape.cornerRoomPx(
            dockRadiusPx(prefs, edges).toInt(),
            com.jwlei.nebula.ui.DockShape.Row(width, frame.padSide, frame.padSide, count, box, iconTop)
        )
    }

    // The dock's and the search bar's distances from the bottom (chrome),
    // the bar shown above or under the dock, or hidden in no slot by it.
    // spare: more wallpaper over the two.
    private fun placeDockSearch(
        bar: View,
        slot: com.jwlei.nebula.ui.BottomChrome.BarSlot?,
        chrome: com.jwlei.nebula.ui.BottomChrome.Result,
        spare: Int
    ) {
        val dock = bar.layoutParams as? MarginLayoutParams ?: return
        val search = searchBar
        val content = bar.parent as? LinearLayout
        val above = slot == com.jwlei.nebula.ui.BottomChrome.BarSlot.ABOVE_DOCK
        val below = slot == com.jwlei.nebula.ui.BottomChrome.BarSlot.BELOW_DOCK
        dock.bottomMargin = chrome.dockBottom
        dock.topMargin = if (above) 0 else dp(DOCK_WALLPAPER_ABOVE_DP) + spare
        if (search != null && content != null) {
            search.visibility = if (above || below) VISIBLE else GONE
            content.removeView(search)
            content.addView(search, content.indexOfChild(bar) + if (below) 1 else 0)
            (search.layoutParams as? MarginLayoutParams)?.let { params ->
                val gap = chrome.barBottom - chrome.dockBottom
                params.topMargin = if (above) dp(DOCK_WALLPAPER_ABOVE_DP) + spare else 0
                params.bottomMargin = if (above) gap else chrome.barBottom
                search.layoutParams = params
            }
            if (below) dock.bottomMargin = chrome.dockBottom - chrome.barBottom - search.layoutParams.height
        }
        bar.layoutParams = dock
    }

    // Nebula: a panel of the dock's own look that says Text and Accent, each
    // in its colour (showsInks).
    private fun inkPlate(prefs: LauncherPrefs, resolved: com.jwlei.nebula.ui.theme.ResolvedSurface): View {
        fun word(title: Int, color: Int) = TextView(context).apply {
            setText(title)
            textSize = INK_SP
            setTextColor(color)
        }
        val colour = Styles.resolve(context, prefs).of(SurfaceId.DOCK).surface
        val plate = FrameLayout(context).apply {
            val pad = dp(INK_PAD_DP)
            setPadding(pad, pad, pad, pad)
            background = blurred(
                com.jwlei.nebula.ui.theme.SurfaceShapes.background(
                    colour, null, dp(com.jwlei.nebula.ui.DockPill.radiusDp(prefs)).toFloat()
                ),
                SurfaceId.DOCK
            )
            addView(
                word(R.string.style_slot_text, resolved.text),
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.START)
            )
            addView(
                word(R.string.style_slot_accent, resolved.accent),
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.END)
            )
        }
        com.jwlei.nebula.ui.theme.SurfaceBorder.apply(plate, resolved.outline, resources.displayMetrics.density)
        return plate
    }

    // The dock's own first page when it has anything on it, an empty slot
    // where it has a gap; sample apps on an empty dock.
    private fun dockSlot(
        index: Int,
        own: Map<Int, Pair<String?, Drawable?>>?,
        apps: () -> List<Pair<LaunchableApp, Drawable>>
    ): Pair<String, Drawable>? {
        if (own != null) {
            val (label, icon) = own[index] ?: (null to null)
            return label.orEmpty() to (icon?.copied() ?: 0.toDrawable())
        }
        val apps = apps()
        return apps.getOrNull(index % apps.size.coerceAtLeast(1))?.let { (app, icon) -> app.label to icon.copied() }
    }

    // The first dock page's items by slot, drawn as the dock draws them;
    // null when it is empty.
    private fun ownDock(prefs: LauncherPrefs, viewModel: LauncherViewModel): Map<Int, Pair<String?, Drawable?>>? {
        val count = com.jwlei.nebula.data.DockRows.perPage(prefs)
        val items = viewModel.dockItems().filter { it.rank in 0 until count && it.itemType != ItemType.WIDGET }
        if (items.isEmpty()) return null
        // Nebula: with each item's own name, or none where it hides it (ItemSamples).
        val samples = ItemSamples(context, viewModel)
        return items.associate { item -> item.rank to samples.of(item) }
    }

    // The dock at the screen's width, shrunk into the card at its foot.
    private fun addDockContent(
        bar: com.jwlei.nebula.ui.DockGridLayout,
        side: Int,
        bottom: Int,
        inks: View? = null
    ) {
        val content = DockPreviewColumn(context, bar, spare = dp(DOCK_WALLPAPER_ABOVE_DP)).also {
            it.enlarged = enlarged
            dockColumn = it
        }
        inks?.let { content.addView(it, matchWidth().apply { setMargins(side, dp(DOCK_WALLPAPER_ABOVE_DP), side, 0) }) }
        content.addView(bar, matchWidth().apply {
            topMargin = dp(DOCK_WALLPAPER_ABOVE_DP)
            leftMargin = side
            rightMargin = side
            bottomMargin = bottom
        })
        addView(
            FitWidthFrame(context, keepsHeight = false, childWidth = resources.displayMetrics.widthPixels)
                .apply { addView(content) },
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        )
    }

    // The dock's background, its bottom corners square when it runs to the
    // edges (LauncherActivity.dockBackgroundDrawable).
    private fun dockBackground(
        prefs: LauncherPrefs,
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface,
        edges: com.jwlei.nebula.ui.DockShape.Edges
    ): Drawable? {
        if (prefs.dock.dockBgStyle == DockBgStyle.NONE) return null
        val radius = dockRadiusPx(prefs, edges)
        return com.jwlei.nebula.ui.theme.SurfaceShapes.background(
            resolved.surface, com.jwlei.nebula.ui.DockShape.radii(prefs, edges, screenCorners(), radius), radius
        )
    }

    // The navigation bar's height, which the dock clears or runs under.
    private fun navBarInset(): Int =
        androidx.core.view.ViewCompat.getRootWindowInsets(this)
            ?.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())?.bottom
            ?.takeIf { it > 0 }
            ?: dp(DEFAULT_NAV_DP)

    // Demo: the closed icon next to the window it opens, so every
    // setting in the section - icon appearance, window chrome, member grid -
    // shows up here.
    private fun buildFolder(prefs: LauncherPrefs, viewModel: LauncherViewModel) {
        val resolved = Styles.resolve(context, prefs).of(SurfaceId.FOLDER)
        // Nebula: on a folder's page that folder, its apps and how it opens
        // (its own way over the Folders page's), else the sample's.
        val shown = folder
        folderOpening = com.jwlei.nebula.ui.settings.FolderStyleRows.opening(prefs, shown?.look)
        val labels = shown?.apps?.map { it.first } ?: viewModel.visibleApps().take(FolderSample.APPS).map { it.label }
        folderLongestLabel = labels.maxByOrNull { it.length }.orEmpty()
        val grid = folderGrid(prefs, folderOpening, viewModel)
        val members = shown?.apps ?: sampleApps(viewModel, grid.apps).map { (app, icon) -> app.label to icon }
        folderBuilt = viewModel to grid
        // Nebula: a card stands where the settings open it from its icon,
        // with its arrow (FolderStage); a full-screen one is its own stage.
        val look = FolderStage.of(prefs, folderOpening)
        val fullScreen = folderOpening.mode(prefs.folders.folderMode) == com.jwlei.nebula.ui.FolderMode.IMMERSIVE
        val card = folderCardView(prefs, resolved, pointed = look?.arrow == true, members, grid)
        if (folderOpening.fillsScreen) FolderBackdrop.anchorContents(card, folderOpening.growEdge)
        val edge = folderOpening.growEdge.takeIf { look == null && !fullScreen }
        val stage = FolderStage(context, folderIconView(prefs, viewModel), card, folderRows.toList(), look, edge)
        folderStage = stage
        folderRoom = FolderRoom(context, stage, fullScreen, folderLimits()).also {
            addView(it, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }
    }

    private fun folderLimits(): FolderRoom.Limits {
        val screen = resources.displayMetrics
        val backdrop = com.jwlei.nebula.ui.backdrop.Backdrop
        return FolderRoom.Limits(
            PreviewRoom.rest(screen),
            PreviewRoom.large(PreviewKind.FOLDER, screen),
            labelled = SampleLabel.shows(PreviewKind.FOLDER, backdrop.supported(), backdrop.saved(context) != null)
        )
    }

    private fun folderIconView(prefs: LauncherPrefs, viewModel: LauncherViewModel): View {
        // Nebula: a folder's page shows its own icon, as home or the drawer has it.
        folder?.icon?.let { icon ->
            val image = ImageView(context).apply { setImageDrawable(icon) }
            if (icon is FolderIconDrawable) folderIcon = image to icon
            return image
        }
        // Nebula: drawn as home draws a folder's (ItemIcons): its members
        // as its window lays them out, and the badge's own colour, not its
        // first app's.
        val icons = com.jwlei.nebula.ui.ItemIcons.iconMembers(
            context, prefs, folderOpening, sampleApps(viewModel, FolderSample.APPS).map { it.second }
        )
        val image = ImageView(context)
        val folderIcon = FolderIconDrawable.composed(context, prefs, icons, dp(64))
        this.folderIcon = image to folderIcon
        // Folder badges: the members' count on the folder's icon.
        image.setImageDrawable(
            if (prefs.badge.badges && prefs.folders.folderBadges && icons.isNotEmpty()) {
                BadgeLook(prefs, resources.displayMetrics.density).wrap(folderIcon, SAMPLE_COUNT)
            } else {
                folderIcon
            }
        )
        return image
    }

    // A miniature of the open folder: same surface, corner radius, shadow,
    // title and member grid the real window uses. Nebula: pointed, its plate
    // can carry Show arrow's arrow (PointedDrawable), as the window's does.
    private fun folderCardView(
        prefs: LauncherPrefs,
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface,
        pointed: Boolean,
        members: List<Pair<String, Drawable?>>,
        grid: FolderSample.Grid
    ): LinearLayout {
        val density = resources.displayMetrics.density
        val radiiPx = if (folderOpening.fillsScreen) {
            FloatArray(4)
        } else {
            resolved.cornerRadiiDp?.let { dpArr -> FloatArray(4) { dpArr[it] * density } }
        }
        val background = blurred(com.jwlei.nebula.ui.theme.SurfaceShapes.background(
            resolved.surface,
            radiiPx,
            FolderBackdrop.cornerDp(resolved) * density
        ), SurfaceId.FOLDER, pointed)
            .also { com.jwlei.nebula.ui.theme.SurfaceBorder.apply(it, resolved, density) }
        folderCardBg = background
        // Nebula: a folder's page draws its card at the folder's own blur
        // (tickFolderBehind), not the shared one.
        if (folder != null) {
            blurs.removeAll { (drawable, _) -> drawable === background }
            folderOwnBlur = background as? com.jwlei.nebula.ui.backdrop.BackdropDrawable
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackground(background)
            val pad = dp(FOLDER_CARD_PAD_DP)
            setPadding(pad, pad, pad, pad)
        }
        folderCard = card

        // The grid the window opens with for a folder of this many apps, at
        // its real cell width, so icons sit as far apart as they will
        // (FolderPopup). Its top rows: as many as it opens with (FolderSample).
        val scale = if (prefs.folders.folderMatchDesktop) prefs.icons.iconScale else prefs.folders.folderIconScale
        val columns = grid.columns
        val cell = com.jwlei.nebula.ui.FolderPopup.gridWidthPx(context, columns, FolderTile.of(prefs)) / columns
        folderColumnCount = columns
        repeat(grid.rows) { rowIndex ->
            val cells = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                clipChildren = false
            }
            repeat(columns) { col ->
                val (label, icon) = members.getOrNull(rowIndex * columns + col) ?: return@repeat
                // Two lines, as item_icon.xml has them, so single-line and
                // even rows show (LabelStyler).
                val column = iconColumn(icon ?: 0.toDrawable(), label, labelLines = 2, keepInsideSlot = true)
                // A member tile's own padding (FolderMemberAdapter), which its
                // icon stays inside.
                val inset = dp(HOME_ITEM_PADDING_DP)
                column.setPadding(inset, inset, inset, inset)
                slotViews += column
                folderCells += column
                cells.addView(column, LinearLayout.LayoutParams(cell, LinearLayout.LayoutParams.WRAP_CONTENT))
            }
            folderRows += cells
            card.addView(
                cells,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { gravity = Gravity.CENTER_HORIZONTAL }
            )
        }

        addFolderName(card, prefs, resolved, members.size)
        return card
    }

    // At the foot or the head, large with Large title (FolderPopup.placeName).
    private fun addFolderName(
        card: LinearLayout,
        prefs: LauncherPrefs,
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface,
        apps: Int
    ) {
        val place = namePlaceOf(prefs).also { folderNamePlace = it }
        val nameRow = folderNameRow(resolved, folder?.name, apps).apply { side = place.side }
        if (place.large) folderTitleView?.textSizeOf(R.dimen.text_display)
        if (place.top) {
            val gap = resources.getDimensionPixelSize(R.dimen.space_sm)
            card.addView(nameRow, 0, matchWidth().apply { bottomMargin = gap })
        } else {
            card.addView(nameRow, matchWidth())
        }
    }

    // The name's row, as the window has it (popup_folder.xml), with the app
    // count beside it when asked for.
    private fun folderNameRow(
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface,
        name: String?,
        apps: Int
    ): com.jwlei.nebula.ui.FolderTitleRow {
        val title = TextView(context).apply {
            text = name ?: context.getString(R.string.folder)
            maxLines = 1
            setTextColor(resolved.text)
            textSizeOf(R.dimen.text_body)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(FOLDER_TITLE_PAD_DP), dp(FOLDER_TITLE_PAD_DP), dp(FOLDER_TITLE_PAD_DP), 0)
        }
        folderTitleView = title
        // The app count beside it, when asked for (popup_folder.xml).
        val count = TextView(context).apply {
            text = com.jwlei.nebula.AppFormat.number(context, apps)
            maxLines = 1
            textSizeOf(R.dimen.text_secondary)
            setTextColor((FOLDER_COUNT_ALPHA shl 24) or (resolved.text and 0xFFFFFF))
            setPadding(dp(FOLDER_COUNT_PAD_DP), dp(FOLDER_TITLE_PAD_DP), dp(FOLDER_COUNT_PAD_DP), 0)
        }
        folderCountView = count
        val nameRow = com.jwlei.nebula.ui.FolderTitleRow(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(count)
            // Nebula: the menu button the window's name row carries (popup_folder.xml).
            addView(FolderBackdrop.menuButton(context, resolved.text))
        }
        folderNameRow = nameRow
        return nameRow
    }

    // Nebula: the search window itself (SearchPreview), at the screen's
    // width shrunk into the card, with chips to show it typed in or as it
    // opens. Full screen, the preview wears its plate so it fills the card.
    private fun buildSearch(prefs: LauncherPrefs, viewModel: LauncherViewModel) {
        searchPage.follow(prefs)
        val preview = SearchPreview(context, viewModel, prefs, searchPage, few = !showsAll)
        searchPreview = preview
        searchFillsScreen = preview.plate != null
        preview.plate?.let { plate ->
            background = plate
            surfaceBg = plate
        }
        val ink = if (searchFillsScreen) {
            Styles.resolve(context, prefs).searchWindow.text
        } else {
            context.getColor(R.color.onWallpaper)
        }
        val labels = R.string.search_preview_empty to R.string.search_preview_typing
        val chips = PreviewChips(context, ink, labels) { typing ->
            searchPage.pick(typing)
            searchChips?.show(typing)
            preview.show(typing)
        }
        searchChips = chips
        chips.show(searchPage.typing)
        preview.show(searchPage.typing)
        preview.readTab()
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        column.addView(chips)
        val screen = resources.displayMetrics
        column.addView(
            // On its page it has the page's room, and keeps to it.
            FitWidthFrame(
                context, keepsHeight = false, childWidth = screen.widthPixels,
                maxHeight = (screen.heightPixels * SEARCH_MAX_HEIGHT).toInt(), fitsRoom = true, fillsRoom = !showsAll
            ).also {
                searchFrame = it
                it.addView(preview.view)
            },
            LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )
        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL))
    }

    // Nebula: Search by index on its surface, at the screen's width shrunk
    // into the card, as the drawer is.
    private fun buildIndex(prefs: LauncherPrefs, viewModel: LauncherViewModel) {
        val resolved = Styles.resolve(context, prefs).of(SurfaceId.INDEX)
        background = surfaceDrawable(resolved, 0f, SurfaceId.INDEX)
        val preview = IndexPreview(context, viewModel, resolved.text, indexPage) { tile ->
            tile.background = tile.background?.let { blurred(it, SurfaceId.INDEX_TILE) }
        }
        indexPreview = preview
        val labels = R.string.index_preview_letters to R.string.index_preview_apps
        val chips = PreviewChips(context, resolved.text, labels) { apps ->
            indexPage.pick(apps)
            indexPage.last?.let(::tick)
        }
        indexChips = chips
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        column.addView(chips)
        column.addView(
            FitWidthFrame(context, keepsHeight = false, childWidth = resources.displayMetrics.widthPixels)
                .apply { addView(preview.view) }
        )
        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL))
    }

    // The drawer's top as the drawer lays it out, at the screen's width and
    // shrunk as a whole into the card: its search row where the field sits,
    // then one row of the grid (or a few of the list) inside the drawer's
    // padding, at its column count. It shows on the real wallpaper, so the
    // background opacity reads as it will.
    // Nebula: on a page, as much of that as it is about or has room for
    // (DrawerPreviewStack).
    private fun buildDrawer(prefs: LauncherPrefs, viewModel: LauncherViewModel) {
        val resolved = Styles.resolve(context, prefs).of(SurfaceId.DRAWER)
        // Square: the pinned card rounds it.
        background = surfaceDrawable(resolved, 0f, SurfaceId.DRAWER)

        val content = DrawerPreviewStack(context).also { drawerStack = it }
        if (!showsAll) content.rest = ::restInside
        content.whole = whole
        val list = prefs.drawer.drawerStyle == com.jwlei.nebula.ui.DrawerStyle.VERTICAL_LIST
        val columns = drawerColumns(prefs)
        val apps = sampleApps(viewModel, columns)
        val slots = drawerTabs.slots(prefs, viewModel)
        val tabAt = drawerTabs.shownAt(slots, prefs.drawer.drawerDefaultTab)
        val key = DrawerPreviewTabs.keyOf(slots.getOrNull(tabAt))
        val screen = whole
        val favorites = if (screen == null) drawerFavoritesRow(prefs, viewModel, columns)
        else wholeFavorites(prefs, viewModel, key, columns)
        val favoritesLow = lowFavorites(favorites, prefs, resolved.text)
        val tabBar = drawerTabBar(prefs, viewModel, resolved, slots, tabAt)
        val sortBar = drawerSortBar(prefs, resolved, hasTabs = tabBar != null)
        val items = if (screen == null) drawerRows(content, prefs, viewModel, resolved.text) else wholeList(
            drawerList ?: DrawerListSample(context, viewModel, screen), prefs, key, resolved,
            WholeRow(favorites, favoritesLow, sortBar)
        )
        drawerItems = items
        val listFrame = drawerListFrame(drawerListPrefs(prefs), resolved, items)
        val dock = drawerDockRow(prefs, viewModel, apps, columns, key)

        // Top to bottom as DrawerController stacks the sheet: the search row,
        // the tabs and the dock in their order (DrawerStack), the sort button over
        // the list, the favorites row over that or under the list. That row
        // shows while it is what is being changed (DrawerPart.FAVORITES): else
        // it would be a second row of the same icons.
        val placement = com.jwlei.nebula.ui.DrawerSearchRow.fieldPlacement(prefs)
        drawerSearchOnTop = placement == com.jwlei.nebula.ui.DrawerBarPlacement.TOP
        val searchRow = drawerSearchRow(prefs, resolved.text)
            .takeIf { placement != com.jwlei.nebula.ui.DrawerBarPlacement.HIDDEN }
        val tabs = drawerTabsRow(prefs, tabBar, resolved.text).also { drawerTabsView = it }
        drawerTabsBelow = com.jwlei.nebula.ui.DrawerSearchRow.tabsAtBottom(prefs)
        val pieces = mapOf(
            DrawerPiece.SEARCH to listOf(searchRow), DrawerPiece.TABS to listOf(tabs), DrawerPiece.DOCK to listOf(dock),
            // Nebula: on the whole screen the list has them in it (wholeList).
            DrawerPiece.APPS to listOf(
                favorites.takeIf { favoritesLow == null && it?.parent == null }, sortBar.takeIf { it?.parent == null },
                listFrame, favoritesLow
            )
        )
        com.jwlei.nebula.ui.DrawerStack.of(prefs).flatMap(pieces::getValue).filterNotNull()
            .forEach { content.addView(it, matchWidth()) }
        if (screen != null) fillScreen(listFrame, favoritesLow.takeIf { drawerPaged(prefs) })
        listOf(
            DrawerPart.SEARCH to searchRow, DrawerPart.TABS to tabs, DrawerPart.SORT to sortBar,
            DrawerPart.DOCK to dock, DrawerPart.FAVORITES to (favoritesLow ?: favorites)
        ).forEach { (part, row) -> if (row?.parent === content) content.parts[part] = listOf(row) }
        applyDrawerPadding(prefs)
        if (screen == null) addScreenWide(content)
        else addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    // Nebula: the apps on a page's preview: one row of the grid, or a few of the
    // list, under their letters while it goes by them.
    private fun drawerRows(
        content: DrawerPreviewStack, prefs: LauncherPrefs, viewModel: LauncherViewModel, ink: Int
    ): View {
        val list = prefs.drawer.drawerStyle == com.jwlei.nebula.ui.DrawerStyle.VERTICAL_LIST
        val columns = drawerColumns(prefs)
        val items = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
        }
        content.list = items
        val shown = if (list) DRAWER_LIST_ROWS else columns
        val add = { from: List<Pair<LaunchableApp, Drawable>> -> addDrawerApps(items, from, list, columns) }
        val headings = PreviewLetters.of(context, prefs, ink).also { drawerHeadings = it }
        if (headings == null) {
            add(sampleApps(viewModel, shown))
            content.leaveOut(items.children.drop(DRAWER_LEAST_ROWS).toList())
        } else {
            addDrawerLetters(content, headings, headings.sample(viewModel.visibleApps(), shown)) { under ->
                sampleApps(viewModel, under.size, under).chunked(shown).forEach(add)
            }
        }
        return items
    }

    // Nebula: the favorites rows on the whole screen: low, as they stand under
    // the list, and the sort button's strip, which their rule is in over it.
    private class WholeRow(val rows: ViewGroup?, val low: View?, val sort: FrameLayout?)

    // Those rows where they are at the bottom: in the paged style, and on a
    // page's preview, just the rows.
    private fun lowFavorites(rows: ViewGroup?, prefs: LauncherPrefs, ink: Int): View? = when {
        rows == null || !com.jwlei.nebula.data.TopRowPlace.atBottom(prefs) -> null
        whole == null || drawerPaged(prefs) -> rows
        else -> drawerLowSide(rows, ink)
    }

    private fun drawerPaged(prefs: LauncherPrefs) =
        prefs.drawer.drawerStyle == com.jwlei.nebula.ui.DrawerStyle.PAGED_GRID

    // Nebula: the whole screen's list, the drawer's own for the tab shown. It
    // is kept from one tab to the next, with the height its rows share out.
    private fun wholeList(
        list: DrawerListSample, prefs: LauncherPrefs, key: String?,
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface, favorites: WholeRow
    ): View {
        drawerList = list
        (list.view.parent as? ViewGroup)?.removeView(list.view)
        drawerTab = key
        val still = favorites.low ?: favorites.rows.takeIf { drawerPaged(prefs) }
        // Measured: it is laid out after the list, which asks in between.
        list.row = { still?.measuredHeight ?: 0 }
        val places = (favorites.rows?.childCount ?: 0) * drawerColumns(prefs)
        val header = favorites.rows.takeIf { still == null }
            ?.let { favoritesHeader(it, resolved.text, favorites.sort ?: FrameLayout(context)) }
        list.show(DrawerListSample.Tab(key, drawerListPrefs(prefs), places, header), resolved)
        return list.view
    }

    // Nebula: the rows as they go with the list, between its sides, over the
    // rule there, in one strip with the sort button (DrawerSortBars.listBar).
    private fun favoritesHeader(rows: ViewGroup, ink: Int, strip: FrameLayout): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        clipChildren = false
        rows.setPadding(0, 0, 0, 0)
        addView(rows, matchWidth())
        val gap = resources.getDimensionPixelSize(R.dimen.space_ms)
        val params = LayoutParams(LayoutParams.MATCH_PARENT, this@SettingsPreviewView.dp(2), Gravity.CENTER)
        params.setMargins(0, gap, 0, gap)
        strip.addView(drawerRule(ink), 0, params)
        addView(strip, matchWidth())
    }

    // Nebula: the rows as they stand under the list (DrawerFootRow), between
    // its sides (applyDrawerPadding).
    private fun drawerLowSide(rows: ViewGroup, ink: Int): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        clipChildren = false
        rows.setPadding(0, 0, 0, 0)
        addView(drawerRule(ink), com.jwlei.nebula.ui.DrawerFootRow.ruleParams(context))
        addView(rows, matchWidth())
        drawerLow = this
    }

    private fun drawerRule(ink: Int): View = com.jwlei.nebula.ui.DrawerRule(context).apply {
        (background.mutate() as? GradientDrawable)
            ?.setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(ink, RULE_ALPHA))
    }

    // Nebula: what the list shown goes by: the tab's own order and scrollbar.
    private fun drawerListPrefs(prefs: LauncherPrefs): LauncherPrefs =
        if (whole == null) prefs else com.jwlei.nebula.ui.DrawerTabOrder.shown(prefs, drawerTab)

    // Nebula: every favorites row of the tab shown.
    private fun wholeFavorites(
        prefs: LauncherPrefs, viewModel: LauncherViewModel, key: String?, columns: Int
    ): ViewGroup? {
        val lists = com.jwlei.nebula.ui.DrawerTabList(viewModel)
        val from = if (lists.hasRow(key, prefs)) lists.row(key, prefs, columns) else emptyList()
        return favoritesRows(sampleApps(viewModel, from.size, from), prefs, columns)
    }

    // Nebula: there the apps take what the bars leave, cut off where they end.
    // below: what their room under them comes after, where that isn't the list.
    private fun fillScreen(listFrame: View, below: View?) {
        drawerFoot = below ?: listFrame
        listFrame.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        listFrame.outlineProvider = android.view.ViewOutlineProvider.BOUNDS
        listFrame.clipToOutline = true
        drawerItems?.layoutParams?.height = LayoutParams.MATCH_PARENT
    }

    // As wide as the screen, drawn smaller to fit the card.
    private fun addScreenWide(content: View) {
        val screen = resources.displayMetrics.widthPixels
        addView(
            FitWidthFrame(context, keepsHeight = false, childWidth = screen).apply { addView(content) },
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL)
        )
    }

    // Nebula: each letter over its apps, with the line between its first ones
    // and the rest.
    private fun addDrawerLetters(
        content: DrawerPreviewStack,
        headings: PreviewLetters,
        sample: List<Pair<String, List<List<LaunchableApp>>>>,
        addApps: (List<LaunchableApp>) -> Unit
    ) {
        val items = content.list ?: return
        val letters = sample.map { (letter, parts) ->
            val heading = headings.heading(letter)
            items.addView(heading, matchWidth())
            val from = items.childCount
            parts.forEachIndexed { index, under ->
                if (index > 0) headings.addLine(items)
                addApps(under)
            }
            heading to items.children.drop(from).toList()
        }
        content.parts[DrawerPart.HEADINGS] = letters.map { it.first }
        // The letter with the most lines has the one to leave out.
        content.leaveOut(letters.maxByOrNull { it.second.size }?.second.orEmpty().drop(1))
    }

    // Nebula: a page's room at rest for a view as it is told its room now, in
    // that view's own px: more is told while the card grows and shrinks.
    private fun restInside(heightMeasureSpec: Int): Int? = PreviewRoom.inSpec(heightMeasureSpec)?.let { told ->
        val now = pane?.run { room - paddingTop - paddingBottom } ?: 0
        if (now > 0) (told.toLong() * minOf(restRoom, now) / now).toInt() else told
    }

    // The list's rows, or one row of the grid, its cells empty past the last.
    private fun addDrawerApps(
        items: LinearLayout,
        apps: List<Pair<LaunchableApp, Drawable>>,
        list: Boolean,
        columns: Int
    ) {
        if (list) {
            apps.forEach { (app, icon) -> items.addView(drawerListRow(icon, app.label), matchWidth()) }
            return
        }
        val row = newRow()
        apps.forEach { (app, icon) ->
            // The drawer's labels wrap to two lines (item_drawer_app.xml)
            // unless Single-line labels is on (#326).
            row.addView(iconColumn(icon, app.label, labelLines = 2, keepInsideSlot = true), slotParams())
        }
        repeat(columns - apps.size) { row.addView(android.widget.Space(context), slotParams()) }
        // Nebula: as far apart as in the drawer (item_drawer_app.xml).
        if (whole != null) resources.getDimensionPixelSize(R.dimen.space_ms).let { row.setPadding(0, it, 0, it) }
        items.addView(row, matchWidth())
    }

    // Nebula: the first of the favorites rows, the All tab's, while the row is
    // on: the pinned apps and the recent ones that fill it.
    private fun drawerFavoritesRow(prefs: LauncherPrefs, viewModel: LauncherViewModel, columns: Int): ViewGroup? {
        val from = if (!prefs.drawer.drawerFrequentRow) emptyList() else
            viewModel.topRowApps(prefs, columns, null, viewModel::visibleApps)
        return favoritesRows(sampleApps(viewModel, columns, from), prefs, columns)
    }

    private fun favoritesRows(
        apps: List<Pair<LaunchableApp, Drawable>>, prefs: LauncherPrefs, columns: Int
    ): ViewGroup? = if (apps.isEmpty()) null else LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        clipChildren = false
        val side = this@SettingsPreviewView.dp(prefs.drawer.drawerPaddingH)
        setPadding(side, 0, side, 0)
        apps.chunked(columns).forEach { addDrawerApps(this, it, list = false, columns) }
    }

    // Nebula: the drawer dock, while it is on: the entries put in it for
    // the tab shown, with its "+n" (PreviewDockCells); with none yet, a few
    // of the sample apps, last first so they differ from the row above. One
    // cell per column, as the real dock has them.
    private fun drawerDockRow(
        prefs: LauncherPrefs,
        viewModel: LauncherViewModel,
        apps: List<Pair<LaunchableApp, Drawable>>,
        columns: Int,
        tab: String?
    ): View? {
        drawerDock = null
        drawerDockIcons.clear()
        val dock = com.jwlei.nebula.data.DrawerExtras.of(prefs).dock
        val cells = PreviewDockCells.of(context, viewModel, dock, tab, columns)
        // On its whole screen a tab with none has no dock, as in the drawer.
        val none = cells == null && whole != null && dock.entries.values.any { it.isNotEmpty() }
        if (!dock.enabled || none) return null
        val shown = cells ?: PreviewDockCells.Shown(
            apps.reversed().take(DRAWER_DOCK_APPS.coerceAtMost(columns)).map { (app, icon) ->
                PreviewDockCells.Cell(app.label, icon)
            },
            more = 0
        )
        val row = newRow()
        val labelsBefore = labelViews.size
        shown.cells.forEach { addDockCell(row, it) }
        repeat((columns - shown.cells.sumOf { it.span }).coerceAtLeast(0)) {
            row.addView(android.widget.Space(context), slotParams())
        }
        // The panel holds the row and its "+n" in the end corner, as the
        // real one does (DrawerDockRow).
        val panel = FrameLayout(context).apply { clipChildren = false }
        panel.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        val more = com.jwlei.nebula.ui.DrawerDockMore.chip(context)
        val ink = Styles.resolve(context, prefs).of(SurfaceId.DRAWER_DOCK).text
        com.jwlei.nebula.ui.DrawerDockMore.paint(more, shown.more, ink)
        panel.addView(more, com.jwlei.nebula.ui.DrawerDockMore.params())
        val labels = labelViews.drop(labelsBefore)
        drawerDock = DrawerDockPreview(panel, labels, prefs) { blurred(it, SurfaceId.DRAWER_DOCK) }
        return panel
    }

    // An entry's cell; an empty one (or a widget's, the preview drawing
    // none) keeps its columns.
    private fun addDockCell(row: LinearLayout, cell: PreviewDockCells.Cell) {
        val icon = cell.icon
        if (icon == null) {
            row.addView(
                android.widget.Space(context),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, cell.span.toFloat())
            )
            return
        }
        row.addView(iconColumn(icon.copied(), cell.label, keepInsideSlot = true), slotParams())
        drawerDockIcons += iconViews.last()
    }

    // The list with its fast scrollbar at the end, as the drawer has it in
    // the scrolling styles.
    private fun drawerListFrame(
        prefs: LauncherPrefs,
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface,
        items: View
    ): View {
        val frame = FrameLayout(context).apply { clipChildren = false }
        frame.addView(items, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        if (prefs.drawer.drawerFastScroller && prefs.drawer.drawerStyle != com.jwlei.nebula.ui.DrawerStyle.PAGED_GRID) {
            frame.addView(fastScrollPreview(prefs, resolved))
        }
        return frame
    }

    // The scrollbar, or the letter column (the real one, at rest), on the
    // side the drawer has it.
    private fun fastScrollPreview(
        prefs: LauncherPrefs,
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface
    ): View {
        val left = prefs.drawer.drawerScrollSide == com.jwlei.nebula.ui.DrawerScrollSide.LEFT
        // Nebula: the screen's side, right to left too, as the drawer has it.
        val rtl = resources.configuration.layoutDirection == LAYOUT_DIRECTION_RTL
        val edge = if (prefs.drawer.drawerScrollSide.atStart(rtl)) Gravity.START else Gravity.END
        val accent = LabelStyler.parseColor(prefs.drawer.drawerScrubberColor, resolved.accent)
        // Sorted by date or use, the drawer has no letters to go by, and its
        // scrollbar stands in for them here too.
        if (com.jwlei.nebula.ui.AlphabetLook.lettered(prefs)) {
            val column = com.jwlei.nebula.ui.AlphabetScrollerView(context).apply {
                onLeft = left
                cropped = whole == null
                val pad = dp(FAST_SCROLL_PAD_DP)
                setPadding(0, pad, 0, pad)
                val alphabet = com.jwlei.nebula.ui.LabelSections.alphabet()
                // Every letter with apps under it, so none shows faded.
                val all = alphabet.mapIndexed { index, letter ->
                    com.jwlei.nebula.ui.FastScrollMath.Section(letter, index)
                }
                // Nebula: with the folders' icon over them, as the list has
                // folders at its top. The private space's is past the last
                // letter there is room for.
                val icon = com.jwlei.nebula.ui.FastScrollMath.Section(
                    com.jwlei.nebula.ui.SectionMark.FOLDERS, 0
                ).takeIf { com.jwlei.nebula.ui.DrawerLetters.marksFolders(prefs) }
                sections = { drawerList?.sections() ?: (listOfNotNull(icon) + all) }
                setColors(
                    LabelStyler.parseColor(prefs.drawer.drawerAlphabetColor, resolved.text), accent,
                    com.jwlei.nebula.ui.FastScrollMath.bubbleInk(accent)
                )
                look = letterLook(prefs)
                refresh()
            }
            drawerLetters = column
            if (pane?.folded == true) column.visibility = INVISIBLE
            column.layoutParams = LayoutParams(dp(FAST_SCROLL_WIDTH_DP), LayoutParams.MATCH_PARENT, edge)
            return column
        }
        return FastScrollPreview(
            context,
            thumb = accent,
            track = (FAST_SCROLL_TRACK_ALPHA shl 24) or (resolved.text and 0xFFFFFF),
            left = left
        ).apply { layoutParams = LayoutParams(dp(FAST_SCROLL_WIDTH_DP), LayoutParams.MATCH_PARENT, edge) }
    }

    // Nebula: the letters show here with Hide until used on too, as the plain
    // bar does: hidden, nothing set about them could be seen.
    private fun letterLook(prefs: LauncherPrefs) =
        com.jwlei.nebula.ui.AlphabetLook.of(prefs).copy(hideAtRest = false)

    // The drawer's search row (activity_launcher.xml's drawerSearchRow): the
    // field, styled as the Drawer search bar page sets it, and Nebula's
    // Search by index and Sort buttons on their sides of it.
    private fun drawerSearchRow(prefs: LauncherPrefs, text: Int): View {
        val field = newDrawerField(prefs, Styles.resolve(context, prefs).of(SurfaceId.DRAWER_SEARCH_BAR))
        val row = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            // The field's shadow reaches past it, as in the drawer
            // (DrawerController.castFieldShadow).
            clipChildren = false
            clipToPadding = false
            addView(field, LinearLayout.LayoutParams(0, dp(SEARCH_BAR_HEIGHT_DP), 1f))
        }
        padDrawerField(row, prefs)
        // Nebula: one inside the bar is drawn with the field.
        fun add(button: View, start: Boolean) = row.addView(
            button, if (start) 0 else row.childCount,
            LinearLayout.LayoutParams(dp(INDEX_BUTTON_DP), dp(INDEX_BUTTON_DP))
        )
        val index = com.jwlei.nebula.ui.IndexInBar.beside(prefs)
        if (index != com.jwlei.nebula.ui.DrawerIndexButton.OFF) {
            val start = index == com.jwlei.nebula.ui.DrawerIndexButton.START
            add(indexButton(text, INDEX_BUTTON_PADDING_DP), start)
        }
        // Outside the other where they share a side.
        when (sortInSearchRow(prefs)) {
            com.jwlei.nebula.ui.DrawerSortPlace.BAR_START -> add(sortButton(text), start = true)
            com.jwlei.nebula.ui.DrawerSortPlace.BAR_BESIDE_END -> add(sortButton(text), start = false)
            else -> Unit
        }
        return row
    }

    // The Sort button's place if it is by the search bar, which the tabs have
    // no say in; null for any other.
    private fun sortInSearchRow(prefs: LauncherPrefs) =
        com.jwlei.nebula.ui.DrawerSortPlace.of(prefs, hasTabs = false).takeIf { it.searchRow }

    // The tabs' row: the tabs, if any, and the Search by index and Sort
    // buttons on their sides of them, in the order activity_launcher.xml has
    // them; null while the drawer has no such row.
    private fun drawerTabsRow(prefs: LauncherPrefs, tabs: View?, text: Int): View? {
        if (!com.jwlei.nebula.ui.DrawerTabsRow.shows(prefs, tabs != null)) return null
        val index = com.jwlei.nebula.ui.DrawerSearchRow.besideTabs(prefs)
        val sort = com.jwlei.nebula.ui.DrawerSortPlace.of(prefs, tabs != null)
        val row = com.jwlei.nebula.ui.DrawerTabsRow(context)
        row.centered = prefs.drawer.drawerTabAlign == com.jwlei.nebula.ui.DrawerTabAlign.CENTER
        fun add(button: View) = row.addView(button, LayoutParams(dp(TABS_INDEX_WIDTH_DP), dp(INDEX_BUTTON_DP)))
        if (sort == com.jwlei.nebula.ui.DrawerSortPlace.TABS_START) add(sortButton(text))
        if (index == com.jwlei.nebula.ui.DrawerIndexButton.START) add(indexButton(text, TABS_INDEX_PADDING_DP))
        row.addView(tabs ?: FrameLayout(context), LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        if (index == com.jwlei.nebula.ui.DrawerIndexButton.END) add(indexButton(text, TABS_INDEX_PADDING_DP))
        if (sort == com.jwlei.nebula.ui.DrawerSortPlace.TABS_END) add(sortButton(text))
        return row
    }

    private fun sortButton(text: Int) = ImageView(context).apply {
        setImageResource(R.drawable.glyph_sort)
        scaleType = ImageView.ScaleType.CENTER
        imageTintList = android.content.res.ColorStateList.valueOf(
            androidx.core.graphics.ColorUtils.setAlphaComponent(text, TAB_TEXT_ALPHA)
        )
    }

    private fun indexButton(text: Int, paddingDp: Int) = ImageView(context).apply {
        setImageResource(R.drawable.glyph_index_search)
        scaleType = ImageView.ScaleType.FIT_CENTER
        val pad = dp(paddingDp)
        setPadding(pad, pad, pad, pad)
        imageTintList = android.content.res.ColorStateList.valueOf(
            androidx.core.graphics.ColorUtils.setAlphaComponent(text, TAB_TEXT_ALPHA)
        )
    }

    // The group tabs as DrawerController styles them, or none while the bar
    // is off or there is nothing to put on it.
    private fun drawerTabBar(
        prefs: LauncherPrefs,
        viewModel: LauncherViewModel,
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface,
        slots: List<DrawerTabSlot<com.jwlei.nebula.data.DrawerGroup>>,
        shownAt: Int
    ): View? {
        if (slots.isEmpty()) return null
        val tabs = android.view.LayoutInflater.from(context)
            .inflate(R.layout.preview_drawer_tabs, this, false) as com.jwlei.nebula.ui.DrawerTabs
        styleTabs(tabs, prefs, resolved)
        // All and the group tabs with their picked icons, Work and Private,
        // in the drawer's order (DrawerTabSlot).
        val glyph = com.jwlei.nebula.ui.TabIcons
        val icons = com.jwlei.nebula.ui.ItemIcons(context, viewModel)
        val allTab = com.jwlei.nebula.data.DrawerExtras.of(prefs).allTab
        val entries = slots.map { slot ->
            when (slot) {
                DrawerTabSlot.All -> Pair(DrawerTabSet.allName(context, prefs)) { icons.allTabIcon(allTab) }
                is DrawerTabSlot.Group -> Pair(slot.group.name) { groupTabIcon(icons, slot.group) }
                DrawerTabSlot.Work ->
                    Pair(context.getString(R.string.drawer_work)) { glyph.glyph(context, glyph.WORK) }
                DrawerTabSlot.Private ->
                    Pair(context.getString(R.string.drawer_private)) { glyph.glyph(context, glyph.PRIVATE) }
                DrawerTabSlot.New ->
                    Pair(context.getString(R.string.drawer_new)) { glyph.glyph(context, glyph.NEW) }
            }
        }
        val content = prefs.drawer.drawerTabContent
        entries.forEach { (label, icon) ->
            val tab = tabs.newTab()
            tab.text = if (content.showsLabel) label else null
            if (content.showsIcon) tab.icon = icon()
            tabs.addTab(tab, false)
        }
        tabs.press(resolved.text)
        tabs.getTabAt(shownAt)?.select()
        if (whole != null) switchTabs(tabs, slots, entries.map { it.first }, shownAt)
        return tabs
    }

    // Nebula: on its whole screen a tap shows the tab: its list, its dock and
    // its favorites row, and so where the bar is then.
    private fun switchTabs(
        tabs: com.jwlei.nebula.ui.DrawerTabs,
        slots: List<DrawerTabSlot<com.jwlei.nebula.data.DrawerGroup>>,
        names: List<CharSequence>,
        shownAt: Int
    ) {
        val pick = { at: Int ->
            drawerTabs.pick(DrawerPreviewTabs.keyOf(slots.getOrNull(at)))
            bound?.let { (prefs, viewModel) -> bind(PreviewKind.DRAWER, prefs, viewModel) }
            Unit
        }
        // A bar just made is at its start: the tab shown is brought into sight.
        tabs.doOnNextLayout { tabs.setScrollPosition(shownAt, 0f, true) }
        // Posted: the bar is made anew, not from inside its own tap.
        tabs.onPicked { at -> post { pick(at) } }
        onTabs(names, shownAt, pick)
    }

    // Nebula: a group tab's icon as the drawer draws it: the picture picked
    // for the group, else its name's glyph.
    private fun groupTabIcon(
        icons: com.jwlei.nebula.ui.ItemIcons,
        group: com.jwlei.nebula.data.DrawerGroup
    ): Drawable {
        val picked = icons.customFolderIcon(group.iconBase64, group.iconPack, group.iconName, group.iconRaw)
        return com.jwlei.nebula.ui.DrawerTabSet.groupIcon(context, group, picked)
    }

    // The bar's colours, alignment and selected-tab mark, as
    // DrawerController.applyStyle sets them.
    private fun styleTabs(
        tabs: com.jwlei.nebula.ui.DrawerTabs,
        prefs: LauncherPrefs,
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface
    ) {
        tabs.isInlineLabel = true
        tabs.tabGravity = when (prefs.drawer.drawerTabAlign) {
            com.jwlei.nebula.ui.DrawerTabAlign.START -> com.google.android.material.tabs.TabLayout.GRAVITY_START
            com.jwlei.nebula.ui.DrawerTabAlign.CENTER -> com.google.android.material.tabs.TabLayout.GRAVITY_CENTER
        }
        tabs.fit = com.jwlei.nebula.data.DrawerExtras.of(prefs).tabFit
        tabs.dress(prefs.drawer.drawerTabStyle, resolved.text, resolved.accent)
    }

    // The top row of apps over the list (FrequentAppsRowView), at the
    // grid's columns, pulled in by the drawer's side padding as the grid is;
    // null with the row off.
    // The strip over the list (DrawerSortBars): the sort button at its end,
    // or nothing when it is off. Nebula: or in the tabs' row or the
    // search bar's (drawerTabsRow, drawerSearchRow).
    private fun drawerSortBar(
        prefs: LauncherPrefs,
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface,
        hasTabs: Boolean
    ): FrameLayout? {
        val place = com.jwlei.nebula.ui.DrawerSortPlace.of(prefs, hasTabs)
        if (place != com.jwlei.nebula.ui.DrawerSortPlace.LIST) return null
        val bar = FrameLayout(context)
        bar.addView(
            sortButton(resolved.text),
            LayoutParams(
                dp(DRAWER_SORT_BUTTON_DP), dp(DRAWER_SORT_BUTTON_DP), Gravity.END or Gravity.CENTER_VERTICAL
            ).apply { marginEnd = dp(1) }
        )
        return bar
    }

    private fun matchWidth() =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    // The drawer's padding settings: the sides pull the columns in, the
    // top and bottom hold the rows off what is next to them, and a tab bar
    // has its own on its far side (DrawerAppsRoom).
    private fun applyDrawerPadding(prefs: LauncherPrefs) {
        val side = dp(prefs.drawer.drawerPaddingH)
        val tabs = drawerTabsView?.takeIf { drawerStack?.shows(DrawerPart.TABS) != false }
        val room = com.jwlei.nebula.ui.DrawerAppsRoom.of(prefs, tabs != null)
        val outside = dp(room.tabs)
        // Beside the letter column, as in the drawer.
        val letters = dp(com.jwlei.nebula.ui.AlphabetLook.roomDp(drawerListPrefs(prefs)))
        val left = prefs.drawer.drawerScrollSide == com.jwlei.nebula.ui.DrawerScrollSide.LEFT
        drawerItems?.setPadding(
            side + if (left) letters else 0, dp(room.over),
            side + if (left) 0 else letters, if (whole == null) dp(room.under) + dp(DRAWER_ROW_GAP_DP) else 0
        )
        drawerItems?.let { drawerLow?.setPadding(it.paddingLeft, 0, it.paddingRight, 0) }
        (drawerFoot?.layoutParams as? MarginLayoutParams)?.let { lp ->
            lp.bottomMargin = dp(room.under)
            drawerFoot?.layoutParams = lp
        }
        (tabs?.layoutParams as? MarginLayoutParams)?.let { lp ->
            lp.topMargin = if (drawerTabsBelow) 0 else outside
            lp.bottomMargin = if (drawerTabsBelow) outside else 0
            tabs.layoutParams = lp
        }
    }

    // The drawer's own column count, as the drawer works it out
    // (DrawerColumns), across the screen.
    private fun drawerColumns(prefs: LauncherPrefs): Int {
        return com.jwlei.nebula.ui.DrawerColumns.count(prefs, DrawerListSample.columnsWindow(context, whole))
    }

    // A list-style row: the icon with its name beside it
    // (item_drawer_app_row.xml).
    private fun drawerListRow(icon: Drawable, label: CharSequence): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            // Nebula: item_drawer_app_row.xml's padding.
            val side = resources.getDimensionPixelSize(R.dimen.space_ml)
            val pad = resources.getDimensionPixelSize(R.dimen.space_sm)
            setPadding(side, pad, side, pad)
        }
        val image = PreviewIcon(context, dp(DRAWER_LIST_ICON_DP), keepInsideSlot = false)
        image.setImageDrawable(icon)
        listIconViews += image
        row.addView(
            image,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        val text = com.jwlei.nebula.ui.FadingTextView(context)
        text.text = label
        text.maxLines = 1
        text.setPaddingRelative(resources.getDimensionPixelSize(R.dimen.space_md), 0, 0, 0)
        labelViews += text
        row.addView(text, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    private fun dominantColor(viewModel: LauncherViewModel, app: LaunchableApp): Int? =
        viewModel.appCatalog().dominantColorFor(app.userSerial, app.packageName, app.className)

    // Cache-shared drawables have exactly one bounds; every preview draw at
    // non-standard bounds must work on its own copy.
    private fun sampleApps(
        viewModel: LauncherViewModel,
        count: Int,
        from: List<LaunchableApp> = viewModel.visibleApps()
    ): List<Pair<LaunchableApp, Drawable>> {
        val catalog = viewModel.appCatalog()
        return from.asSequence()
            .mapNotNull { app -> catalog.iconFor(app)?.copied()?.let { app to it } }
            .take(count)
            .toList()
    }

    private fun Drawable.copied(): Drawable =
        constantState?.newDrawable(resources)?.mutate() ?: this

    // Icons share the row's top and a two-line label hangs below its icon,
    // as on the surfaces themselves (#346); centred, a one-line label's
    // icon sat lower than its two-line neighbour's.
    private fun newRow(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        clipChildren = false
    }

    // labelLines is the surface's own line limit, which the single-line
    // setting then narrows (LabelStyler remembers it per view).
    // keepInsideSlot stops the icon's box at the column's width, for the
    // surfaces whose own box stays inside its slot (the drawer, the dock and
    // the folder window, but not the desktop).
    private fun iconColumn(
        icon: Drawable,
        label: CharSequence,
        labelLines: Int = 1,
        keepInsideSlot: Boolean = false
    ): LinearLayout {
        val column = LinearLayout(context)
        column.orientation = LinearLayout.VERTICAL
        column.gravity = Gravity.CENTER_HORIZONTAL
        column.clipChildren = false
        val image = PreviewIcon(context, dp(ICON_BASE_DP), keepInsideSlot)
        image.setImageDrawable(icon)
        iconViews += image
        // The box is the surfaces' own (item_icon.xml and item_drawer_app.xml
        // declare 48dp), sized by tick, so the preview shows the size the
        // setting is about to produce. The width runs to the column so the
        // icon knows how much room its slot has.
        column.addView(
            image,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        val text = com.jwlei.nebula.ui.FadingTextView(context)
        text.text = label
        text.maxLines = labelLines
        text.gravity = Gravity.CENTER_HORIZONTAL
        // The real labels' sides (item_icon.xml, item_drawer_app.xml).
        text.setPadding(dp(2), 0, dp(2), 0)
        labelViews += text
        column.addView(
            text,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = resources.getDimensionPixelSize(R.dimen.icon_label_gap) }
        )
        return column
    }

    private fun slotParams(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

    // Centred, so a strip kept in the room its largest icons need (onMeasure)
    // sits in the middle of it.
    private fun stripParams(): LayoutParams =
        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL).apply {
            topMargin = dp(6)
            bottomMargin = dp(6)
        }

    private fun surfaceDrawable(
        resolved: com.jwlei.nebula.ui.theme.ResolvedSurface,
        defaultRadius: Float,
        surface: SurfaceId
    ): android.graphics.drawable.Drawable {
        val density = resources.displayMetrics.density
        val drawable = com.jwlei.nebula.ui.theme.SurfaceShapes.background(
            resolved.surface,
            resolved.cornerRadiiDp?.let { dpArr -> FloatArray(4) { dpArr[it] * density } },
            defaultRadius,
            surface
        )
        surfaceBg = drawable
        return drawable
    }


    // The drawer's fast scrollbar at rest, the thumb at the top: its track
    // and thumb as FastScrollerView draws them.
    private class FastScrollPreview(context: Context, thumb: Int, track: Int, private val left: Boolean) :
        View(context) {
        private val density = resources.displayMetrics.density
        private val trackPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = track }
        private val thumbPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = thumb }

        init {
            val pad = (TRACK_PAD_DP * density).toInt()
            setPadding(0, pad, 0, pad)
        }

        override fun onDraw(canvas: android.graphics.Canvas) {
            val top = paddingTop.toFloat()
            val bottom = (height - paddingBottom).toFloat()
            val thumbHeight = THUMB_HEIGHT_DP * density
            if (bottom - top < thumbHeight) return
            val centre = if (left) EDGE_INSET_DP * density else width - EDGE_INSET_DP * density
            val half = TRACK_WIDTH_DP * density / 2f
            canvas.drawRoundRect(centre - half, top, centre + half, bottom, half, half, trackPaint)
            val thumbHalf = half + THUMB_PAD_DP * density
            val bottomOfThumb = top + thumbHeight
            canvas.drawRoundRect(
                centre - thumbHalf, top, centre + thumbHalf, bottomOfThumb, thumbHalf, thumbHalf, thumbPaint
            )
        }

        private companion object {
            const val TRACK_PAD_DP = 12
            const val TRACK_WIDTH_DP = 6f
            const val THUMB_PAD_DP = 1f
            const val THUMB_HEIGHT_DP = 52f
            const val EDGE_INSET_DP = 3f
        }
    }

    // Lays its one child out at the width it asks for and, when that is
    // wider than the room here, draws it scaled down as a whole: a
    // miniature with the real proportions rather than a squeezed grid.
    // The frame keeps the child's unscaled height, so a change that only
    // widens it (more folder columns) never moves the list under the
    // finger tapping the columns bar.
    // childWidth lays the child out at exactly that width instead (the dock
    // and the drawer, at the screen's). Left to ask for its own, a row of
    // equal slots asks for its labels' full width, so a bigger label size
    // widened the row and shrank its icons (#390).
    // Nebula: maxHeight (0 for none) shrinks it further where it would stand
    // taller than that: the search window with a query typed is a screen
    // long, and left the page's rows no room under its preview. fitsRoom:
    // the height its page has for it now, where it says so, in its place;
    // fillsRoom: and it is as tall as that whatever is in it.
    private class FitWidthFrame(
        context: Context,
        private val keepsHeight: Boolean = true,
        private val childWidth: Int = 0,
        private val maxHeight: Int = 0,
        private val fitsRoom: Boolean = false,
        private val fillsRoom: Boolean = false
    ) : FrameLayout(context) {
        // How much shorter it is than its width alone would have it.
        var squeezed = 0
            private set

        // How much taller it would be with no more than its width to hold it
        // to, and what it holds that much taller.
        fun lacks(more: Int): Int = (((getChildAt(0).measuredHeight + more) * wide).toInt() - measuredHeight)
            .coerceAtLeast(0)
        private var wide = 1f

        init {
            clipChildren = false
            clipToPadding = false
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val child = getChildAt(0) ?: return super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            val unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            val width =
                if (childWidth > 0) MeasureSpec.makeMeasureSpec(childWidth, MeasureSpec.EXACTLY) else unspecified
            val room = MeasureSpec.getSize(widthMeasureSpec)
            // One that is scaled into its room takes the height it wants.
            child.measure(width, roomInside(room, heightMeasureSpec).takeIf { !fitsRoom } ?: unspecified)
            val fits = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED || child.measuredWidth <= room
            wide = if (fits) 1f else room / child.measuredWidth.toFloat()
            val told = PreviewRoom.inSpec(heightMeasureSpec).takeIf { fitsRoom }
            val most = told ?: maxHeight
            val tall = if (most > 0 && child.measuredHeight > 0) most / child.measuredHeight.toFloat() else 1f
            val scale = minOf(wide, tall)
            child.pivotX = 0f
            child.pivotY = 0f
            child.scaleX = scale
            child.scaleY = scale
            val kept = if (most > 0) minOf(child.measuredHeight, most) else child.measuredHeight
            val height = when {
                fillsRoom && told != null -> told
                keepsHeight -> kept
                else -> (child.measuredHeight * scale).toInt()
            }
            squeezed = (child.measuredHeight * wide).toInt() - (child.measuredHeight * scale).toInt()
            setMeasuredDimension(
                resolveSize((child.measuredWidth * scale).toInt(), widthMeasureSpec),
                resolveSize(height, heightMeasureSpec)
            )
        }

        // The height the page has for it (PreviewRoom.inSpec), as the child
        // laid out at its own width counts it.
        private fun roomInside(width: Int, heightMeasureSpec: Int): Int? {
            val most = PreviewRoom.inSpec(heightMeasureSpec) ?: return null
            val shrink = if (childWidth > 0) minOf(1f, width / childWidth.toFloat()) else 1f
            return MeasureSpec.makeMeasureSpec((most / shrink).toInt(), MeasureSpec.UNSPECIFIED)
        }

        override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
            val child = getChildAt(0) ?: return
            // Centred in whatever room this frame was given.
            val x = ((width - child.measuredWidth * child.scaleX) / 2f).toInt()
            val y = ((height - child.measuredHeight * child.scaleY) / 2f).toInt()
            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
        }
    }

    // A preview's icon: a square box at the size its surface draws, set by
    // tick. keepInsideSlot stops it at the width its column gives it, as the
    // real box stops at its slot or tile; otherwise it may overhang, as a big
    // desktop icon overhangs its cell.
    private class PreviewIcon(context: Context, initialBox: Int, private val keepInsideSlot: Boolean) :
        androidx.appcompat.widget.AppCompatImageView(context) {
        var box = initialBox
            set(value) {
                if (field == value) return
                field = value
                requestLayout()
            }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val room = MeasureSpec.getSize(widthMeasureSpec)
            val limited = keepInsideSlot && MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED
            val side = if (limited) minOf(box, room) else box
            setMeasuredDimension(side, side)
        }
    }

    private companion object {
        // At most this much of the screen's height (FitWidthFrame.maxHeight).
        const val SEARCH_MAX_HEIGHT = 0.3f

        // The bars' height until one is set, and side inset.
        const val SEARCH_BAR_HEIGHT_DP = 56
        const val SEARCH_BAR_INSET_DP = 16
        // The drawer field's start icon, hint and box, as the drawer has them.
        const val DRAWER_ICON_DP = 20
        const val DRAWER_ICON_GAP_DP = 12
        const val DRAWER_HINT_SP = 16f
        const val DRAWER_HINT_ALPHA = 0x8A
        const val DRAWER_STROKE_ALPHA = 0x5A
        const val DRAWER_BUTTON_DP = 36
        const val DRAWER_BUTTON_END_DP = 4
        // The gap under the drawer's rows, and the list style's rows and
        // their icon (item_drawer_app_row.xml).
        const val DRAWER_ROW_GAP_DP = 12
        // The drawer dock's apps in the preview, at most.
        const val DRAWER_DOCK_APPS = 4
        const val DRAWER_LIST_ROWS = 3
        // The rule under the favorites row.
        const val RULE_ALPHA = 0x33

        // The speed pill's own height and the space over it.
        const val MENU_SPEED_ROOM_DP = 36

        // About how tall a menu's row or a search result left out at rest is.
        const val LEFT_OUT_DP = 40

        // Of those, always there on a page (DrawerPreviewStack).
        const val DRAWER_LEAST_ROWS = 2

        // The previews that leave some out until they are enlarged.
        val LESS_AT_REST =
            setOf(PreviewKind.DRAWER, PreviewKind.ICON_ROW, PreviewKind.LIST, PreviewKind.SEARCH)
        const val DRAWER_LIST_ICON_DP = 40
        // The drawer's tab bar colours and bubble, its top row's rule, its
        // sort button and its fast scrollbar (DrawerController,
        // DrawerSortBars, activity_launcher.xml).
        const val TAB_TEXT_ALPHA = 0xB3
        const val DRAWER_SORT_BUTTON_DP = 48

        // The Search by index button beside the search bar, and beside the
        // tabs (styles DrawerIndexButton and DrawerIndexButton.Tabs).
        const val INDEX_BUTTON_DP = 48
        const val INDEX_BUTTON_PADDING_DP = 14
        const val TABS_INDEX_WIDTH_DP = 44
        const val TABS_INDEX_PADDING_DP = 12
        const val FAST_SCROLL_TRACK_ALPHA = 30
        const val FAST_SCROLL_WIDTH_DP = 32
        const val FAST_SCROLL_PAD_DP = 12
        // The stand-in notification picture a Dynamic badge shows here, and
        // the count a Numeric one does.
        const val SAMPLE_FACE_PX = 96
        const val SAMPLE_COUNT = 3
        // The icon box item_icon.xml and item_drawer_app.xml declare, which
        // every surface's icon size scales, and the top of the icon size bars.
        const val ICON_BASE_DP = 48
        const val MAX_ICON_SCALE = 2f
        const val ROOM_SHARE = 0.5f
        // The window's padding, its name's padding and its shadow
        // (popup_folder.xml).
        const val FOLDER_CARD_PAD_DP = 12
        const val FOLDER_TITLE_PAD_DP = 8
        const val FOLDER_ELEVATION_DP = 8
        // The real window's fallback radius.
        // The Home strip's height and the range of
        // desktop columns it mirrors, one icon per column.
        const val HOME_HEIGHT_DP = 144
        const val INK_SP = 16f
        const val INK_PAD_DP = 16
        const val DOCK_WALLPAPER_ABOVE_DP = 12
        const val HOME_MIN_COLS = 3
        const val HOME_MAX_COLS = 7
        // What a desktop icon keeps to its cell's edges (IconFitRoom).
        const val HOME_ITEM_PADDING_DP = 4
        // The Home strip's edge scrims and page indicator, and the pages
        // the indicator counts.
        const val HOME_SCRIM_DP = 28
        const val HOME_INDICATOR_DP = 24
        const val HOME_PREVIEW_PAGES = 3
        // The dock's background padding, its item and slot padding, and
        // its margin from the sides and the navigation bar
        // (LauncherActivity, BottomChrome); a navigation bar to stand in
        // before there are insets.
        const val DOCK_ITEM_PADDING_V_DP = 4
        const val DOCK_SLOT_PADDING_V_DP = com.jwlei.nebula.ui.DockContent.SLOT_PADDING_V_DP
        const val DEFAULT_NAV_DP = 24
        // The folder window's app count (popup_folder.xml, FolderPopup).
        const val FOLDER_COUNT_ALPHA = 0xB3
        const val FOLDER_COUNT_PAD_DP = 4
        // The icons beside the long-press menu.
        const val ICON_ROW_APPS = 3
        // The previews over an Icon size bar of their own.
        val ICON_SIZE_BARS = setOf(PreviewKind.ICONS, PreviewKind.DRAWER, PreviewKind.DOCK)
    }
}
