package com.supernova.launcher.ui.settings.preview

import android.graphics.drawable.Drawable
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.BackdropStrength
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
    val sharedBlur: Int
) {
    // The card's blur: its own, else the Folders page's.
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
                            folder.label, icons.folderPreviewDrawable(folder)?.let(::copy),
                            viewModel.folderMembers(folder.id).map(samples::of), target.look(viewModel), blur
                        )
                    }
                is FolderTarget.Group -> viewModel.drawerGroups().firstOrNull { it.id == target.id }?.let { group ->
                    val apps = viewModel.drawerFolderApps(group)
                    ShownFolder(
                        group.name, copy(icons.drawerFolderIcon(group, apps)), apps.map(samples::of),
                        target.look(viewModel), blur
                    )
                }
            }
        }

        // The cache's icons are shared, and the preview sizes its own.
        private fun copy(icon: Drawable): Drawable = icon.constantState?.newDrawable()?.mutate() ?: icon
    }
}
