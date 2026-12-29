package com.jwlei.nebula.data

// Nebula: an app a restore leaves out because it is not on this phone. No
// name for a private or hidden one: it is counted, and nothing says which.
data class SkippedApp(val packageName: String, val userSerial: Long, val name: String?)

internal object SkippedApps {

    // What has no package (a web shortcut, a launcher action) is never one.
    fun itemsOf(
        items: List<LauncherItem>,
        keeps: (packageName: String, userSerial: Long) -> Boolean
    ): List<LauncherItem> = items.filter { item ->
        (item.itemType == ItemType.APP || item.itemType == ItemType.SHORTCUT) &&
            item.packageName?.let { !keeps(it, item.userSerial) } ?: false
    }

    // The apps of the items left out. An app's own icon names it before a
    // shortcut does, which says what it opens, not which app it is of.
    fun appsOf(skipped: List<LauncherItem>): List<SkippedApp> =
        skipped.groupBy { it.packageName.orEmpty() to it.userSerial }.map { (app, items) ->
            val name = items.sortedBy { it.itemType != ItemType.APP }.map { it.label.trim() }
                .firstOrNull(String::isNotEmpty)
            SkippedApp(app.first, app.second, name ?: app.first)
        }

    // Each app once, by what it is and not by its name, the first of them
    // kept. [unnamed]: the entries (unnamed()) whose apps lose their name.
    fun told(apps: List<SkippedApp>, unnamed: Set<String>): List<SkippedApp> =
        apps.distinctBy { it.packageName to it.userSerial }.map { app ->
            if (PrivateKeys.covers(unnamed, "${app.userSerial}/${app.packageName}/")) app.copy(name = null) else app
        }

    // What is told before the lock is asked for must not name these.
    fun unnamed(prefs: LauncherPrefs): Set<String> = prefs.privacy.lockedApps + prefs.privacy.hiddenApps

    // "Maps, Mail, Notes +2": the first few, and how many more there are, the
    // unnamed ones among them. Empty when none can be named.
    fun line(apps: List<SkippedApp>): String {
        val named = apps.mapNotNull { it.name }.take(NAMED)
        val more = apps.size - named.size
        return named.joinToString(", ") + if (named.isNotEmpty() && more > 0) " +$more" else ""
    }

    private const val NAMED = 3
}
