package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.AppOverride
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DockRows
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LauncherRepository
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefSpec
import com.jwlei.nebula.data.SkippedApp
import com.jwlei.nebula.data.WidgetUnits
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.data.withSearch
import com.jwlei.nebula.data.withWidgets
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.ui.SearchBarConfig
import java.util.UUID
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

// Another launcher's home screen as Nebula items and settings: every icon,
// folder and widget on the page and cells it had, the dock in its slots, and
// the grids sized to hold them. Settings the backup says nothing about stay
// as they are.
internal object LayoutConverter {

    class Result(
        val items: List<LauncherItem>,
        val pageCount: Int,
        val defaultPage: Int,
        val prefs: LauncherPrefs,
        // Things Nebula has no place for: a widget in a folder, an
        // action it doesn't have. Nebula: also a widget not there yet, of an
        // app that is still installing; and no longer a folder in a folder.
        val skipped: Int,
        // The app of each thing left out because it is not on this phone.
        val missing: List<SkippedApp>
    )

    // What the conversion has to ask the phone: one question each, every
    // one with an answer for tests.
    @Suppress("LongParameterList")
    class Phone(
        // The activity to launch for an app whose own is gone or unnamed.
        val activityFor: (packageName: String, className: String?, userSerial: Long) -> String? =
            { _, className, _ -> className },
        // An installed app's own name, null where it isn't known.
        val appName: (packageName: String, className: String, userSerial: Long) -> String? = { _, _, _ -> null },
        // A kept icon as the text LauncherItem.iconBase64 holds.
        val encodeIcon: (ByteArray) -> String? = { null },
        // The widget's name, null where its app is not installed.
        val widgetName: (provider: String, userSerial: Long) -> String? = { provider, _ -> provider },
        // The default inset in dp for a widget with padding enabled.
        val widgetPadding: (provider: String) -> Int? = { null },
        val actionLabel: (GestureAction) -> String = { it.name },
        // Whether the app is on this phone, for the drawer's tabs and folders.
        val installed: (packageName: String, userSerial: Long) -> Boolean = { _, _ -> true },
        // The profile here for one the backup names: a work profile's
        // number is the phone's it was made on.
        val profileOf: (userSerial: Long) -> Long = { it },
        val groupNames: GroupNames = GroupNames(),
        val newId: () -> String = { UUID.randomUUID().toString() }
    )

    // [pick] is which of the drawer's tabs and folders come too; null, all.
    fun convert(
        layout: ForeignLayout,
        base: LauncherPrefs,
        phone: Phone = Phone(),
        pick: ImportPick? = null
    ): Result =
        Placement(
            DrawerFolderItems.expanded(layout), DrawerImport.applied(base, layout.groups, pick, phone), ItemMaker(phone)
        ).result()

    // Where everything goes.
    private class Placement(val layout: ForeignLayout, val base: LauncherPrefs, val maker: ItemMaker) {
        val onPages = layout.items.filter { it.place == ForeignPlace.DESKTOP }
        val dock = layout.items.filter { it.place == ForeignPlace.DOCK }
        val members = layout.items.filter { it.place == ForeignPlace.FOLDER }.groupBy { it.parentId }
        val out = ArrayList<LauncherItem>()

        // Nebula: the folders come to, placed or not, with what they hold.
        val reached = HashSet<Long>()
        var skipped = 0
        var halfCells = false
        val cols = gridSize(layout.grid.cols ?: base.home.gridCols, onPages.maxOfOrNull { it.x + it.spanX })
        val rows = gridSize(layout.grid.rows ?: base.home.gridRows, onPages.maxOfOrNull { it.y + it.spanY })
        val dockCount = Pref.dockCount.clamped(
            max(
                layout.grid.dockSlots ?: base.dock.dockCount,
                dock.maxOfOrNull { DockWidgets.slot(it) + DockWidgets.width(it) } ?: 1
            )
        )

        // Nebula: the ranks a dock page takes, with the rows this dock has:
        // the other launcher's one row goes on the bottom one of each page,
        // which a folded dock shows too.
        val dockPerPage = DockRows.perPage(dockCount, DockRows.rows(base))

        // Nebula: the dock's widgets that fit it, by rank, and the pages'
        // items with those that don't.
        val dockWidgets = DockWidgets.inDock(layout, dockCount, dockPerPage)
        val desktop = onPages + DockWidgets.onPages(layout, cols, rows, dockWidgets.keys)
        val pages = pageNumbers()

