package com.supernova.launcher.ui.settings.preview

import android.graphics.drawable.Drawable
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.ui.FolderOver
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.ownCopy
import com.supernova.launcher.ui.settings.FolderTarget
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the folder a folder's own page shows in its preview, in place of
// the sample: its name, its icon on the home screen or in the drawer, its
// apps as the card draws them, its own look (how it opens, its rows, its
// blur) and the blur the Folders page gives the card while it has none of
// its own (FolderPopup draws it so; the page's prefs, not the folder's).
class ShownFolder(
    val name: String,
    val icon: Drawable?,
    val apps: List<Pair<String, Drawable?>>,
    val look: FolderLook,
    val sharedBlur: Int,
    // Where it opens: one kept in the drawer, over the drawer.
    val over: FolderOver
) {
    val blur: Int get() = look.style?.blur ?: sharedBlur

    companion object {
        // The folder target names as it is now; null once it is gone.
        fun of(context: android.content.Context, viewModel: LauncherViewModel, target: FolderTarget): ShownFolder? {
            val samples = ItemSamples(context, viewModel)
            val icons = ItemIcons(context, viewModel)
            val blur = BackdropStrength.picture(viewModel.state.value.prefs, SurfaceId.FOLDER)
            return when (target) {
                is FolderTarget.Placed -> viewModel.state.value.model.items
                    .firstOrNull { it.id == target.id && it.itemType == ItemType.FOLDER }
                    ?.let { folder ->
                        ShownFolder(
                            folder.label, icons.folderPreviewDrawable(folder)?.ownCopy(),
                            viewModel.folderMembers(folder.id).map(samples::of), target.look(viewModel), blur,
                            FolderOver.HOME
                        )
                    }
                is FolderTarget.Group -> viewModel.drawerGroups().firstOrNull { it.id == target.id }?.let { group ->
                    val apps = viewModel.drawerFolderApps(group)
                    ShownFolder(
                        group.name, icons.drawerFolderIcon(group, apps).ownCopy(), apps.map(samples::of),
                        target.look(viewModel), blur, FolderOver.DRAWER
                    )
                }
            }
        }
    }
}
