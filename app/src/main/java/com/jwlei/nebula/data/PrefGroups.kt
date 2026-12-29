// One function a group.
@file:Suppress("TooManyFunctions")

package com.jwlei.nebula.data

import com.jwlei.nebula.ui.IndicatorStyle
import com.jwlei.nebula.ui.ScrollEffect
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

// A copy with one group changed: prefs.withDock { copy(dockRows = 2) }.

inline fun LauncherPrefs.withHome(change: HomePrefs.() -> HomePrefs): LauncherPrefs = copy(home = home.change())
