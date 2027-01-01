package com.jwlei.nebula.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.jwlei.nebula.search.WebProvider
import com.jwlei.nebula.ui.AnimationSpeed
import com.jwlei.nebula.ui.BadgePosition
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DragWaits
import com.jwlei.nebula.ui.DrawerAppsRoom
import com.jwlei.nebula.ui.DrawerPageEffect
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.DrawerIndexButton
import com.jwlei.nebula.ui.DrawerOpenCurve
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
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.AbstractDecoder
import kotlinx.serialization.encoding.AbstractEncoder
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule

// One setting's new value, for writing several in a single store edit
// (LauncherPreferences.setAll): one emission, so the icons re-render once.
// Nebula: open for a write that changes only part of what is stored (PartWrite).
open class PrefWrite<T : Any>(val spec: PrefSpec<T>, val value: T) {
    internal open fun into(target: MutablePreferences) = spec.write(target, value)
}

// A setting as it is stored. It fills the field named after its key
// ("grid_rows" is gridRows) in one of LauncherPrefs' groups, and its default
// is that field's own.
sealed class PrefSpec<T : Any> {

    abstract val key: Preferences.Key<*>

    // The field this setting fills. No two groups have one of the same name.
    val field: String by lazy {
        key.name.split('_').let { words ->
            words.first() + words.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }
        }
    }

    // The value held to its range, for a number that has one.
    open fun clamped(value: T): T = value

    // A value of the setting's own type, for LauncherPreferences.set.
    internal abstract fun write(target: MutablePreferences, value: T)

    // The value as the store holds it, for LauncherPrefs' serializer
    // (PrefStoreFormat): null when nothing is stored.
    internal abstract fun stored(values: Preferences): Any?

    internal abstract fun store(target: MutablePreferences, raw: Any)
}

// A setting stored as what it is: a flag, a number, a string, a set of
// strings.
open class StoredPref<T : Any> internal constructor(override val key: Preferences.Key<T>) : PrefSpec<T>() {

    override fun write(target: MutablePreferences, value: T) {
        target[key] = clamped(value)
    }

    override fun stored(values: Preferences): Any? = values[key]?.let(::clamped)

    // From LauncherPrefs' own serializer, which hands every field over as
    // Any: a spec of the wrong type for its field fails PrefRegistryTest.
    @Suppress("UNCHECKED_CAST")
    override fun store(target: MutablePreferences, raw: Any) = write(target, raw as T)
}

private class RangedPref<T>(
    key: Preferences.Key<T>,
    private val range: ClosedRange<T>
) : StoredPref<T>(key) where T : Any, T : Comparable<T> {
    override fun clamped(value: T): T = value.coerceIn(range)
}

// A setting that is one of an enum's values, stored as the value's name. The
// name is turned back into the value by the enum's own serializer
// (SettingEnumSerializer), the same way in the store and in a backup.
class ChoicePref<E : Enum<E>> internal constructor(
    override val key: Preferences.Key<String>,
    val choices: List<E>
) : PrefSpec<E>() {

    override fun write(target: MutablePreferences, value: E) {
        target[key] = value.name
    }

    override fun stored(values: Preferences): Any? = values[key]

    override fun store(target: MutablePreferences, raw: Any) {
        target[key] = raw as String
    }
}

