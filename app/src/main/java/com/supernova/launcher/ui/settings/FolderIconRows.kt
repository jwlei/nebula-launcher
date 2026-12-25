package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.SwipeIcon
import com.supernova.launcher.ui.FolderAppSize
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.FolderPictures
import com.supernova.launcher.ui.FolderPreviewStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.FolderStyleLenses.own

// Nebula: how the apps are arranged in a folder's icon, on the Folders page
// (page), and the Folder icon group on one folder's own page (own): what it shows with
// Swipe to open folder on, how its apps are arranged in it (#13), which its
// Edit sheet has too (ui/FolderIconAppsChoice), and their size.
internal object FolderIconRows {

    // As Rows.choice, with a picture of each (FolderPictures).
    fun page(context: Context, viewModel: LauncherViewModel, pickChoice: (Choice) -> Unit): SettingItem {
        val styles = FolderPreviewStyle.entries
        val name: (FolderPreviewStyle) -> String = { context.getString(EnumLabels.of(it)) }
        val set: (FolderPreviewStyle) -> Unit = { viewModel.set(Pref.folderPreviewStyle, it) }
        return SettingItem.Row(
            R.string.folder_icon_apps,
            subtitle = { name(it.folderPreviewStyle) },
            onClick = {
                val now = styles.indexOf(viewModel.state.value.prefs.folderPreviewStyle)
                pickChoice(
                    Choice(R.string.folder_icon_apps, styles.map(name), now, onPick = { set(styles[it]) }).apply {
                        pictures = FolderPictures(context, viewModel).samples(styles.map { FolderArrangement(it) })
                    }
                )
            }
        ).resettable(
            RowReset({ a, b -> a.folderPreviewStyle != b.folderPreviewStyle }) { set(it.folderPreviewStyle) }
        ).hiddenWhen { needsOff(R.string.folder_prioritize_first, it.folderPrioritizeFirst) }
    }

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
                    .pictured { FolderPictures(context, viewModel).of(target, rows.look(), it) }
            ) { name(FolderArrangement.of(it)) }.hiddenWhen(firstOnly),
            FolderAppSizeRow.own(context, rows).hiddenWhen {
                val apps = FolderLooks.iconPrefs(it, rows.look())
                firstOnly(it) ?: dependsOn(R.string.folder_icon_apps, FolderAppSize.plateless(apps))
            }
        )
    }
}