        fun result(): Result {
            desktop.forEach { item -> pages[item.page]?.let { page -> place(item, onDesktop(item, page)) } }
            val dockPages = placeDock()
            // What sat in a folder that is itself nowhere.
            skipped += members.filterKeys { it !in reached }.values.sumOf { it.size }
            // A widget whose app is gone was counted as it was passed over.
            val leftOut = skipped + layout.unread - maker.missing.size
            val shown = shownPages()
            val items = out.map { item ->
                if (item.container == ContainerType.WORKSPACE) item.copy(page = shown[item.page] ?: 0) else item
            }
            val pageCount = max(shown.values.maxOfOrNull { it + 1 } ?: 1, layout.grid.pageCount ?: 1)
                .coerceIn(1, LauncherRepository.MAX_PAGES)
            // A home page that got nothing (it held only the other
            // launcher's own widgets) is closed up: the page that took its
            // place is home, not the first.
            val home = pages[layout.homePage]?.let { at ->
                shown[at] ?: shown.filterKeys { it > at }.minByOrNull { it.key }?.value ?: shown.values.maxOrNull()
            } ?: 0
            return Result(items, pageCount, home, prefs(dockPages), leftOut, maker.missing)
        }

        // Where each page ends up. Real page numbers stay; ids that only
        // order the pages close up once more, over a page that got nothing.
        private fun shownPages(): Map<Int, Int> {
            val used = out.filter { it.container == ContainerType.WORKSPACE }.map { it.page }.distinct().sorted()
            return if (layout.literalPages) {
                pages.values.associateWith { it }
            } else {
                used.withIndex().associate { it.value to it.index }
            }
        }

        // The drawer's tabs and folders are in the base already (DrawerImport).
        private fun prefs(dockPages: Int): LauncherPrefs {
            val grid = layout.grid
            val looked = layout.folderLook?.appliedTo(base) ?: base
            val windowed = layout.folderWindow?.appliedTo(looked) ?: looked
            val iconed = layout.iconLook?.appliedTo(windowed) ?: windowed
            val search = layout.searchPlacement?.let { placement ->
                val bars = SearchBarConfig.decode(base.search.searchBarConfig)
                bars.copy(desktop = bars.desktop.copy(placement = placement.name)).encode()
            }
            return iconed
                .withSearch { copy(searchBarConfig = search ?: base.search.searchBarConfig) }
                .withHome {
                    copy(
                        gridCols = cols,
                        gridRows = rows,
                        subgrid = base.home.subgrid || grid.subgrid || halfCells,
                        overlapWhenPlacing = base.home.overlapWhenPlacing || layout.overlapAnything
                    )
                }
                .withDock {
                    copy(
                        dockCount = this@Placement.dockCount,
                        dockPages = Pref.dockPages.clamped(dockPages),
                        dockEnabled = base.dock.dockEnabled || dock.isNotEmpty()
                    )
                }
                .withWidgets {
                    copy(
                        // Nebula: what overlapped there can be put back so here.
                        widgetOverlap = base.widgets.widgetOverlap || layout.overlapWidgets
                    )
                }
                .withDrawer {
                    copy(
                        drawerColumns = count(grid.drawerCols, Pref.drawerColumns, base.drawer.drawerColumns),
                        drawerRows = count(grid.drawerRows, Pref.drawerRows, base.drawer.drawerRows),
                        drawerColumnsLand = count(
                            grid.drawerColsLand, Pref.drawerColumnsLand, base.drawer.drawerColumnsLand
                        ),
                        drawerRowsLand = count(grid.drawerRowsLand, Pref.drawerRowsLand, base.drawer.drawerRowsLand)
                    )
                }
                .withFolders {
                    copy(
                        folderColumns = grid.folderCols?.let {
                            Pref.folderColumns.clamped(max(1, it))
                        } ?: base.folders.folderColumns
                    )
                }
        }

        // Page numbers as Nebula counts them. Ids that only order the
        // pages close up; real page numbers keep their gaps, past the last
        // page Nebula can have they are left out.
        private fun pageNumbers(): Map<Int, Int> {
            val used = desktop.map { it.page }.distinct().sorted()
            val numbered = if (layout.literalPages) {
                used.filter { it >= 0 }.associateWith { it }
            } else {
                used.withIndex().associate { it.value to it.index }
            }
            val kept = numbered.filterValues { it < LauncherRepository.MAX_PAGES }
            skipped += desktop.count { it.page !in kept }
            return kept
        }

        private fun gridSize(stated: Int, reach: Float?): Int =
            Pref.gridCols.clamped(max(stated, ceil((reach ?: 0f) - EDGE).toInt()))