// Every setting, once. A new one is a field in its group (PrefGroups.kt, with
// its default) and a line here; reading, backup, restore, reset and
// LauncherPreferences.set all follow from the two. The key strings are the
// stored format: renaming one orphans what users have saved under it.
object Pref {
    const val ICON_PERCENT_MIN = 50
    private const val ICON_SCALE_MIN = ICON_PERCENT_MIN / 100f
    private const val ICON_SCALE_MAX = 2f
    private const val BADGE_SCALE_MIN = 0.6f
    private const val BADGE_SCALE_MAX = 1.6f
    private const val DOCK_COUNT_MIN = 3
    private const val SHADOW_STRENGTH_MAX = 100
    private const val DESKTOP_PADDING_MAX = 48
    // Nebula: padding below 0 draws a background in closer to what it holds
    // (dock, folders), down to none at all.
    const val PADDING_MIN = -16
    // The drawer's letter column, as a share of the screen's height.
    const val ALPHABET_HEIGHT_MIN = 30
    const val ALPHABET_HEIGHT_MAX = 100
    // Its width in dp: from a strip a letter just fits, to a full touch target.
    const val ALPHABET_WIDTH_MIN = 20
    const val ALPHABET_WIDTH_MAX = 48
    // Up to the room a dock of a few icons needs to be no wider than them.
    private const val DOCK_MARGIN_MAX = 96
    private const val WIDGET_PADDING_MAX = 24
    private const val WIDGET_PRECISION_MAX = 8
    // Nebula: as far as a surface's Corner radius goes (SurfaceTemplate.CORNER_MAX),
    // which one widget's own corner on its page has too.
    const val WIDGET_RADIUS_MAX = 64
    // Up to the dock's Full (DockPill.FULL_DP), over square bottom corners.
    private const val DOCK_BG_RADIUS_MAX = 40
    private const val LABEL_SIZE_MIN = 9
    private const val LABEL_SIZE_MAX = 18
    private const val DAY_LAST_MINUTE = 1439

    // Dock pages; the settings slider reads it too.
    const val DOCK_PAGES_MAX = 5

    // Background blur, in tenths (BlurTenths) of a dp: 320 is 32dp, the
    // widest WindowBlur and BackdropStore draw. The settings sliders show it
    // as a share of that. A value stored above it, from before, reads as it.
    const val BG_BLUR_MAX_DP = 32
    const val BG_BLUR_MAX = BG_BLUR_MAX_DP * BlurTenths.PER_PERCENT
    // The feed page's shade while feedShadeColor is Default: black at half.
    const val FEED_SHADE_DEFAULT = 0x80000000.toInt()
    // Its opacity moves in fives, as the setting sliders do.
    const val FEED_SHADE_STEP = 5

    private val specs = mutableListOf<PrefSpec<*>>()
    val all: List<PrefSpec<*>> get() = specs

    private fun <T : Any> add(spec: StoredPref<T>): StoredPref<T> = spec.also(specs::add)

    private fun bool(key: String) = add(StoredPref(booleanPreferencesKey(key)))
    private fun text(key: String) = add(StoredPref(stringPreferencesKey(key)))
    private fun textSet(key: String) = add(StoredPref(stringSetPreferencesKey(key)))
    private fun int(key: String) = add(StoredPref(intPreferencesKey(key)))
    private fun int(key: String, range: IntRange) = add(RangedPref(intPreferencesKey(key), range))
    private fun float(key: String, range: ClosedFloatingPointRange<Float>) =
        add(RangedPref(floatPreferencesKey(key), range))

    // One of an enum's values, stored by name.
    private fun <E : Enum<E>> choice(key: String, choices: List<E>) =
        ChoicePref(stringPreferencesKey(key), choices).also(specs::add)

