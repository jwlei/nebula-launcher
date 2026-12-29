package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.DockShape
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.settings.PreviewKind

// Nebula: what the home search bar's page shows its bar with: what the bar
// stands by on the home screen, so its distance can be seen.
internal enum class BarStage {
    // The bar on the wallpaper.
    ALONE,

    // The dock as set, the bar over or under it.
    DOCK,

    // The status bar over it.
    STATUS_BAR,

    // Placed by a dock that is off, the home screen shows no bar either.
    NOWHERE;

    companion object {
        // onPage: over a settings page. A colour sheet is about the bar alone.
        fun of(prefs: LauncherPrefs, onPage: Boolean): BarStage {
            val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
            val placement = DockShape.barPlacement(prefs, bar)
            if (!onPage) return ALONE
            return when (DockShape.slot(placement, prefs.dock.dockEnabled)) {
                BarSlot.ABOVE_DOCK, BarSlot.BELOW_DOCK -> DOCK
                BarSlot.TOP -> STATUS_BAR
                BarSlot.BOTTOM -> ALONE
                null -> if (placement in BY_DOCK) NOWHERE else ALONE
            }
        }

        // The preview whose room for the sample wallpaper's label this one
        // has: under the dock's icons, or between the status bar's ends.
        fun labelledAs(kind: PreviewKind, prefs: LauncherPrefs): PreviewKind {
            if (kind != PreviewKind.SEARCH_BAR) return kind
            return when (of(prefs, onPage = true)) {
                DOCK -> PreviewKind.DOCK
                STATUS_BAR -> PreviewKind.HOME
                ALONE, NOWHERE -> kind
            }
        }

        private val BY_DOCK = setOf(SearchBarPlacement.DOCK_ABOVE, SearchBarPlacement.DOCK_BELOW)
    }
}
