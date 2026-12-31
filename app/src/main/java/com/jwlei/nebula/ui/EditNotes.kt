package com.jwlei.nebula.ui

import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.SheetAppEditBinding
import com.jwlei.nebula.ui.theme.SurfaceId

// Nebula: what an icon's Edit sheet (AppEditSheet) says about where the icon
// is: how far its changes reach, and that Hide label has nothing to hide
// where no labels are shown.
internal object EditNotes {

    // Once, after the sheet's rows are set to act on a tap.
    fun bind(
        binding: SheetAppEditBinding,
        viewModel: LauncherViewModel,
        place: EditPreviewLook.Place,
        fromDrawer: Boolean,
        shortcut: Boolean
    ) {
        val scope = scope(fromDrawer, shortcut)
        binding.editScope.isVisible = scope != null
        scope?.let(binding.editScope::setText)

        val prefs = viewModel.state.value.prefs
        val labels = if (fromDrawer) {
            drawerLabelsShown(prefs)
        } else {
            labelsShown(prefs, place, folderLook(viewModel, place))
        }
        binding.hideLabelNote.isVisible = !labels
        binding.hideLabelRow.isEnabled = labels
        binding.hideLabelRow.alpha = if (labels) 1f else DISABLED_ALPHA
        binding.hideLabelSwitch.isEnabled = labels
    }

    // What the sheet's changes reach; null for a shortcut, which has no app
    // in the drawer to tell apart from.
    @StringRes
    fun scope(fromDrawer: Boolean, shortcut: Boolean): Int? = when {
        shortcut -> null
        fromDrawer -> R.string.edit_scope_drawer
        else -> R.string.edit_scope_home
    }

    // Whether the place shows its icons' names. folder: the look of the
    // folder it is in, null for none of its own.
    fun labelsShown(prefs: LauncherPrefs, place: EditPreviewLook.Place, folder: FolderLook? = null): Boolean = when {
        place.dock == SurfaceId.DOCK -> prefs.dock.dockLabels
        place.dock == SurfaceId.DRAWER_DOCK -> prefs.drawer.drawerLabels && DrawerExtras.of(prefs).dock.labels
        place.folderId != null -> FolderLooks.prefs(prefs, folder).folders.folderLabels
        else -> prefs.labels.showLabels
    }

    // A drawer app's hidden label counts wherever the drawer names it: in its
    // grid or list (which always has names), in its folders and under a
    // letter of Search by index, set out on its own.
    fun drawerLabelsShown(prefs: LauncherPrefs): Boolean =
        prefs.drawer.drawerLabels || prefs.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST ||
        prefs.folders.folderLabels ||
            IndexApps.stored(prefs).let { it.own && it.labels }

    fun folderLook(viewModel: LauncherViewModel, place: EditPreviewLook.Place): FolderLook? =
        place.folderId?.let { id -> viewModel.state.value.model.items.firstOrNull { it.id == id }?.folderLook }

    private const val DISABLED_ALPHA = 0.5f
}
