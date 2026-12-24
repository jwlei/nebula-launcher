package com.supernova.launcher.data.imports

import com.supernova.launcher.ui.SearchBarPlacement
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlin.math.roundToInt

// What a backup archive held, read into plain values: every layout table by
// its lowercase name, every preferences file's entries together, and the two
// protocol buffer files some backups carry.
internal class BackupContents(
    val tables: Map<String, List<Row>> = emptyMap(),
    val prefs: Map<String, String> = emptyMap(),
    // Backup details, the grid among them.
    val info: ByteArray? = null,
    // A typed preferences store.
    val settings: ByteArray? = null
)

// The home screen inside another launcher's backup. Two families are known:
// one table of placed items, as the open source launcher keeps and the
// launchers grown from it; and placed items split from what they launch.
internal object BackupLayouts {

    // Tables that mark an archive as a layout this can read, and those of
    // the app drawer's tabs and folders.
    val TABLES = setOf(FavoritesLayout.TABLE, FavoritesPages.TABLE) + SplitLayout.TABLES + DrawerGroupTables.TABLES +
        ImportedAppNames.TABLES

    // Null when the archive holds no layout table this knows.
    fun layout(contents: BackupContents): ForeignLayout? {
        val favorites = contents.tables[FavoritesLayout.TABLE]
        val layout = when {
            favorites != null -> FavoritesLayout.read(favorites, contents)
            SplitLayout.TABLES.take(2).all { it in contents.tables } -> SplitLayout(contents).read()
            else -> null
        }
        val groups = DrawerGroupTables.read(contents)
        return layout?.copy(
            groups = groups,
            names = ImportedAppNames.read(contents),
            hidden = ImportedHiddenApps.read(contents, groups)
        )
    }

    // A work profile carries its serial number; anything below 1 is the
    // phone's owner.
    fun userSerial(value: Long?): Long = value?.takeIf { it > 0 } ?: 0L

    // "6x5" or "4,5", whatever follows after a space.
    fun size(text: String?, separator: Char): Pair<Int, Int>? {
        val numbers = text?.trim()?.substringBefore(' ')?.split(separator).orEmpty().map { it.trim().toIntOrNull() }
        val first = numbers.getOrNull(0)
        val second = numbers.getOrNull(1)
        return if (first != null && second != null) first to second else null
    }
}

// One table of placed items: a row each, saying what it is, where it sits
// and, as an intent, what it launches.
private object FavoritesLayout {
    const val TABLE = FavoritesPages.PLACED

    private const val ON_DESKTOP = -100L
    private const val IN_DOCK = -101L
    private const val SHORTCUT_ID = "shortcut_id"
    private const val TYPE_WIDGET = 4
    private const val TYPE_APP_SHORTCUT = 6
    private val KINDS = mapOf(
        0 to ForeignKind.APP,
        1 to ForeignKind.INTENT,
        2 to ForeignKind.FOLDER,
        TYPE_WIDGET to ForeignKind.WIDGET,
        TYPE_APP_SHORTCUT to ForeignKind.APP_SHORTCUT
    )

    // A stacking order column comes with a dock that has pages; without it
    // the dock is one row whose "screen" is the slot. Nebula: only its
    // presence is read; what its numbers say of overlapping items isn't known.
    private const val STACKING = "zOrder"
    private const val HOME_PAGE = "desktop_default_page"
    private const val OVERLAP_WIDGETS = "widget_overlap"
    private const val OVERLAP_ANYTHING = "widget_overlap_when_placing"

    // The item's own flags: one of them marks a title the user gave it.
    private const val FLAGS = "novaFlags"
    private const val NO_WIDGET_PADDING = 1L
    private const val OWN_TITLE = 2L
    private const val SWIPE_TO_OPEN = 4L

    private const val INFO_GRID = 7
    private const val GRID_SIZE = 1
    private const val GRID_DOCK = 2

