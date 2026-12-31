package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.ui.FolderAppSize
import com.jwlei.nebula.ui.FolderPlate
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.editDrawerExtras
import com.jwlei.nebula.ui.settings.FolderStyleLenses.own

// Nebula: Folders > Folder icon's Folder icon background (#13,
// FolderPlate.shown), beside the size of the apps on it.
internal object FolderPlateRow {

    fun row(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.folder_icon_plate,
        get = { FolderPlate.shown(it, null) },
        set = { viewModel.editDrawerExtras { copy(folderIconPlate = it) } },
        subtitle = R.string.folder_icon_plate_summary
    ).hiddenWhen { dependsOn(R.string.folder_icon_apps, FolderAppSize.plateless(it)) }

    // One folder's own, on its page.
    fun own(context: Context, rows: FolderStyleRows): SettingItem {
        val name: (Boolean) -> String = {
            context.getString(if (it) R.string.folder_icon_plate_shown else R.string.folder_icon_plate_hidden)
        }
        return rows.choice(
            R.string.folder_icon_plate, listOf(true, false), name,
            own({ it.iconPlate }) { look, v -> look.copy(iconPlate = v) }
        ) { name(FolderPlate.shown(it, null)) }
    }
}
