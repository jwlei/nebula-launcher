package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.DockShape
import com.jwlei.nebula.ui.DockWidth
import com.jwlei.nebula.ui.SearchBarFoot
import com.jwlei.nebula.ui.SearchBarGap
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.isShown

// Nebula: the room between the things at the foot of the home screen, which
// go on from Space below grid in the Home screen page's Spacing fold
// (HomeRoomRows): between the dock and a search bar stacked with it, whichever
// is on top (SearchBarGap), and from the lower of the two down to the
// navigation bar, which is the dock's bottom margin (SpacingRows) or the bar's
// own distance (SearchBarFoot). A row shows only while it has something to move, so of the
// two Space below rows the one named after the lowest is there. The dock's
// and the bar's pages lead here (SeeAlso).
internal class HomeChromeRows(
    private val context: Context,
    private val rows: SettingsCatalogue.Rows,
    spacing: SpacingRows
) {

    // Reset by what is stored: unset, its number goes with the dock's
    // background and padding, which is no change to this row.
    val between: SettingItem = SettingItem.Slider(
        R.string.home_room_between, min = 0, max = SearchBarGap.MAX_DP,
        get = SearchBarGap::dock,
        set = { dp -> rows.prefs.let { now -> rows.editDesktopBar { SearchBarGap.withDock(it, now, dp) } } },
        display = ::inDp,
        preview = { p, dp -> SearchBarPrefs.withDesktopBar(p) { SearchBarGap.withDock(it, p, dp) } },
        measure = Measure.DOCK_TO_BAR
    ).apply { maxBy = SearchBarGap::dockMax }
        .resettable(
            RowReset.of(SearchBarGap::stored) { stored ->
                rows.prefs.let { now -> rows.editDesktopBar { SearchBarGap.withStored(it, now, stored) } }
            }
        )
        .blockedWhen(::needsBoth)
        .shownFor(LauncherMode.GRID)
        .searchableBy(R.string.search_bar_gap_keywords)

    val belowDock: SettingItem = spacing.dockBottomMargin()
        .hiddenWhen(::dockNotLowest)
        .searchableBy(R.string.search_bar_gap_keywords)

    val belowBar: SettingItem = SettingItem.Slider(
        R.string.home_room_below_bar, min = 0, max = SearchBarFoot.MAX_DP,
        get = { SearchBarFoot.of(SearchBarPrefs.desktopBar(it)) },
        set = { dp -> rows.editDesktopBar { SearchBarFoot.with(it, dp) } },
        display = ::inDp,
        preview = { p, dp -> SearchBarPrefs.withDesktopBar(p) { SearchBarFoot.with(it, dp) } },
        measure = Measure.BOTTOM_EDGE
    ).hiddenWhen(::barNotLowest)
        .shownFor(LauncherMode.GRID)
        .searchableBy(R.string.search_bar_gap_keywords)

    // In screen order, after Space below grid.
    val all: List<SettingItem> = listOf(between, belowDock, belowBar)

    private fun inDp(dp: Int): String = context.getString(R.string.padding_dp_value, dp)

    internal companion object {
        private val STACKED = setOf(BarSlot.ABOVE_DOCK, BarSlot.BELOW_DOCK)

        // The bar's switch, on its page, while it is off.
        fun barOff(prefs: LauncherPrefs): SettingItem.HiddenBy? =
            needsOn(R.string.search_bar_show, !SearchBarPrefs.desktopBar(prefs).isShown, R.string.desktop_search_bar)

        // The bar's place, on its page, while that is another.
        fun barElsewhere(elsewhere: Boolean): SettingItem.HiddenBy? = SettingItem.HiddenBy(
            R.string.search_bar_place, SettingItem.HiddenBy.Needs.OTHER, R.string.desktop_search_bar
        ).takeIf { elsewhere }

        fun dockOff(prefs: LauncherPrefs): SettingItem.HiddenBy? =
            needsOn(R.string.dock_enabled, !prefs.dock.dockEnabled, R.string.settings_section_dock)

        // Greyed with what it needs while there are not both: the dock, or
        // the bar by it.
        fun needsBoth(prefs: LauncherPrefs): Int? = when {
            !prefs.dock.dockEnabled -> R.string.needs_dock
            notStacked(prefs) != null -> R.string.needs_bar_by_dock
            else -> null
        }

        // No bar, no dock, or the bar at the top or placed freely.
        fun notStacked(prefs: LauncherPrefs): SettingItem.HiddenBy? =
            barOff(prefs) ?: dockOff(prefs) ?: barElsewhere(SearchBarFoot.slot(prefs) !in STACKED)

        fun barNotLowest(prefs: LauncherPrefs): SettingItem.HiddenBy? =
            barOff(prefs)
                ?: dockOff(prefs)?.takeIf { underDockPicked(prefs) }
                ?: barElsewhere(!SearchBarFoot.isLowest(prefs))

        // Placed under a dock that is off, the bar is not shown at all.
        private fun underDockPicked(prefs: LauncherPrefs): Boolean =
            SearchBarPrefs.desktopBar(prefs).placement == SearchBarPlacement.DOCK_BELOW.name

        // A bar under the dock has the row in the dock's place, and a
        // background behind the navigation bar or from edge to edge rests on
        // that bar or runs under it, with nothing to keep clear of. One whose
        // Width was set keeps the row at its full width: it floats there too.
        fun dockNotLowest(prefs: LauncherPrefs): SettingItem.HiddenBy? {
            val edges = DockShape.edgesWhenOn(prefs)
            return dockOff(prefs)
                ?: barElsewhere(SearchBarFoot.isLowest(prefs))
                ?: needsOff(R.string.dock_bg_behind_nav, edges.behindNav, R.string.settings_section_dock)
                ?: SettingItem.HiddenBy(
                    R.string.bar_width, SettingItem.HiddenBy.Needs.OTHER, R.string.settings_section_dock
                ).takeIf { edges.fullBleed && !DockWidth.floats(prefs) }
        }
    }
}
