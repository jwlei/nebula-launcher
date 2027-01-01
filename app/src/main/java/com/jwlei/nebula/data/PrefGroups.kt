// One function a group.
@file:Suppress("TooManyFunctions")

package com.jwlei.nebula.data

import com.jwlei.nebula.search.WebProvider
import com.jwlei.nebula.ui.AnimationSpeed
import com.jwlei.nebula.ui.DragWaits
import com.jwlei.nebula.ui.BadgePosition
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DrawerPageEffect
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.DrawerIndexButton
import com.jwlei.nebula.ui.DrawerScrollSide
import com.jwlei.nebula.ui.DrawerScrollStyle
import com.jwlei.nebula.ui.DrawerTabAlign
import com.jwlei.nebula.ui.DrawerTabBar
import com.jwlei.nebula.ui.DrawerTabContent
import com.jwlei.nebula.ui.DrawerTabStyle
import com.jwlei.nebula.ui.DrawerTransition
import com.jwlei.nebula.ui.FolderMode
import com.jwlei.nebula.ui.FolderPreviewStyle
import com.jwlei.nebula.ui.FolderScroll
import com.jwlei.nebula.ui.HoldDelay
import com.jwlei.nebula.ui.IndicatorStyle
import com.jwlei.nebula.ui.LabelFont
import com.jwlei.nebula.ui.LaunchAnimation
import com.jwlei.nebula.ui.LockedLook
import com.jwlei.nebula.ui.PadlockPlace
import com.jwlei.nebula.ui.PopupMenuStyle
import com.jwlei.nebula.ui.ScrollEffect
import com.jwlei.nebula.ui.NavBarButtons
import com.jwlei.nebula.ui.StatusBarIcons
import com.jwlei.nebula.ui.theme.AccentColor
import com.jwlei.nebula.ui.theme.PaletteSourceMode
import com.jwlei.nebula.ui.theme.ThemeMode
import kotlinx.serialization.Serializable

// Nebula: LauncherPrefs' groups. A setting stands in the group its name starts
// with (dockRows in dock), or that of its page. Neither the store nor a backup
// knows the groups, so a setting can move to another.
//
// A group can have at most 245 settings, a Long or a Double counted twice: a
// JVM method takes 255 arguments, and copy takes each setting, a flag word for
// every 32, the object itself and a marker. One more still compiles, then the
// app crashes as the class loads. PrefRegistryTest keeps each group far below.

// The home screen: its grid, pages, edit mode and wallpaper.
@Serializable
data class HomePrefs(
    // Phone grid, 5 columns by 6 rows (see DeviceProfile).
    val gridRows: Int = 6,
    val gridCols: Int = 5,
    // WallpaperScrollMode name; "" is ON.
    val wallpaperScrollMode: String = "",
    val scrollEffect: ScrollEffect = ScrollEffect.NONE,
    val subgrid: Boolean = false,
    // Line by default.
    val pageIndicatorStyle: IndicatorStyle = IndicatorStyle.DOTS,
    // The indicator only shows while the page moves; off keeps it up.
    val pageIndicatorAutoHide: Boolean = true,
    // Indicator color; "" draws it in the labels' color, as the swipe
    // arrow is.
    val pageIndicatorColor: String = "",
    val infiniteScroll: Boolean = false,
    // A page left with nothing on it goes once a drag ends or the pager
    // leaves it; the home page and the page in view always stay.
    val removeEmptyPages: Boolean = true,
    // Workspace page padding in dp per axis. None across: the
    // columns span the whole width, 216px apiece on a 1080px phone.
    val desktopPaddingH: Int = 0,
    val desktopPaddingV: Int = 12,
    // Nebula: the room under the grid, apart from the one over it (ui/GridRoom);
    // -1: not set, less: not set and held (ui/RoomUnder).
    val desktopPaddingBottom: Int = -1,
    val desktopLocked: Boolean = false,
    // Unlocked from edit mode's padlock or the "locked" message, the layout
    // locks again after the next app launch or screen off (#539).
    val desktopAutoRelock: Boolean = true,
    // Placement drops may land on occupied cells (grid bounds still apply);
    // auto-placement (new apps, pins) keeps looking for free cells.
    val overlapWhenPlacing: Boolean = false,
    // Nebula: how strongly the home screen draws the wallpaper blurred, 0 =
    // off (ui/backdrop).
    val homeBgBlur: Int = 0,
    // Nebula: which home screen shows, and the A-Z list's settings, as one
    // JSON (modes/HomeScreens).
    val homeScreens: String = "",
    val showScrims: Boolean = false,
    val wallpaperZoom: Boolean = true,
    // New installs go on the home screen. On by default.
    val autoAddApps: Boolean = true,
    // Top drop-target bar (Remove / App info / Uninstall) during item drags.
    // Top drop-target bar (Remove / App info / Uninstall) during item drags.
    // Off by default: it was removed once by choice, so it returns opt-in.
    val dropTargets: Boolean = false,
    // Undo snackbar after a workspace item removal.
    val undoRemove: Boolean = true
)

