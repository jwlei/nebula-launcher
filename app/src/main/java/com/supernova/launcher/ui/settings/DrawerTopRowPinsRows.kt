package com.supernova.launcher.ui.settings

import android.app.Activity
import android.content.Context
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.TopRowExcludedPicker
import com.supernova.launcher.ui.editTopRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Nebula: App drawer > Layout, under Favorites row: whether recently opened apps
// fill the places the pinned apps leave (off, the row is the pins alone), and
// the apps Don't suggest keeps out of them (data/TopRowPins).
internal object DrawerTopRowPinsRows {

    fun fill(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.drawer_top_row_fill,
        get = { DrawerExtras.of(it).topRow.fill },
        set = { viewModel.editTopRow { copy(fill = it) } },
        subtitle = R.string.drawer_top_row_fill_summary
    ).searchableBy(R.string.drawer_favorites_row).hiddenWhen { rowOff(it) }.nested()

    // The way back from an app's Don't suggest: the apps it holds, ticked.
    fun excluded(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Row(
        R.string.drawer_top_row_excluded,
        subtitle = { prefs ->
            val count = DrawerExtras.of(prefs).topRow.excluded.size
            if (count == 0) {
                context.getString(R.string.option_none)
            } else {
                context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
            }
        },
        onClick = { pick(context, viewModel) }
    ).searchableBy(R.string.drawer_favorites_row).hiddenWhen {
        rowOff(it) ?: needsOn(R.string.drawer_top_row_fill, !DrawerExtras.of(it).topRow.fill)
    }.nested()

    private fun rowOff(prefs: com.supernova.launcher.data.LauncherPrefs) =
        needsOn(R.string.drawer_favorites_row, !prefs.drawerFrequentRow)

    // Tapped before the app list has come, it opens as that comes.
    private fun pick(context: Context, viewModel: LauncherViewModel) {
        val activity = context as? Activity ?: return
        if (viewModel.state.value.apps.isNotEmpty()) {
            TopRowExcludedPicker.show(activity, viewModel)
        } else {
            (activity as? LifecycleOwner)?.lifecycleScope?.launch {
                viewModel.state.first { it.apps.isNotEmpty() }
                TopRowExcludedPicker.show(activity, viewModel)
            }
        }
    }
}
