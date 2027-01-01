package com.jwlei.nebula.data

import com.jwlei.nebula.Diagnostics
import com.jwlei.nebula.ui.FolderAnimation
import com.jwlei.nebula.widget.FolderWidgetSettings.HeaderAt
import kotlinx.serialization.Serializable

// Nebula: the drawer's settings that came after LauncherPrefs filled up, as
// one JSON (Pref.drawerExtras). New drawer settings go here.
@Serializable
data class DrawerExtras(
    val dock: DrawerDock = DrawerDock(),
    // A drawer folder's own way of opening (FolderLook), by its group id:
    // DrawerGroup's stored form has no room for more.
    val folderLooks: Map<String, FolderLook> = emptyMap(),
    // A tab's own order, by the tab's key; none sorts.
    val orders: Map<String, List<String>> = emptyMap(),
    // Locked from Settings' top: nothing in the drawer, its folders or its
    // dock is moved by a drag (DrawerController.canReorder,
    // LauncherActivity.drawerFolderDrag).
    val locked: Boolean = false,
    // Lock drawer's own Relock automatically (ui/DrawerLock), apart from
    // Lock home's, desktopAutoRelock.
    val relock: Boolean = true,
    // Folder settings' Centered (FolderLook.centred): a Window card opens on
    // the row above or below its icon, centred on the screen.
    val folderCentred: Boolean = false,
    // Folder settings' Show arrow: a card on the row above or below its
    // icon wears a small arrow pointing at it (ui/FolderArrow).
    val folderArrow: Boolean = false,
    // Folder settings' Large title, for Immersive full screen: the name
    // above the apps, large, as a settings page's title is (FolderPopup).
    val folderLargeTitle: Boolean = false,
    // Folder settings' Name position, under Show folder name: where on the
    // card the name is (ui/FolderNamePlace), the foot as it always was.
    val folderNameAt: HeaderAt = HeaderAt.BOTTOM_START,
    // Folder settings' Scroll hint and its Hint style: how an open folder
    // shows that it has more apps than are in sight (ui/FolderHint). A
    // folder that scrolls and one that turns pages each keep a style.
    val folderScrollHint: Boolean = true,
    val folderHintScroll: com.jwlei.nebula.ui.FolderHint = com.jwlei.nebula.ui.FolderHint.SOFT_EDGE,
    val folderHintPages: com.jwlei.nebula.ui.FolderHint = com.jwlei.nebula.ui.FolderHint.DOTS,
    // Folder settings' App size in the folder icon, in percent
    // (ui/FolderAppSize). 100 as they always were.
    val folderAppSize: Int = 100,
    // Folder settings' Folder icon background: off, the apps in a folder's
    // icon have nothing behind them (FolderPlate.shown).
    val folderIconPlate: Boolean = true,
    // Folder settings' Behind folders: the drawer's shade and blur,
    // beside the home screen's in folderDim and folderBehindBlur
    // (ui/FolderBehindEffect).
    val folderDimBeside: FolderBehindBeside = FolderBehindBeside(),
    val folderBlurBeside: FolderBehindBeside = FolderBehindBeside(),
    // Settings' Folder animation: how a folder's window comes out of its icon
    // and goes back into it.
    val folderAnimation: FolderAnimation = FolderAnimation.GROW,
    // Under Badge style, Animate notification dots: one that comes while its
    // icon is in view grows in (ui/BadgePops). Off: they are just there.
    val badgePops: Boolean = false,
    // App drawer's Remember scroll position (ui/DrawerMemory), under
    // drawerRememberPosition. On, as the drawer always kept its scroll.
    val drawerRememberScroll: Boolean = true,
    // Under it, For every tab: off, a picked tab starts at the top.
    val drawerRememberEveryTab: Boolean = false,
    // Swipe between tabs in the Horizontal pages style (ui/DrawerPageTabs):
    // a swipe past a tab's last page goes on to the next tab. The other
    // styles' switch is LauncherPrefs.drawer.drawerTabsNoSwipe.
    val drawerPagesSwipeTabs: Boolean = false,
    // Under App drawer's Favorites row, Number of rows: how many
    // (ui/DrawerTopRows). One as it always was.
    val drawerTopRows: Int = 1,
    // The apps pinned to the favorites row, the ones never suggested there, and
    // whether recent apps fill the rest, on the All tab or on each,
    // and whether they are at the drawer's top or bottom (TopRowPins).
    val topRow: TopRowPins = TopRowPins(),
    // App drawer > Advanced's Corners follow the screen (ui/DrawerCorners).
    val drawerScreenCorners: Boolean = false,
    // Animations' App drawer closing, under App drawer opening
    // (LauncherPrefs.drawer.drawerTransition).
    val drawerClosing: com.jwlei.nebula.ui.DrawerClosing = com.jwlei.nebula.ui.DrawerClosing.SAME,
    // Long-press menu settings' Show arrow: the menu's slab points at what
    // it was opened from (ui/MenuBubble). On as it always was.
    val menuArrow: Boolean = true,
    // Position of app shortcuts, and the Divider between them and the rest of
    // the menu (ui/MenuZone).
    val menuContextAt: com.jwlei.nebula.ui.MenuZone = com.jwlei.nebula.ui.MenuZone.TOP,
    val menuContextDivider: Boolean = true,
    // Under Actions as icons, Scroll hint and its Hint style: what shows that
    // the menu has more rows than fit (ui/MenuScroller).
    val menuScrollHint: Boolean = true,
    val menuHintLook: com.jwlei.nebula.ui.MenuHintLook = com.jwlei.nebula.ui.MenuHintLook.SOFT_EDGE,
    // Menu animation, on that page and on Animations: how the menu opens
    // (ui/MenuMotion).
    val menuAnimation: com.jwlei.nebula.ui.MenuAnimation = com.jwlei.nebula.ui.MenuAnimation.GROW,
    // Gestures' Vibrate on gestures (gesture/GestureTick): a tick as a home
    // screen gesture, or an icon's own, runs its action. On as they ticked
    // before it had a switch.
    val gestureHaptic: Boolean = true,
    // Under App animation, Shrink home screen (ui/HomeStepsBack).
    val homeStepsBack: Boolean = false,
    // Animations' Returning home (ui/ReturningHome).
    val returningHome: com.jwlei.nebula.ui.ReturningHome = com.jwlei.nebula.ui.ReturningHome.NONE,
    // Under it, Only after unlocking (ui/UnlockWatch).
    val returningOnlyUnlocked: Boolean = false,
    // Home screen > Pages' Mark the home page: a small house in place of its
    // dot in the page indicator (ui/PageDotRow).
    val indicatorHome: Boolean = false,
    // Under Remove empty pages, Keep one empty page. Off, every empty page
    // goes but the home page (LauncherRepository.emptyPagesToRemove).
    val keepEmptyPage: Boolean = true,
    // Home screen > Editing's Show transparent icons (BlankIcon.Marks).
    val showBlankIcons: Boolean = false,
    // Nebula (F3): Static opening with its grow edge, a card's side and the
    // rows shown before scrolling, for every folder that doesn't say.
    val folderPage: FolderLook = FolderLook(),
    // Nebula: the list by its letters: headings, how many go first in each,
    // where folders go and the letter column's icons (ui/DrawerLetters).
    val letters: com.jwlei.nebula.ui.DrawerLetters = com.jwlei.nebula.ui.DrawerLetters(),
    // Where the apps stand while they don't fill the drawer, in the grid and
    // on each page (ui/DrawerGrow).
    val grow: com.jwlei.nebula.ui.DrawerGrow = com.jwlei.nebula.ui.DrawerGrow.TOP,
    // The All tab's own name and icon, and where it stands in the bar.
    val allTab: AllTab = AllTab(),
    // New apps go to: a group tab's id, or as NewApps has it.
    val newAppsTo: String = NewApps.DEFAULT,
    // Separate order for other tabs (ui/DrawerTabOrder); null until it was on.
    val tabOrder: com.jwlei.nebula.ui.DrawerTabOrder? = null,
    // Search's Recent searches goes by its own switch alone, and not by
    // whether the keyboard may learn too (ui/RecentSearches).
    val searchHistoryApart: Boolean = false,
    // Arrangement: which of the bars comes first, from the top down, where
    // they are at the same end (ui/DrawerStack). None as they always stood.
    val bars: List<DrawerPiece> = emptyList(),
    // Tab bar's Tabs that don't fit (ui/DrawerTabs).
    val tabFit: com.jwlei.nebula.ui.DrawerTabFit = com.jwlei.nebula.ui.DrawerTabFit.SWIPE,
    // Under Sort button, Button placement: its side of the tab bar
    // (ui/DrawerSortPlace). Right of the tabs, as it was over the list.
    val sortSide: com.jwlei.nebula.ui.DrawerSortSide = com.jwlei.nebula.ui.DrawerSortSide.END,
    // Smart folders' Make them as, in its sheet: what a category is made as,
    // now and by a later app install (SmartGroupPlan). Folders, as always.
    val smartKind: SmartKind = SmartKind.FOLDERS,
    // The categories ticked in that sheet, by SmartCategory.key: a pass makes
    // one newer than the first eight only if it is here. Empty until the
    // sheet's first Apply, and passes then sort apps as they always did.
    val smartConfirmed: Set<String> = emptySet(),
    // Home screen's Darken screen edges: which, while showScrims is on
    // (ui/EdgeShade). Both, as that switch had them.
    val edgeShade: com.jwlei.nebula.ui.EdgeShade = com.jwlei.nebula.ui.EdgeShade.BOTH,
    // Home screen's Capture method (ui/backdrop/CaptureMethod). Unpicked, the
    // accessibility service for as long as it is on, as it always was.
    val captureMethod: com.jwlei.nebula.ui.backdrop.CaptureMethod = com.jwlei.nebula.ui.backdrop.CaptureMethod.UNPICKED,
    // The shortcuts in the drawer's list, beside the apps (DrawerShortcuts).
    val shortcuts: List<DrawerShortcut> = emptyList(),
    // Custom order by dragging and Custom order in folders: whether an app
    // dragged in the drawer's list, or in one of its open folders, takes another
    // place there (DrawerReorderDrag.Ways, FolderReorderDrag.Place). Off, it goes
    // everywhere else it can: a folder, a tab, the dock, the home screen.
    val dragOrder: Boolean = false,
    val dragOrderInFolders: Boolean = false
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

    fun encode(): String = json.encode(this)

    companion object {
        private val DEFAULT = DrawerExtras()
        private val json = JsonPref(serializer(), DEFAULT) { Diagnostics.caught("read drawer settings", it) }

        // The last one read: a tab swipe reads it each frame, the list once
        // for every folder, and a tab's custom order makes it long.
        private val last = LastRead(DEFAULT, json::decode)

        fun decode(stored: String): DrawerExtras = last.of(stored)

        // False for a text with something in it this build can't read
        // (LauncherPreferences.editDrawerExtras).
        fun reads(stored: String): Boolean = json.reads(stored)

        fun of(prefs: LauncherPrefs): DrawerExtras = decode(prefs.drawer.drawerExtras)

        // prefs with these changed: what a row writes, and what its preview draws.
        fun with(prefs: LauncherPrefs, change: DrawerExtras.() -> DrawerExtras): LauncherPrefs =
            prefs.withDrawer { copy(drawerExtras = of(prefs).change().encode()) }
    }
}

