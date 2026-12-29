package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.DrawerBarPlacement
import com.jwlei.nebula.ui.DrawerBarRoom
import com.jwlei.nebula.ui.DrawerSearchBarConfig
import com.jwlei.nebula.ui.DrawerSearchRow
import com.jwlei.nebula.ui.SearchBarGap
import com.jwlei.nebula.ui.SearchBarHeight
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.isShown
import com.jwlei.nebula.ui.place
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: what the search bars have of their own on the template
// (SurfaceTemplate): each bar's corner and height, kept in its bar's settings
// (searchBarConfig), and its side margin. The home bar's top and bottom are the
// dock's and the screen's (BottomChrome): in place of margins there it has its
// distance from the one it is placed by (gaps), and the drawer's has its
// distance from the end of the screen it is at (drawerGaps).
internal class SearchBarRooms(private val context: Context, private val rows: SettingsCatalogue.Rows) {

    val home: SettingItem = SettingItem.Slider(
        R.string.style_corner_radius, min = 0, max = DesktopSearchBarConfig.MAX_RADIUS,
        get = { SearchBarPrefs.desktopBar(it).radius.coerceIn(0, DesktopSearchBarConfig.MAX_RADIUS) },
        set = { v -> rows.editDesktopBar { it.copy(radius = v) } },
        display = { fullOrDp(context, it, DesktopSearchBarConfig.MAX_RADIUS) },
        preview = { p, v -> SearchBarPrefs.withDesktopBar(p) { it.copy(radius = v) } }
    )

    // Its distance from the dock or the top (SearchBarGap), the one row of the
    // two that its place has.
    val gaps: List<SettingItem> = listOf(
        gap(
            R.string.search_bar_dock_gap, SearchBarPlacement.DOCK_ABOVE, SearchBarGap::dock,
            { prefs, bar, dp -> SearchBarGap.withDock(bar, prefs, dp) },
            max = SearchBarGap::dockMax
        )
            // By what is stored: unset, the number read goes with the dock's
            // background and padding, which is no change to this row.
            .resettable(
                RowReset.of({ SearchBarPrefs.desktopBar(it).dockGap }) { stored ->
                    rows.editDesktopBar { it.copy(dockGap = stored) }
                }
            )
            .hiddenWhen { needsOn(R.string.dock_enabled, !it.dock.dockEnabled, R.string.settings_section_dock) },
        gap(
            R.string.search_bar_top_gap, SearchBarPlacement.TOP, { SearchBarGap.top(SearchBarPrefs.desktopBar(it)) },
            { _, bar, dp -> SearchBarGap.withTop(bar, dp) }
        )
    )

    private fun gap(
        @StringRes title: Int,
        place: SearchBarPlacement,
        get: (LauncherPrefs) -> Int,
        with: (LauncherPrefs, DesktopSearchBarConfig, Int) -> DesktopSearchBarConfig,
        max: ((LauncherPrefs) -> Int)? = null
    ): SettingItem = SettingItem.Slider(
        title, min = 0, max = SearchBarGap.MAX_DP,
        get = get,
        set = { v -> rows.prefs.let { now -> rows.editDesktopBar { with(now, it, v) } } },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = { p, v -> SearchBarPrefs.withDesktopBar(p) { with(p, it, v) } }
    ).apply { maxBy = max }.hiddenWhen { gapHidden(it, place) }.searchableBy(R.string.search_bar_gap_keywords)

    // How tall each bar is drawn (SearchBarHeight).
    val homeHeight: SettingItem = height(
        get = { SearchBarHeight.of(context, SearchBarPrefs.desktopBar(it)) },
        set = { v -> rows.editDesktopBar { it.copy(height = SearchBarHeight.stored(v)) } },
        preview = { p, v -> SearchBarPrefs.withDesktopBar(p) { it.copy(height = SearchBarHeight.stored(v)) } }
    )

    val drawerHeight: SettingItem = height(
        get = { SearchBarHeight.of(context, SearchBarPrefs.drawerBar(it)) },
        set = { v -> rows.editDrawerBar { it.copy(height = SearchBarHeight.stored(v)) } },
        preview = { p, v -> SearchBarPrefs.withDrawerBar(p) { it.copy(height = SearchBarHeight.stored(v)) } }
    )

