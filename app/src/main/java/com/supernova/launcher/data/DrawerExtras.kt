package com.supernova.launcher.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Nebula: the drawer's settings that came after LauncherPrefs filled up, as
// one JSON (Pref.drawerExtras). New drawer settings go here.
@Serializable
data class DrawerExtras(
    val dock: DrawerDock = DrawerDock(),
    // A drawer folder's own way of opening (FolderLook), by its group id:
    // DrawerGroup's stored form has no room for more.
    val folderLooks: Map<String, FolderLook> = emptyMap(),
    // A tab's own order (DrawerOrders), by the tab's key; none sorts.
    val orders: Map<String, List<String>> = emptyMap(),
    // Locked from Settings' top: nothing in the drawer, its folders or its
    // dock is moved by a drag (DrawerController.canReorder,
    // LauncherActivity.drawerFolderDrag).
    val locked: Boolean = false,
    // Folder settings' Centered, under the Window style: every card opens
    // on the row above or below its icon, centred on the screen
    // (FolderLook.centred). Kept here as LauncherPrefs has no room.
    val folderCentred: Boolean = false,
    // Folder settings' Show arrow: a card on the row above or below its
    // icon wears a small arrow pointing at it (ui/FolderArrow).
    val folderArrow: Boolean = false,
    // Folder settings' Large title, for Immersive full screen: the name
    // above the apps, large, as a settings page's title is (FolderPopup).
    val folderLargeTitle: Boolean = false,
    // App drawer's Remember scroll position, under Remember position
    // (drawerRememberPosition): the drawer reopens where its list was left
    // (ui/DrawerMemory). On, as the drawer always kept its scroll.
    val drawerRememberScroll: Boolean = true,
    // Under it, For every tab: each tab keeps its own place when another is
    // picked. Off, a picked tab starts at the top, as it always did.
    val drawerRememberEveryTab: Boolean = false,
    // App drawer > Advanced's Corners follow the screen (ui/DrawerCorners).
    // Off, the drawer keeps corners of its own, as it always did.
    val drawerScreenCorners: Boolean = false,
    // Long-press menu settings' Show arrow: the menu's slab points at what
    // it was opened from (ui/MenuBubble). On as it always was.
    val menuArrow: Boolean = true,
    // Nebula (F3): the Folders page's Static opening with its grow edge, a
    // card's side and the rows shown before scrolling, which were a
    // folder's own only: every folder that doesn't say follows these.
    val folderPage: FolderLook = FolderLook(),
    // Nebula: the list by its letters: headings, how many go first in each,
    // where folders go and the letter column's icons (ui/DrawerLetters).
    val letters: com.supernova.launcher.ui.DrawerLetters = com.supernova.launcher.ui.DrawerLetters()
) {
    // tab: the tab's key (DrawerController.dockTab), null the main list.
    fun orderOf(tab: String?): List<String>? = orders[orderKey(tab)]

    // Null drops it: Reset order in Drawer groups.
    fun withOrder(tab: String?, keys: List<String>?): DrawerExtras {
        val key = orderKey(tab)
        return copy(orders = if (keys.isNullOrEmpty()) orders - key else orders + (key to keys))
    }

    private fun orderKey(tab: String?): String = tab ?: DrawerDock.MAIN

    fun lookOf(groupId: String): FolderLook = folderLooks[groupId] ?: FolderLook()

    fun withLook(groupId: String, look: FolderLook): DrawerExtras =
        copy(folderLooks = if (look.isDefault) folderLooks - groupId else folderLooks + (groupId to look))

    fun encode(): String = if (this == DrawerExtras()) "" else json.encodeToString(serializer(), this)

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        // The last one read: a tab swipe reads it each frame, the list once
        // for every folder, and a tab's custom order makes it long.
        @Volatile
        private var last: Pair<String, DrawerExtras> = "" to DrawerExtras()

        fun decode(stored: String): DrawerExtras {
            last.let { (key, extras) -> if (key == stored) return extras }
            val extras = if (stored.isBlank()) {
                DrawerExtras()
            } else {
                runCatching { json.decodeFromString(serializer(), stored) }.getOrDefault(DrawerExtras())
            }
            last = stored to extras
            return extras
        }

        fun of(prefs: LauncherPrefs): DrawerExtras = decode(prefs.drawerExtras)
    }
}

