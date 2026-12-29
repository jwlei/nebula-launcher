package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: the home screen's two ends as it lays them out, worked out from the
// prefs alone, for a settings preview that shows what a spacing bar measures
// (MeasureBands). The rules are BottomChrome's; here are only the numbers
// LauncherActivity.applyDockChrome gives it, so a field added to its Spec
// there is added here too.
internal object HomeEnds {

    // The dock's height as the home screen last laid it out, in px; 0 before
    // it has.
    @Volatile var dockHeightPx = 0

    // What the prefs don't say: the window's insets and the heights measured
    // on this phone, in px but for the bar's.
    class Seen(
        val density: Float,
        val navInset: Int,
        val statusInset: Int,
        val dockHeight: Int,
        val barHeightDp: Int
    )

    // The top: the status bar's lower edge, a search bar under it (from, to)
    // and where the grid starts, each a depth under the window's top in px.
    // gridFrom: where the room over the grid starts, the status bar's edge or
    // a little under the bar.
    class Head(val status: Int, val bar: Pair<Int, Int>?, val grid: Int, val gridFrom: Int)

    fun spec(prefs: LauncherPrefs, seen: Seen): BottomChrome.Spec {
        fun px(dp: Int): Int = (dp * seen.density).toInt()
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        val slot = slot(prefs)
        val edges = DockShape.edges(prefs, slot, sideBySide = false)
        val frame = DockFrame.of(prefs, seen.density, edges.toBottom, edges.behindNav)
        return BottomChrome.Spec(
            density = seen.density,
            landscape = false,
            navInset = seen.navInset,
            dockEnabled = prefs.dock.dockEnabled,
            dockOverlay = prefs.dock.dockOverlay,
            dockBehindNav = edges.behindNav,
            dockFullBleed = edges.fullBleed,
            dockMargin = px(SurfaceSpacing.dockBottomMargin(prefs)),
            dockHeight = seen.dockHeight,
            dockIconInset = frame.padTop + px(DOCK_ICON_ROOM_DP),
            dockBare = prefs.dock.dockBgStyle == DockBgStyle.NONE,
            slot = slot,
            arrowWanted = arrowWanted(prefs),
            // Only the arrow's own place goes by it.
            arrowHeight = 0,
            indicatorOn = prefs.home.pageIndicatorStyle != IndicatorStyle.NONE,
            pagePadding = pagePaddingVPx(GridRoom.pageBottom(prefs), seen.density, false),
            pageRoomSet = GridRoom.isSet(prefs),
            dockLift = frame.lift,
            barGap = SearchBarGap.dockPx(bar, seen.density),
            barHeight = seen.barHeightDp,
            barGapUnder = SearchBarGap.dockPx(bar, seen.density, under = true),
            dockIconFoot = frame.padBottom + px(DOCK_ICON_ROOM_DP),
            barFoot = SearchBarFoot.px(bar, seen.density)
        )
    }

    fun head(prefs: LauncherPrefs, seen: Seen): Head {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        val top = if (slot(prefs) == BarSlot.TOP) {
            BottomChrome.topBar(seen.density, seen.statusInset, SearchBarGap.top(bar), seen.barHeightDp)
        } else {
            null
        }
        val room = pagePaddingVPx(prefs.home.desktopPaddingV, seen.density, false)
        return Head(
            status = seen.statusInset,
            bar = top?.let { it.barTop to it.barTop + (seen.barHeightDp * seen.density).toInt() },
            grid = (top?.pagerTop ?: seen.statusInset) + room,
            gridFrom = top?.pagerTop ?: seen.statusInset
        )
    }

    private fun slot(prefs: LauncherPrefs): BarSlot? {
        val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        return DockShape.slot(DockShape.barPlacement(prefs, bar), prefs.dock.dockEnabled)
    }

    // As LauncherActivity.swipeArrowWanted: its strip is under the grid too.
    private fun arrowWanted(prefs: LauncherPrefs): Boolean =
        prefs.drawer.drawerSwipeIndicator && prefs.dock.dockEnabled &&
            GestureDefaults.swipeUpOpensDrawer(prefs.gestures.gestureBindings)

    // A dock slot's and its item's padding over the icon (LauncherActivity).
    private const val DOCK_ICON_ROOM_DP = 6

    // The dock's height before the home screen has laid it out, as there.
    const val DOCK_UNSEEN_DP = 72
}
