package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import android.graphics.drawable.Drawable
import com.jwlei.nebula.data.BackupHomePage
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.modes.homePiece
import com.jwlei.nebula.ui.ItemIcons
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.ownCopy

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
            ) ?: icons.composedFolderIcon(
                tile.members.take(icons.previewLimit(item.folderLook)).mapNotNull(::appIcon), item.folderLook
            )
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
}
