package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.data.SwipeIcon
import com.supernova.launcher.ui.FolderAppSize
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.FolderPictures
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.FolderStyleLenses.own

// Nebula: how the apps are arranged in a folder's icon, on the Folders page
// (page), and the Folder icon group on one folder's own page (own): what it
// shows with Swipe to open folder on, how its apps are arranged in it (#13),
// which its Edit sheet has too (ui/FolderIconAppsChoice), their size, and
// whether there is a background behind them (FolderPlateRow). The arrangement is
// picked on a page of pictures (PictureChoicePage).
internal object FolderIconRows {

    // Upstream has a style and a switch over it, Prioritize first icon. Here
    // the switch is one more arrangement, First app larger, which the search
    // still finds by its name.
    fun page(context: Context, viewModel: LauncherViewModel, pickChoice: (Choice) -> Unit): SettingItem {
        val choices = FolderArrangement.CHOICES
        val name: (FolderArrangement) -> String = { name(context, it) }
        return SettingItem.Row(
            R.string.folder_icon_apps,
            subtitle = { name(FolderArrangement.of(it)) },
            onClick = {
                val now = choices.indexOf(FolderArrangement.of(viewModel.state.value.prefs))
                val draw = FolderPictures(context, viewModel).samples()
                pickChoice(
                    Choice(
                        R.string.folder_icon_apps, choices.map(name), now,
                        onPick = { viewModel.setAll(writes(choices[it])) }
                    ).apply { picture = { draw(choices[it]) } }
                )
            }
        ).resettable(
            RowReset({ a, b -> FolderArrangement.of(a) != FolderArrangement.of(b) }) {
                viewModel.setAll(
                    listOf(
                        PrefWrite(Pref.folderPreviewStyle, it.folderPreviewStyle),
                        PrefWrite(Pref.folderPrioritizeFirst, it.folderPrioritizeFirst)
                    )
                )
            }
        ).searchableBy(R.string.folder_prioritize_first).describedBy(R.string.folder_prioritize_first_previews)
    }

    // Its name, in the rows, on the tiles and on the Edit sheet.
    fun name(context: Context, apps: FolderArrangement): String =
        TileNameText.unbroken(context.getString(EnumLabels.of(apps)))

    // The style under First app larger stays as it was.
    internal fun writes(apps: FolderArrangement): List<PrefWrite<*>> = listOfNotNull(
        PrefWrite(Pref.folderPreviewStyle, apps.style).takeUnless { apps.firstLarger },
        PrefWrite(Pref.folderPrioritizeFirst, apps.firstLarger)
    )

    fun own(
        context: Context,
        viewModel: LauncherViewModel,
        target: FolderTarget,
        rows: FolderStyleRows
    ): List<SettingItem> {
        val name: (FolderArrangement) -> String = { name(context, it) }
        // Its icon is then its first app's.
        val firstOnly: (LauncherPrefs) -> SettingItem.HiddenBy? = {
            val first = FolderLooks.swipeIcon(it, rows.look()) == SwipeIcon.FIRST_APP
            dependsOn(R.string.swipe_icon_shows, first && target.opensOnSwipe(viewModel))
        }
        // Nor is there a plate to size its apps against, or to hide.
        val noPlate: (LauncherPrefs) -> SettingItem.HiddenBy? = {
            val apps = FolderLooks.iconPrefs(it, rows.look())
            firstOnly(it) ?: dependsOn(R.string.folder_icon_apps, FolderAppSize.plateless(apps))
        }
        return listOf(
            SettingItem.Header(R.string.group_folder_icon),
            SwipeIconRows.own(context, viewModel, target, rows),
            rows.choice(
                R.string.folder_icon_apps, FolderArrangement.CHOICES, name,
                own({ it.iconApps }) { look, v -> look.copy(iconApps = v) }
                    .pictured { FolderPictures(context, viewModel).of(target, rows.look()) }
            ) { name(FolderArrangement.of(it)) }.hiddenWhen(firstOnly),
            FolderAppSizeRow.own(context, rows).hiddenWhen(noPlate),
            FolderPlateRow.own(context, rows).hiddenWhen(noPlate)
        )
    }
}
