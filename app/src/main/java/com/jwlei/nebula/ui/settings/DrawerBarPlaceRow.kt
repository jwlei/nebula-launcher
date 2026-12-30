package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerBarPlacement
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.placedAt

// Nebula: where the drawer's search bar goes. With the drawer's dock on, the
// bottom is two places, over the dock and under it, named as for the home
// screen's bar.
internal object DrawerBarPlaceRow {

    fun row(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem {
        val pick = { place: DrawerBarPlacement -> rows.editDrawerBar { it.placedAt(place) } }
        return SettingItem.Row(
            R.string.search_bar_place,
            subtitle = { context.getString(label(it, DrawerBarPlacement.of(it))) },
            // The places as they are at the tap: the dock may have come or gone.
            onClick = {
                val prefs = viewModel.state.value.prefs
                val places = offered(prefs)
                rows.pick(
                    R.string.search_bar_place, places, places.indexOf(DrawerBarPlacement.of(prefs)),
                    { context.getString(label(prefs, it)) }, pick
                )
            }
        ).resettable(RowReset.of(DrawerBarPlacement::of) { pick(it) })
    }

    // Top to bottom.
    fun offered(prefs: LauncherPrefs): List<DrawerBarPlacement> = listOfNotNull(
        DrawerBarPlacement.TOP, DrawerBarPlacement.ABOVE_DOCK.takeIf { docked(prefs) }, DrawerBarPlacement.BOTTOM
    )

    @StringRes
    fun label(prefs: LauncherPrefs, place: DrawerBarPlacement): Int = when (place) {
        DrawerBarPlacement.TOP -> R.string.tab_bar_top
        DrawerBarPlacement.ABOVE_DOCK -> R.string.search_bar_above_dock
        DrawerBarPlacement.BOTTOM -> if (docked(prefs)) R.string.search_bar_below_dock else R.string.tab_bar_bottom
        DrawerBarPlacement.HIDDEN -> R.string.mode_off
    }

    private fun docked(prefs: LauncherPrefs): Boolean = DrawerExtras.of(prefs).dock.enabled
}