// The drawer's dock: a row over the tab bar, one cell per drawer column,
// holding apps and the drawer's folders. One row for every tab (shared), or
// one per tab (perTab), each tab's its own, started from the shared one
// (withPerTab). Entries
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
    // it (paddingDp, above and below the icons; paddingSideDp, 0 or less, at
    // its ends) and round it (marginHDp, marginVDp), the icons' size against
    // the drawer's in percent, labels. Padding below 0 brings the panel in
    // over its icons, which stay where they are.
    val background: Boolean = true,
    val pill: Boolean = false,
    val radiusDp: Int = RADIUS_DEFAULT,
    val paddingDp: Int = 0,
    val paddingSideDp: Int = 0,
    val marginHDp: Int = 0,
    val marginVDp: Int = MARGIN_V_DEFAULT,
    val iconScale: Int = SCALE_DEFAULT,
    val labels: Boolean = true,
    // A shortcut's name, by its key (shortcutKey): the system keeps none we
    // can read back for a shortcut that isn't the app's own.
    val names: Map<String, String> = emptyMap(),
    // A widget's width in cells, by its key (widgetKey); 1 for anything else.
    val spans: Map<String, Int> = emptyMap(),
    // An entry's own swipes and double tap, by its key and then by the
    // gesture's name (IconGesture), as a home dock icon has them on its item.
    val gestures: Map<String, Map<String, DockGesture>> = emptyMap(),
    // The folders, by key, with Swipe to open folder on, as a home folder
    // has it (LauncherItem.swipeToOpen): a tap opens the folder's first app
    // and a swipe up the folder, whose icon is that app's until it has its own.
    val swipeOpen: Set<String> = emptySet(),
    // A widget's provider, by its key: written into a backup only
    // (LauncherRepository.encodeBackup). Its id alone means nothing to the
    // install that restores the backup, or names another widget there.
    val providers: Map<String, String> = emptyMap()
) {


    // Where a tab's entries are kept: tab is the tab's key (DrawerController
    // .dockTab), null the main list.
    fun scopeOf(tab: String?): String = if (perTab) tab ?: MAIN else SHARED

    fun entriesFor(tab: String?): List<String> = entries[scopeOf(tab)].orEmpty()

    fun holds(tab: String?, key: String): Boolean = key in entriesFor(tab)

    // Every widget held, in any scope, shown or not: the start-up sweep
    // (WidgetIdSources) deletes any id it isn't told of.
    fun widgetIds(): Set<Int> = entries.values.flatten().mapNotNullTo(HashSet(), ::widgetOf)

    // Nothing more fits, an empty cell between entries counting as room.
    fun isFull(tab: String?, columns: Int): Boolean = !fits(tab, columns, 1)

    // In the first empty cell, else at the end; already there, as it was.
    fun withAdded(tab: String?, key: String): DrawerDock {
        if (holds(tab, key)) return this
        val keys = entriesFor(tab)
        val gap = keys.indexOfFirst(::isGap)
        return with(tab, if (gap < 0) keys + key else keys.toMutableList().apply { set(gap, key) })
    }

    // Its cell is left empty, so the rest stay where they are ("x x o x");
    // an empty cell at the end goes.
    fun withRemoved(tab: String?, key: String): DrawerDock =
        with(tab, emptied(entriesFor(tab), key)).let {
            // Kept while another tab's dock still holds it: they are by key.
            if (it.entries.values.any { keys -> key in keys }) {
                it
            } else {
                it.copy(
                    names = it.names - key, spans = it.spans - key, gestures = it.gestures - key,
                    swipeOpen = it.swipeOpen - key, providers = it.providers - key
                )
            }
        }

    // Every scope's: an app uninstalled or a folder deleted. Nebula: as
    // withRemoved does it, so the others keep their cells.
    fun withoutEverywhere(key: String): DrawerDock = copy(
        entries = entries.mapValues { (_, keys) -> emptied(keys, key) }.filterValues { it.isNotEmpty() },
        names = names - key,
        spans = spans - key,
        gestures = gestures - key,
        swipeOpen = swipeOpen - key,
        providers = providers - key
    )

    private fun emptied(keys: List<String>, key: String): List<String> =
        gapsNumbered(keys.map { if (it == key) gapKey(0) else it })

    internal fun with(tab: String?, keys: List<String>): DrawerDock {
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
        private const val SHORTCUT = "shortcut:"
        private const val WIDGET = "widget:"
        private const val GAP = "gap:"
        private const val SHORTCUT_PARTS = 3

        fun shortcutKey(userSerial: Long, packageName: String, shortcutId: String) =
            "$SHORTCUT$userSerial/$packageName/$shortcutId"

        // Serial, package and id; null for anything but a shortcut. The id
        // is the rest, slashes and all.
        fun shortcutOf(key: String): Triple<Long, String, String>? {
            val parts = key.takeIf { it.startsWith(SHORTCUT) }
                ?.removePrefix(SHORTCUT)?.split('/', limit = SHORTCUT_PARTS)
                ?.takeIf { it.size == SHORTCUT_PARTS } ?: return null
            return parts[0].toLongOrNull()?.let { Triple(it, parts[1], parts[2]) }
        }

        fun widgetKey(appWidgetId: Int) = "$WIDGET$appWidgetId"

        // An empty cell, at column n: one key each, so the list's own
        // lookups and removals still find one entry.
        fun gapKey(column: Int) = "$GAP$column"

        fun isGap(key: String): Boolean = key.startsWith(GAP)


        fun widgetOf(key: String): Int? = key.takeIf { it.startsWith(WIDGET) }?.removePrefix(WIDGET)?.toIntOrNull()

        fun appKey(userSerial: Long, packageName: String, className: String) =
            "$APP$userSerial/$packageName/$className"

        fun folderKey(groupId: String) = "$FOLDER$groupId"

        // The folder's group id, null for an app.
        fun folderOf(key: String): String? = key.takeIf { it.startsWith(FOLDER) }?.removePrefix(FOLDER)

        // The app's "serial/package/class", null for a folder.
        fun appOf(key: String): String? = key.takeIf { it.startsWith(APP) }?.removePrefix(APP)
    }
}

