package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SwipeIcon
import com.supernova.launcher.ui.FolderAppSize
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.FolderStyleLenses.own

// Nebula: the Folder icon group on one folder's own page: what it shows with
// Swipe to open folder on, how its apps are arranged in it (#13), which its
// Edit sheet has too (ui/FolderIconAppsChoice), and their size.
internal object FolderIconRows {

    fun own(
        context: Context,
        viewModel: LauncherViewModel,
        target: FolderTarget,
        rows: FolderStyleRows
    ): List<SettingItem> {
        val name: (FolderArrangement) -> String = { context.getString(EnumLabels.of(it)) }
        // Its icon is then its first app's.
        val firstOnly: (LauncherPrefs) -> SettingItem.HiddenBy? = {
            val first = FolderLooks.swipeIcon(it, rows.look()) == SwipeIcon.FIRST_APP
            dependsOn(R.string.swipe_icon_shows, first && target.opensOnSwipe(viewModel))
        }
        return listOf(
            SettingItem.Header(R.string.group_folder_icon),
            SwipeIconRows.own(context, viewModel, target, rows),
            rows.choice(
                R.string.folder_icon_apps, FolderArrangement.CHOICES, name,
                own({ it.iconApps }) { look, v -> look.copy(iconApps = v) }
            ) { name(FolderArrangement.of(it)) }.hiddenWhen(firstOnly),
            FolderAppSizeRow.own(context, rows).hiddenWhen {
                val apps = FolderLooks.iconPrefs(it, rows.look())
                firstOnly(it) ?: dependsOn(R.string.folder_icon_apps, FolderAppSize.plateless(apps))
            }
        )
    }
}