    val gridRows = int("grid_rows", 2..GridLimits.DESKTOP_BIG)
    val gridCols = int("grid_cols", 2..GridLimits.DESKTOP_BIG)
    val dockCount = int("dock_count", DOCK_COUNT_MIN..GridLimits.DOCK_WIDE)
    val iconScale = float("icon_scale", ICON_SCALE_MIN..ICON_SCALE_MAX)
    val showLabels = bool("show_labels")
    val wallpaperScrollMode = text("wallpaper_scroll_mode")
    val iconPack = text("icon_pack")
    val scrollEffect = choice("scroll_effect", ScrollEffect.entries)
    val iconShape = choice("icon_shape", IconShape.entries)
    val iconShapeCustom = text("icon_shape_custom")
    val subgrid = bool("subgrid")
    val badges = bool("badges")
    val badgeStyle = text("badge_style")
    val badgeApps = textSet("badge_apps")
    val hiddenApps = textSet("hidden_apps")
    // Nebula: apps behind the phone's lock (ui/AppLock), apart from the hidden ones.
    val lockedApps = textSet("locked_apps")
    val privateAppsInSearch = bool("private_apps_in_search")
    val unlockLasts = choice("unlock_lasts", UnlockLasts.entries)
    val shortcutMenus = text("shortcut_menus")
    val gestureBindings = textSet("gesture_bindings")
    val drawerGroups = textSet("drawer_groups")
    val pageIndicatorStyle = choice("page_indicator_style", IndicatorStyle.entries)
    val pageIndicatorAutoHide = bool("page_indicator_auto_hide")
    val pageIndicatorColor = text("page_indicator_color")
    val infiniteScroll = bool("infinite_scroll")
    val removeEmptyPages = bool("remove_empty_pages")
    val desktopPaddingH = int("desktop_padding_h", 0..DESKTOP_PADDING_MAX)
    val desktopPaddingV = int("desktop_padding_v", 0..DESKTOP_PADDING_MAX)
    val desktopPaddingBottom = int("desktop_padding_bottom", com.jwlei.nebula.ui.GridRoom.STORED)
    val desktopLocked = bool("desktop_locked")
    val desktopAutoRelock = bool("desktop_auto_relock")
    val dockEnabled = bool("dock_enabled")
    val dockPages = int("dock_pages", 1..DOCK_PAGES_MAX)
    // Nebula: the dock's rows that always show, whether it expands, the rows
    // it expands to and whether a launch folds it again (DockRows, ui/DockFold).
    val dockRows = int("dock_rows", 1..DockRows.MAX)
    val dockExpandable = bool("dock_expandable")
    val dockExpandedRows = int("dock_expanded_rows", 0..DockRows.MAX)
    val dockSwipeExpands = bool("dock_swipe_expands")
    val dockCloseOnLaunch = bool("dock_close_on_launch")
    // Nebula: what is done to the home screen behind the expanded dock
    // (ui/DockBehind), in percent.
    val dockBehindDim = int("dock_behind_dim", 0..com.jwlei.nebula.ui.HomeBehind.MAX)
    val dockBehindBlur = int("dock_behind_blur", 0..com.jwlei.nebula.ui.HomeBehind.MAX)
    val dockBgStyle = choice("dock_bg_style", DockBgStyle.entries)
    val dockBgOpacity = float("dock_bg_opacity", 0f..1f)
    val dockBgRadius = int("dock_bg_radius", 0..DOCK_BG_RADIUS_MAX)
    // Nebula: the dock's Round bottom corners (DockPill); with the radius at
    // Full, the pill it was first kept for.
    val dockBgPill = bool("dock_bg_pill")
    // Nebula: how far a floating dock background sits from the screen's
    // sides and bottom.
    val dockMargin = int("dock_margin", 0..DOCK_MARGIN_MAX)
    val dockBgBehindNav = bool("dock_bg_behind_nav")
    val dockLabels = bool("dock_labels")
    val dockIconScale = float("dock_icon_scale", ICON_SCALE_MIN..ICON_SCALE_MAX)
    val widgetOverlap = bool("widget_overlap")
    val overlapWhenPlacing = bool("overlap_when_placing")
    val widgetPadding = int("widget_padding", 0..WIDGET_PADDING_MAX)
    val widgetPrecision = int("widget_precision", 0..WIDGET_PRECISION_MAX)
    val drawerStyle = choice("drawer_style", DrawerStyle.entries)
    val drawerColumns = int("drawer_columns", 0..GridLimits.DRAWER_COLUMNS_WIDE)
    val drawerRows = int("drawer_rows", 0..GridLimits.DRAWER_ROWS_BIG)
    val drawerColumnsLand = int("drawer_columns_land", 0..GridLimits.DRAWER_COLUMNS_WIDE)
    val drawerRowsLand = int("drawer_rows_land", 0..GridLimits.DRAWER_ROWS_BIG)
    val drawerAutoKeyboard = bool("drawer_auto_keyboard")
    val drawerInfiniteScroll = bool("drawer_infinite_scroll")
    val drawerPageEffect = choice("drawer_page_effect", DrawerPageEffect.entries)
    val drawerTransition = choice("drawer_transition", DrawerTransition.entries)
    val drawerTabBar = choice("drawer_tab_bar", DrawerTabBar.entries)
    val drawerTabStyle = choice("drawer_tab_style", DrawerTabStyle.entries)
    val drawerTabContent = choice("drawer_tab_content", DrawerTabContent.entries)
    val drawerTabAlign = choice("drawer_tab_align", DrawerTabAlign.entries)
    val drawerIndexButton = choice("drawer_index_button", DrawerIndexButton.entries)
    val drawerSearchShow = choice("drawer_search_show", com.jwlei.nebula.ui.DrawerSearchShow.entries)
    val indexTileStyle = choice("index_tile_style", com.jwlei.nebula.ui.IndexTileStyle.entries)
    val indexTileShape = choice("index_tile_shape", com.jwlei.nebula.ui.IndexTileShape.entries)
    val indexTileSize = int("index_tile_size", IndexGrid.SIZE_MIN..IndexGrid.SIZE_MAX)
    val indexColumns = int("index_columns", 0..IndexGrid.COLUMNS_MAX)
    val indexRows = int("index_rows", 0..IndexGrid.ROWS_MAX)
    val indexTitle = bool("index_title")
    val indexTileShadow = bool("index_tile_shadow")
    val drawerTabsNoSwipe = bool("drawer_tabs_no_swipe")
    val drawerTabsLoop = bool("drawer_tabs_loop")
    val drawerFrequentRow = bool("drawer_frequent_row")
    val drawerRememberPosition = bool("drawer_remember_position")
    val drawerAutoClose = bool("drawer_auto_close")
    val drawerHomeCloses = bool("drawer_home_closes")
    val drawerFoldersFirst = bool("drawer_folders_first")
    val smartFolders = bool("smart_folders")
    val smartFoldersDismissed = textSet("smart_folders_dismissed")
    val drawerIconScale = float("drawer_icon_scale", ICON_SCALE_MIN..ICON_SCALE_MAX)
    val drawerPaddingH = int("drawer_padding_h", 0..DESKTOP_PADDING_MAX)
    val drawerPaddingV = int("drawer_padding_v", 0..DESKTOP_PADDING_MAX)
    val drawerPaddingBottom = int("drawer_padding_bottom", DrawerAppsRoom.STORED)
    val drawerTabGap = int("drawer_tab_gap", DrawerAppsRoom.UNSET..DrawerAppsRoom.MAX_DP)
    val drawerMatchDesktop = bool("drawer_match_desktop")
    val drawerBgOpacity = float("drawer_bg_opacity", 0f..1f)
    val drawerBgBlur = int("drawer_bg_blur", 0..BG_BLUR_MAX)
    val drawerBgDim = int("drawer_bg_dim", 0..DrawerOpenCurve.DIM_MAX)
    val drawerFastScroller = bool("drawer_fast_scroller")
    val drawerPullSearch = choice("drawer_pull_search", com.jwlei.nebula.ui.DrawerPullSearch.entries)
    val drawerSwipeIndicator = bool("drawer_swipe_indicator")
    val drawerSwipeHaptic = bool("drawer_swipe_haptic")
    val swipeDownHaptic = bool("swipe_down_haptic")
    val drawerScrubberColor = text("drawer_scrubber_color")
    val drawerScrollStyle = choice("drawer_scroll_style", DrawerScrollStyle.entries)
    val drawerScrollSide = choice("drawer_scroll_side", DrawerScrollSide.entries)
    val drawerAlphabetColor = text("drawer_alphabet_color")
    val drawerAlphabetHeight = int("drawer_alphabet_height", ALPHABET_HEIGHT_MIN..ALPHABET_HEIGHT_MAX)
    val drawerAlphabetWidth = int("drawer_alphabet_width", ALPHABET_WIDTH_MIN..ALPHABET_WIDTH_MAX)
    val drawerAlphabetAutoHide = bool("drawer_alphabet_auto_hide")
    val drawerAlphabetHaptic = bool("drawer_alphabet_haptic")
    val drawerAlphabetBubble = bool("drawer_alphabet_bubble")
    val drawerActionButtons = text("drawer_action_buttons")
    val drawerSort = choice("drawer_sort", DrawerSort.entries)
    val drawerSortButtons = bool("drawer_sort_buttons")
    val drawerWorkTab = bool("drawer_work_tab")
    val drawerDefaultTab = text("drawer_default_tab")
    val drawerHideAllTab = bool("drawer_hide_all_tab")
    val labelSize = int("label_size", LABEL_SIZE_MIN..LABEL_SIZE_MAX)
    val labelConfig = text("label_config")
    val labelColor = text("label_color")
    val labelShadow = bool("label_shadow")
    val labelShadowColor = text("label_shadow_color")
    val labelShadowStrength = int("label_shadow_strength", 0..SHADOW_STRENGTH_MAX)
    val drawerLabels = bool("drawer_labels")
    val folderLabels = bool("folder_labels")
    val reshapeLegacy = text("reshape_legacy")
    val iconNormalization = bool("icon_normalization")
    val iconShadow = bool("icon_shadow")
    val iconGlass = choice("icon_glass", IconGlass.entries)
    val iconGlassFrost = int("icon_glass_frost", 0..PaneGlass.FROST_MAX)
    val iconGlassTint = text("icon_glass_tint")
    val iconSwipeIndicator = bool("icon_swipe_indicator")
    val themedIcons = bool("themed_icons")
    val themedIconsAutogen = bool("themed_icons_autogen")
    // Nebula: data/ThemedIconLook.
    val themedIconLook = text("themed_icon_look")
    val lockMethod = choice("lock_method", LockMethod.entries)
    val holdMenuMs = int("hold_menu_ms", 0..HoldDelay.MAX_MS)
    val holdDragMs = int("hold_drag_ms", 0..HoldDelay.MAX_MS)
    val holdUnlockMs = int("hold_unlock_ms", HoldDelay.UNLOCK_MIN_MS..HoldDelay.UNLOCK_MAX_MS)
    val dragWaits = choice("drag_waits", DragWaits.entries)
    val badgeColor = text("badge_color")
    val badgePosition = choice("badge_position", BadgePosition.entries)
    val badgeScale = float("badge_scale", BADGE_SCALE_MIN..BADGE_SCALE_MAX)
    val badgeTextColor = text("badge_text_color")
    val badgeCornerRadius = int("badge_corner_radius", 0..BadgeLimits.CORNER_ROUND)
    val badgeOutline = bool("badge_outline")
    val badgeOnCorner = bool("badge_on_corner")
    val newAppDot = bool("new_app_dot")
    val newAppDotFades = choice("new_app_dot_fades", NewAppDot.entries)
    val folderPreviewStyle = choice("folder_preview_style", FolderPreviewStyle.entries)
    val folderPrioritizeFirst = bool("folder_prioritize_first")
    val folderColumns = int("folder_columns", 0..GridLimits.FOLDER_COLUMNS_BIG)
    val folderCloseOnLaunch = bool("folder_close_on_launch")
    val folderIconScale = float("folder_icon_scale", ICON_SCALE_MIN..ICON_SCALE_MAX)
    val folderMatchDesktop = bool("folder_match_desktop")
    val folderShowName = bool("folder_show_name")
    val folderShowCount = bool("folder_show_count")
    val folderMode = choice("folder_mode", FolderMode.entries)
    val folderShadow = bool("folder_shadow")
    // Nebula: the shade and the blur behind an open folder.
    val folderDim = int(
        "folder_dim",
        com.jwlei.nebula.ui.FolderBehind.DIM_AUTO..com.jwlei.nebula.ui.FolderBehind.DIM_MAX
    )
    val folderBehindBlur = int("folder_behind_blur", 0..com.jwlei.nebula.ui.FolderBehind.BLUR_MAX)
    // Nebula: room inside the open folder's card, as the drawer's padding.
    val folderPaddingH = int("folder_padding_h", PADDING_MIN..DESKTOP_PADDING_MAX)
    val folderPaddingV = int("folder_padding_v", PADDING_MIN..DESKTOP_PADDING_MAX)
    // Nebula: the open folder card's edge to its content.
    val folderMarginH = int("folder_margin_h", 0..com.jwlei.nebula.ui.FolderSpacing.MARGIN_MAX)
    val folderMarginV = int("folder_margin_v", 0..com.jwlei.nebula.ui.FolderSpacing.MARGIN_MAX)
    // Nebula: how strongly each surface blurs the wallpaper behind it,
    // 0 = off (ui/backdrop). The drawer's is drawerBgBlur.
    val homeBgBlur = int("home_bg_blur", 0..BG_BLUR_MAX)
    val dockBgBlur = int("dock_bg_blur", 0..BG_BLUR_MAX)
    val folderBgBlur = int("folder_bg_blur", 0..BG_BLUR_MAX)
    val popupBgBlur = int("popup_bg_blur", 0..BG_BLUR_MAX)
    val searchBarBgBlur = int("search_bar_bg_blur", 0..BG_BLUR_MAX)
    val cardsBgBlur = int("cards_bg_blur", 0..BG_BLUR_MAX)
    val drawerSearchBarBgBlur = int("drawer_search_bar_bg_blur", 0..BG_BLUR_MAX)
    val folderGlass = choice("folder_glass", IconGlass.entries)
    val folderGlassFrost = int("folder_glass_frost", 0..PaneGlass.FROST_MAX)
    val folderGlassTint = text("folder_glass_tint")
    val folderGlassBlur = int("folder_glass_blur", 0..BG_BLUR_MAX)
    val folderScroll = choice("folder_scroll", FolderScroll.entries)
    val folderLabelAt = choice("folder_label_at", com.jwlei.nebula.ui.FolderLabelAt.entries)
    val folderIconShape = text("folder_icon_shape")
    val folderIconOutline = bool("folder_icon_outline")
    val folderMatchWindowColor = bool("folder_match_window_color")
    val folderPlateColor = text("folder_plate_color")
    val folderBadges = bool("folder_badges")
    val themeMode = choice("theme_mode", ThemeMode.entries)
    // Nebula: Settings' colours (SettingsColors).
    val settingsColors = choice("settings_colors", com.jwlei.nebula.ui.theme.SettingsColors.entries)
    val themeScheduleStart = int("theme_schedule_start", 0..DAY_LAST_MINUTE)
    val themeScheduleEnd = int("theme_schedule_end", 0..DAY_LAST_MINUTE)
    val accentColor = choice("accent_color", AccentColor.entries)
    // Nebula: the Custom accent's colour, "#RRGGBB" (AccentColor.CUSTOM).
    val accentCustom = text("accent_custom")
    val paletteSource = choice("palette_source", PaletteSourceMode.entries)
    val paletteSeed = text("palette_seed")
    val styleConfig = text("style_config")
    // Nebula: modes/HomeScreens.
    val homeScreens = text("home_screens")
    // Nebula: data/DrawerExtras.
    val drawerExtras = text("drawer_extras")
    val widgetCornerRadius = int("widget_corner_radius", 0..WIDGET_RADIUS_MAX)
    val showScrims = bool("show_scrims")
    val wallpaperZoom = bool("wallpaper_zoom")
    val autoAddApps = bool("auto_add_apps")
    val labelFont = choice("label_font", LabelFont.entries)
    val labelSingleLine = bool("label_single_line")
    val labelEvenRows = bool("label_even_rows")
    val drawerEvenRows = bool("drawer_even_rows")
    val folderEvenRows = bool("folder_even_rows")
    val dockInfiniteScroll = bool("dock_infinite_scroll")
    val dockMatchDesktop = bool("dock_match_desktop")
    val dockOverlay = bool("dock_overlay")
    val dockAutoClose = bool("dock_auto_close")
    val dockRememberPosition = bool("dock_remember_position")
    val dockPaddingH = int("dock_padding_h")
    val dockPaddingV = int("dock_padding_v")
    val searchWeb = bool("search_web")
    val searchWebProvider = choice("search_web_provider", WebProvider.entries)
    val searchWebCustomUrl = text("search_web_custom_url")
    val searchContacts = bool("search_contacts")
    val searchShortcuts = bool("search_shortcuts")
    val searchFolders = bool("search_folders")
    val searchWindowMode = choice("search_window_mode", SearchWindowMode.entries)
    val searchAppsOneRow = bool("search_apps_one_row")
    val searchContactCards = bool("search_contact_cards")
    val searchCards = bool("search_cards")
    val searchCalculator = bool("search_calculator")
    val searchHiddenApps = bool("search_hidden_apps")
    val searchHiddenBadge = bool("search_hidden_badge")
    val searchHistory = bool("search_history")
    val searchRecentApps = bool("search_recent_apps")
    val searchPrivateKeyboard = bool("search_private_keyboard")
    val searchWindowHint = bool("search_window_hint")
    val searchBehindDim = int("search_behind_dim", 0..com.jwlei.nebula.ui.HomeBehind.MAX)
    val searchBehindBlur = int("search_behind_blur", 0..com.jwlei.nebula.ui.HomeBehind.MAX)
    val searchBarWidgetId = int("search_bar_widget_id")
    val searchBarWidgetProvider = text("search_bar_widget_provider")
    val searchChips = text("search_chips")
    val homeButtonAction = text("home_button_action")
    val homeButtonOnMainPage = bool("home_button_on_main_page")
    val homeReturnToDefaultPage = bool("home_return_to_default_page")
    val searchBarConfig = text("search_bar_config")
    val popupNotifications = bool("popup_notifications")
    val popupCardBg = bool("popup_card_bg")
    val popupGroupShortcuts = bool("popup_group_shortcuts")
    val popupActionIcons = bool("popup_action_icons")
    val lockedLook = choice("locked_look", LockedLook.entries)
    val padlockPlace = choice("padlock_place", PadlockPlace.entries)
    val popupStyle = choice("popup_style", PopupMenuStyle.entries)
    val popupItemsHome = text("popup_items_home")
    val popupItemsDrawer = text("popup_items_drawer")
    val dropTargets = bool("drop_targets")
    val undoRemove = bool("undo_remove")
    val lockButtonsOnTop = bool("lock_buttons_on_top")
    val oneLock = bool("one_lock")
    val holdToReset = bool("hold_to_reset")
    val disableAnimations = bool("disable_animations")
    val animationSpeed = choice("animation_speed", AnimationSpeed.entries)
    val launchAnimation = choice("launch_animation", LaunchAnimation.entries)
    val hideStatusBar = bool("hide_status_bar")
    val darkStatusIcons = choice("dark_status_icons", StatusBarIcons.entries)
    val transparentNav = bool("transparent_nav")
    val navBarButtons = choice("nav_bar_buttons", NavBarButtons.entries)
    val transparentStatus = bool("transparent_status")
    val homeOrientation = text("home_orientation")
    val feedEnabled = bool("feed_enabled")
    val feedEdgeSwipe = bool("feed_edge_swipe")
    val feedShowSearch = bool("feed_show_search")
    val feedBgBlur = int("feed_bg_blur", 0..BG_BLUR_MAX)
    val feedShadeColor = text("feed_shade_color")
    val feedBarButtons = text("feed_bar_buttons")
    val feedShowMedia = bool("feed_show_media")
    val feedShowCalendar = bool("feed_show_calendar")
    val feedShowContacts = bool("feed_show_contacts")
    val labsShowComponent = bool("labs_show_component")
    val labsExportPng = bool("labs_export_png")
    val labsBigGrid = bool("labs_big_grid")