    fun read(rows: List<Row>, contents: BackupContents): ForeignLayout {
        val paged = rows.any { it.has(STACKING) }
        // Rows on the home screen; a drawer folder's are no part of it.
        val placed = rows.filter { place(it) != null }
        // Nebula: home pages by their place, whatever ids they go by: where
        // pages go by number, and where a table ranks them. Else their order
        // is in the settings (PlainLayout), which goes by the ids.
        val ranked = contents.tables[FavoritesPages.TABLE].orEmpty()
        val onPages = placed.filter { place(it) == ForeignPlace.DESKTOP }.map(::screen)
        val places = if (paged || ranked.isNotEmpty()) FavoritesPages.places(onPages, ranked) else null
        val items = placed.mapNotNull { item(it, paged) }.map { item ->
            if (places != null && item.place == ForeignPlace.DESKTOP) {
                item.copy(page = places.getValue(item.page))
            } else {
                item
            }
        }
        val layout = ForeignLayout(
            items,
            grid(contents),
            literalPages = paged,
            // Nebula: the page Home lands on, by its place among them.
            homePage = contents.prefs[HOME_PAGE]?.toIntOrNull()?.takeIf { paged && it >= 0 } ?: 0,
            unread = placed.size - items.size,
            folderLook = FolderLookPrefs.read(contents.prefs),
            folderWindow = FolderWindowPrefs.read(contents.prefs),
            iconLook = IconLookPrefs.read(contents.prefs),
            searchPlacement = searchPlacement(contents.prefs),
            overlapWidgets = StoredFields.bool(contents.prefs[OVERLAP_WIDGETS]) == true,
            overlapAnything = StoredFields.bool(contents.prefs[OVERLAP_ANYTHING]) == true
        )
        if (paged) return layout
        // Nebula: the rest is in the settings (PlainLayout).
        val screens = onPages.mapTo(HashSet()) { places?.getValue(it) ?: it }
        return PlainLayout.finished(layout, screens, contents)
    }

    // A widget sits in the grid and has no fixed bar. The persistent bar
    // is pinned at the top, above every page.
    private fun searchPlacement(prefs: Map<String, String>): SearchBarPlacement? =
        when (prefs["searchbar_placement"]) {
            "NONE", "WIDGET" -> SearchBarPlacement.NONE
            "DOCK_ABOVE_ICONS" -> SearchBarPlacement.DOCK_ABOVE
            "DOCK_BELOW_ICONS" -> SearchBarPlacement.DOCK_BELOW
            "PERSISTENT" -> SearchBarPlacement.TOP
            null -> when {
                StoredFields.bool(prefs["qsb_enabled"]) == true -> SearchBarPlacement.TOP
                prefs["dock_qsb_pos"] == "TOP" -> SearchBarPlacement.DOCK_ABOVE
                prefs["dock_qsb_pos"] == "BOTTOM" -> SearchBarPlacement.DOCK_BELOW
                prefs["dock_qsb_pos"] == "NONE" || prefs["qsb_enabled"] == "false" -> SearchBarPlacement.NONE
                else -> null
            }
            else -> null
        }

    // Named intents are "label$intent" with a space and profile serial
    // after the intent for another user. A class name can itself contain $.
    private fun swipe(raw: String?): ForeignSwipe? {
        val text = raw?.trim()?.takeIf { "#Intent;" in it } ?: return null
        val named = '$' in text.substringBefore("#Intent;")
        val label = if (named) text.substringBefore('$').ifBlank { null } else null
        val value = if (named) text.substringAfter('$') else text
        val serial = value.substringAfterLast(' ', "").toLongOrNull()
        val uri = if (serial == null) value else value.substringBeforeLast(' ')
        return IntentText.parse(uri)?.takeIf { uri.endsWith(";end") }?.let { intent ->
            ForeignSwipe(intent, label, BackupLayouts.userSerial(serial ?: intent.extras["profile"]?.toLongOrNull()))
        }
    }

    private fun place(row: Row): ForeignPlace? {
        val container = row.long("container")
        return when {
            container == ON_DESKTOP -> ForeignPlace.DESKTOP
            container == IN_DOCK -> ForeignPlace.DOCK
            container != null && container > 0 -> ForeignPlace.FOLDER
            else -> null
        }
    }

    private fun screen(row: Row): Int = row.int("screen") ?: 0

    private fun Long.hasFlag(flag: Long) = (this and flag) != 0L

    private fun item(row: Row, paged: Boolean): ForeignItem? {
        val id = row.long("_id")
        val kind = KINDS[row.int("itemType")]
        val flags = row.long(FLAGS)
        val place = place(row)
        val intent = IntentText.parse(row.text("intent"))
        val screen = screen(row)
        val slotOnly = place == ForeignPlace.DOCK && !paged
        return if (id == null || kind == null || place == null) {
            null
        } else {
            ForeignItem(
                id = id,
                kind = kind,
                place = place,
                parentId = row.long("container").takeIf { place == ForeignPlace.FOLDER },
                page = if (slotOnly) 0 else screen,
                x = if (slotOnly) screen.toFloat() else row.float("cellX") ?: 0f,
                y = row.float("cellY") ?: 0f,
                spanX = row.float("spanX") ?: 1f,
                spanY = row.float("spanY") ?: 1f,
                rank = row.int("rank") ?: 0,
                title = row.text("title").orEmpty(),
                ownTitle = flags?.hasFlag(OWN_TITLE),
                widgetPadded = flags?.hasFlag(NO_WIDGET_PADDING)?.not().takeIf { kind == ForeignKind.WIDGET },
                swipeToOpen = flags?.hasFlag(SWIPE_TO_OPEN) == true,
                swipeUp = swipe(row.text("flingUpIntent")),
                swipeDown = swipe(row.text("flingDownIntent")),
                intent = intent,
                shortcutId = intent?.extras?.get(SHORTCUT_ID),
                widgetProvider = row.text("appWidgetProvider"),
                userSerial = BackupLayouts.userSerial(row.long("profileId")),
                icon = row.blob("icon")
            )
        }
    }