// The dock.
@Serializable
data class DockPrefs(
    val dockCount: Int = 5,
    val dockEnabled: Boolean = true,
    // Dock rank space is page * dockCount + slot; extra pages swipe in place.
    val dockPages: Int = 1,
    // Nebula: rows of icons on each dock page that always show, 1 to 5
    // (DockRows).
    val dockRows: Int = 1,
    // Nebula: the dock's Expandable dock switch: a swipe up on the dock shows
    // the rows above the ones always showing (DockRows, ui/DockFold).
    val dockExpandable: Boolean = false,
    // Nebula: the rows of the whole dock once it is expanded, up to 5, read
    // only while dockExpandable is on and kept while it is off. 0 until the
    // switch is first turned on, which sets it (DockExpandable.expandableWrites).
    val dockExpandedRows: Int = 0,
    // Nebula: a swipe up on the folded dock expands it. Off, that swipe is the
    // home screen's own there too, and the dock is expanded by an action
    // (GestureAction.EXPAND_DOCK) or its menu (#47).
    val dockSwipeExpands: Boolean = true,
    // Nebula: the expanded dock folds after an app is launched from it.
    val dockCloseOnLaunch: Boolean = true,
    // Nebula: how dark and how blurred the home screen is behind the
    // expanded dock, in percent, 0 for not at all (ui/DockBehind). The
    // dock's own: nothing of the folders' is read for it.
    val dockBehindDim: Int = 40,
    val dockBehindBlur: Int = 0,
    val dockBgStyle: DockBgStyle = DockBgStyle.NONE,
    val dockBgOpacity: Float = 0.3f,
    // The dock background's corner radius, in dp.
    val dockBgRadius: Int = 14,
    // Nebula: its bottom corners round too at the bottom edge (DockPill).
    val dockBgPill: Boolean = false,
    val dockMargin: Int = 10,
    // Dock background runs flush to the window's bottom edge (no side or
    // bottom margins, square bottom corners), meeting the transparent nav
    // bar the way a draw-behind-navigation option reads. The window
    // itself is not edge-to-edge, so this is visual, not literal.
    val dockBgBehindNav: Boolean = false,
    // Off by default: dock icons go unlabelled.
    val dockLabels: Boolean = false,
    val dockIconScale: Float = 1f,
    // Nebula: the wallpaper's blur behind the dock, 0 = off (ui/backdrop).
    val dockBgBlur: Int = 0,
    val dockInfiniteScroll: Boolean = false,
    // When on, the dock follows iconScale and the dock scale slider hides.
    // On by default.
    val dockMatchDesktop: Boolean = true,
    // The dock draws over the workspace instead of reserving bottom space.
    val dockOverlay: Boolean = false,
    val dockAutoClose: Boolean = false,
    val dockRememberPosition: Boolean = false,
    // Extra padding inside the dock bar, in dp per axis.
    val dockPaddingH: Int = 0,
    val dockPaddingV: Int = 0
)

