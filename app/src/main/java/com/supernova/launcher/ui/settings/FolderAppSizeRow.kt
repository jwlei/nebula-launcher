package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderAppSize
import com.supernova.launcher.ui.FolderIconFit
import com.supernova.launcher.ui.FolderPlate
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
        display = { percent(context, it) },
        preview = ::sized,
        note = { note(context, it) }
    ).apply { noteAt = { prefs, size -> note(context, sized(prefs, size)) } }
        .searchableBy(R.string.folder_preview_style).describedBy(R.string.folder_app_size_over)
        .hiddenWhen { dependsOn(R.string.folder_icon_apps, FolderAppSize.plateless(it)) }

    // One folder's own, on its page.
    fun own(context: Context, rows: FolderStyleRows): SettingItem = rows.slider(
        R.string.folder_app_size, FolderAppSize.MIN..FolderAppSize.MAX,
        own({ it.iconAppSize }) { look, v -> look.copy(iconAppSize = v) }
            .saying { context.getString(R.string.folder_style_follow_value, percent(context, it)) }
            .noted { prefs, look -> note(context, prefs, look) },
        { FolderAppSize.of(it) }
    ) { percent(context, it) }

    private fun percent(context: Context, size: Int): String = context.getString(R.string.opacity_percent, size)

    private fun sized(prefs: LauncherPrefs, size: Int): LauncherPrefs =
        DrawerExtras.with(prefs) { copy(folderAppSize = size) }

    // What the bar can do that its title doesn't say; set past what the
    // arrangement has room for, how large they are. With the background
    // hidden there is no edge to reach over.
    private fun note(context: Context, prefs: LauncherPrefs, own: FolderLook? = null): CharSequence? =
        FolderAppSize.heldAt(prefs, own, FolderIconFit.of(prefs, own))
            ?.let { context.getString(R.string.folder_app_size_most, it) }
            ?: context.getString(R.string.folder_app_size_over).takeIf { FolderPlate.shown(prefs, own) }
}
