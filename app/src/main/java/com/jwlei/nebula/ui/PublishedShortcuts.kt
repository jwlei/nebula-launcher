package com.jwlei.nebula.ui

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import android.os.UserHandle

// Nebula: the shortcuts an app's long-press menu has, for the add sheet's
// Shortcuts tab (#55), beside those an app makes on a screen of its own.
internal object PublishedShortcuts {

    // Every app's, in the menu's order. One question for them all; none while
    // Nebula isn't the home app. Of the activities in the app list alone, as
    // AppCatalog.appShortcuts has it.
    fun byPackage(context: Context, user: UserHandle): Map<String, List<ShortcutInfo>> = runCatching {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val query = LauncherApps.ShortcutQuery().setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
        )
        val listed = launcherApps.getActivityList(null, user).mapTo(HashSet()) { it.componentName }
        launcherApps.getShortcuts(query, user).orEmpty()
            // Nebula's own are its actions, which its row lists.
            .filter { it.isEnabled && it.`package` != context.packageName }
            .filter { shortcut -> shortcut.activity.let { it == null || it in listed } }
            .groupBy { it.`package` }
            .mapValues { (_, shortcuts) -> PopupShortcuts.sorted(shortcuts) }
    }.getOrDefault(emptyMap())

    // appIcon: for one without a picture of its own.
    fun entries(
        shortcuts: List<ShortcutInfo>, userSerial: Long, appIcon: Drawable?, icons: WidgetPickerIcons
    ): List<WidgetPickerEntry.Shortcut> = shortcuts.map { shortcut ->
        val label = (shortcut.shortLabel ?: shortcut.longLabel ?: shortcut.id).toString()
        WidgetPickerEntry.Shortcut(
            packageName = shortcut.`package`,
            label = label,
            icon = icons.shortcut(shortcut) ?: appIcon,
            target = ShortcutTarget.Published(
                DragPayload.DrawerShortcut(shortcut.`package`, shortcut.id, userSerial, label)
            )
        )
    }
}