// The app drawer: its grid, tabs, scrollbar, search field and own folders.
@Serializable
data class DrawerPrefs(
    // Drawer tabs as "Name|key1,key2,..." entries; the All tab is implicit.
    val drawerGroups: Set<String> = emptySet(),
    val drawerStyle: DrawerStyle = DrawerStyle.VERTICAL_GRID,
    // 0 = derive from screen width (the pre-setting behavior).
    val drawerColumns: Int = 0,
    // Rows for the paged drawer style; 0 = derive from the sheet height.
    val drawerRows: Int = 0,
    // The landscape grid (#472), set apart from the portrait one as the
    // reference does. 0 = Auto: the portrait counts, scaled to the wider,
    // shorter window (DrawerController.columnCount / pageRows).
    val drawerColumnsLand: Int = 0,
    val drawerRowsLand: Int = 0,
    // Opening the drawer focuses search and shows the IME; the keyboard goes
    // back down with the sheet on close.
    val drawerAutoKeyboard: Boolean = true,
    // Paged drawer style only, the Horizontal Scroll group:
    // wrap past the last page, and the effect used between pages.
    val drawerInfiniteScroll: Boolean = false,
    // Nebula: and between its tabs; the home screen's until one is picked
    // (DrawerPageEffect, drawerEffect).
    val drawerPageEffect: DrawerPageEffect = DrawerPageEffect.SAME_AS_HOME,
    // How the drawer arrives.
    val drawerTransition: DrawerTransition = DrawerTransition.SLIDE_UP,
    // Where the group tab bar renders: TOP/BOTTOM/NONE (DrawerTabBar names).
    // NONE hides tabs entirely, so the drawer always shows the All list.
    val drawerTabBar: DrawerTabBar = DrawerTabBar.TOP,
    // What marks the selected tab: CLASSIC (a line under the label), LINE_ABOVE
    // (over it), BUBBLE (a pill behind it), OUTLINE (the pill's edge), DOT (a
    // dot under it) or TEXT (the label in the accent); DrawerTabStyle names.
    val drawerTabStyle: DrawerTabStyle = DrawerTabStyle.CLASSIC,
    // What each tab shows (DrawerTabContent names), and where the tabs sit
    // in their row (DrawerTabAlign names).
    val drawerTabContent: DrawerTabContent = DrawerTabContent.LABEL,
    val drawerTabAlign: DrawerTabAlign = DrawerTabAlign.START,
    // Nebula: the side of the drawer's tab bar the Search by index button
    // sits on (DrawerIndexButton names), and which of it and the search
    // field there are (DrawerSearchShow names).
    val drawerIndexButton: DrawerIndexButton = DrawerIndexButton.OFF,
    val drawerSearchShow: com.jwlei.nebula.ui.DrawerSearchShow = com.jwlei.nebula.ui.DrawerSearchShow.BAR,
    // A sideways swipe on the list stays on the tab: Swipe between tabs off.
    val drawerTabsNoSwipe: Boolean = false,
    val drawerTabsLoop: Boolean = false,
    // The top row over the drawer list: the recently opened apps.
    val drawerFrequentRow: Boolean = true,
    // Keep the scroll position across close/reopen instead of resetting to top.
    val drawerRememberPosition: Boolean = false,
    // Hide the drawer when an app is launched from it, which is the default;
    // false keeps it open behind the launched app.
    val drawerAutoClose: Boolean = true,
    // Nebula: left open so, Home pressed in the app closes it; false has Home
    // come back to it, as Back does (DrawerBehindLaunch).
    val drawerHomeCloses: Boolean = true,
    // FOLDER-type groups render before apps in the drawer grid; false merges
    // them into the list alphabetically.
    val drawerFoldersFirst: Boolean = true,
    // Auto-generate FOLDER groups from on-device app categories.
    val smartFolders: Boolean = true,
    // Smart folders the user deleted, or a fresh install left out as too big,
    // by name: regenerating on an install leaves them out. Turning Smart
    // Folders on again clears it.
    val smartFoldersDismissed: Set<String> = emptySet(),
    val drawerIconScale: Float = 1f,
    // Extra padding around the drawer's app list, in dp per axis: the
    // columns share out what the sides leave, the rows what top and bottom
    // leave.
    val drawerPaddingH: Int = 0,
    val drawerPaddingV: Int = 0,
    // Nebula: the room under the apps, apart from the one over them
    // (ui/DrawerAppsRoom); -1: not set, as much as over them, less: held.
    val drawerPaddingBottom: Int = -1,
    // Nebula: the room outside the tab bar, apart from the one round the apps
    // (ui/DrawerAppsRoom); -1: not set, the apps' own goes there.
    val drawerTabGap: Int = -1,
    // When on, the drawer follows iconScale and its scale slider hides. On
    // by default.
    val drawerMatchDesktop: Boolean = true,
    val drawerBgOpacity: Float = 1f,
    // How strongly the wallpaper blurs behind the open drawer, 0-100; 0 is
    // off, the default. Only offered where the phone can blur behind a
    // window (WindowBlur.isSupported).
    val drawerBgBlur: Int = 0,
    // Nebula: how dark the wallpaper is behind the open drawer, Search by
    // index and the full-screen search window, 0-100 (DrawerOpenCurve.scrimAlpha).
    val drawerBgDim: Int = 50,
    // On by default.
    val drawerFastScroller: Boolean = true,
    // Overscrolling past the bottom of the drawer list opens global search,
    // or Nebula's Search by index; Off by default (DrawerPullSearch).
    val drawerPullSearch: com.jwlei.nebula.ui.DrawerPullSearch = com.jwlei.nebula.ui.DrawerPullSearch.OFF,
    // Open App Drawer options, for a swipe up bound to the drawer: a
    // small arrow above the dock that hints at the swipe, and a haptic tick
    // when the swipe starts pulling the drawer in. The arrow starts off
    // and the tick on.
    val drawerSwipeIndicator: Boolean = false,
    val drawerSwipeHaptic: Boolean = true,
    // Fast-scroller active-letter color; "" follows the drawer accent.
    val drawerScrubberColor: String = "",
    // Nebula: the scrollbar or the letter column, on either side; the
    // letters' colour, "" for the drawer's text colour.
    val drawerScrollStyle: DrawerScrollStyle = DrawerScrollStyle.SCROLLBAR,
    val drawerScrollSide: DrawerScrollSide = DrawerScrollSide.RIGHT,
    val drawerAlphabetColor: String = "",
    // Nebula: the letter column's height (percent of the screen), hidden
    // until touched, a tick per letter, and the letter in a circle beside it.
    val drawerAlphabetHeight: Int = 60,
    val drawerAlphabetAutoHide: Boolean = false,
    val drawerAlphabetHaptic: Boolean = true,
    val drawerAlphabetBubble: Boolean = false,
    // How wide a strip takes the finger, in dp; the list makes room for it.
    val drawerAlphabetWidth: Int = 32,
    // The buttons inside the drawer search field (comma-joined
    // SearchBarChip names, see SearchBarButtons); "" = none. Play Store
    // until changed.
    val drawerActionButtons: String = "PLAY_STORE",
    val drawerSort: DrawerSort = DrawerSort.ALPHA,
    // The sort button at the top of the drawer's list. Off by default.
    val drawerSortButtons: Boolean = false,
    // On by default; it only shows with a work profile.
    val drawerWorkTab: Boolean = true,
    // Name of the group tab selected on open ("" = All), and whether the
    // implicit All tab is suppressed once groups exist.
    val drawerDefaultTab: String = "",
    val drawerHideAllTab: Boolean = false,
    val drawerLabels: Boolean = true,
    // Nebula: the wallpaper's blur behind the drawer's search bar, 0 = off
    // (ui/backdrop).
    val drawerSearchBarBgBlur: Int = 0,
    // Nebula: the drawer's later settings, its dock among them, as one JSON
    // (data/DrawerExtras).
    val drawerExtras: String = "",
    // Even row spacing, the drawer's own (labelEvenRows in labels).
    val drawerEvenRows: Boolean = false
)

