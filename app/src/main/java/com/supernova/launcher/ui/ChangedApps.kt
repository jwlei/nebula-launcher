package com.supernova.launcher.ui

import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem

// Nebula: the apps whose badge or icon moved, for all that shows one to draw
// it again where it is and leave the rest: a press on an app holds then.
class ChangedApps(
    // The icon itself, not the badge on it.
    val icons: Boolean,
    // Whether a folder shows it too: its picture is drawn from the icons of
    // its apps, but it sums their badges only while folder badges are on.
    private val onFolders: Boolean,
    private val holds: (packageName: String, className: String?, userSerial: Long) -> Boolean
) {
    fun has(app: LaunchableApp): Boolean = holds(app.packageName, app.className, app.userSerial)

    fun hasPackage(packageName: String, userSerial: Long): Boolean = holds(packageName, null, userSerial)

    fun has(item: LauncherItem): Boolean = item.packageName?.let { holds(it, item.className, item.userSerial) } == true

    fun onFolderOf(apps: List<LaunchableApp>): Boolean = onFolders && apps.any(::has)

    fun onFolderWith(items: List<LauncherItem>): Boolean = onFolders && items.any(::has)
}
