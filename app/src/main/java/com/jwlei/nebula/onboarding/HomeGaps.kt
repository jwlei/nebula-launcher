package com.jwlei.nebula.onboarding

import android.content.Context
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.GridRoom
import com.jwlei.nebula.ui.IndicatorStyle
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
    val sides: Int = EVEN
) {
    companion object {
        private const val EVEN = 8

        // The dock's own padding, which a bare dock's gap is counted across.
        private const val BARE_DP = 16

        // What the page indicator keeps under the grid (BottomChrome).
        private const val INDICATOR_DP = 16

        fun of(context: Context, prefs: LauncherPrefs): HomeGaps {
            val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
            val bare = if (prefs.dock.dockBgStyle == DockBgStyle.NONE) BARE_DP else 0
            val indicator = if (prefs.home.pageIndicatorStyle == IndicatorStyle.NONE) 0 else INDICATOR_DP
            return HomeGaps(
                barTop = SearchBarGap.top(bar),
                barToDock = SearchBarGap.dock(prefs) - bare,
                barFoot = SearchBarFoot.of(bar),
                barHeight = SearchBarHeight.of(context, bar),
                over = prefs.home.desktopPaddingV,
                under = maxOf(GridRoom.bottom(prefs), indicator),
                sides = prefs.home.desktopPaddingH
            )
        }
    }
}
