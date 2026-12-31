package com.jwlei.nebula.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import android.os.UserHandle
import kotlinx.serialization.Serializable
import java.net.URLDecoder
import java.net.URLEncoder

// Nebula: a shortcut in the drawer's list (#34), such as a website a browser
// adds: whose it is, its id there, its name, and when it was added.
@Serializable
data class DrawerShortcut(
    val userSerial: Long = 0L,
    val packageName: String = "",
    val id: String = "",
    val label: String = "",
    val added: Long = 0L
) {
    fun isSameAs(other: DrawerShortcut): Boolean =
        id == other.id && packageName == other.packageName && userSerial == other.userSerial

    fun isOf(packageName: String, userSerial: Long): Boolean =
        this.packageName == packageName && this.userSerial == userSerial
}

// Nebula: in the list each is an app entry of its own, with its id where an
// app has its activity, so it is sorted, searched, renamed, given an icon and
// put in tabs and folders by the code that does it for apps. What only a real
// app has (an activity, notifications, App info's component) asks here first.
object DrawerShortcuts {
    private const val CLASS = "shortcut:"

    // The id is the app's own text, a web address say. Encoded, it has none of
    // the characters the drawer's keys and lists are split at.
    fun classOf(id: String): String = CLASS + URLEncoder.encode(id, "UTF-8")

    // The shortcut an entry's class names; null for an app's.
    fun idOf(className: String?): String? = className?.takeIf { it.startsWith(CLASS) }
        ?.let { runCatching { URLDecoder.decode(it.removePrefix(CLASS), "UTF-8") }.getOrNull() }

    fun isOne(app: LaunchableApp): Boolean = idOf(app.className) != null

    fun isKey(key: String): Boolean = key.substringAfterLast('/').startsWith(CLASS)

    // The entry of one, as its app is: in the work profile or the private space.
    fun entry(shortcut: DrawerShortcut, owner: LaunchableApp? = null) = LaunchableApp(
        packageName = shortcut.packageName,
        className = classOf(shortcut.id),
        label = shortcut.label,
        userSerial = shortcut.userSerial,
        installTime = shortcut.added,
        updateTime = shortcut.added,
        privateSpace = owner?.privateSpace == true,
        work = owner?.work == true
    )

    // The apps with the shortcuts after them. One whose app isn't listed
    // (uninstalled, in a locked private space) is left out with it, unless the
    // app is there and only has no icon to open it by, as the search in the
    // phone's settings (#55): unlisted answers for those
    // (appWithoutEntry). Nothing is listed before the apps are.
    fun listed(
        apps: List<LaunchableApp>,
        shortcuts: List<DrawerShortcut>,
        unlisted: (DrawerShortcut) -> LaunchableApp? = { null }
    ): List<LaunchableApp> {
        if (apps.isEmpty() || shortcuts.isEmpty()) return apps
        val owners = apps.associateBy { it.userSerial to it.packageName }
        return apps + shortcuts.mapNotNull { shortcut ->
            val owner = owners[shortcut.userSerial to shortcut.packageName] ?: unlisted(shortcut)
            owner?.let { entry(shortcut, it) }
        }
    }

    // An entry put on the home screen or in a home folder is a shortcut there,
    // as one an app adds. picture: its icon, to keep with it.
    fun placed(model: LauncherModel, picture: (LauncherItem, String) -> String?): LauncherModel {
        if (model.items.none { it.itemType == ItemType.APP && idOf(it.className) != null }) return model
        return model.copy(
            items = model.items.map { item ->
                val id = idOf(item.className).takeIf { item.itemType == ItemType.APP } ?: return@map item
                item.copy(
                    itemType = ItemType.SHORTCUT, className = "", shortcutId = id, iconBase64 = picture(item, id)
                )
            }
        )
    }

    // A home folder's members by the key of the drawer entry each is one of.
    // A shortcut goes by its own, never its app's: ticked as the app, it was
    // taken out when that was unticked. The first of two of the same counts.
    fun byKey(members: List<LauncherItem>): Map<String, LauncherItem> =
        members.asReversed().mapNotNull { item ->
            val named = when (item.itemType) {
                ItemType.APP -> item.className
                ItemType.SHORTCUT -> item.shortcutId?.let(::classOf)
                else -> null
            }
            named?.let { "${item.userSerial}/${item.packageName}/$it" to item }
        }.toMap()

    // The icon of an entry that is no activity: a shortcut's, or its app's
    // where it has none or its app dropped it; else Nebula's own settings'.
    fun icon(context: Context, packageName: String, className: String, user: UserHandle, scale: Float): Drawable? {
        val id = idOf(className) ?: return OwnSettings.icon(context, packageName, className, user)
        return picture(context, packageName, id, user) ?: runCatching {
            context.getSystemService(LauncherApps::class.java).getActivityList(packageName, user)
        }.getOrNull()?.firstOrNull()?.unbadgedIcon(context, scale)
    }

    // Its picture as the app published it; null when the pin is gone.
    fun picture(context: Context, packageName: String, id: String, user: UserHandle): Drawable? = runCatching {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val query = LauncherApps.ShortcutQuery().setPackage(packageName).setShortcutIds(listOf(id)).setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
        )
        launcherApps.getShortcuts(query, user)?.firstOrNull()?.let { shortcut: ShortcutInfo ->
            launcherApps.getShortcutIconDrawable(shortcut, context.resources.displayMetrics.densityDpi)
        }
    }.getOrNull()
}

// Added once; again, under the name it has now.
fun DrawerExtras.withShortcut(shortcut: DrawerShortcut): DrawerExtras =
    copy(shortcuts = shortcuts.filterNot(shortcut::isSameAs) + shortcut)

fun DrawerExtras.withoutShortcut(shortcut: DrawerShortcut): DrawerExtras {
    val named = DrawerShortcuts.classOf(shortcut.id)
    val key = "${shortcut.userSerial}/${shortcut.packageName}/$named"
    val docked = DrawerDock.appKey(shortcut.userSerial, shortcut.packageName, named)
    return copy(
        shortcuts = shortcuts.filterNot(shortcut::isSameAs),
        dock = dock.without(setOf(docked)),
        topRow = topRow.without(key)
    )
}
