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

// Nebula: what the search bars have of their own on the template
// (SurfaceTemplate): each bar's corner and height, kept in its bar's settings
// (searchBarConfig); its width is BarSizeRows'. The home bar's top and bottom
// are the dock's and the screen's (BottomChrome): in place of margins there it
// has its distance from the top while it is there (topGap), and the drawer's
// has its distance from the end of the screen it is at (drawerAbove and
// drawerBelow), on the App drawer page.
internal class SearchBarRooms(private val context: Context, private val rows: SettingsCatalogue.Rows) {

    val home: SettingItem = SettingItem.Slider(
        R.string.style_corner_radius, min = 0, max = DesktopSearchBarConfig.MAX_RADIUS,
        get = { SearchBarPrefs.desktopBar(it).radius.coerceIn(0, DesktopSearchBarConfig.MAX_RADIUS) },
        set = { v -> rows.editDesktopBar { it.copy(radius = v) } },
        display = { fullOrDp(context, it, DesktopSearchBarConfig.MAX_RADIUS) },
        preview = { p, v -> SearchBarPrefs.withDesktopBar(p) { it.copy(radius = v) } }
    )

    // Its distance from the top (SearchBarGap), while it is placed there. Its
    // distances from the dock and from the navigation bar are on the Home
    // screen page, with the rest of what stands down that screen
    // (HomeChromeRows).
    val topGap: SettingItem = SettingItem.Slider(
        R.string.search_bar_top_gap, min = 0, max = SearchBarGap.MAX_DP,
        get = { SearchBarGap.top(SearchBarPrefs.desktopBar(it)) },
        set = { v -> rows.editDesktopBar { SearchBarGap.withTop(it, v) } },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = { p, v -> SearchBarPrefs.withDesktopBar(p) { SearchBarGap.withTop(it, v) } },
        measure = Measure.BAR_TOP
    ).hiddenWhen { gapHidden(it, SearchBarPlacement.TOP) }.searchableBy(R.string.search_bar_gap_keywords)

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
        preview = preview,
        measure = Measure.BAR_HEIGHT
    ).searchableBy(R.string.search_bar_height_keywords)

    // The drawer bar's distance from the end of the screen it is at
    // (DrawerBarRoom), the one row of the two that its place has. In the App
    // drawer page's Spacing (DrawerRoomRows); the bar's page leads there.
    val drawerAbove: SettingItem = drawerRoom(
        R.string.home_room_above_bar, DrawerBarPlacement.TOP, DrawerBarRoom::top, DrawerBarRoom::withTop
    ).searchableBy(R.string.search_bar_top_gap)

    val drawerBelow: SettingItem = drawerRoom(
        R.string.home_room_below_bar, DrawerBarPlacement.BOTTOM, DrawerBarRoom::bottom, DrawerBarRoom::withBottom
    ).searchableBy(R.string.was_search_bar_bottom_gap)

    private fun drawerRoom(
        @StringRes title: Int,
        place: DrawerBarPlacement,
        get: (DrawerSearchBarConfig) -> Int,
        with: (DrawerSearchBarConfig, Int) -> DrawerSearchBarConfig
    ): SettingItem = SettingItem.Slider(
        title, min = 0, max = SearchBarGap.MAX_DP,
        get = { get(SearchBarPrefs.drawerBar(it)) },
        set = { v -> rows.editDrawerBar { with(it, v) } },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = { p, v -> SearchBarPrefs.withDrawerBar(p) { with(it, v) } },
        measure = Measure.DRAWER_BAR
    ).hiddenWhen { drawerGapHidden(it, place) }.searchableBy(R.string.drawer_bar_gap_keywords)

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

    internal companion object {
        // What hides the row of a gap the bar has only at place.
        fun gapHidden(prefs: LauncherPrefs, place: SearchBarPlacement): SettingItem.HiddenBy? {
            val bar = SearchBarPrefs.desktopBar(prefs)
            return needsOn(R.string.search_bar_show, !bar.isShown)
                ?: dependsOn(R.string.search_bar_place, bar.place != place)
        }

        // On the App drawer page: both rows it waits on are on the bar's.
        fun drawerGapHidden(prefs: LauncherPrefs, place: DrawerBarPlacement): SettingItem.HiddenBy? =
            needsOn(R.string.search_bar_show, !DrawerSearchRow.hasField(prefs), R.string.drawer_search_bar)
                ?: SettingItem.HiddenBy(
                    R.string.search_bar_place, SettingItem.HiddenBy.Needs.OTHER, R.string.drawer_search_bar
                ).takeIf { DrawerBarPlacement.of(prefs).atBottom != place.atBottom }
    }
}
