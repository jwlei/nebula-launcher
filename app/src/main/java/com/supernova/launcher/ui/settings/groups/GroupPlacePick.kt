package com.supernova.launcher.ui.settings.groups

import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.FolderPlaces
import com.supernova.launcher.data.GroupPick
import com.supernova.launcher.databinding.PageGroupEditBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.ListWords
import com.supernova.launcher.ui.PickSheet
import com.supernova.launcher.ui.PickerLook

// A drawer folder page's Shown in row (#238): the tabs and folders the
// folder sits in, and a tick list of every tab and every folder that can
// hold it without a loop, each folder with where it sits (#285). Save stores the ticks that changed, as the tab's or
// folder's own Select apps would; the page binds again from what is stored.
class GroupPlacePick(
    private val binding: PageGroupEditBinding,
    private val viewModel: LauncherViewModel
) {
    fun bind(folder: DrawerGroup) {
        val pick = GroupPick.Folder(folder)
        val places = FolderPlaces.of(folder, viewModel.drawerGroups())
        // Nebula: with no tab or other folder to put it in, no row.
        binding.groupPlaceRow.isVisible = places.isNotEmpty()
        val names = places
            .filter { viewModel.isPicked(pick, it) }
            .map { it.name }
        binding.groupPlaceValue.text = if (names.isEmpty()) {
            binding.root.context.getString(R.string.group_shown_in_list)
        } else {
            // Nebula: joined as the language joins a list.
            ListWords.join(binding.root.context, names)
        }
    }

    fun pick(folder: DrawerGroup) {
        val context = binding.root.context
        val places = FolderPlaces.of(folder, viewModel.drawerGroups())
        if (places.isEmpty()) return
        val pick = GroupPick.Folder(folder)
        val saved = places.map { viewModel.isPicked(pick, it) }.toBooleanArray()
        val groups = viewModel.drawerGroups()
        val labels = places.map { place ->
            val where = when {
                place.type == DrawerGroupType.TAB -> context.getString(R.string.group_type_tab)
                // Nebula: the paths joined as the language joins a list.
                else -> FolderPlaces.paths(place, groups).takeIf { it.isNotEmpty() }
                    ?.let { context.getString(R.string.group_folder_in, ListWords.join(context, it)) }
                    ?: context.getString(R.string.folder)
            }
            "${place.name} · $where"
        }
        val title = context.getString(R.string.group_shown_in)
        PickSheet(PickerLook.of(context, viewModel.state.value.prefs), title, labels)
            .many(saved) { ticks ->
                places.indices.filter { ticks[it] != saved[it] }.forEach { i ->
                    viewModel.setGroupMembership(places[i].id, mapOf(pick to ticks[i]))
                }
            }
    }
}
