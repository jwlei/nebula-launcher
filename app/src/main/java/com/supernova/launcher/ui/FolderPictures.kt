package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.ui.settings.FolderTarget

// Nebula: a picture of an arrangement of a folder icon's apps, for the page
// that picks one (#13, ui/settings/PictureChoicePage): a folder's icon drawn
// that way (ItemIcons), otherwise as it is set. What of and samples give is
// for off the main thread.
internal class FolderPictures(context: Context, private val viewModel: LauncherViewModel) {
    private val icons = ItemIcons(context, viewModel)

    // Of one folder, with its own apps and otherwise its look; null is as the
    // Folders page has it. Draws nothing once the folder is gone.
    fun of(target: FolderTarget, look: FolderLook): (FolderArrangement?) -> Drawable? {
        val draw = drawer(target) ?: return { null }
        return { draw(look.copy(iconApps = it)) }
    }

    // Of every folder, with the first apps there are: as many as any
    // arrangement draws but Grid in a grid, of which nine show both the large
    // and the small apps, where its sixteen are all small.
    fun samples(): (FolderArrangement) -> Drawable? {
        val catalog = viewModel.appCatalog()
        val apps = viewModel.visibleApps()
        val drawn by lazy { apps.asSequence().mapNotNull { catalog.iconFor(it) }.take(APPS).toList() }
        return { icons.composedFolderIcon(drawn, FolderLook(iconApps = it)) }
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