    private val byField: Map<String, PrefSpec<*>> = specs.associateBy { it.field }

    fun forField(name: String): PrefSpec<*>? = byField[name]
}

// LauncherPrefs to and from the store, field by field through its own
// serializer, so no setting is listed again here: a stored key fills its
// field, and a field with nothing stored keeps the default its group
// declares. The store knows nothing of the groups.
@OptIn(ExperimentalSerializationApi::class)
object PrefStoreFormat {

    fun read(values: Preferences): LauncherPrefs =
        LauncherPrefs.generatedSerializer().deserialize(Reader(values))

    fun write(target: MutablePreferences, prefs: LauncherPrefs) {
        LauncherPrefs.generatedSerializer().serialize(Writer(target), prefs)
    }

    private class Reader(private val values: Preferences) : AbstractDecoder() {
        override val serializersModule: SerializersModule = EmptySerializersModule()
        private var index = -1
        private var current: Any? = null

        // Each group is gone through on its own.
        override fun beginStructure(descriptor: SerialDescriptor): CompositeDecoder = Reader(values)

        // Every group, and only the fields the store holds: the rest keep
        // their defaults.
        override fun decodeElementIndex(descriptor: SerialDescriptor): Int {
            while (++index < descriptor.elementsCount) {
                val group = descriptor.isGroup(index)
                current = if (group) null else Pref.forField(descriptor.getElementName(index))?.stored(values)
                if (group || current != null) return index
            }
            return CompositeDecoder.DECODE_DONE
        }