        // The item where the given copy puts it, with what a folder holds;
        // no copy, and it and they are left out. Nebula: a folder inside
        // comes with its own in turn (NestedFolders); [holders] are the
        // folders above, so one a damaged backup puts inside itself ends
        // there.
        private fun place(source: ForeignItem, placed: LauncherItem?, holders: Set<Long> = emptySet()) {
            if (placed == null) skipped++ else out += placed
            if (source.kind != ForeignKind.FOLDER || source.id in holders) return
            reached += source.id
            var rank = 0
            members[source.id].orEmpty().sortedWith(compareBy({ it.rank }, { it.y }, { it.x })).forEach { member ->
                val made = placed?.let { folder ->
                    member.takeIf { it.kind != ForeignKind.WIDGET }?.let(maker::make)
                        ?.copy(container = ContainerType.FOLDER, folderId = folder.id, rank = rank)
                }
                if (made != null) rank++
                place(member, made, holders + source.id)
            }
        }

        private fun onDesktop(item: ForeignItem, page: Int): LauncherItem? {
            val x = halves(item.x)
            val y = halves(item.y)
            val onCells = x % 2 == 0 && y % 2 == 0
            return maker.make(item)?.copy(page = page)?.let { made ->
                when {
                    item.kind == ForeignKind.WIDGET -> widgetOn(made, x, y, halves(item.spanX), halves(item.spanY))
                    onCells -> made.copy(cellX = x / 2, cellY = y / 2)
                    else -> {
                        halfCells = true
                        made.copy(
                            cellX = x / 2,
                            cellY = y / 2,
                            workspaceX = (x / 2f + HALF) / cols,
                            workspaceY = (y / 2f + HALF) / rows
                        )
                    }
                }
            }
        }

        // A widget on its cells, given in half cells: whole ones where
        // every edge sits on one.
        private fun widgetOn(made: LauncherItem, x: Int, y: Int, spanX: Int, spanY: Int): LauncherItem {
            val w = spanX.coerceAtLeast(1)
            val h = spanY.coerceAtLeast(1)
            val whole = listOf(x, y, w, h).all { it % 2 == 0 }
            // Like an icon off its cells, it turns Subgrid positioning on,
            // which it is resized in (#536).
            if (!whole) halfCells = true
            val unit = if (whole) 2 else 1
            return WidgetUnits.withSteps(
                made.copy(cellX = x / unit, cellY = y / unit, spanX = w / unit, spanY = h / unit),
                WidgetUnits.Steps(2 / unit, 2 / unit)
            )
        }

        // Each dock item in its slot, the first to claim one keeping it and
        // the next taking the nearest free slot on the page; returns the
        // number of dock pages used. Nebula: its widgets first, on the slots
        // the icons leave them (DockWidgets.inDock).
        private fun placeDock(): Int {
            val taken = HashSet<Int>()
            var lastPage = 0
            dockWidgets.forEach { (item, rank) ->
                val wide = DockWidgets.width(item)
                val made = maker.make(item)?.copy(container = ContainerType.DOCK, rank = rank, spanX = wide)
                if (made != null) {
                    taken += rank until rank + wide
                    lastPage = max(lastPage, rank / dockPerPage)
                }
                place(item, made)
            }
            val icons = dock.filter { it.kind != ForeignKind.WIDGET }
            icons.sortedWith(compareBy({ it.page }, { DockWidgets.slot(it) })).forEach { item ->
                val page = item.page.coerceAtLeast(0)
                val free = (0 until dockCount)
                    .filter { page * dockPerPage + it !in taken }
                    .minByOrNull { abs(it - DockWidgets.slot(item)) }
                val docks = page < Pref.dockPages.clamped(page + 1)
                val made = item.takeIf { docks && free != null }?.let(maker::make)
                if (made != null && free != null) {
                    taken += page * dockPerPage + free
                    lastPage = max(lastPage, page)
                }
                place(item, made?.copy(container = ContainerType.DOCK, rank = page * dockPerPage + (free ?: 0)))
            }
            return lastPage + 1
        }
    }

    // One of the other launcher's items as Nebula's own, not yet anywhere.
    private class ItemMaker(val phone: Phone) {
        val missing = mutableListOf<SkippedApp>()

        // Null for what Nebula can't hold.
        // Nebula: its swipes open apps in the same profile here as it does.
        fun make(foreign: ForeignItem): LauncherItem? {
            val item = foreign.copy(
                userSerial = phone.profileOf(foreign.userSerial),
                swipeUp = foreign.swipeUp?.here(phone),
                swipeDown = foreign.swipeDown?.here(phone)
            )
            val start = LauncherItem(
                id = phone.newId(), itemType = ItemType.APP, label = item.title, userSerial = item.userSerial
            )
            return made(item, start)?.let { made ->
                // A shortcut the user gave a blank name showed no label.
                val hidden = made.itemType == ItemType.SHORTCUT && item.ownTitle == true && item.title.isBlank()
                val titled = if (hidden) made.copy(shortcutEdit = AppOverride(hideLabel = true)) else made
                withSwipes(titled, item)
            }
        }

