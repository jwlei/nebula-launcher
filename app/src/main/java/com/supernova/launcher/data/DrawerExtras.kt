package com.supernova.launcher.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Nebula: the drawer's settings that came after LauncherPrefs filled up, as
// one JSON (Pref.drawerExtras). New drawer settings go here.
@Serializable
data class DrawerExtras(val dock: DrawerDock = DrawerDock()) {
    fun encode(): String = if (this == DrawerExtras()) "" else json.encodeToString(serializer(), this)

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        fun decode(stored: String): DrawerExtras =
            if (stored.isBlank()) DrawerExtras() else runCatching { json.decodeFromString(serializer(), stored) }
                .getOrDefault(DrawerExtras())

        fun of(prefs: LauncherPrefs): DrawerExtras = decode(prefs.drawerExtras)
    }
}

// The drawer's dock: a row over the tab bar, one cell per drawer column,
// holding apps and the drawer's folders. One row for every tab (shared), or
// one per tab (perTab), each tab's its own and empty until filled. Entries
// are keyed by what they hold (appKey, folderKey); a folder in the dock
// leaves the drawer's list it would show in.
@Serializable
data class DrawerDock(
    val enabled: Boolean = false,
    val perTab: Boolean = false,
    // By scope (scopeOf): the entries in order.
    val entries: Map<String, List<String>> = emptyMap(),
    // The dock's own options, as the home dock has them (DrawerDockRow):
    // a background panel, its ends round (pill) or at radiusDp, room inside
    // it (paddingDp, above and below the icons) and round it (marginHDp,
    // marginVDp), the icons' size against the drawer's in percent, labels.
    val background: Boolean = true,
    val pill: Boolean = false,
    val radiusDp: Int = RADIUS_DEFAULT,
    val paddingDp: Int = 0,
    val marginHDp: Int = 0,
    val marginVDp: Int = MARGIN_V_DEFAULT,
    val iconScale: Int = SCALE_DEFAULT,
    val labels: Boolean = true
) {
    // Where a tab's entries are kept: tab is the tab's key (DrawerController
    // .dockTab), null the main list.
    fun scopeOf(tab: String?): String = if (perTab) tab ?: MAIN else SHARED

    fun entriesFor(tab: String?): List<String> = entries[scopeOf(tab)].orEmpty()

    fun holds(tab: String?, key: String): Boolean = key in entriesFor(tab)

    fun isFull(tab: String?, columns: Int): Boolean = entriesFor(tab).size >= columns

    // Added at the end; already there, as it was.
    fun withAdded(tab: String?, key: String): DrawerDock =
        if (holds(tab, key)) this else with(tab, entriesFor(tab) + key)

    fun withRemoved(tab: String?, key: String): DrawerDock = with(tab, entriesFor(tab) - key)

    // Every scope's: an app uninstalled or a folder deleted.
    fun withoutEverywhere(key: String): DrawerDock =
        copy(entries = entries.mapValues { (_, keys) -> keys - key }.filterValues { it.isNotEmpty() })

    private fun with(tab: String?, keys: List<String>): DrawerDock {
        val scope = scopeOf(tab)
        return copy(entries = if (keys.isEmpty()) entries - scope else entries + (scope to keys))
    }

    companion object {
        const val SHARED = ""
        const val RADIUS_DEFAULT = 14
        const val MARGIN_V_DEFAULT = 6
        const val SCALE_DEFAULT = 100
        const val MAIN = "main"
        private const val APP = "app:"
        private const val FOLDER = "folder:"

        fun appKey(userSerial: Long, packageName: String, className: String) =
            "$APP$userSerial/$packageName/$className"

        fun folderKey(groupId: String) = "$FOLDER$groupId"

        // The folder's group id, null for an app.
        fun folderOf(key: String): String? = key.takeIf { it.startsWith(FOLDER) }?.removePrefix(FOLDER)

        // The app's "serial/package/class", null for a folder.
        fun appOf(key: String): String? = key.takeIf { it.startsWith(APP) }?.removePrefix(APP)
    }
}
