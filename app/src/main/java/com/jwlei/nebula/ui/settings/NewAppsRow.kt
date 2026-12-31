package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.NewAppsPick
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula: New apps go to, on the App drawer page (NewApps).
internal object NewAppsRow {

    fun of(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem =
        SettingItem.Row(
            R.string.new_apps_to,
            subtitle = { prefs -> NewAppsPick.of(context, viewModel, prefs).run { label(current) } },
            onClick = {
                val pick = NewAppsPick.of(context, viewModel)
                rows.pick(
                    R.string.new_apps_to, pick.options, pick.options.indexOf(pick.current), pick::label
                ) { store(viewModel, it) }
            }
        ).resettable(RowReset.of({ DrawerExtras.of(it).newAppsTo }) { store(viewModel, it) })

    private fun store(viewModel: LauncherViewModel, to: String) =
        viewModel.editDrawerExtras { copy(newAppsTo = to) }
}