// Search by index's letter tiles.
@Serializable
data class IndexPrefs(
    // Nebula: Search by index's letter tiles (IndexSearchPanel): their size as
    // a percent of a cell, the grid's columns and rows (0 = Auto, IndexGrid).
    val indexTileStyle: com.jwlei.nebula.ui.IndexTileStyle = com.jwlei.nebula.ui.IndexTileStyle.FILLED,
    val indexTileShape: com.jwlei.nebula.ui.IndexTileShape = com.jwlei.nebula.ui.IndexTileShape.ROUNDED,
    val indexTileSize: Int = IndexGrid.SIZE_MAX,
    val indexColumns: Int = 0,
    val indexRows: Int = 0,
    val indexTitle: Boolean = true,
    val indexTileShadow: Boolean = false
)

// Folders: their icons and the window they open in.
@Serializable
data class FolderPrefs(
    val folderLabels: Boolean = true,
    val folderPreviewStyle: FolderPreviewStyle = FolderPreviewStyle.GRID,
    // Draw the first member large in the preview, remaining members small.
    val folderPrioritizeFirst: Boolean = false,
    // 0 = derive from member count.
    val folderColumns: Int = 0,
    val folderCloseOnLaunch: Boolean = true,
    // Scale of member icons inside the open folder window; matchDesktop
    // follows iconScale instead and hides the slider.
    val folderIconScale: Float = 1f,
    val folderMatchDesktop: Boolean = false,
    // Title text in the open folder window (the edit button stays).
    val folderShowName: Boolean = true,
    // The folder window's app count, between its name and its menu button.
    val folderShowCount: Boolean = false,
    // WINDOW = anchored popup card; IMMERSIVE = full-screen folder (FolderMode).
    val folderMode: FolderMode = FolderMode.WINDOW,
    // Drop shadow under the folder card. Off flattens it onto the wallpaper,
    // which is what a translucent folder surface usually wants.
    val folderShadow: Boolean = true,
    // Nebula: what lies behind an open folder (ui/FolderBehind): its shade
    // in percent, DIM_AUTO until it is set, and its blur in percent. Over the
    // home screen; the drawer's own are in DrawerExtras (FolderBehindBeside).
    val folderDim: Int = com.jwlei.nebula.ui.FolderBehind.DIM_AUTO,
    val folderBehindBlur: Int = 0,
    // Nebula: dp added inside the open folder's card, at the sides and at
    // the top and bottom, as the drawer's padding (0 = the card as it was).
    val folderPaddingH: Int = 0,
    val folderPaddingV: Int = 0,
    // Nebula: dp between the open folder card's edge and its content, at
    // the sides and at the top and bottom (12 = the card as it was).
    val folderMarginH: Int = com.jwlei.nebula.ui.FolderSpacing.MARGIN_DEFAULT,
    val folderMarginV: Int = com.jwlei.nebula.ui.FolderSpacing.MARGIN_DEFAULT,
    // Nebula: the wallpaper's blur behind an open folder's card, 0 = off
    // (ui/backdrop).
    val folderBgBlur: Int = 0,
    // The open folder's window as glass in place of its colour and shadow:
    // OFF, or CLEAR for glass as folderGlassFrost and folderGlassTint set it.
    // FROSTED and SMOKED are the styles it had before those two, read as
    // their Frost and Tint until one changes (GlassPrefs.folder).
    val folderGlass: IconGlass = IconGlass.OFF,
    // How frosted the window's glass is, 0 (clear) to 100 (frosted).
    val folderGlassFrost: Int = 0,
    // The colour over the window's glass as ARGB hex, its opacity in it;
    // "" = none.
    val folderGlassTint: String = "",
    // How much the window's glass blurs what lies behind it, in percent,
    // where the phone blurs (FolderBlur); 0 = none.
    val folderGlassBlur: Int = 0,
    // VERTICAL scrolls the folder grid; HORIZONTAL, the default, pages it
    // (FolderScroll).
    val folderScroll: FolderScroll = FolderScroll.HORIZONTAL,
    // Nebula: which side of its icon an app's label is on in an open folder.
    val folderLabelAt: com.jwlei.nebula.ui.FolderLabelAt = com.jwlei.nebula.ui.FolderLabelAt.BELOW,
    // IconShape name clipping the folder preview plate; "" = the default
    // rounded plate.
    val folderIconShape: String = "",
    // 2dp FOLDER-accent stroke around the plate.
    val folderIconOutline: Boolean = false,
    // Plate uses the resolved FOLDER window surface instead of the
    // translucent default plate.
    val folderMatchWindowColor: Boolean = false,
    // The folder icon plate while it doesn't match the window; "" = the
    // see-through white default.
    val folderPlateColor: String = "",
    // Badge folder icons with the summed unread count of their members.
    // Nebula: on, as whoever turns badges on expects them on folders too.
    val folderBadges: Boolean = true,
    // Even row spacing, the folders' own (labelEvenRows in labels).
    val folderEvenRows: Boolean = false
)

