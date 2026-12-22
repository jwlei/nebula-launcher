package com.supernova.launcher.modes

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.DrawerLetters
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.LetterGroups
import com.supernova.launcher.ui.LetterPlace
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Nebula: the launcher mode, the settings of the A-Z list and what else the
// home screens keep, as one JSON
// pref (Pref.homeScreens): LauncherPrefs has no room for a field each. Where
// a mode's pieces lie is in the layout (LauncherModes).
@Serializable
data class HomeScreens(
    // Labs' switch for every mode but the grid: off, the grid shows,
    // whatever mode was chosen.
    val experimental: Boolean = false,
    val mode: LauncherMode = LauncherMode.GRID,
    val list: HomeList = HomeList(),
    // A mode's own, by its name (StyleGestures).
    val gestures: Map<String, ModeGestures> = emptyMap(),
    // The screens with a home screen of their own, and their grids
    // (ScreenLayouts).
    val screens: ScreenSettings = ScreenSettings(),
    // Desktop previews in a row rather than the grid, as last left, and
    // whether they open so again; if not, always as the grid.
    val previewsInRow: Boolean = false,
    val previewsRemembered: Boolean = true,
    // An app opens out of the icon tapped, which settles as it returns
    // (ui/OpenFromIcon).
    val openFromIcon: Boolean = true
) {
    val previewsOpenInRow: Boolean get() = previewsRemembered && previewsInRow

    fun encode(): String = if (this == EMPTY) "" else json.encodeToString(serializer(), this)

    companion object {
        private val EMPTY = HomeScreens()
        private val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        // The last one read: every state and every settings row asks.
        @Volatile
        private var last: Pair<String, HomeScreens> = "" to EMPTY

        fun decode(raw: String): HomeScreens {
            last.let { (key, screens) -> if (key == raw) return screens }
            val screens = if (raw.isBlank()) {
                EMPTY
            } else {
                runLogged("read home screen settings") { json.decodeFromString(serializer(), raw) }.getOrDefault(EMPTY)
            }
            last = raw to screens
            return screens
        }

        fun of(prefs: LauncherPrefs): HomeScreens = decode(prefs.homeScreens)

        fun mode(prefs: LauncherPrefs): LauncherMode =
            of(prefs).let { if (it.experimental) it.mode else LauncherMode.GRID }

        fun withMode(prefs: LauncherPrefs, mode: LauncherMode): LauncherPrefs =
            prefs.copy(homeScreens = of(prefs).copy(mode = mode).encode())

        // The settings as the home screen draws them: a mode's pieces stand
        // in for the dock, but for the list with one of its own, and its
        // gestures for the Gestures page's.
        fun onHome(prefs: LauncherPrefs): LauncherPrefs = when (mode(prefs)) {
            LauncherMode.GRID -> prefs
            LauncherMode.LIST -> StyleGestures.onHome(prefs, LauncherMode.LIST).copy(dockEnabled = list(prefs).dock)
            LauncherMode.INDEX -> StyleGestures.onHome(prefs, LauncherMode.INDEX).copy(dockEnabled = false)
        }

        fun withPreviewsInRow(prefs: LauncherPrefs, inRow: Boolean): LauncherPrefs =
            prefs.copy(homeScreens = of(prefs).copy(previewsInRow = inRow).encode())

        fun withPreviewsRemembered(prefs: LauncherPrefs, on: Boolean): LauncherPrefs =
            prefs.copy(homeScreens = of(prefs).copy(previewsRemembered = on).encode())

        fun list(prefs: LauncherPrefs): HomeList = of(prefs).list

        // prefs with the list changed: what a settings row writes and, while
        // its bar is dragged, previews.
        fun withList(prefs: LauncherPrefs, change: HomeList.() -> HomeList): LauncherPrefs {
            val screens = of(prefs)
            return prefs.copy(homeScreens = screens.copy(list = screens.list.change()).encode())
        }
    }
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
    // The shelf stays put: no finger scrolls it, and the letters are the
    // only way to the apps past what fits.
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
    NONE(com.supernova.launcher.R.string.list_swipe_none),
    MENU(com.supernova.launcher.R.string.list_swipe_menu),
    FAVORITE(com.supernova.launcher.R.string.list_swipe_favorite),
    APP_INFO(com.supernova.launcher.R.string.list_swipe_info),
    HIDE(com.supernova.launcher.R.string.list_swipe_hide)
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