        override fun decodeValue(): Any = checkNotNull(current)

        // A set of strings is held by the store as it is. An enum is held
        // as its name, which its own serializer reads back through
        // decodeString.
        @Suppress("UNCHECKED_CAST")
        override fun <T> decodeSerializableValue(deserializer: DeserializationStrategy<T>): T {
            val value = current
            return if (value is Set<*>) value as T else deserializer.deserialize(this)
        }
    }

    private class Writer(private val target: MutablePreferences) : AbstractEncoder() {
        override val serializersModule: SerializersModule = EmptySerializersModule()
        private var spec: PrefSpec<*>? = null

        // A field at its default is written too: a restore or a reset has
        // to replace whatever the store held.
        override fun shouldEncodeElementDefault(descriptor: SerialDescriptor, index: Int): Boolean = true

        override fun encodeElement(descriptor: SerialDescriptor, index: Int): Boolean {
            if (descriptor.isGroup(index)) return true
            spec = checkNotNull(Pref.forField(descriptor.getElementName(index))) {
                "${descriptor.getElementName(index)} in LauncherPrefs has no line in Pref"
            }
            return true
        }

        override fun encodeValue(value: Any) {
            checkNotNull(spec).store(target, value)
        }

        // As read: a set goes in whole, an enum through its serializer,
        // which hands its name to encodeString.
        override fun <T> encodeSerializableValue(serializer: SerializationStrategy<T>, value: T) {
            if (value is Set<*>) encodeValue(value) else serializer.serialize(this, value)
        }
    }
}
