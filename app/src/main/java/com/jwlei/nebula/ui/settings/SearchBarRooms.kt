package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DesktopSearchBarConfig
import com.jwlei.nebula.ui.DrawerSearchBarConfig
import com.jwlei.nebula.ui.SearchBarGap
import com.jwlei.nebula.ui.SearchBarHeight
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.isShown
import com.jwlei.nebula.ui.place
import com.jwlei.nebula.ui.theme.SurfaceSpacing

// Nebula: what the search bars have of their own on the template
// (SurfaceTemplate): each bar's corner and height, kept in its bar's settings
// (searchBarConfig), and the home bar's side margin. Its top and bottom are the
// dock's and the screen's (BottomChrome): in place of margins there it has its
// distance from the one it is placed by (gaps).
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
    }
}
