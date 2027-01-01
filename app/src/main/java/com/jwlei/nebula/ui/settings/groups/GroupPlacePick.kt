package com.jwlei.nebula.ui.settings.groups

import androidx.core.view.isVisible
import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.data.FolderPlaces
import com.jwlei.nebula.data.GroupPick
import com.jwlei.nebula.databinding.PageGroupEditBinding
import com.jwlei.nebula.ui.DrawerTabSet
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.ListWords
import com.jwlei.nebula.ui.ShownInPick

// A drawer folder page's Shown in row (#238): the tabs and folders the
// folder sits in, and a tick list (ShownInPick) of every tab and every folder
// that can hold it without a loop, each folder with where it sits (#285). The
// page binds again from what is stored.
class GroupPlacePick(
    private val binding: PageGroupEditBinding,
    private val viewModel: LauncherViewModel
) {
    fun bind(folder: DrawerGroup) {
        val pick = GroupPick.Folder(folder)
        val places = FolderPlaces.of(folder, viewModel.drawerGroups())
        // Nebula: with no tab or other folder to put it in, no row.
        binding.groupPlaceButton.isVisible = places.isNotEmpty()
        val names = places
            .filter { viewModel.isPicked(pick, it) }
            .map { it.name }
        binding.groupPlaceValue.text = if (names.isEmpty()) {
            DrawerTabSet.allName(binding.root.context, viewModel.state.value.prefs)
        } else {
            // Nebula: joined as the language joins a list.
            ListWords.join(binding.root.context, names)
        }
    }

    fun pick(folder: DrawerGroup) {
        val places = FolderPlaces.of(folder, viewModel.drawerGroups())
        ShownInPick(binding.root.context, viewModel, GroupPick.Folder(folder), places).show()
    }
}