        private fun withSwipes(made: LauncherItem, item: ForeignItem): LauncherItem {
            val opens = made.itemType == ItemType.FOLDER && item.swipeToOpen
            val hasSwipe = opens || item.swipeUp != null || item.swipeDown != null
            if (!hasSwipe || made.itemType == ItemType.WIDGET) return made
            val up = item.swipeUp?.let(::swipe)
            val down = item.swipeDown?.let(::swipe)
            return made.copy(
                swipeToOpen = opens,
                swipeAction = up?.target, swipeLabel = up?.label,
                swipeActionDown = down?.target, swipeLabelDown = down?.label
            )
        }

        private class Swipe(val target: String, val label: String)

        // As the swipe picker stores them: a launcher action, an app or
        // shortcut with its profile, or an intent made by another app.
        private fun swipe(source: ForeignSwipe): Swipe? {
            val intent = source.intent
            val name = intent.extras[OWN_ACTION]
            return if (name != null) {
                ownAction(name, intent.extras[PAGE_NUMBER])?.let { target ->
                    val action = ActionShortcut.decode(target) ?: return null
                    Swipe(target, source.label ?: phone.actionLabel(action.action))
                }
            } else {
                intent.targetPackage?.takeIf { phone.installed(it, source.userSerial) }?.let { appSwipe(source, it) }
            }
        }

        private fun appSwipe(source: ForeignSwipe, pkg: String): Swipe? {
            val intent = source.intent
            val serial = source.userSerial
            val shortcut = intent.extras["shortcut_id"]?.takeIf { it.isNotBlank() }
            val cls = phone.activityFor(pkg, intent.component?.second, serial)
            val label = source.label ?: cls?.let { phone.appName(pkg, it, serial) } ?: pkg
            val target = when {
                shortcut != null -> "$pkg|$shortcut@$serial"
                intent.action == ACTION_MAIN || intent.action == null -> cls?.let { "$pkg/$it@$serial" }
                serial == 0L -> intent.uri
                else -> null
            }
            return target?.let { Swipe(it, label) }
        }

        private fun made(item: ForeignItem, start: LauncherItem): LauncherItem? =
            when (item.kind) {
                // A folder keeps an icon only where it was given one.
                ForeignKind.FOLDER ->
                    start.copy(itemType = ItemType.FOLDER, iconBase64 = item.icon?.let(phone.encodeIcon))
                ForeignKind.WIDGET -> widget(item, start)
                ForeignKind.APP -> app(item, start)
                ForeignKind.APP_SHORTCUT -> appShortcut(item, start)
                ForeignKind.INTENT -> intent(item, start)
            }

        private fun widget(item: ForeignItem, start: LauncherItem): LauncherItem? {
            val provider = item.widgetProvider?.takeIf { IntentText.component(it) != null }
            val name = provider?.let { phone.widgetName(it, item.userSerial) }
            if (provider != null && name == null) noteMissing(item, provider.substringBefore('/'))
            return name?.let {
                val padding = when (item.widgetPadded) {
                    true -> phone.widgetPadding(provider)?.let(Pref.widgetPadding::clamped)
                    false -> 0
                    null -> null
                }
                start.copy(
                    itemType = ItemType.WIDGET, widgetProvider = provider, widgetPadding = padding,
                    label = item.title.ifEmpty { it }
                )
            }
        }

        // Nebula: only an app that isn't here, nor on its way.
        private fun noteMissing(item: ForeignItem, pkg: String) {
            if (phone.installed(pkg, item.userSerial)) return
            missing += SkippedApp(pkg, item.userSerial, item.title.ifBlank { pkg })
        }

        // A blank title is its app's name (#610), unless it is a name the
        // user gave it: a blank one of those hid the label, which here is the
        // copy's Hide label.
        private fun app(item: ForeignItem, start: LauncherItem): LauncherItem? {
            val pkg = item.intent?.targetPackage
            val cls = pkg?.let { phone.activityFor(it, item.intent.component?.second, item.userSerial) }
            return cls?.let {
                val blank = item.title.isBlank()
                start.copy(
                    packageName = pkg,
                    className = it,
                    label = if (blank) phone.appName(pkg, it, item.userSerial).orEmpty() else item.title,
                    appEdit = AppOverride(hideLabel = true).takeIf { blank && item.ownTitle == true }
                )
            }
        }

