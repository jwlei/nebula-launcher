package com.jwlei.nebula.modes

import com.jwlei.nebula.Diagnostics
import com.jwlei.nebula.data.JsonPref
import com.jwlei.nebula.data.LastRead
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.ui.DrawerLetters
import com.jwlei.nebula.ui.DrawerSort
import com.jwlei.nebula.ui.LetterGroups
import com.jwlei.nebula.ui.LetterPlace
import kotlinx.serialization.Serializable

// Nebula: the launcher mode, the A-Z list's settings and what else the home
// screens keep, as one JSON pref (Pref.homeScreens): LauncherPrefs has no room
// for a field each. A mode's pieces lie in the layout (LauncherModes).
@Serializable
data class HomeScreens(
    // Labs' switch for every mode but the grid: off, the grid shows.
    val experimental: Boolean = false,
    val mode: LauncherMode = LauncherMode.GRID,
    val list: HomeList = HomeList(),
    // A mode's own, by its name (StyleGestures).
    val gestures: Map<String, ModeGestures> = emptyMap(),
    // Screens with a home screen of their own, and their grids (ScreenLayouts).
    val screens: ScreenSettings = ScreenSettings(),
    // Desktop previews in a row rather than the grid, as last left, and
    // whether they open so again; if not, always as the row or the grid
    // (PreviewsOpen).
    val previewsInRow: Boolean = false,
    val previewsRemembered: Boolean = true,
    val previewsAlwaysRow: Boolean = false,
    // An app opens out of the icon tapped, which settles as it returns
    // (ui/OpenFromIcon).
    val openFromIcon: Boolean = true,
    // Edit mode's buttons: their names and their order.
    val editBar: EditBar = EditBar()
) {
    val previewsOpen: PreviewsOpen
        get() = when {
            previewsRemembered -> PreviewsOpen.LAST
            previewsAlwaysRow -> PreviewsOpen.ROW
            else -> PreviewsOpen.GRID
        }

    val previewsOpenInRow: Boolean get() = if (previewsRemembered) previewsInRow else previewsAlwaysRow

    fun encode(): String = json.encode(this)

    companion object {
        private val EMPTY = HomeScreens()
        private val json = JsonPref(serializer(), EMPTY) { Diagnostics.caught("read home screen settings", it) }

        // The last one read: every state and every settings row asks.
        private val last = LastRead(EMPTY, json::decode)

        fun decode(raw: String): HomeScreens = last.of(raw)

        fun of(prefs: LauncherPrefs): HomeScreens = decode(prefs.home.homeScreens)

        fun edited(prefs: LauncherPrefs, change: HomeScreens.() -> HomeScreens): LauncherPrefs =
            prefs.withHome { copy(homeScreens = of(prefs).change().encode()) }

        fun mode(prefs: LauncherPrefs): LauncherMode =
            of(prefs).let { if (it.experimental) it.mode else LauncherMode.GRID }

        fun withMode(prefs: LauncherPrefs, mode: LauncherMode): LauncherPrefs =
            edited(prefs) { copy(mode = mode) }

        // The settings as the home screen draws them: a mode's pieces stand
        // in for the dock, but for the list with one of its own, and its
        // gestures for the Gestures page's.
        fun onHome(prefs: LauncherPrefs): LauncherPrefs = when (mode(prefs)) {
            LauncherMode.GRID -> prefs
            LauncherMode.LIST -> StyleGestures.onHome(prefs, LauncherMode.LIST).withDock {
                copy(dockEnabled = list(prefs).dock)
            }
            LauncherMode.INDEX -> StyleGestures.onHome(prefs, LauncherMode.INDEX).withDock {
                copy(dockEnabled = false)
            }
        }

        fun withPreviewsInRow(prefs: LauncherPrefs, inRow: Boolean): LauncherPrefs =
            edited(prefs) { copy(previewsInRow = inRow) }

        fun withPreviewsOpen(prefs: LauncherPrefs, open: PreviewsOpen): LauncherPrefs = edited(prefs) {
            copy(previewsRemembered = open == PreviewsOpen.LAST, previewsAlwaysRow = open == PreviewsOpen.ROW)
        }

        fun list(prefs: LauncherPrefs): HomeList = of(prefs).list

        // What a settings row writes and, while its bar is dragged, previews.
        fun withList(prefs: LauncherPrefs, change: HomeList.() -> HomeList): LauncherPrefs =
            edited(prefs) { copy(list = list.change()) }
    }
}

// What the page overview (Desktop previews) opens as. Its own buttons still
// switch between the two while it is open.
enum class PreviewsOpen(@androidx.annotation.StringRes val label: Int) {
    GRID(com.jwlei.nebula.R.string.mode_grid),
    ROW(com.jwlei.nebula.R.string.previews_open_carousel),
    LAST(com.jwlei.nebula.R.string.previews_open_last)
}

