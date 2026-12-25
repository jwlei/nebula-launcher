package com.supernova.launcher.ui

import android.graphics.drawable.Drawable
import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.SwipeIcon
import com.supernova.launcher.databinding.SheetAppEditBinding
import com.supernova.launcher.ui.FolderEditSheet.IconChoice

// Nebula: what a folder's Edit sheet has of the folder's own look: what its
// icon shows with Swipe to open folder on (SwipeIconChoice), and how its apps
// are arranged in it (FolderIconAppsChoice). Kept here as picked and stored at
// once, so the icon is drawn with a pick before the store has it.
internal class FolderIconPicks(
    binding: SheetAppEditBinding,
    private val viewModel: LauncherViewModel,
    private val folder: EditableFolder,
    private val icon: IconChoice,
    private val onLook: (FolderLook) -> Unit
) {
    var swipeToOpen: Boolean = folder.swipeToOpen
    private var look: FolderLook = folder.style?.look?.invoke() ?: FolderLook()
    private val shows: SwipeIcon get() = FolderLooks.swipeIcon(viewModel.state.value.prefs, look)

    // Draws the sheet's icon again, once there is one to draw.
    var render: () -> Unit = {}

    private val swipeIcon = SwipeIconChoice(binding, shows) {
        keep(FolderLooks.withSwipeIcon(viewModel.state.value.prefs, look, it))
    }
    private val apps = FolderIconAppsChoice(binding, viewModel, ::pictures) { keep(look.copy(iconApps = it)) }
    private val drawer by lazy { FolderPictures(binding.root.context, viewModel) }

    // Off the main thread.
    fun drawn(): Drawable? = folder.drawn(icon, swipeToOpen, look)

    // Each choice only while it decides what the icon looks like.
    fun refresh() {
        swipeIcon.show(folder.swipes?.toOpen?.opens?.invoke(swipeToOpen) == true && !icon.isCustom)
        val firstOnly = swipeToOpen && shows == SwipeIcon.FIRST_APP
        apps.show(folder.style != null && !icon.isCustom && !firstOnly, look.iconApps)
        render()
    }

    private fun pictures(choices: List<FolderArrangement?>): List<MenuIcon>? =
        folder.style?.let { drawer.of(it.target, look, choices) }

    private fun keep(changed: FolderLook) {
        look = changed
        folder.style?.set?.invoke(changed)
        onLook(changed)
        refresh()
    }
}
