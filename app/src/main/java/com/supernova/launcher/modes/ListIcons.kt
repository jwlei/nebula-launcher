package com.supernova.launcher.modes

import android.graphics.drawable.Drawable
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.IconThread
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherViewModel

// The list's icons as the rest of the launcher draws them, badges included.
// One not in the cache renders off the main thread, and onLate says when.
class ListIcons(private val viewModel: LauncherViewModel, private val icons: ItemIcons) {

    fun of(app: LaunchableApp, onLate: () -> Unit): Drawable? {
        val catalog = viewModel.appCatalog()
        val icon = catalog.cachedIcon(app)
        if (icon == null) IconThread.renderAll(listOf { catalog.iconFor(app) }, onLate)
        return icons.withBadge(icon, app.packageName, app.className, app.userSerial)
    }

    fun of(folder: ListRow.Folder, onLate: () -> Unit): Drawable {
        val group = DrawerGroup(folder.name, folder.apps.map(AppKeys::of).toSet())
        // The list's own folder, not the drawer's of that name.
        val icon = icons.drawerFolderIcon(group, folder.apps, onLate = onLate, look = FolderLook())
        return icons.withFolderBadge(icon, folder.apps)
    }
}