    private fun grid(contents: BackupContents): ForeignGrid {
        val prefs = contents.prefs
        // "rows x columns", then "subgrid" where icons sit on half cells.
        val desktop = BackupLayouts.size(prefs["desktop_grid"], 'x')
        val drawer = BackupLayouts.size(prefs["drawer_grid"], 'x')
        val drawerLand = BackupLayouts.size(prefs["drawer_grid_land"], 'x')
        // "columns,rows" as the backup's own details state it, or as the
        // preferences remember it.
        val state = contents.info?.let(ProtoFields::parse)?.message(INFO_GRID)
        val stated = BackupLayouts.size(state?.text(GRID_SIZE), ',')
            ?: BackupLayouts.size(prefs["migration_src_workspace_size"], ',')
        val settings = TypedSettings(contents.settings)
        return ForeignGrid(
            cols = desktop?.second ?: stated?.first ?: prefs["pref_workspaceColumns"]?.toIntOrNull(),
            rows = desktop?.first ?: stated?.second ?: prefs["pref_workspaceRows"]?.toIntOrNull(),
            dockSlots = dockSlots(prefs, state),
            pageCount = prefs["workspace_screen_count"]?.toIntOrNull(),
            drawerCols = drawer?.second ?: settings.int("drawer_columns"),
            drawerRows = drawer?.first,
            drawerColsLand = drawerLand?.second,
            drawerRowsLand = drawerLand?.first,
            folderCols = settings.int("folder_columns"),
            subgrid = prefs["desktop_grid"]?.contains("subgrid") == true
        )
    }

    private fun dockSlots(prefs: Map<String, String>, state: ProtoFields?): Int? =
        prefs["dock_grid_cols"]?.toIntOrNull()
            ?: state?.int(GRID_DOCK)?.takeIf { it > 0 }
            ?: prefs["migration_src_hotseat_count"]?.toIntOrNull()
            ?: prefs["pref_hotseatColumns"]?.toIntOrNull()
}

// Placed items split from what they launch: a row per spot, naming a
// launchable or a widget; a launchable's action says what it is, and a
// folder's apps are launchables that name it as their parent. Each layout id
// is a layout of its own: the home pages with their icons and widgets, and
// where there are more, a dock or another profile's pages.
private class SplitLayout(contents: BackupContents) {

    private class Sizes(
        val cols: Int?,
        val rows: Int?,
        val dockCols: Int?,
        val dockRows: Int?,
        val drawerCols: Int?,
        val homePage: Int
    )

    private val placed = contents.tables[PLACED].orEmpty()
    private val launchables = contents.tables[LAUNCHABLE].orEmpty()
    private val actions = contents.tables[ACTION].orEmpty()
        .sortedBy { if (it.int("actionId") == MAIN_ACTION) 0 else 1 }
        .groupBy { it.long("idLaunchable") }
        .mapValues { it.value.first() }
    private val widgets = contents.tables[WIDGET].orEmpty().associateBy { it.long("id") }
    private val sizes = sizes(contents.prefs)