    private fun height(
        get: (LauncherPrefs) -> Int,
        set: (Int) -> Unit,
        preview: (LauncherPrefs, Int) -> LauncherPrefs
    ): SettingItem = SettingItem.Slider(
        R.string.search_bar_height, min = SearchBarHeight.leastDp(context), max = SearchBarHeight.MAX_DP,
        get = get,
        set = set,
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = preview
    ).searchableBy(R.string.search_bar_height_keywords)

    // The drawer bar's distance from the end of the screen it is at
    // (DrawerBarRoom), the one row of the two that its place has.
    val drawerGaps: List<SettingItem> = listOf(
        drawerRoom(
            R.string.search_bar_top_gap, SearchBarGap.MAX_DP, DrawerBarRoom::top, DrawerBarRoom::withTop
        ).hiddenWhen { drawerGapHidden(it, DrawerBarPlacement.TOP) },
        drawerRoom(
            R.string.search_bar_bottom_gap, SearchBarGap.MAX_DP, DrawerBarRoom::bottom, DrawerBarRoom::withBottom
        ).hiddenWhen { drawerGapHidden(it, DrawerBarPlacement.BOTTOM) }
    ).map { it.searchableBy(R.string.drawer_bar_gap_keywords) }

    // The drawer bar's Layout group, as the home bar's (homeRoom), but kept
    // with the rest of the bar's settings.
    val drawerLayout: List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_layout),
        SettingsFold.head(R.string.padding_margins) {
            SettingsFold.named(context, R.string.spacing_side to DrawerBarRoom.side(SearchBarPrefs.drawerBar(it)))
        },
        SettingsFold.label(R.string.widget_margin),
        drawerRoom(
            R.string.surface_margin_side, DrawerBarRoom.SIDE_MAX_DP, DrawerBarRoom::side, DrawerBarRoom::withSide
        ).nested()
    )

    private fun drawerRoom(
        @StringRes title: Int,
        max: Int,
        get: (DrawerSearchBarConfig) -> Int,
        with: (DrawerSearchBarConfig, Int) -> DrawerSearchBarConfig
    ): SettingItem = SettingItem.Slider(
        title, min = 0, max = max,
        get = { get(SearchBarPrefs.drawerBar(it)) },
        set = { v -> rows.editDrawerBar { with(it, v) } },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = { p, v -> SearchBarPrefs.withDrawerBar(p) { with(it, v) } }
    )

    // An unset radius draws as the full pill, so it reads as one.
    val drawer: SettingItem = SettingItem.Slider(
        R.string.style_corner_radius, min = 0, max = DrawerSearchBarConfig.MAX_RADIUS,
        get = {
            (SearchBarPrefs.drawerBar(it).radius ?: DrawerSearchBarConfig.MAX_RADIUS)
                .coerceIn(0, DrawerSearchBarConfig.MAX_RADIUS)
        },
        set = { v -> rows.editDrawerBar { it.copy(radius = v) } },
        display = { fullOrDp(context, it, DrawerSearchBarConfig.MAX_RADIUS) },
        preview = { p, v -> SearchBarPrefs.withDrawerBar(p) { it.copy(radius = v) } }
    )

    val homeRoom = SurfaceTemplate.Own(
        corner = home,
        room = { SurfaceSpacing.BAR_UNSET },
        parts = setOf(SurfaceTemplate.Part.MARGIN_SIDE)
    )

    internal companion object {
        // What hides the row of a gap the bar has only at place.
        fun gapHidden(prefs: LauncherPrefs, place: SearchBarPlacement): SettingItem.HiddenBy? {
            val bar = SearchBarPrefs.desktopBar(prefs)
            return needsOn(R.string.search_bar_show, !bar.isShown)
                ?: dependsOn(R.string.search_bar_place, bar.place != place)
        }

        fun drawerGapHidden(prefs: LauncherPrefs, place: DrawerBarPlacement): SettingItem.HiddenBy? =
            needsOn(R.string.search_bar_show, !DrawerSearchRow.hasField(prefs))
                ?: dependsOn(R.string.search_bar_place, SearchBarPrefs.drawerBar(prefs).place != place)
    }
}