// App icons, wherever they show.
@Serializable
data class IconPrefs(
    val iconScale: Float = 1f,
    val iconPack: String = "",
    val iconShape: IconShape = IconShape.SYSTEM,
    // JSON CustomShapeSpec backing IconShape.CUSTOM; "" = default 25% ROUND.
    val iconShapeCustom: String = "",
    // ReshapeLegacy name (OFF/AUTO/ON); "" is OFF. ON additionally bakes a
    // plate behind raw legacy icons ("Reshape legacy icons"), on out of the box.
    val reshapeLegacy: String = "ON",
    // Normalize icon size (#332): with Reshape legacy Off, legacy icons and
    // a pack's art shrink to the Material icon guidelines. On out of the
    // box, as in the reference.
    val iconNormalization: Boolean = true,
    // On by default. The shadow falls outside the icon, which keeps
    // its size (ShadowedIconDrawable).
    val iconShadow: Boolean = true,
    // Icon backgrounds as glass: OFF, or CLEAR for glass as iconGlassFrost
    // and iconGlassTint set it. FROSTED and SMOKED are the styles from before
    // those two, read as their Frost and Tint until one changes
    // (GlassPrefs.icons).
    val iconGlass: IconGlass = IconGlass.OFF,
    // How frosted the icons' glass is, 0 (clear) to 100 (frosted).
    val iconGlassFrost: Int = 0,
    // The colour over the icons' glass as ARGB hex, its opacity in it;
    // "" = none.
    val iconGlassTint: String = "",
    // A short bar under any icon that has a swipe action bound. An icon swipe
    // is invisible without it, so it stays on by default; it only ever draws
    // on icons that actually carry one.
    val iconSwipeIndicator: Boolean = true,
    // Draw adaptive icons' monochrome layer, palette-tinted (API 33+).
    val themedIcons: Boolean = false,
    // Synthesize a monochrome layer for apps that ship none (D8). On, so
    // Themed icons alone themes every app.
    val themedIconsAutogen: Boolean = true,
    // Nebula: the themed icons' colours and plate, as one JSON
    // (data/ThemedIconLook).
    val themedIconLook: String = ""
)

// The names under icons; the dock, the drawer and folders have their own switch.
@Serializable
data class LabelPrefs(
    val showLabels: Boolean = true,
    val labelSize: Int = 12,
    // Per-context (dock/drawer/folder) label overrides as one JSON document
    // (see ui/LabelConfig); "" = every context inherits the desktop labels.
    val labelConfig: String = "",
    // "" = default white; else #AARRGGBB.
    val labelColor: String = "",
    val labelShadow: Boolean = false,
    // Nebula: the shadow under text drawn on the wallpaper (LabelShadow):
    // its colour, "" for each place's own dark one, and how strong, 50 as
    // it always was.
    val labelShadowColor: String = "",
    val labelShadowStrength: Int = 50,
    val labelFont: LabelFont = LabelFont.DEFAULT,
    // One line everywhere by default: a wrapped name reads as a
    // broken word ("OpenWeathe" over "r"). Per-surface overrides in
    // labelConfig can still allow two lines.
    val labelSingleLine: Boolean = true,
    // With two-line labels, drawer and folder rows keep room for a second
    // line even when none of their labels wraps, so every row of icons is
    // spaced the same (#347). Off by default. labelEvenRows is v0.2.9's one
    // switch for both, read as both until either page's switch is used
    // (LabelStyler.evenRowsWrites).
    val labelEvenRows: Boolean = false
)

// Notification badges.
@Serializable
data class BadgePrefs(
    val badges: Boolean = false,
    // DOTS/NUMERIC/DYNAMIC; "" is DOTS.
    val badgeStyle: String = "",
    // Empty = badges on every app; else only these "userSerial/pkg/cls" keys.
    val badgeApps: Set<String> = emptySet(),
    val badgeColor: String = "",
    val badgePosition: BadgePosition = BadgePosition.TOP_RIGHT,
    val badgeScale: Float = 1f,
    // Numeric dots' number color; "" = white.
    val badgeTextColor: String = "",
    // Numeric dots' corners, 0 = square .. 100 = round (Corner radius).
    val badgeCornerRadius: Int = BadgeLimits.CORNER_ROUND,
    // A thin dark ring around every badge (Outline).
    val badgeOutline: Boolean = true,
    // The badge centred near the icon's corner, half outside it (#250).
    val badgeOnCorner: Boolean = false,
    // Nebula: the dot on an app not opened since it was installed, and how
    // long it stays (NewApps.dotted). No notification, so not under badges.
    val newAppDot: Boolean = true,
    val newAppDotFades: NewAppDot = NewAppDot.NEVER
)

