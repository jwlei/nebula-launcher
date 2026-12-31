package com.jwlei.nebula.ui

import android.widget.Toast
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.text.scale
import com.jwlei.nebula.R
import com.jwlei.nebula.data.FolderTarget
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LabelOrder

// Nebula: Choose a folder to open: a row per folder, those on the home screen
// first, then the drawer's, which say so. Shared by the action picker
// (gestures, icon swipes) and the home-screen shortcut list, as PagePicker is.
object FolderPicker {

    private const val NOTE_SCALE = 0.875f

    private class Choice(val target: FolderTarget, val name: String, val icon: PickSheet.PickIcon?)

    // label: the action's name once it has the folder ("Open Games").
    fun show(look: PickerLook, viewModel: LauncherViewModel, onFolder: (target: String, label: String) -> Unit) {
        val context = look.context
        val choices = home(look, viewModel) + drawer(look, viewModel)
        if (choices.isEmpty()) {
            PillToast.makeText(context, R.string.action_no_folders, Toast.LENGTH_SHORT).show()
            return
        }
        val labels = choices.map { if (it.target.inDrawer) inDrawer(look, it.name) else it.name }
        PickSheet(look, context.getString(R.string.action_choose_folder), labels, choices.map { it.icon }).one {
            onFolder(choices[it].target.encode(), context.openFolderName(choices[it].name))
        }
    }

    // The name, and under it where it is, as a row's second line looks.
    private fun inDrawer(look: PickerLook, name: String): CharSequence = buildSpannedString {
        appendLine(name)
        color(look.muted) {
            scale(NOTE_SCALE) { append(look.context.getString(R.string.settings_section_drawer)) }
        }
    }

    private fun home(look: PickerLook, viewModel: LauncherViewModel): List<Choice> {
        val icons = ItemIcons(look.context, viewModel)
        val folders = viewModel.state.value.model.items.filter { it.itemType == ItemType.FOLDER }
        return LabelOrder.sorted(folders) { it.label }.map { folder ->
            Choice(
                FolderTarget(inDrawer = false, folder.id), look.context.shownFolderName(folder.label),
                icons.folderPreviewDrawable(folder)?.let(PickSheet::PickIcon)
            )
        }
    }

    private fun drawer(look: PickerLook, viewModel: LauncherViewModel): List<Choice> {
        val icons = ItemIcons(look.context, viewModel)
        return viewModel.drawerFolderGroups().map { group ->
            val icon = icons.drawerFolderIcon(group, viewModel.drawerFolderApps(group))
            Choice(FolderTarget(inDrawer = true, group.id), group.name, PickSheet.PickIcon(icon))
        }
    }
}
