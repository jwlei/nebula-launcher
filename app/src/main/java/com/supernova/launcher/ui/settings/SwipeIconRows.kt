package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SwipeIcon
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editDrawerExtras

// Nebula: what the icon of a folder with Swipe to open folder on shows, for
// all of them on the Folders page and for one on its own page. The folder's
// Edit sheet has it under the switch itself (ui/SwipeIconChoice).
internal object SwipeIconRows {

    fun page(viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): SettingItem = rows.choice(
        R.string.swipe_folders_show, SwipeIcon.entries, { FolderLooks.swipeIcon(it, null) }, { EnumLabels.of(it) }
    ) { icon ->
        // The default is stored as nothing, as the page's other choices are.
        val stored = icon.takeIf { it != SwipeIcon.FIRST_APP }
        viewModel.editDrawerExtras { copy(folderPage = folderPage.copy(swipeIcon = stored)) }
    }.searchableBy(R.string.swipe_to_open_folder)

    // Its group goes with the row, so another group has to follow it.
    fun own(
        context: Context,
        viewModel: LauncherViewModel,
        target: FolderTarget,
        rows: FolderStyleRows
    ): List<SettingItem> {
        val name: (SwipeIcon) -> String = { context.getString(EnumLabels.of(it)) }
        return listOf(
            SettingItem.Header(R.string.group_folder_icon),
            rows.choice(
                R.string.swipe_icon_shows, SwipeIcon.entries, name,
                FolderStyleRows.Own({ it.swipeIcon }) { look, v -> look.copy(swipeIcon = v) }
            ) { name(FolderLooks.swipeIcon(it, null)) }
                .hiddenWhen { needsOn(R.string.swipe_to_open_folder, !target.opensOnSwipe(viewModel)) }
        )
    }

    // Prioritize first icon's: upstream's says that a swipe-to-open folder
    // shows only its first app, true until one shows its preview.
    fun prioritizeSummary(context: Context, viewModel: LauncherViewModel, prefs: LauncherPrefs): CharSequence {
        val own = viewModel.ownFolderLooks()
        val previews = (own.home.values + own.drawer.values + FolderLook())
            .any { FolderLooks.swipeIcon(prefs, it) == SwipeIcon.PREVIEW }
        return context.getString(
            if (previews) R.string.folder_prioritize_first_previews else R.string.folder_prioritize_first_summary
        )
    }
}