// Widgets on the home screen.
@Serializable
data class WidgetPrefs(
    val widgetOverlap: Boolean = false,
    // Inset in dp applied inside each widget's cell-derived frame.
    val widgetPadding: Int = 0,
    // Nebula: Grid precision, steps per cell across for widgets
    // (WidgetUnits); 0 is Same as icons.
    val widgetPrecision: Int = WidgetUnits.SAME_AS_ICONS,
    // Corner clip radius for widget host views in dp; 0 = no clip.
    val widgetCornerRadius: Int = 16
)

// Search, its window and the home screen's search bar.
@Serializable
data class SearchPrefs(
    // Nebula: the wallpaper's blur behind the home screen's search bar, 0 =
    // off (ui/backdrop).
    val searchBarBgBlur: Int = 0,
    // Nebula: off, search finds only what is on the phone: no web engine,
    // no "Search with" row, and Enter never leaves for the web.
    val searchWeb: Boolean = true,
    // Global search: web engine (WebProvider name) and per-provider toggles.
    val searchWebProvider: WebProvider = WebProvider.GOOGLE,
    // The search URL for the Custom engine, %s where the query goes.
    val searchWebCustomUrl: String = "",
    val searchContacts: Boolean = false,
    val searchShortcuts: Boolean = true,
    // Folder names (workspace and drawer groups) as search results. Off by
    // default.
    val searchFolders: Boolean = false,
    // Search window presentation: IMMERSIVE (full-screen, the original) or
    // WINDOW (floating rounded card).
    val searchWindowMode: SearchWindowMode = SearchWindowMode.IMMERSIVE,
    // App results as one horizontal strip instead of vertical rows. On by
    // default.
    val searchAppsOneRow: Boolean = true,
    // Contacts as cards with call/message actions instead of plain rows. On
    // by default; it only matters once contact search is on.
    val searchContactCards: Boolean = true,
    // Custom cards match by name and render as full cards in the results.
    val searchCards: Boolean = true,
    val searchCalculator: Boolean = true,
    // Apps hidden from the drawer still turn up in search. Off by default.
    val searchHiddenApps: Boolean = false,
    // Nebula: a hidden app found there, or in Search by index, carries a mark
    // (HiddenMark).
    val searchHiddenBadge: Boolean = true,
    // Recent searches: kept and shown in the empty search window (#368).
    val searchHistory: Boolean = true,
    // The recently opened apps in the empty search window (#509).
    val searchRecentApps: Boolean = true,
    // Sets IME_FLAG_NO_PERSONALIZED_LEARNING on the search field. On by
    // default.
    val searchPrivateKeyboard: Boolean = true,
    // The "Search" text in the search window's empty field (#324), as the
    // drawer field's own switch. On by default.
    val searchWindowHint: Boolean = true,
    // Nebula: how dark and how blurred the home screen is behind the floating
    // search window, in percent (SearchBehind).
    val searchBehindDim: Int = 40,
    val searchBehindBlur: Int = 50,
    // Replace (the search-bar menu): an app widget standing in for the
    // built-in desktop bar. 0 = the built-in bar. The id dies with the host,
    // so a restore keeps the provider and re-binds.
    val searchBarWidgetId: Int = 0,
    val searchBarWidgetProvider: String = "",
    // Which alternate-target chips the results row offers, in order
    // (SearchChip names); "" = the built-in four, "NONE" = no presets.
    val searchChips: String = "",
    // Desktop/drawer search bar configuration as one JSON document (see
    // ui/SearchBarConfig); "" = defaults (no desktop bar, local drawer filter).
    val searchBarConfig: String = ""
)

// Gestures, the Home button and how the screen locks.
@Serializable
data class GesturePrefs(
    val gestureBindings: Set<String> = emptySet(),
    // Expand notifications option (the gear by Swipe down): a tick as
    // a swipe down pulls the shade. On by default.
    val swipeDownHaptic: Boolean = true,
    // Screen-lock mechanism: ACCESSIBILITY (default), DEVICE_ADMIN or ROOT.
    val lockMethod: LockMethod = LockMethod.ACCESSIBILITY,
    // Home re-press action (HomeButtonAction); "" = nothing.
    // The app drawer by default.
    val homeButtonAction: String = "OPEN_DRAWER",
    // On: the first home press returns to the main page and only a second one
    // runs the action (the behavior before this pref existed). Off runs the
    // action straight away, wherever the workspace was.
    val homeButtonOnMainPage: Boolean = true,
    // On (the default): Home from an app, from recents or the screen turning
    // off goes to the default page. Off keeps the page the user left (#317).
    val homeReturnToDefaultPage: Boolean = true,
    // Nebula: how long a hold takes to open a menu, and to start a drag, in
    // ms from the press; 0 is Android's own time, and a drag that starts with
    // the menu. The waits of a drag under way are quicker or slower together
    // (ui/HoldDelay).
    val holdMenuMs: Int = 0,
    val holdDragMs: Int = 0,
    // And to open a padlock (ui/PadlockButton).
    val holdUnlockMs: Int = HoldDelay.UNLOCK_MS,
    val dragWaits: DragWaits = DragWaits.NORMAL
)

