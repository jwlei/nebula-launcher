package com.supernova.launcher.ui

import androidx.appcompat.app.AppCompatActivity
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.FolderToDrawer
import com.supernova.launcher.data.GroupPick
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem

// Nebula: New folder, where the folder will be: in the drawer's tabs and on
// the home screen. A checklist whose title is the folder's name; nothing is
// made until it is saved with an app ticked, so there is never an empty one.
class NewFolder(private val activity: AppCompatActivity, private val viewModel: LauncherViewModel) {

    // tab: the one it goes in, null for the main list. first: ticked already.
    fun inDrawer(tab: DrawerGroup?, first: LaunchableApp? = null) {
        // As a drawer folder's Select apps: the Work tab keeps its own.
        val apps = if (viewModel.workTabActive()) viewModel.personalApps() else viewModel.visibleApps()
        val inTab = tab?.let { apps.filter { app -> viewModel.isPicked(GroupPick.App(app), it) }.toSet() }.orEmpty()
        // The apps of the list it is made in until all are asked for: a
        // tab's own, or the main list's. A tab with none yet lists them all.
        val filter = when {
            tab == null -> {
                val off = viewModel.offMainList()
                ChecklistFilter.inGroup<LaunchableApp>(activity) { app -> off(GroupPick.App(app)) }
            }
            inTab.isNotEmpty() -> ChecklistFilter.inGroup(activity) { it !in inTab }
            else -> null
        }
        pick(apps, first, filter) { folder, _ -> viewModel.addDrawerFolder(folder, tab?.id) }
    }

    // In an app icon's place, with the app in it.
    fun around(item: LauncherItem) {
        val apps = viewModel.visibleApps()
        val own = apps.firstOrNull { viewModel.hiddenKey(it) == FolderToDrawer.memberKey(item) }
        pick(apps, own, null) { folder, picked ->
            // Unticked, the icon stays, and the folder goes beside it.
            if (own != null && own !in picked) {
                place(folder, picked)
            } else {
                viewModel.addFolderAround(item.id, folder.name, picked.filter { it != own })
            }
        }
    }

    private fun place(folder: DrawerGroup, apps: List<LaunchableApp>) {
        TappedPlacement.place(viewModel, viewModel.state.value.currentPage) { spot ->
            viewModel.addFolderToWorkspace(folder, apps, spot.page, spot.cellX, spot.cellY)
        }
    }

    private fun pick(
        apps: List<LaunchableApp>,
        first: LaunchableApp?,
        filter: ChecklistFilter<LaunchableApp>?,
        onPicked: (DrawerGroup, List<LaunchableApp>) -> Unit
    ) {
        val unnamed = activity.getString(R.string.folder)
        val ticked = BooleanArray(apps.size) { apps[it] == first }
        val look = PickerLook.of(activity, viewModel.state.value.prefs)
        AppChecklist(look, apps, ticked, viewModel.appCatalog()::iconFor, LaunchableApp::label, filter)
            .showRenamable(unnamed) { ticks, typed ->
                val picked = apps.filterIndexed { index, _ -> ticks[index] }
                if (picked.isNotEmpty()) {
                    val folder = DrawerGroup(
                        FolderToDrawer.groupName(typed, unnamed), picked.map(viewModel::hiddenKey).toSet(),
                        type = DrawerGroupType.FOLDER, keepInMain = false, id = DrawerGroup.newId()
                    )
                    onPicked(folder, picked)
                }
            }
    }
}
