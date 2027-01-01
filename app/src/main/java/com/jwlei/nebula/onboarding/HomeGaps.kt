package com.jwlei.nebula.onboarding

import android.content.Context
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.BottomChrome
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DockContent
import com.jwlei.nebula.ui.DockHeight
import com.jwlei.nebula.ui.GridRoom
import com.jwlei.nebula.ui.HomeEnds
import com.jwlei.nebula.ui.IconFitRoom
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarFoot
import com.jwlei.nebula.ui.SearchBarGap
import com.jwlei.nebula.ui.SearchBarHeight

// Nebula: the distances down HomePreviewView's home screen, in dp. The first
// run's are even ones; of() has those set on the Home screen page.
internal data class HomeGaps(
    // The search bar's: from the status bar, the dock and the screen's foot.
    val barTop: Int = EVEN,
    val barToDock: Int = EVEN,
    val barFoot: Int = EVEN,
    val barHeight: Int = 48,
    // The grid's: over it, under it and at its sides.
    val over: Int = EVEN,
    val under: Int = EVEN,
    val sides: Int = EVEN,
    // The strip of the arrow for opening the drawer, over a dock.
    val arrow: Int = 0
) {
    companion object {
        private const val EVEN = 8

        // A dock icon's own room in its slot, which a bare dock's gap is
        // counted across with the dock's padding.
        private const val ICON_ROOM_DP = DockContent.SLOT_PADDING_V_DP + IconFitRoom.PADDING_DP

        // What the page indicator keeps under the grid (BottomChrome).
        private const val INDICATOR_DP = 16

        // The dock's own room at the end the search bar is at.
        private fun dockRoom(prefs: LauncherPrefs): Int =
            if (SearchBarFoot.isUnderDock(prefs)) DockHeight.bottom(prefs) else DockHeight.top(prefs)

        // Where the room under the grid ends, as BottomChrome.layout has it:
        // over what is at the foot, or at the navigation bar (nav), where
        // nothing is, or a dock the grid runs under, whose search bar it runs
        // under too. foot: the top of what is there. lowBar: a search bar is.
        fun gridFloor(dock: DockPrefs, lowBar: Boolean, foot: Int, nav: Int, arrow: Int): Int = when {
            dock.dockEnabled && dock.dockOverlay -> nav
            dock.dockEnabled -> foot - arrow
            lowBar -> foot
            else -> nav
        }

        fun of(context: Context, prefs: LauncherPrefs): HomeGaps {
            val page = HomeEnds.page(prefs, context.resources.displayMetrics.density)
            val under = prefs.dock.dockEnabled && page.dockOverlay
            val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
            val bare = if (prefs.dock.dockBgStyle == DockBgStyle.NONE) ICON_ROOM_DP + dockRoom(prefs) else 0
            val indicator = if (page.indicatorOn && !under) INDICATOR_DP else 0
            return HomeGaps(
                barTop = SearchBarGap.top(bar),
                barToDock = SearchBarGap.dock(prefs) - bare,
                barFoot = SearchBarFoot.of(bar),
                barHeight = SearchBarHeight.of(context, bar),
                over = prefs.home.desktopPaddingV,
                under = maxOf(GridRoom.bottom(prefs), indicator),
                sides = prefs.home.desktopPaddingH,
                arrow = if (page.arrowWanted) BottomChrome.SWIPE_ARROW_STRIP_DP else 0
            )
        }
    }
}