// The long-press menu.
@Serializable
data class MenuPrefs(
    // Nebula: the wallpaper's blur behind the menu, 0 = off (ui/backdrop).
    val popupBgBlur: Int = 0,
    // Notification title/text lines at the top of the item popup menu.
    val popupNotifications: Boolean = true,
    // App-shortcut rows render inside a rounded inner card (C3). On by
    // default.
    val popupCardBg: Boolean = true,
    // "Visually group shortcuts": the shortcut and notification rows
    // stand apart from the menu as tiles of their own.
    val popupGroupShortcuts: Boolean = false,
    // The menu's own actions (Remove, Widgets, App info...) as one row of
    // icons, named by their tooltips, instead of a labelled row each.
    val popupActionIcons: Boolean = false,
    // Nebula: how rows that Lock home or Lock drawer blocks show in the menus
    // (ui/LockableAction), and where the padlock they bring up does.
    val lockedLook: LockedLook = LockedLook.PADLOCK,
    val padlockPlace: PadlockPlace = PadlockPlace.IN_PLACE,
    // Long-press menu layout (ui/PopupMenuStyle name): BLOCK/PILLS/ANDROID12/CARD.
    val popupStyle: PopupMenuStyle = PopupMenuStyle.BLOCK,
    // Optional popup rows (ui/NebulaPopupMenu PopupRows tokens, comma
    // joined). "" = defaults; "NONE" = explicitly none.
    val popupItemsHome: String = "",
    val popupItemsDrawer: String = ""
)

// Light and dark, the palette and each surface's own style.
@Serializable
data class ColorPrefs(
    // Nebula: the wallpaper's blur behind cards, 0 = off (ui/backdrop).
    val cardsBgBlur: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    // Nebula: Settings' colours, Nebula's own by default (the row's
    // Default), whatever the launcher's look or the wallpaper.
    val settingsColors: com.jwlei.nebula.ui.theme.SettingsColors =
        com.jwlei.nebula.ui.theme.SettingsColors.NEBULA,
    // SCHEDULE mode's dark window, minutes since midnight; end < start wraps
    // past midnight (defaults: 19:00-07:00).
    val themeScheduleStart: Int = 1140,
    val themeScheduleEnd: Int = 420,
    val accentColor: AccentColor = AccentColor.BLUE,
    val accentCustom: String = "",
    // Style engine: where tonal palettes come from (SYSTEM/WALLPAPER/CUSTOM),
    // the CUSTOM seed as #RRGGBB, and per-surface overrides as one JSON
    // document (see ui/theme/StyleConfig).
    val paletteSource: PaletteSourceMode = PaletteSourceMode.SYSTEM,
    val paletteSeed: String = "",
    val styleConfig: String = ""
)

// The system bars, turning and animations.
@Serializable
data class ScreenPrefs(
    // Master animation kill switch consulted via ui/Animations.enabled.
    val disableAnimations: Boolean = false,
    // Playback speed multiplier (ui/AnimationSpeed): RELAXED or FAST.
    val animationSpeed: AnimationSpeed = AnimationSpeed.RELAXED,
    // App-launch transition style (ui/LaunchAnimation name). REVEAL is the
    // pre-phase-6 clip-reveal behavior; Adaptive icon is the default.
    val launchAnimation: LaunchAnimation = LaunchAnimation.ADAPTIVE_ICON,
    val hideStatusBar: Boolean = false,
    // Nebula: the icons follow what is under the bars (the open drawer or
    // search, else the wallpaper) until another choice is made; the theme's
    // left them dark over a dark wallpaper or panel in light mode.
    val darkStatusIcons: StatusBarIcons = StatusBarIcons.WALLPAPER,
    val transparentNav: Boolean = true,
    // Nav bar button tint (ui/NavBarButtons); AUTO follows the theme.
    val navBarButtons: NavBarButtons = NavBarButtons.WALLPAPER,
    // The status bar's twin of transparentNav: off paints it black over the
    // wallpaper instead of letting the wallpaper through.
    val transparentStatus: Boolean = true,
    // HomeOrientation name (DEFAULT/AUTO_ROTATE/PORTRAIT/LANDSCAPE); "" is
    // DEFAULT.
    val homeOrientation: String = ""
)

