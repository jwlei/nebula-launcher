package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.ui.settings.FolderTarget

// Nebula: a picture of each arrangement of a folder icon's apps, for the menus
// that pick one (#13): a folder's icon drawn that way (ItemIcons), with its
// background and the apps' size as they are set.
internal class FolderPictures(context: Context, private val viewModel: LauncherViewModel) {
    private val icons = ItemIcons(context, viewModel)

    // Of one folder, with its own apps and otherwise its look; null (as the
    // Folders page has it) is a choice too. Null once the folder is gone.
    fun of(target: FolderTarget, look: FolderLook, choices: List<FolderArrangement?>): List<MenuIcon.Picture>? {
        val draw = drawer(target) ?: return null
        return choices.mapNotNull { draw(look.copy(iconApps = it)) }.map(MenuIcon::Picture)
            .takeIf { it.size == choices.size }
    }

    // Of every folder, with the first apps there are: as many as any
    // arrangement draws but Grid in a grid, of which nine show both the large
    // and the small apps, where its sixteen are all small.
    fun samples(choices: List<FolderArrangement>): List<MenuIcon.Picture> {
        val catalog = viewModel.appCatalog()
        val apps = viewModel.visibleApps().asSequence().mapNotNull { catalog.iconFor(it) }.take(APPS).toList()
        return choices.map { MenuIcon.Picture(icons.composedFolderIcon(apps, FolderLook(iconApps = it))) }
    }

    // The folder's icon for a look, whatever covers its apps left out: an
    // icon picked for it, its first app's with Swipe to open folder on.
    private fun drawer(target: FolderTarget): ((FolderLook) -> Drawable?)? = when (target) {
        is FolderTarget.Placed -> viewModel.state.value.model.items
            .firstOrNull { it.id == target.id && it.itemType == ItemType.FOLDER }
            ?.copy(customIconPack = null, customIconName = null, iconBase64 = null, swipeToOpen = false)
            ?.let { folder -> { look -> icons.folderPreviewDrawable(folder.copy(folderLook = look)) } }
        is FolderTarget.Group -> viewModel.drawerGroups().firstOrNull { it.id == target.id }
            ?.copy(iconPack = null, iconName = null, iconBase64 = null)
            ?.let { group ->
                val apps = viewModel.drawerFolderApps(group);
                { look -> icons.drawerFolderIcon(group, apps, look = look) }
            }
    }

    private companion object {
        const val APPS = 9
    }
}