    fun read(): ForeignLayout {
        val layouts = placed.groupBy { it.long("configId") }
        // The home pages are the layout holding the most, of those that could
        // not be a dock where there are any: a dock of more icons than the
        // home screen would be taken for it, and the two come in swapped. The
        // dock is the biggest other one that fits its grid on one screen.
        val home = layouts.entries.maxWithOrNull(
            compareBy<Map.Entry<Long?, List<Row>>>({ !fitsDock(it.value) }, { it.value.size })
        )
        val dock = layouts.filter { it.key != home?.key }.values.filter(::fitsDock).maxByOrNull { it.size }.orEmpty()
        // Nebula: a widget's row is no dock page, as the widget goes onto a
        // home page: under the icons, it would leave the first one empty.
        val dockBottom = dock.filter { provider(widgets[it.long("idWidget")]) == null }
            .maxOfOrNull { it.float("cellY") ?: 0f } ?: 0f
        val pages = home?.value.orEmpty()
        val spots = pages.map { it to desktopSpot(it) } + dock.map { it to dockSpot(it, dockBottom) }
        val read = spots.flatMap { (row, spot) -> grouped(row, spot) ?: listOf(item(row, spot)) }
        val items = read.filterNotNull().let { it + folderContents(it) }
        return ForeignLayout(
            items,
            ForeignGrid(
                cols = sizes.cols, rows = sizes.rows, dockSlots = sizes.dockCols, drawerCols = sizes.drawerCols
            ),
            // Pages may run to both sides of the home page, and one may hold
            // nothing that comes over.
            literalPages = false,
            homePage = homePage(sizes.homePage, pages, items),
            unread = read.count { it == null }
        )
    }

    private fun desktopSpot(row: Row) = ForeignItem(
        id = 0,
        kind = ForeignKind.APP,
        place = ForeignPlace.DESKTOP,
        page = row.int("screen") ?: 0,
        x = row.float("cellX") ?: 0f,
        y = row.float("cellY") ?: 0f,
        spanX = row.float("spanX") ?: 1f,
        spanY = row.float("spanY") ?: 1f
    )

    // A dock of several rows becomes dock pages, its bottom row the first.
    private fun dockSpot(row: Row, bottom: Float) = ForeignItem(
        id = 0,
        kind = ForeignKind.APP,
        place = ForeignPlace.DOCK,
        page = (bottom - (row.float("cellY") ?: 0f)).toInt(),
        x = row.float("cellX") ?: 0f,
        // Nebula: a widget is as wide on a home page as it was here.
        spanX = row.float("spanX") ?: 1f,
        spanY = row.float("spanY") ?: 1f
    )

    // Nebula: the icons of a group placed as one, a widget of the launcher's
    // own that its icons name; null for anything else. They fill the cells
    // the group covers in their order, row by row. One it has no cell for is
    // null, and counted with what can't come over.
    private fun grouped(row: Row, spot: ForeignItem): List<ForeignItem?>? {
        val group = row.long("idWidget") ?: return null
        val icons = launchables.filter { it.long("iconGroupId") == group && it.long(PARENT) == null }
        val cols = spot.spanX.roundToInt().coerceAtLeast(1)
        val cells = cols * spot.spanY.roundToInt().coerceAtLeast(1)
        return icons.takeIf { it.isNotEmpty() }?.sortedBy { it.int("position") ?: 0 }?.mapIndexed { index, icon ->
            val down = index / cols
            val cell = spot.copy(
                // A row further down the dock is a dock page nearer the first.
                page = if (spot.place == ForeignPlace.DOCK) spot.page - down else spot.page,
                x = spot.x + index % cols, y = spot.y + down, spanX = 1f, spanY = 1f
            )
            icon.long("id")?.takeIf { index < cells }?.let { launchable(it, cell) }
        }
    }

    private fun item(row: Row, spot: ForeignItem): ForeignItem? {
        val launchable = row.long("idLaunchable")?.takeIf { it > 0 }
        val widget = row.long("idWidget")
        return when {
            launchable != null -> launchable(launchable, spot)
            // Widget ids are their own; below zero they can't meet a
            // launchable's.
            widget != null -> provider(widgets[widget])?.let {
                spot.copy(
                    id = -widget - 1,
                    kind = ForeignKind.WIDGET,
                    widgetProvider = it,
                    userSerial = BackupLayouts.userSerial(widgets[widget]?.long("userId"))
                )
            }
            else -> null
        }
    }

    // Nebula: what the folders among [placed] hold, with what a folder inside
    // one holds in turn. Each folder is opened once, so one a damaged backup
    // puts inside itself ends there.
    private fun folderContents(placed: List<ForeignItem>): List<ForeignItem> {
        val opened = HashSet<Long>()
        val found = ArrayList<ForeignItem>()
        var level = placed
        while (level.isNotEmpty()) {
            level = level.filter { it.kind == ForeignKind.FOLDER && opened.add(it.id) }.flatMap(::members)
            found += level
        }
        return found
    }

    // What a folder holds; nothing for anything else.
    private fun members(folder: ForeignItem): List<ForeignItem> =
        launchables.takeIf { folder.kind == ForeignKind.FOLDER }.orEmpty()
            .filter { it.long(PARENT) == folder.id }
            .mapNotNull { member ->
                val inside = ForeignItem(
                    id = 0, kind = ForeignKind.APP, place = ForeignPlace.FOLDER,
                    parentId = folder.id, rank = member.int("position") ?: 0
                )
                member.long("id")?.let { launchable(it, inside) }
            }

