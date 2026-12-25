package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.ui.FolderAppSize
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: Folders > Folder icon's App size in the folder icon
// (ui/FolderAppSize), under how the apps are arranged in it.
internal object FolderAppSizeRow {

    fun row(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Slider(
        R.string.folder_app_size,
        min = FolderAppSize.MIN, max = FolderAppSize.MAX,
        get = { FolderAppSize.of(it) },
        set = { viewModel.editDrawerExtras { copy(folderAppSize = it) } },
        display = { context.getString(R.string.opacity_percent, it) },
        preview = { prefs, size -> DrawerExtras.with(prefs) { copy(folderAppSize = size) } },
        // Set past what the arrangement has room for: how large they are.
        note = { prefs ->
            val drawn = FolderAppSize.drawn(prefs)
            context.getString(R.string.folder_app_size_most, drawn).takeIf { drawn < FolderAppSize.of(prefs) }
        }
    ).searchableBy(R.string.folder_preview_style)
        .hiddenWhen { dependsOn(R.string.folder_icon_apps, FolderAppSize.plateless(it)) }
}