// What one gesture on a drawer dock entry runs, stored as a home icon's is
// (LauncherItem.gestureTarget), and the name the Edit sheet shows for it.
@Serializable
data class DockGesture(val target: String, val label: String? = null) {
    companion object {
        // The id of an entry's gestureItem, before its key.
        private const val ITEM = "drawer-dock:"

        fun itemId(key: String): String = ITEM + key

        // The entry's key, null for a home screen item's id.
        fun keyOf(itemId: String): String? = itemId.takeIf { it.startsWith(ITEM) }?.removePrefix(ITEM)
    }
}

fun DrawerDock.opensOnSwipe(key: String): Boolean = key in swipeOpen

fun DrawerDock.withSwipeOpen(key: String, on: Boolean): DrawerDock =
    copy(swipeOpen = if (on) swipeOpen + key else swipeOpen - key)

fun DrawerDock.gestureOf(key: String, gesture: IconGesture): DockGesture? = gestures[key]?.get(gesture.name)

// target null takes the gesture off the entry.
fun DrawerDock.withGesture(key: String, gesture: IconGesture, target: String?, label: String?): DrawerDock {
    val own = gestures[key].orEmpty()
    val next = if (target == null) own - gesture.name else own + (gesture.name to DockGesture(target, label))
    return copy(gestures = if (next.isEmpty()) gestures - key else gestures + (key to next))
}

// Several at once, as an Edit sheet's Save has them: the dock is stored whole,
// so one write per gesture would each start from the dock before the others.
fun DrawerDock.withGestures(key: String, picks: Map<IconGesture, GesturePick>): DrawerDock =
    picks.entries.fold(this) { dock, (gesture, pick) -> dock.withGesture(key, gesture, pick.target, pick.label) }

// The entry as the home screen's gesture code reads an icon: an item that
// holds nothing but the entry's gestures and its app's profile. opens: as a
// swipe-to-open folder, whose swipe up is its own (opensOnSwipe), for the
// icon's touch handling alone: the action picker keeps the plain one.
fun DrawerDock.gestureItem(key: String, userSerial: Long = 0L, opens: Boolean = false): LauncherItem =
    IconGesture.entries.fold(
        LauncherItem(
            id = DockGesture.itemId(key),
            itemType = if (opens) ItemType.FOLDER else ItemType.APP,
            userSerial = userSerial,
            swipeToOpen = opens
        )
    ) { item, gesture ->
        gestureOf(key, gesture)?.let { item.withGesture(gesture, it.target, it.label) } ?: item
    }

// Each gap numbered by its place, so no two share a key, the empty ones at
// the end dropped.
internal fun gapsNumbered(keys: List<String>): List<String> {
    var column = 0
    return keys.dropLastWhile(DrawerDock::isGap).map { key ->
        (if (DrawerDock.isGap(key)) DrawerDock.gapKey(column) else key).also { column++ }
    }
}
