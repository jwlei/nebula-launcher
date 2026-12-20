package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.DrawerSearchBarConfig
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: what the search bars have of their own on the template
// (SurfaceTemplate): each bar's corner, kept in its bar's settings
// (searchBarConfig) as before, and the home bar's side margin, the one side
// of its room it had. Its top and bottom are the dock's and the screen's
// (BottomChrome), so it has no rows for them.
internal class SearchBarRooms(context: Context, rows: SettingsCatalogue.Rows) {

    val home: SettingItem = SettingItem.Slider(
        R.string.style_corner_radius, min = 0, max = DesktopSearchBarConfig.MAX_RADIUS,
        get = { SearchBarPrefs.desktopBar(it).radius.coerceIn(0, DesktopSearchBarConfig.MAX_RADIUS) },
        set = { v -> rows.editDesktopBar { it.copy(radius = v) } },
        display = { pillOr(context, it, DesktopSearchBarConfig.MAX_RADIUS) },
        preview = { p, v -> SearchBarPrefs.withDesktopBar(p) { it.copy(radius = v) } }
    )

    // An unset radius draws as the full pill, so it reads as one.
    val drawer: SettingItem = SettingItem.Slider(
        R.string.style_corner_radius, min = 0, max = DrawerSearchBarConfig.MAX_RADIUS,
        get = {
            (SearchBarPrefs.drawerBar(it).radius ?: DrawerSearchBarConfig.MAX_RADIUS)
                .coerceIn(0, DrawerSearchBarConfig.MAX_RADIUS)
        },
        set = { v -> rows.editDrawerBar { it.copy(radius = v) } },
        display = { pillOr(context, it, DrawerSearchBarConfig.MAX_RADIUS) },
        preview = { p, v -> SearchBarPrefs.withDrawerBar(p) { it.copy(radius = v) } }
    )

    // Nebula: the bar's end is the pill (half the bar's height, rounder is
    // the same), so it reads Full as the docks' corner bars do (DockCornerRow).
    private fun pillOr(context: Context, dp: Int, max: Int): String =
        if (dp >= max) {
            context.getString(R.string.dock_corner_full)
        } else {
            context.getString(R.string.padding_dp_value, dp)
        }

    val homeRoom = SurfaceTemplate.Own(
        corner = home,
        room = { SurfaceSpacing.BAR_UNSET },
        parts = setOf(SurfaceTemplate.Part.MARGIN_SIDE)
    )
}