    private fun launchable(id: Long, spot: ForeignItem): ForeignItem? {
        val action = actions[id]
        val intent = IntentText.parse(action?.text("intentUri"))
        val shortcutId = action?.text("deepShortcutId")?.takeIf { it.isNotBlank() }
        val kind = when {
            action == null -> null
            action.int("type") == TYPE_FOLDER -> ForeignKind.FOLDER
            shortcutId != null -> ForeignKind.APP_SHORTCUT
            // An app, or an icon standing for a kind of app (the dialer,
            // the browser) with the app picked for it.
            action.int("type") in APP_TYPES && intent?.component != null -> ForeignKind.APP
            intent != null -> ForeignKind.INTENT
            else -> null
        }
        return kind?.let {
            spot.copy(
                id = id,
                kind = it,
                title = action?.text("label").orEmpty(),
                intent = intent,
                shortcutId = shortcutId,
                userSerial = BackupLayouts.userSerial(action?.long("userId"))
            )
        }
    }

    // An app widget's provider, "package/class". The launcher's own
    // built-in widgets (its clock, its search bar) sit in the same table,
    // with no app widget id: they are nothing another launcher can show.
    private fun provider(widget: Row?): String? =
        widget?.takeIf { it.long("appWidgetId") != null }?.text("provider")?.takeIf { IntentText.component(it) != null }

    private fun fitsDock(rows: List<Row>): Boolean {
        val cols = sizes.dockCols ?: 0
        val deep = sizes.dockRows ?: 1
        return cols > 0 && rows.map { it.int("screen") }.distinct().size == 1 && rows.all { row ->
            (row.float("cellX") ?: 0f) + (row.float("spanX") ?: 1f) <= cols + EDGE &&
                (row.float("cellY") ?: 0f) + (row.float("spanY") ?: 1f) <= deep + EDGE
        }
    }

    companion object {
        const val PLACED = "homeitem"
        const val ACTION = "action"
        const val LAUNCHABLE = "launchable"
        const val WIDGET = "widget"

        // The two a layout can't be read without, then the rest.
        val TABLES = listOf(PLACED, ACTION, LAUNCHABLE, WIDGET)

        // The folder a launchable is in.
        private const val PARENT = "idParentFolderLaunchable"
        private const val TYPE_FOLDER = 9
        private const val TYPE_APP = 7
        // 0 to 5 are the kinds of app an icon can stand for.
        private val APP_TYPES = (0..5) + TYPE_APP
        private const val MAIN_ACTION = 1
        private const val EDGE = 0.05f

        // Nebula: the page Home lands on. One that holds only the launcher's own
        // widgets brings nothing over, and the page after it takes its place, or
        // the last where none is after it.
        private fun homePage(home: Int, rows: List<Row>, items: List<ForeignItem>): Int {
            val left = items.filter { it.place == ForeignPlace.DESKTOP }.map { it.page }.distinct().sorted()
            val closed = home !in left && rows.any { (it.int("screen") ?: 0) == home }
            return if (closed) left.firstOrNull { it > home } ?: left.lastOrNull() ?: home else home
        }

        // The first layout profile's grids, wherever in its document they
        // sit.
        private fun sizes(prefs: Map<String, String>): Sizes {
            val profiles = prefs.keys.filter { it.startsWith("launcher_profile_") }.sorted()
            val profile = profiles.firstNotNullOfOrNull { key ->
                runCatching { Json.parseToJsonElement(prefs.getValue(key)) }.getOrNull()
            }
            val grid = find(profile, "gridUserSettings")
            val dock = find(profile, "dockSettings")
            return Sizes(
                cols = number(grid, "columns"),
                rows = number(grid, "rows"),
                dockCols = number(dock, "columns"),
                dockRows = number(dock, "rows"),
                drawerCols = number(find(profile, "drawerSettings"), "portraitColumns"),
                homePage = ((profile as? JsonObject)?.get("defaultHomePage") as? JsonPrimitive)?.intOrNull ?: 0
            )
        }

        private fun find(element: JsonElement?, name: String): JsonObject? = when (element) {
            is JsonObject -> (element[name] as? JsonObject) ?: element.values.firstNotNullOfOrNull { find(it, name) }
            is JsonArray -> element.firstNotNullOfOrNull { find(it, name) }
            else -> null
        }

        private fun number(holder: JsonObject?, name: String): Int? =
            (holder?.get(name) as? JsonPrimitive)?.intOrNull?.takeIf { it > 0 }
    }
}
