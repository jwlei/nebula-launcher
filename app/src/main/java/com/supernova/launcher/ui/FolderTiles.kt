package com.supernova.launcher.ui

import com.supernova.launcher.data.AppOverride
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.GroupPick
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem

// Nebula: an open folder's tiles, for its card (LauncherActivity) and for a
// Folder widget (FolderWidgetView): from one place, so an icon, its badge
// and a folder inside are the same in both.

// A home folder's icons: apps with their badges, shortcuts with their own
// pictures, and a folder inside (#369) as its preview, as it would show on
// home, with its apps' summed badge.
internal fun ItemIcons.drawFolderTiles(adapter: FolderMemberAdapter) {
    adapter.decorateIcon = { icon, member ->
        if (member.itemType == ItemType.FOLDER) {
            val count = if (icon != null) folderBadgeCount(member) else 0
            if (icon != null && count > 0) badgeDrawable(icon, count) else icon
        } else {
            withBadge(icon, member)
        }
    }
    adapter.shortcutIcon = { member, onLate ->
        when (member.itemType) {
            ItemType.SHORTCUT ->
                if (onLate == null) ItemIcons.ShortcutLook(intentItemIcon(member)) else shortcutLook(member, onLate)
            ItemType.FOLDER -> ItemIcons.ShortcutLook(folderPreviewDrawable(member, onLate))
            else -> ItemIcons.ShortcutLook(null)
        }
    }
}

// A drawer folder's tiles: its apps as transient APP items, and the folders
// inside it as FOLDER items, each put in held by its item id.
internal fun LauncherViewModel.drawerFolderTiles(
    group: DrawerGroup,
    members: List<LaunchableApp>,
    held: MutableMap<String, DrawerGroup>
): List<LauncherItem> = drawerFolderContents(group, members).map { pick ->
    val id = memberKey(pick)
    when (pick) {
        is GroupPick.App -> appTile(pick.app, id)
        is GroupPick.Folder -> {
            held[id] = pick.group
            LauncherItem(id = id, itemType = ItemType.FOLDER, label = pick.group.name, hideLabel = pick.group.hideLabel)
        }
    }
}

// An app from the drawer as a tile. The drawer entry's Hide label, which its
// tile in the drawer honours, is the tile's own (#493).
internal fun appTile(app: LaunchableApp, id: String): LauncherItem = LauncherItem(
    id = id,
    itemType = ItemType.APP,
    label = app.label,
    packageName = app.packageName,
    className = app.className,
    userSerial = app.userSerial,
    appEdit = AppOverride(hideLabel = true).takeIf { app.hideLabel }
)