// The feed page.
@Serializable
data class FeedPrefs(
    // Feed page (Phase 7): master toggle, the left-edge-swipe open path, and
    // which built-in sections/cards render. Calendar/contacts stay off by
    // default because they are permission-gated. The page itself starts on.
    val feedEnabled: Boolean = true,
    val feedEdgeSwipe: Boolean = true,
    val feedShowSearch: Boolean = true,
    // The wallpaper's blur behind the feed page, as drawerBgBlur is the
    // drawer's; 0 is off, the default.
    val feedBgBlur: Int = 0,
    // The shade over the wallpaper behind the feed, an ARGB string;
    // "" is the default, half-opaque black (Pref.FEED_SHADE_DEFAULT).
    val feedShadeColor: String = "",
    // The buttons at the feed bar's right end, as drawerActionButtons; the
    // date and Settings (the Feed page) until changed.
    val feedBarButtons: String = "DATE,SETTINGS",
    val feedShowMedia: Boolean = true,
    val feedShowCalendar: Boolean = false,
    val feedShowContacts: Boolean = false
)

// Hidden and private apps.
@Serializable
data class PrivacyPrefs(
    val hiddenApps: Set<String> = emptySet(),
    // Nebula: apps behind the phone's lock (ui/AppLock), keyed as hiddenApps;
    // whether search has a row that opens them, and how long an unlock holds.
    val lockedApps: Set<String> = emptySet(),
    val privateAppsInSearch: Boolean = false,
    val unlockLasts: UnlockLasts = UnlockLasts.MINUTE,
    // Nebula: which shortcuts of an app are listed, and their order (ShortcutMenus).
    val shortcutMenus: String = ""
)

// Labs' switches.
@Serializable
data class LabsPrefs(
    // Labs' switches.
    // The app's component name in its edit sheet, for icon theme makers.
    val labsShowComponent: Boolean = false,
    // Export PNG in a desktop item's long-press menu.
    val labsExportPng: Boolean = false,
    // The grid pickers offer GridLimits' big sizes.
    val labsBigGrid: Boolean = false
)

// General settings: how Settings itself works, and the two locks.
@Serializable
data class AppPrefs(
    // Lock home and Lock drawer (ui/settings/LockButtons) first on Settings'
    // main list; off, first on the General settings page instead.
    val lockButtonsOnTop: Boolean = true,
    // Lock home and Lock drawer are one lock, with one Relock automatically
    // (ui/OneLock).
    val oneLock: Boolean = false,
    // A hold on a row of Settings puts it back to its default
    // (ui/settings/HoldToReset).
    val holdToReset: Boolean = false
)

// A copy with one group changed: prefs.withDock { copy(dockRows = 2) }.

inline fun LauncherPrefs.withHome(change: HomePrefs.() -> HomePrefs): LauncherPrefs = copy(home = home.change())

inline fun LauncherPrefs.withDock(change: DockPrefs.() -> DockPrefs): LauncherPrefs = copy(dock = dock.change())

inline fun LauncherPrefs.withDrawer(change: DrawerPrefs.() -> DrawerPrefs): LauncherPrefs =
    copy(drawer = drawer.change())

inline fun LauncherPrefs.withIndex(change: IndexPrefs.() -> IndexPrefs): LauncherPrefs = copy(index = index.change())

inline fun LauncherPrefs.withFolders(change: FolderPrefs.() -> FolderPrefs): LauncherPrefs =
    copy(folders = folders.change())

inline fun LauncherPrefs.withIcons(change: IconPrefs.() -> IconPrefs): LauncherPrefs = copy(icons = icons.change())

inline fun LauncherPrefs.withLabels(change: LabelPrefs.() -> LabelPrefs): LauncherPrefs = copy(labels = labels.change())

inline fun LauncherPrefs.withBadge(change: BadgePrefs.() -> BadgePrefs): LauncherPrefs = copy(badge = badge.change())

inline fun LauncherPrefs.withWidgets(change: WidgetPrefs.() -> WidgetPrefs): LauncherPrefs =
    copy(widgets = widgets.change())

inline fun LauncherPrefs.withSearch(change: SearchPrefs.() -> SearchPrefs): LauncherPrefs =
    copy(search = search.change())

inline fun LauncherPrefs.withGestures(change: GesturePrefs.() -> GesturePrefs): LauncherPrefs =
    copy(gestures = gestures.change())

inline fun LauncherPrefs.withMenu(change: MenuPrefs.() -> MenuPrefs): LauncherPrefs = copy(menu = menu.change())

inline fun LauncherPrefs.withColors(change: ColorPrefs.() -> ColorPrefs): LauncherPrefs = copy(colors = colors.change())

inline fun LauncherPrefs.withScreen(change: ScreenPrefs.() -> ScreenPrefs): LauncherPrefs =
    copy(screen = screen.change())

inline fun LauncherPrefs.withFeed(change: FeedPrefs.() -> FeedPrefs): LauncherPrefs = copy(feed = feed.change())

inline fun LauncherPrefs.withPrivacy(change: PrivacyPrefs.() -> PrivacyPrefs): LauncherPrefs =
    copy(privacy = privacy.change())

inline fun LauncherPrefs.withLabs(change: LabsPrefs.() -> LabsPrefs): LauncherPrefs = copy(labs = labs.change())

inline fun LauncherPrefs.withApp(change: AppPrefs.() -> AppPrefs): LauncherPrefs = copy(app = app.change())