        private fun appShortcut(item: ForeignItem, start: LauncherItem): LauncherItem? {
            val pkg = item.intent?.targetPackage
            val id = item.shortcutId?.takeIf { it.isNotEmpty() }
            return if (pkg == null || id == null) {
                null
            } else {
                start.copy(
                    itemType = ItemType.SHORTCUT,
                    packageName = pkg,
                    className = phone.activityFor(pkg, item.intent.component?.second, item.userSerial),
                    shortcutId = id,
                    iconBase64 = item.icon?.let(phone.encodeIcon)
                )
            }
        }

        private fun intent(item: ForeignItem, start: LauncherItem): LauncherItem? {
            val intent = item.intent
            val ownAction = intent?.extras?.get(OWN_ACTION)
            return when {
                intent == null -> null
                // One of the other launcher's own actions: Nebula's twin
                // of it, or nothing.
                ownAction != null -> ownAction(ownAction, intent.extras[PAGE_NUMBER])?.let {
                    start.copy(itemType = ItemType.SHORTCUT, intentUri = it)
                }
                // An app's own entry, kept as an intent.
                intent.action == ACTION_MAIN && CATEGORY_LAUNCHER in intent.categories && intent.component != null ->
                    app(item, start)
                // One that opens an app this phone hasn't got would be an
                // icon that opens nothing: counted with the missing apps.
                intent.targetPackage?.let { !phone.installed(it, item.userSerial) } == true -> {
                    noteMissing(item, intent.targetPackage.orEmpty())
                    null
                }
                else -> start.copy(
                    itemType = ItemType.SHORTCUT, intentUri = intent.uri, iconBase64 = item.icon?.let(phone.encodeIcon)
                )
            }
        }
    }

    private fun halves(cells: Float): Int = (cells * 2f).roundToInt().coerceAtLeast(0)

    // The launcher's own settings screen is named after it, so by its ending.
    // Its page jump keeps its 0-based page; one with no page goes to the
    // home page, as it does there.
    private fun ownAction(name: String, page: String?): String? {
        if (name == GOTO_SCREEN) {
            val index = page?.toIntOrNull()?.coerceAtLeast(0)
            return if (index == null) {
                ActionShortcut.encode(GestureAction.DEFAULT_PAGE)
            } else {
                ActionShortcut.encode(GestureAction.JUMP_TO_PAGE, index.toString())
            }
        }
        val action = OWN_ACTIONS[name] ?: GestureAction.OPEN_SETTINGS.takeIf { name.endsWith("_SETTINGS") }
        return action?.let { ActionShortcut.encode(it) }
    }

    private val OWN_ACTIONS = mapOf(
        "APP_DRAWER" to GestureAction.OPEN_DRAWER,
        "APP_SEARCH" to GestureAction.OPEN_SEARCH,
        "TEXT_SEARCH" to GestureAction.OPEN_SEARCH,
        "EXPAND_STATUS_BAR" to GestureAction.EXPAND_NOTIFICATIONS,
        "EXPAND_STATUS_SETTINGS_BAR" to GestureAction.QUICK_SETTINGS,
        "SHOW_RECENT_APPS" to GestureAction.RECENTS,
        "SHOW_PREVIEWS" to GestureAction.DESKTOP_PREVIEWS,
        "SCREEN_OFF" to GestureAction.LOCK_SCREEN,
        "GOTO_DEFAULT_SCREEN" to GestureAction.DEFAULT_PAGE,
        "TOGGLE_DOCK" to GestureAction.TOGGLE_DOCK,
        "TOGGLE_STATUS_BAR" to GestureAction.TOGGLE_STATUS_BAR,
        "ASSIST" to GestureAction.ASSISTANT
    )
    private const val EDGE = 0.05f
    private const val HALF = 0.5f
    private const val OWN_ACTION = "LAUNCHER_ACTION"
    private const val GOTO_SCREEN = "GOTO_SCREEN"
    private const val PAGE_NUMBER = "PAGE_NUMBER"
    private const val ACTION_MAIN = "android.intent.action.MAIN"
    private const val CATEGORY_LAUNCHER = "android.intent.category.LAUNCHER"
}

// A count the backup states, held to the setting's range; the setting as it
// was where the backup says nothing.
private fun count(stated: Int?, spec: PrefSpec<Int>, kept: Int): Int =
    stated?.let { spec.clamped(max(1, it)) } ?: kept

// Nebula: a swipe with its app in the profile here that matches the backup's.
private fun ForeignSwipe.here(phone: LayoutConverter.Phone) = copy(userSerial = phone.profileOf(userSerial))
