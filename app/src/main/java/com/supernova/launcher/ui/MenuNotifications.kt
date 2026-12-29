package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerShortcuts
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.notification.NotificationPreview

// Nebula: the notifications a long-press menu lists, of one app or of all the
// apps in a folder (#39).
internal object MenuNotifications {

    // An app, or one of its shortcuts, which has only what is about it (#388).
    data class Source(val packageName: String, val userSerial: Long, val shortcutId: String? = null) {
        companion object {
            // Null for what has no app: a folder, a launcher action.
            fun of(item: LauncherItem): Source? = item.packageName?.let {
                Source(it, item.userSerial, item.shortcutId ?: DrawerShortcuts.idOf(item.className))
            }

            fun of(app: LaunchableApp) = Source(app.packageName, app.userSerial, DrawerShortcuts.idOf(app.className))
        }
    }

    class Waiting(val source: Source, val preview: NotificationPreview)

    // Newest first, whichever app it is from, each once though the folder has
    // both the app and its shortcut. hidden: a private app before the unlock,
    // whose notifications say what it holds; it isn't even asked for them.
    fun newestFirst(
        sources: List<Source>,
        hidden: (Source) -> Boolean,
        previews: (Source) -> List<NotificationPreview>
    ): List<Waiting> = sources.distinct().filterNot(hidden)
        .flatMap { source -> previews(source).map { Waiting(source, it) } }
        .sortedByDescending { it.preview.postTime }
        .distinctBy { it.preview.key }
}