// The drawer's dock: a row over the tab bar, one cell per drawer column,
// holding apps and the drawer's folders. One row for every tab (shared), or
// one per tab (perTab), started from the shared one (withPerTab). Entries are
// keyed by what they hold (appKey, folderKey); a folder in the dock leaves the
// drawer's list it would show in.
@Serializable
data class DrawerDock(
    val enabled: Boolean = false,
    val perTab: Boolean = false,
    // By scope (scopeOf): the entries in order.
    val entries: Map<String, List<String>> = emptyMap(),
    // The dock's own options, as the home dock has them (DrawerDockRow): a
    // panel, its ends round (pill) or at radiusDp, room inside it (paddingDp
    // above and below, paddingSideDp, 0 or less, at its ends) and round it,
    // the icons' size in percent of the drawer's. Padding below 0 brings the
    // panel in over its icons, which stay where they are.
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
    val providers: Map<String, String> = emptyMap(),
    // By scope, the column each entry starts in, by its key, in a dock where
    // some lie over each other (DrawerDockLayers): its entries are then in
    // the order they are drawn, with no empty cells among them. A scope not
    // here has its entries side by side in their order.
    val places: Map<String, Map<String, Int>> = emptyMap()
) {


    // tab: the tab's key (DrawerController.dockTab), null the main list.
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
        if (holds(tab, key) || layered(tab)) return if (holds(tab, key)) this else withBareTaken(tab, key)
        val keys = entriesFor(tab)
        val gap = keys.indexOfFirst(::isGap)
        return with(tab, if (gap < 0) keys + key else keys.toMutableList().apply { set(gap, key) })
    }

    // Its cell is left empty, so the rest stay where they are ("x x o x");
    // an empty cell at the end goes.
    fun withRemoved(tab: String?, key: String): DrawerDock =
        taken(tab, key).let {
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

    private fun taken(tab: String?, key: String): DrawerDock =
        if (layered(tab)) withSpots(scopeOf(tab), spots(tab).filter { it.key != key })
        else with(tab, emptied(entriesFor(tab), key))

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
// holds nothing but the entry's gestures and its app's profile, a folder where
// the entry is one. opens: as a swipe-to-open folder, whose swipe up is its
// own (opensOnSwipe), for the icon's touch handling alone: the action picker
// keeps the plain one.
fun DrawerDock.gestureItem(key: String, userSerial: Long = 0L, opens: Boolean = false): LauncherItem =
    IconGesture.entries.fold(
        LauncherItem(
            id = DockGesture.itemId(key),
            itemType = if (DrawerDock.folderOf(key) != null) ItemType.FOLDER else ItemType.APP,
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
