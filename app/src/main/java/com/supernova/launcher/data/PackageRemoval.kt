package com.supernova.launcher.data

// An uninstalled app's items go. A folder that lost members to it
// gives way as one an app was dragged out of does: one app left
// takes its place, none and it goes. Only a real uninstall comes
// here - an update or an app out of reach for a while never does.
internal object PackageRemoval {
    fun applied(
        original: LauncherModel,
        packageName: String,
        userSerial: Long,
        ownUserSerial: Long
    ): LauncherModel {
        // A widget is its own profile's: one placed before widgets kept a
        // profile (0) is the launcher's own user's.
        fun mine(serial: Long) = (if (serial == 0L) ownUserSerial else serial) == userSerial
        val current = WidgetStacks.withoutPackage(original, packageName, ::mine)
        val removed = current.items.filter { item ->
            when (item.itemType) {
                ItemType.APP,
                ItemType.SHORTCUT -> item.packageName == packageName && item.userSerial == userSerial
                // Only the profile that lost the app loses its widgets: the
                // work copy going leaves the personal widget alone, and the
                // personal one going leaves the work profile's.
                ItemType.WIDGET -> mine(item.userSerial) &&
                    item.widgetProvider?.substringBefore('/') == packageName
                ItemType.FOLDER -> false
            }
        }
        if (removed.isEmpty()) return current
        val removedIds = removed.mapTo(HashSet()) { it.id }
        val touchedFolders = removed.mapNotNullTo(LinkedHashSet()) { it.folderId }

        var next = current.copy(
            items = current.items.filterNot { it.id in removedIds },
            // Overrides for the removed app would otherwise accrete forever.
            appOverrides = current.appOverrides.filterKeys {
                !it.startsWith("$userSerial/$packageName/")
            }
        )
        // Innermost first: a folder inside another that gives way changes
        // what the outer one holds (#369).
        touchedFolders.sortedByDescending { NestedFolders.holders(next.items, it).size }
            .forEach { next = LauncherRepository.withSparseFolderDissolved(next, it) }
        // Any other folder found empty goes too, as it always has, and so
        // does one that held nothing but such folders.
        return next.copy(items = NestedFolders.withEmptyFoldersRemoved(next.items))
    }
}

// Nebula: the drawer dock without several apps that are gone, in one edit.
fun DrawerDock.withoutPackages(gone: List<Pair<String, Long>>): DrawerDock =
    gone.fold(this) { dock, (packageName, userSerial) -> dock.withoutPackage(userSerial, packageName) }

// Nebula: the apps every tab's dock and the shared one hold, themselves or a
// shortcut of theirs: package and user serial.
fun DrawerDock.packages(): Set<Pair<String, Long>> = entries.values.flatten().mapNotNullTo(LinkedHashSet()) { key ->
    DrawerDock.shortcutOf(key)?.let { (serial, name) -> name to serial }
        // A key that is not "serial/package/class" (a backup edited by hand) names no app.
        ?: DrawerDock.appOf(key)?.split('/')?.takeIf { it.size >= 2 }
            ?.let { (serial, name) -> serial.toLongOrNull()?.let { name to it } }
}
