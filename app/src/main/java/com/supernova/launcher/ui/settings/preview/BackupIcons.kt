package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.data.BackupHomePage
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.modes.homePiece
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.ownCopy

// Nebula: the icons of a backup's home page (BackupHomeView), drawn as the
// launcher draws its own now. Its items are not on the home screen, so nothing
// here may look them up there (ItemIcons.folderPreviewDrawable does). Renders,
// so off the main thread.
internal class BackupIcons(private val context: Context, viewModel: LauncherViewModel) {

    private val icons = ItemIcons(context, viewModel)
    private val catalog = viewModel.appCatalog()

    // By item id; an item with no icon to show has none. Copies, since the
    // cache's instances are shared and the picture sizes them.
    fun of(page: BackupHomePage): Map<String, Drawable> = (page.tiles + page.dock).filterNot { it.hidden }
        .mapNotNull { tile -> icon(tile)?.let { tile.item.id to it.ownCopy(context.resources) } }.toMap()

    private fun icon(tile: BackupHomePage.Tile): Drawable? {
        val item = tile.item
        return when (item.itemType) {
            ItemType.FOLDER -> icons.customFolderIcon(
                item.iconBase64, item.customIconPack, item.customIconName, item.iconRaw, isFolder = true
            ) ?: icons.composedFolderIcon(tile.members.take(MEMBERS).mapNotNull(::appIcon), item.folderLook)
            ItemType.WIDGET -> item.widgetProvider?.takeIf { item.homePiece == null }
                ?.let { catalog.appIconFor(it.substringBefore('/'), item.userSerial) }
            else -> appIcon(item)
        }
    }

    // A shortcut's own picture, else its app's icon.
    private fun appIcon(item: LauncherItem): Drawable? {
        val own = if (item.itemType == ItemType.SHORTCUT) icons.intentItemIcon(item) else null
        return own ?: item.packageName?.let { app ->
            val entry = item.className
            if (entry == null) {
                catalog.appIconFor(app, item.userSerial)
            } else {
                catalog.iconFor(LaunchableApp(app, entry, item.label, item.userSerial), item.appEdit)
            }
        }
    }

    private companion object {
        // As many as the folder icon would show at most.
        const val MEMBERS = 9
    }
}
