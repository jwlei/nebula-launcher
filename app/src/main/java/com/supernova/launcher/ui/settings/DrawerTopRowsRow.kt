package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.TopRows
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: App drawer > Layout's Rows of recent apps, under Favorites row (ui/DrawerTopRows).
internal object DrawerTopRowsRow {

    fun row(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Slider(
        R.string.drawer_top_rows,
        min = 1, max = TopRows.MAX,
        get = { TopRows.of(it) },
        set = { viewModel.editDrawerExtras { copy(drawerTopRows = it) } },
        display = { it.toString() },
        // Whichever of them show, the setting stays: say why some may not.
        note = { prefs -> context.getString(R.string.drawer_top_rows_note).takeIf { TopRows.of(prefs) > 1 } }
    ).searchableBy(R.string.drawer_favorites_row)
        .hiddenWhen { needsOn(R.string.drawer_favorites_row, !it.drawerFrequentRow) }.nested()
}