// The A-Z list. Sizes are in dp, text in sp, a
// colour is "#AARRGGBB" or "" for the wallpaper's own.
@Serializable
data class HomeList(
    // Null until the list is first turned on, which fills it (Favorites.seed).
    val favorites: List<Favorite>? = null,
    val marginSide: Int = 12,
    // LabelFont name; "" for the labels' own.
    val font: String = "",
    val textShadow: Boolean = true,
    // Backgrounds, coloured as the LIST_PANEL and LIST_APPS surfaces: behind
    // everything, and behind the apps.
    val panel: Boolean = false,
    val container: Boolean = false,
    // The whole list's runs to the screen's sides and behind the navigation bar.
    val behindNav: Boolean = false,
    // A dock under the list, of its own (ListDock).
    val dock: Boolean = false,
    // The favorites in a grid, with a look of its own, and which end of their
    // room they start from.
    val favoriteGrid: Boolean = false,
    val favoriteColumns: Int = 4,
    val favoriteTiles: AppRowLook = AppRowLook(iconSize = 48, textSize = 12, gap = 16),
    val grow: ListGrow = ListGrow.TOP,
    val favoriteRows: AppRowLook = AppRowLook(iconSize = 44, textSize = 20, gap = 14),
    // Every app under the favorites, as a scroll down.
    val allApps: Boolean = true,
    val appRows: AppRowLook = AppRowLook(),
    // Each letter's apps as tiles, with a look of their own.
    val grid: Boolean = false,
    val columns: Int = 4,
    val tiles: AppRowLook = AppRowLook(iconSize = 48, textSize = 12, gap = 16),
    // A letter over each one's apps.
    val headers: Boolean = true,
    // That letter's size, in sp, and the order of the apps under it: so many
    // rows of them first where it is by use or date (LetterGroups).
    val headingSp: Int = DrawerLetters.HEADING_SP,
    val letterSort: DrawerSort = DrawerSort.ALPHA,
    val letterFirst: Int = LetterGroups.ALL,
    // A thin line between those rows and the rest (RestLine).
    val letterLine: Boolean = true,
    // How one letter's apps lead on to the next one's.
    val letterScroll: LetterScroll = LetterScroll.SNAP,
    // Where a picked letter comes to stand, in one long scroll (LetterStand).
    val letterPlace: LetterPlace = LetterPlace.TOP,
    // No finger scrolls the shelf: only the letters reach what doesn't fit.
    val scrollLock: Boolean = false,
    val letters: LettersLook = LettersLook(),
    val search: SearchLook = SearchLook(),
    val swipeRight: RowSwipe = RowSwipe.MENU,
    val swipeLeft: RowSwipe = RowSwipe.NONE
) {
    val appsLook: AppRowLook get() = if (grid) tiles else appRows
    val favoritesLook: AppRowLook get() = if (favoriteGrid) favoriteTiles else favoriteRows
}

enum class ListGrow { TOP, CENTER, BOTTOM }

// SNAP: one letter at a time, a swipe past its end turning to the next.
// SMOOTH: one long scroll through all of them.
enum class LetterScroll { SNAP, SMOOTH }

// What swiping an app's row sideways does.
// label: its name, in settings and as a row's action for a screen reader.
enum class RowSwipe(@androidx.annotation.StringRes val label: Int) {
    NONE(com.jwlei.nebula.R.string.list_swipe_none),
    MENU(com.jwlei.nebula.R.string.list_swipe_menu),
    FAVORITE(com.jwlei.nebula.R.string.list_swipe_favorite),
    APP_INFO(com.jwlei.nebula.R.string.list_swipe_info),
    HIDE(com.jwlei.nebula.R.string.list_swipe_hide)
}

@Serializable
data class AppRowLook(
    val icons: Boolean = true,
    val iconSize: Int = 40,
    val names: Boolean = true,
    val textSize: Int = 17,
    val color: String = "",
    // Between one row and the next.
    val gap: Int = 10
) {
    // A row always shows something to tap.
    val showsNames: Boolean get() = names || !icons
}

@Serializable
data class LettersLook(
    // The side of the List launcher's frame they stand on (ListFrame).
    val onLeft: Boolean = false,
    // Their column's width, in dp.
    val width: Int = 64,
    val color: String = "",
    // The letter a finger is on, and the bubble over it; "" for the
    // LETTERS surface's accent.
    val markColor: String = "",
    // A plate behind them, coloured as the LETTERS surface.
    val plate: Boolean = false,
    val autoHide: Boolean = false,
    val haptic: Boolean = true,
    val bubble: Boolean = false
)

// The round search button under the letters. Its colours are "" for the
// LETTERS surface's.
@Serializable
data class SearchLook(
    val shown: Boolean = true,
    val color: String = "",
    val iconColor: String = ""
)

// An app (its key, AppKeys), a widget, or a folder of apps by its name.
@Serializable
data class Favorite(
    val app: String = "",
    val folder: String = "",
    val apps: List<String> = emptyList(),
    val widget: FavoriteWidget? = null
) {
    val isFolder: Boolean get() = app.isEmpty() && widget == null
}
