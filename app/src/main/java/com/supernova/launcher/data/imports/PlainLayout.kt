package com.supernova.launcher.data.imports

// Nebula: what a plain table of placed items leaves to the launcher's
// settings: the order of its pages and which one is home, how its dock is cut
// into rows and pages, the names its icons show, and whether items may
// overlap.
internal object PlainLayout {

    private const val PAGE_ORDER = "workspace_screen_order"
    private const val HOME_PAGE = "default_home_page"
    private const val FIRST_PAGE_KEPT = "enable_smartspace"
    private const val OVERLAP = "allow_widget_overlap"
    private const val DOCK_COLUMNS = "pref_hotseatColumns"
    private const val DOCK_ROWS = "pref_hotseatRows"
    private const val DOCK_PAGES = "pref_dockPages"
    private const val DOCK_ROWS_MAX = 2
    private const val DOCK_PAGES_MAX = 5

    // [screens] are the pages of every row on the home screen, one this
    // can't read included: it still made a page.
    fun finished(layout: ForeignLayout, screens: Set<Int>, contents: BackupContents): ForeignLayout {
        val settings = TypedSettings(contents.settings)
        val order = pageOrder(screens, contents.prefs[PAGE_ORDER], settings.flag(FIRST_PAGE_KEPT) != false)
        val paged = layout.copy(
            items = named(layout.items, ImportedAppNames.read(contents)).map { item ->
                if (item.place == ForeignPlace.DESKTOP) item.copy(page = order.indexOf(item.page)) else item
            }
        )
        return withDock(paged, contents.prefs).copy(
            homePage = homePage(paged.items, order, settings.int(HOME_PAGE)),
            // One switch, which lets an item land on any other.
            overlapAnything = layout.overlapAnything || settings.flag(OVERLAP) == true
        )
    }

    // The page ids as the launcher shows them: in the order it stored, then
    // any other by number. The first page is there even with nothing placed
    // on it, while the launcher keeps its own widget at its top.
    private fun pageOrder(screens: Set<Int>, stored: String?, firstKept: Boolean): List<Int> {
        val moved = stored.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it >= 0 }
        val all = if (firstKept) screens + 0 else screens
        return (moved + all.sorted()).distinct()
    }

    // Home is stored as a place in that order, and is the first page where
    // there is no such place. A page with nothing on it doesn't come over:
    // the next one that does is home then, or else the last.
    private fun homePage(items: List<ForeignItem>, order: List<Int>, stored: Int?): Int {
        val home = stored?.takeIf { it in order.indices } ?: 0
        val used = items.filter { it.place == ForeignPlace.DESKTOP }.map { it.page }
        return used.filter { it >= home }.minOrNull() ?: used.maxOrNull() ?: 0
    }

    // The dock's slots are numbered through its rows and pages. Each row
    // becomes a dock page here, a page's bottom row first; one with nothing
    // in it is closed up.
    private fun withDock(layout: ForeignLayout, prefs: Map<String, String>): ForeignLayout {
        val rows = (prefs[DOCK_ROWS]?.toIntOrNull() ?: 1).coerceIn(1, DOCK_ROWS_MAX)
        val pages = (prefs[DOCK_PAGES]?.toIntOrNull() ?: 1).coerceIn(1, DOCK_PAGES_MAX)
        // The backup's details count the slots of all rows and pages.
        val cols = prefs[DOCK_COLUMNS]?.toIntOrNull() ?: layout.grid.dockSlots?.div(rows * pages)
        if (rows * pages == 1 || cols == null || cols < 1) return layout
        fun line(item: ForeignItem): Int {
            val line = item.x.toInt() / cols
            return line - line % rows + (rows - 1 - line % rows)
        }
        val used = layout.items.filter { it.place == ForeignPlace.DOCK }.map(::line).distinct().sorted()
        val items = layout.items.map { item ->
            if (item.place == ForeignPlace.DOCK) {
                item.copy(page = used.indexOf(line(item)), x = item.x % cols)
            } else {
                item
            }
        }
        return layout.copy(items = items, grid = layout.grid.copy(dockSlots = cols))
    }

    // An app's icon shows the name the app was given, wherever it is; the
    // title in its row can be from before that.
    private fun named(items: List<ForeignItem>, names: Map<ForeignApp, String>): List<ForeignItem> =
        items.map { item ->
            val app = item.intent?.component?.takeIf { item.kind == ForeignKind.APP }
                ?.let { (pkg, cls) -> ForeignApp(pkg, cls, item.userSerial) }
            names[app]?.let { item.copy(title = it) } ?: item
        }
}

// Nebula: a typed preferences store: entries of a name and a value, the
// value's own field telling its type.
internal class TypedSettings(bytes: ByteArray?) {

    private val values: Map<String, ProtoFields> =
        bytes?.let(ProtoFields::parse)?.messages(ENTRIES).orEmpty().mapNotNull { entry ->
            val name = entry.text(NAME)
            val value = entry.message(VALUE)
            if (name != null && value != null) name to value else null
        }.toMap()

    fun int(name: String): Int? = values[name]?.int(WHOLE)

    fun flag(name: String): Boolean? = values[name]?.int(FLAG)?.let { it != 0 }

    private companion object {
        const val ENTRIES = 1
        const val NAME = 1
        const val VALUE = 2
        const val FLAG = 1
        const val WHOLE = 3
    }
}
