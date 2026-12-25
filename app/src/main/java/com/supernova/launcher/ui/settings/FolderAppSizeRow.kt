package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderAppSize
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras
import com.supernova.launcher.ui.settings.FolderStyleLenses.own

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
        note = { note(context, it) }
    ).searchableBy(R.string.folder_preview_style).describedBy(R.string.folder_app_size_over)
        .hiddenWhen { dependsOn(R.string.folder_icon_apps, FolderAppSize.plateless(it)) }

    // One folder's own, on its page.
    fun own(context: Context, rows: FolderStyleRows): SettingItem = rows.slider(
        R.string.folder_app_size, FolderAppSize.MIN..FolderAppSize.MAX,
        own({ it.iconAppSize }) { look, v -> look.copy(iconAppSize = v) }.noted { note(context, it, rows.look()) },
        { FolderAppSize.of(it) }
    ) { context.getString(R.string.opacity_percent, it) }

    // What the bar can do that its title doesn't say; set past what the
    // arrangement has room for, how large they are.
    private fun note(context: Context, prefs: LauncherPrefs, own: FolderLook? = null): CharSequence {
        val drawn = FolderAppSize.drawn(prefs, own)
        return if (drawn < FolderAppSize.of(prefs, own)) {
            context.getString(R.string.folder_app_size_most, drawn)
        } else {
            context.getString(R.string.folder_app_size_over)
        }
    }
}
