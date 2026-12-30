package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.DockSpans
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.FolderPrefs
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.IconPrefs
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.LauncherRepository
import com.jwlei.nebula.data.NestedFolders
import com.jwlei.nebula.data.SkippedApp
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Another launcher's home screen turned into Nebula's items and settings.
class LayoutConverterTest {

    private var nextId = 0
    private val phone = LayoutConverter.Phone(
        encodeIcon = { bytes -> "icon:${bytes.size}" },
        newId = { "id${nextId++}" }
    )

    private fun intent(component: String) = IntentText.parse(
        "#Intent;action=android.intent.action.MAIN;category=android.intent.category.LAUNCHER;component=$component;end"
    )

    private fun app(id: Long, component: String, page: Int = 0, x: Float = 0f, y: Float = 0f) = ForeignItem(
        id, ForeignKind.APP, ForeignPlace.DESKTOP, page = page, x = x, y = y,
        title = component.substringBefore('/'), intent = intent(component)
    )

    private fun docked(id: Long, component: String, x: Float, page: Int = 0) =
        app(id, component, page, x).copy(place = ForeignPlace.DOCK)

    private fun member(id: Long, component: String, parent: Long, rank: Int) =
        app(id, component).copy(place = ForeignPlace.FOLDER, parentId = parent, rank = rank)

    private fun convert(
        items: List<ForeignItem>,
        grid: ForeignGrid = ForeignGrid(),
        base: LauncherPrefs = LauncherPrefs()
    ) = LayoutConverter.convert(ForeignLayout(items, grid), base, phone)

    @Test
    fun iconsKeepTheirPageAndCell() {
        val result = convert(
            listOf(app(1, "com.mail/.Main", page = 2, x = 3f, y = 4f)),
            ForeignGrid(cols = 4, rows = 5, dockSlots = 4, pageCount = 4)
        )
        val item = result.items.single()
        assertEquals(ItemType.APP, item.itemType)
        assertEquals(ContainerType.WORKSPACE, item.container)
        assertEquals(listOf(2, 3, 4), listOf(item.page, item.cellX, item.cellY))
        assertNull(item.workspaceX)
        assertEquals("com.mail", item.packageName)
        assertEquals("com.mail.Main", item.className)
        assertEquals(4, result.pageCount)
        assertEquals(4, result.prefs.home.gridCols)
        assertEquals(5, result.prefs.home.gridRows)
        assertEquals(4, result.prefs.dock.dockCount)
        assertFalse(result.prefs.home.subgrid)
    }

    @Test
    fun halfCellIconsLandWhereTheyWereAndTurnSubgridOn() {
        val result = convert(listOf(app(1, "com.mail/.Main", x = 9.5f, y = 2.5f)), ForeignGrid(cols = 12, rows = 12))
        val item = result.items.single()
        assertTrue(result.prefs.home.subgrid)
        val rect = WorkspaceGeometry.itemRect(item, 12, 12)
        assertEquals(9.5f, rect.left, 0.001f)
        assertEquals(2.5f, rect.top, 0.001f)
        // Already on the grid in use, so nothing moves it.
        val model = LauncherModel(items = result.items)
        assertEquals(model, WorkspaceGeometry.fitted(model, 12, 12, result.prefs.home.subgrid))
    }

    @Test
    fun widgetsKeepTheirSpansWholeOrHalf() {
        val noProvider = ForeignItem(3, ForeignKind.WIDGET, ForeignPlace.DESKTOP)
        val whole = noProvider.copy(id = 1, x = 1f, y = 2f, spanX = 4f, spanY = 2f, widgetProvider = "com.w/com.w.P")
        val half = noProvider.copy(id = 2, x = 0.5f, y = 4f, spanX = 2.5f, spanY = 1f, widgetProvider = "com.w/com.w.Q")
        val gone = noProvider.copy(id = 4, y = 5f, widgetProvider = "com.gone/com.gone.P")
        val named = LayoutConverter.Phone(
            widgetName = { provider, _ -> "Clock".takeIf { !provider.startsWith("com.gone") } },
            installed = { pkg, _ -> pkg != "com.gone" }, newId = phone.newId
        )
        val layout = ForeignLayout(listOf(whole, half, noProvider, gone), ForeignGrid(cols = 5, rows = 6))
        val result = LayoutConverter.convert(layout, LauncherPrefs(), named)
        assertEquals(2, result.items.size)
        assertEquals(1, result.skipped)
        assertEquals(listOf(SkippedApp("com.gone", 0L, "com.gone")), result.missing)
        val first = result.items[0]
        assertEquals("Clock", first.label)
        assertEquals(ItemType.WIDGET, first.itemType)
        assertNull(first.appWidgetId)
        assertEquals("com.w/com.w.P", first.widgetProvider)
        assertEquals(listOf(1, 2, 4, 2), listOf(first.cellX, first.cellY, first.spanX, first.spanY))
        assertFalse(first.halfCells)
        val second = result.items[1]
        assertTrue(second.halfCells)
        assertEquals(WorkspaceGeometry.CellRect(0.5f, 4f, 3f, 5f), WorkspaceGeometry.itemRect(second, 5, 6))
        // It is resized in half cells, as Subgrid positioning does (#536).
        assertTrue(result.prefs.home.subgrid)
    }

    @Test
    fun itemsThatOverlapStayWhereTheyWere() {
        fun widget(id: Long, x: Float, y: Float) = ForeignItem(
            id, ForeignKind.WIDGET, ForeignPlace.DESKTOP, x = x, y = y, spanX = 3f, spanY = 2f,
            widgetProvider = "com.w/com.w.P$id"
        )
        val result = convert(
            listOf(widget(1, 0f, 0f), widget(2, 1f, 1f), app(3, "com.a/.A", x = 2f, y = 1f)),
            ForeignGrid(cols = 5, rows = 5)
        )
        assertEquals(listOf(0 to 0, 1 to 1, 2 to 1), result.items.map { it.cellX to it.cellY })
        assertEquals(0, result.skipped)
        // On the grid in use, so nothing moves them apart.
        val model = LauncherModel(items = result.items)
        assertEquals(model, WorkspaceGeometry.fitted(model, 5, 5))
    }

    @Test
    fun gridGrowsToHoldWhatAnUnstatedOneHeld() {
        val base = LauncherPrefs(home = HomePrefs(gridCols = 5, gridRows = 6))
        val result = convert(listOf(app(1, "com.a/.A", x = 6f, y = 7f)), base = base)
        assertEquals(7, result.prefs.home.gridCols)
        assertEquals(8, result.prefs.home.gridRows)
    }

    @Test
    fun foldersHoldTheirAppsInOrder() {
        val folder = ForeignItem(
            5, ForeignKind.FOLDER, ForeignPlace.DESKTOP, x = 1f, y = 1f, title = "Tools", icon = ByteArray(7)
        )
        val result = convert(
            listOf(
                member(6, "com.b/.B", parent = 5, rank = 2),
                folder,
                member(7, "com.a/.A", parent = 5, rank = 1),
                // A widget in a folder, and an app whose folder is nowhere.
                ForeignItem(8, ForeignKind.WIDGET, ForeignPlace.FOLDER, parentId = 5, widgetProvider = "com.w/com.w.P"),
                member(9, "com.c/.C", parent = 99, rank = 0)
            )
        )
        val placed = result.items.single { it.itemType == ItemType.FOLDER }
        assertEquals("Tools", placed.label)
        assertEquals("icon:7", placed.iconBase64)
        val members = result.items.filter { it.container == ContainerType.FOLDER }
        assertEquals(listOf("com.a", "com.b"), members.map { it.packageName })
        assertEquals(listOf(0, 1), members.map { it.rank })
        assertTrue(members.all { it.folderId == placed.id })
        assertEquals(2, result.skipped)
    }

    @Test
    fun aFolderInsideAFolderComesWithItsOwnApps() {
        val outer = ForeignItem(5, ForeignKind.FOLDER, ForeignPlace.DESKTOP, title = "Tools")
        val inner = ForeignItem(8, ForeignKind.FOLDER, ForeignPlace.FOLDER, parentId = 5, rank = 1, title = "More")
        val result = convert(
            listOf(
                outer,
                member(6, "com.a/.A", parent = 5, rank = 0),
                inner,
                member(10, "com.c/.C", parent = 8, rank = 1),
                member(11, "com.b/.B", parent = 8, rank = 0),
                // On a page past the last: it and what it holds are left out.
                outer.copy(id = 20, page = LauncherRepository.MAX_PAGES, title = "Far"),
                member(21, "com.d/.D", parent = 20, rank = 0)
            )
        )
        val tools = result.items.single { it.label == "Tools" }
        val more = result.items.single { it.label == "More" }
        assertEquals(ContainerType.FOLDER, more.container)
        assertEquals(tools.id, more.folderId)
        assertEquals(1, more.rank)
        val inside = NestedFolders.members(result.items, more.id).sortedBy { it.rank }
        assertEquals(listOf("com.b", "com.c"), inside.map { it.packageName })
        val leaves = NestedFolders.leaves(result.items, tools.id).map { it.packageName }
        assertEquals(setOf("com.a", "com.b", "com.c"), leaves.toSet())
        assertEquals(2, result.skipped)
    }

    @Test
    fun aFolderADamagedBackupPutsInsideItselfEndsThere() {
        val outer = ForeignItem(5, ForeignKind.FOLDER, ForeignPlace.DESKTOP, title = "Tools")
        val result = convert(
            listOf(
                outer,
                outer.copy(place = ForeignPlace.FOLDER, parentId = 5, title = "Again"),
                member(6, "com.a/.A", parent = 5, rank = 1)
            )
        )
        val folders = result.items.filter { it.itemType == ItemType.FOLDER }
        assertEquals(listOf("Tools", "Again"), folders.map { it.label })
        assertEquals(listOf("com.a"), result.items.filter { it.itemType == ItemType.APP }.map { it.packageName })
    }

    @Test
    fun dockItemsTakeTheirSlotsAndPages() {
        val result = convert(
            listOf(
                docked(1, "com.a/.A", x = 0f),
                docked(2, "com.b/.B", x = 4f),
                docked(3, "com.c/.C", x = 2f, page = 1),
                // The same slot twice: the second takes the one beside it.
                docked(4, "com.d/.D", x = 4f)
            ),
            ForeignGrid(dockSlots = 5),
            LauncherPrefs(dock = DockPrefs(dockEnabled = false))
        )
        val ranks = result.items.associate { it.packageName to it.rank }
        assertEquals(mapOf("com.a" to 0, "com.b" to 4, "com.c" to 7, "com.d" to 3), ranks)
        assertTrue(result.items.all { it.container == ContainerType.DOCK })
        assertEquals(2, result.prefs.dock.dockPages)
        assertTrue(result.prefs.dock.dockEnabled)
        assertEquals(0, result.skipped)
    }

    // Read as slots of one row, the second page landed in a row the folded
    // dock hides.
    @Test
    fun aDockOfSeveralRowsHasEachPageOnItsBottomRow() {
        val widget = ForeignItem(
            5, ForeignKind.WIDGET, ForeignPlace.DOCK, page = 1, x = 0f, spanX = 2f, widgetProvider = "com.w/com.w.P"
        )
        val items = listOf(docked(1, "com.a/.A", x = 3f), widget, docked(3, "com.c/.C", x = 4f, page = 1))
        listOf(
            DockPrefs(dockRows = 3),
            DockPrefs(dockRows = 1, dockExpandable = true, dockExpandedRows = 3)
        ).forEach { dock ->
            val result = convert(items, ForeignGrid(dockSlots = 5), LauncherPrefs(dock = dock))
            val grid = DockSpans.Grid.of(result.prefs)
            val places = result.items.map { Triple(grid.page(it.rank), grid.row(it.rank), grid.column(it.rank)) }
            assertEquals(setOf(Triple(0, 0, 3), Triple(1, 0, 0), Triple(1, 0, 4)), places.toSet())
            assertEquals(2, result.prefs.dock.dockPages)
            assertEquals("the rows are kept", grid.rows, 3)
        }
    }

    @Test
    fun aOneRowWidgetStaysInTheDockWithItsWidth() {
        fun widget(page: Int, x: Float) = ForeignItem(
            50L + page, ForeignKind.WIDGET, ForeignPlace.DOCK, page = page, x = x, spanX = 3f,
            widgetProvider = "com.w/com.w.P"
        )
        val result = convert(
            listOf(
                docked(1, "com.a/.A", x = 0f), widget(page = 0, x = 1f), docked(2, "com.b/.B", x = 4f),
                // An icon under it keeps its slot, and the widget goes beside.
                widget(page = 1, x = 0f), docked(3, "com.c/.C", x = 1f, page = 1)
            ),
            ForeignGrid(cols = 5, rows = 6, dockSlots = 5)
        )
        assertTrue(result.items.all { it.container == ContainerType.DOCK })
        val (widgets, icons) = result.items.partition { it.itemType == ItemType.WIDGET }
        assertEquals(listOf(listOf(1, 3, 1), listOf(7, 3, 1)), widgets.map { listOf(it.rank, it.spanX, it.spanY) })
        assertEquals(mapOf("com.a" to 0, "com.b" to 4, "com.c" to 6), icons.associate { it.packageName to it.rank })
        assertEquals(0, result.skipped)
        // Drawn as wide as that: nothing is in its way.
        val shown = DockSpans.shown(result.items, DockSpans.Grid.of(result.prefs)).filter { it.isWidget }
        assertEquals(listOf(3, 3), shown.map { it.spanX })
    }

    @Test
    fun theDockGrowsToAWidgetsWidth() {
        val widget = ForeignItem(
            5, ForeignKind.WIDGET, ForeignPlace.DOCK, x = 4f, spanX = 3f, widgetProvider = "com.w/com.w.P"
        )
        val result = convert(listOf(widget), ForeignGrid(dockSlots = 5))
        assertEquals(7, result.prefs.dock.dockCount)
        assertEquals(4 to 3, result.items.single().let { it.rank to it.spanX })
    }

    @Test
    fun aTallWidgetInTheDockGoesOntoTheHomePageInTheLowestFreeRow() {
        val widget = ForeignItem(
            5, ForeignKind.WIDGET, ForeignPlace.DOCK, x = 1f, spanX = 3f, spanY = 2f,
            widgetProvider = "com.w/com.w.P"
        )
        val result = convert(
            listOf(
                docked(1, "com.a/.A", x = 0f),
                widget,
                docked(2, "com.b/.B", x = 4f),
                // In the bottom row, under where the widget was.
                app(3, "com.c/.C", x = 1f, y = 5f)
            ),
            ForeignGrid(cols = 5, rows = 6, dockSlots = 5)
        )
        val placed = result.items.single { it.itemType == ItemType.WIDGET }
        assertEquals(ContainerType.WORKSPACE, placed.container)
        assertEquals(listOf(0, 2, 4, 3, 2), listOf(placed.page, placed.cellX, placed.cellY, placed.spanX, placed.spanY))
        val inDock = result.items.filter { it.container == ContainerType.DOCK }
        assertEquals(mapOf("com.a" to 0, "com.b" to 4), inDock.associate { it.packageName to it.rank })
        assertEquals(0, result.skipped)
    }

    @Test
    fun aDockWidgetTakesTheNearestPageWithRoomOrOneOfItsOwn() {
        fun filling(page: Int) = ForeignItem(
            100L + page, ForeignKind.WIDGET, ForeignPlace.DESKTOP, page = page, spanX = 2f, spanY = 2f,
            widgetProvider = "com.w/com.w.Big"
        )
        // Half the dock's width is half the page's; the icons leave it no room.
        val icons = Array(3) { docked(20L + it, "com.d$it/.D", x = it.toFloat()) }
        val widget = ForeignItem(
            5, ForeignKind.WIDGET, ForeignPlace.DOCK, x = 2f, spanX = 2f, widgetProvider = "com.w/com.w.P"
        )
        val grid = ForeignGrid(cols = 2, rows = 2, dockSlots = 4)
        fun placed(result: LayoutConverter.Result) = result.items.single { it.widgetProvider == "com.w/com.w.P" }

        val beside = app(1, "com.a/.A", page = 1, x = 1f, y = 1f)
        val next = placed(convert(listOf(filling(0), beside, widget, *icons), grid))
        assertEquals(listOf(1, 0, 1, 1, 1), listOf(next.page, next.cellX, next.cellY, next.spanX, next.spanY))

        val own = convert(listOf(filling(0), filling(1), widget, *icons), grid)
        assertEquals(listOf(2, 1, 1), placed(own).let { listOf(it.page, it.cellX, it.cellY) })
        assertEquals(3, own.pageCount)
    }

    @Test
    fun dockGrowsForASlotPastItsStatedCount() {
        val result = convert(listOf(docked(1, "com.a/.A", x = 6f)), ForeignGrid(dockSlots = 5))
        assertEquals(7, result.prefs.dock.dockCount)
        assertEquals(6, result.items.single().rank)
    }

    @Test
    fun pageIdsCloseUpAndTheHomePageFollows() {
        val layout = ForeignLayout(
            listOf(app(1, "com.a/.A", page = -1), app(2, "com.b/.B", page = 0), app(3, "com.c/.C", page = 5)),
            ForeignGrid(),
            literalPages = false,
            homePage = 0
        )
        val result = LayoutConverter.convert(layout, LauncherPrefs(), phone)
        assertEquals(listOf(0, 1, 2), result.items.map { it.page })
        assertEquals(3, result.pageCount)
        assertEquals(1, result.defaultPage)
    }

    @Test
    fun aPageThatGetsNothingClosesUpWhereNumbersOnlyOrder() {
        val ownWidget = ForeignItem(2, ForeignKind.WIDGET, ForeignPlace.DESKTOP, page = 1)
        val layout = ForeignLayout(
            listOf(app(1, "com.a/.A", page = 0), ownWidget, app(3, "com.c/.C", page = 2)),
            ForeignGrid(),
            literalPages = false,
            homePage = 2
        )
        val result = LayoutConverter.convert(layout, LauncherPrefs(), phone)
        assertEquals(listOf(0, 1), result.items.map { it.page })
        assertEquals(2, result.pageCount)
        assertEquals(1, result.defaultPage)
        assertEquals(1, result.skipped)
    }

    @Test
    fun realPageNumbersKeepTheirGaps() {
        val result = convert(listOf(app(1, "com.a/.A", page = 0), app(2, "com.b/.B", page = 2)))
        assertEquals(listOf(0, 2), result.items.map { it.page })
        assertEquals(3, result.pageCount)
    }

    @Test
    fun shortcutsAndActionsBecomeLocalItems() {
        val shortcut = ForeignItem(
            1, ForeignKind.APP_SHORTCUT, ForeignPlace.DESKTOP, title = "Route",
            intent = IntentText.parse("#Intent;action=android.intent.action.MAIN;package=com.maps;end"),
            shortcutId = "home", icon = ByteArray(3)
        )
        val drawer = ForeignItem(
            2, ForeignKind.INTENT, ForeignPlace.DESKTOP, x = 1f, title = "Apps",
            intent = IntentText.parse(
                "#Intent;action=some.ACTION;component=a.b/.Handler;S.LAUNCHER_ACTION=APP_DRAWER;end"
            )
        )
        val unknown = ForeignItem(
            3, ForeignKind.INTENT, ForeignPlace.DESKTOP, x = 2f,
            intent = IntentText.parse("#Intent;action=some.ACTION;S.LAUNCHER_ACTION=SOMETHING_ELSE;end")
        )
        val dial = ForeignItem(
            4, ForeignKind.INTENT, ForeignPlace.DESKTOP, x = 3f, title = "Call home", icon = ByteArray(5),
            intent = IntentText.parse("tel:123#Intent;action=android.intent.action.DIAL;end")
        )
        val launcherEntry = ForeignItem(
            5, ForeignKind.INTENT, ForeignPlace.DESKTOP, x = 4f, intent = intent("com.mail/.Main")
        )
        val result = convert(listOf(shortcut, drawer, unknown, dial, launcherEntry))

        val route = result.items[0]
        assertEquals(ItemType.SHORTCUT, route.itemType)
        assertEquals("com.maps", route.packageName)
        assertEquals("home", route.shortcutId)
        assertEquals("icon:3", route.iconBase64)

        assertEquals(GestureAction.OPEN_DRAWER, ActionShortcut.decode(result.items[1].intentUri)?.action)

        val call = result.items[2]
        assertEquals(ItemType.SHORTCUT, call.itemType)
        assertEquals("intent:123#Intent;scheme=tel;action=android.intent.action.DIAL;end", call.intentUri)
        assertEquals("icon:5", call.iconBase64)

        val mail = result.items[3]
        assertEquals(ItemType.APP, mail.itemType)
        assertEquals("com.mail.Main", mail.className)

        assertEquals(1, result.skipped)
    }

    // Upstream #696: an internet shortcut stored as its link alone is kept.
    @Test
    fun aBareLinkBecomesAShortcut() {
        val link = ForeignItem(
            1, ForeignKind.INTENT, ForeignPlace.DESKTOP, title = "News", icon = ByteArray(2),
            intent = IntentText.parse("https://example.com/news")
        )
        val result = convert(listOf(link))
        val news = result.items.single()
        assertEquals(ItemType.SHORTCUT, news.itemType)
        assertEquals("intent://example.com/news#Intent;scheme=https;end", news.intentUri)
        assertEquals(0, result.skipped)
    }

    // The home page held only the other launcher's own widgets: the page
    // that takes its place is home, not the first.
    @Test
    fun anEmptiedHomePageHandsHomeToThePageInItsPlace() {
        val ownWidget = ForeignItem(2, ForeignKind.WIDGET, ForeignPlace.DESKTOP, page = 1)
        val layout = ForeignLayout(
            listOf(app(1, "com.a/.A", page = 0), ownWidget, app(3, "com.c/.C", page = 2)),
            ForeignGrid(),
            literalPages = false,
            homePage = 1
        )
        assertEquals(1, LayoutConverter.convert(layout, LauncherPrefs(), phone).defaultPage)
    }

    // Its icon keeps its place, so the app is not missing: only the widget,
    // which has no provider yet, is left out.
    @Test
    fun aWidgetOfAnAppStillInstallingIsLeftOutAndItsAppNotMissing() {
        val coming = LayoutConverter.Phone(widgetName = { _, _ -> null }, installed = { _, _ -> true })
        val widget = ForeignItem(2, ForeignKind.WIDGET, ForeignPlace.DESKTOP, y = 1f, widgetProvider = "com.b/com.b.P")
        val layout = ForeignLayout(listOf(app(1, "com.b/.Main"), widget), ForeignGrid())
        val result = LayoutConverter.convert(layout, LauncherPrefs(), coming)
        assertEquals(listOf("com.b"), result.items.map { it.packageName })
        assertEquals(emptyList<SkippedApp>(), result.missing)
        assertEquals(1, result.skipped)
    }

    // A work profile's number is the other phone's, and an old shortcut to
    // an app this phone hasn't got would open nothing.
    @Test
    fun profilesAreThisPhonesAndDeadShortcutsCountAsMissing() {
        val here = LayoutConverter.Phone(
            installed = { pkg, _ -> pkg != "com.gone" },
            profileOf = { if (it == 10L) 12L else it },
            newId = { "id${nextId++}" }
        )
        val work = app(1, "com.mail/.Main").copy(userSerial = 10L)
        val dead = ForeignItem(
            2, ForeignKind.INTENT, ForeignPlace.DESKTOP, x = 1f, title = "Old",
            intent = IntentText.parse("#Intent;action=android.intent.action.VIEW;component=com.gone/.Doc;end")
        )
        val result = LayoutConverter.convert(ForeignLayout(listOf(work, dead), ForeignGrid()), LauncherPrefs(), here)
        assertEquals(listOf(12L), result.items.map { it.userSerial })
        assertEquals(listOf(SkippedApp("com.gone", 0L, "Old")), result.missing)
        assertEquals(0, result.skipped)
    }

    @Test
    fun pageJumpKeepsItsPage() {
        // #454: the reference stores a page jump as GOTO_SCREEN with a
        // 0-based int page; with no page it goes to the home page.
        fun jump(id: Long, extras: String) = ForeignItem(
            id, ForeignKind.INTENT, ForeignPlace.DESKTOP, x = id.toFloat(), title = "Page 3",
            intent = IntentText.parse("#Intent;action=some.ACTION;S.LAUNCHER_ACTION=GOTO_SCREEN;${extras}end")
        )
        val result = convert(listOf(jump(0, "i.PAGE_NUMBER=2;"), jump(1, "")))

        val page = result.items[0]
        assertEquals(ItemType.SHORTCUT, page.itemType)
        assertEquals("Page 3", page.label)
        val binding = ActionShortcut.decode(page.intentUri)
        assertEquals(GestureAction.JUMP_TO_PAGE, binding?.action)
        assertEquals("2", binding?.payload)
        assertEquals(GestureAction.DEFAULT_PAGE, ActionShortcut.decode(result.items[1].intentUri)?.action)
    }

    @Test
    fun activityIsAskedOfThePhone() {
        val asking = LayoutConverter.Phone(activityFor = { pkg, _, _ -> "$pkg.Launcher" }, newId = phone.newId)
        val layout = ForeignLayout(listOf(app(1, "com.a/.Gone")), ForeignGrid())
        val result = LayoutConverter.convert(layout, LauncherPrefs(), asking)
        assertEquals("com.a.Launcher", result.items.single().className)
    }

    @Test
    fun otherSettingsStayAsTheyWere() {
        val base = LauncherPrefs(
            icons = IconPrefs(iconScale = 1.3f), drawer = DrawerPrefs(drawerColumns = 4),
            folders = FolderPrefs(folderColumns = 3), labels = LabelPrefs(showLabels = false)
        )
        val grid = ForeignGrid(drawerCols = 6, drawerRows = 7, drawerColsLand = 10, drawerRowsLand = 4)
        val result = convert(listOf(app(1, "com.a/.A")), grid, base)
        val expected = base.withDrawer {
            copy(drawerColumns = 6, drawerRows = 7, drawerColumnsLand = 10, drawerRowsLand = 4)
        }
        assertEquals(expected, result.prefs)
    }

    @Test
    fun drawerFoldersOnHomeAndInTheDockBecomeFoldersOfTheirApps() {
        val group = ForeignGroup(
            id = 5, title = "Work", folder = true, order = 0,
            apps = listOf(ForeignApp("com.b", "com.b.B"), ForeignApp("com.a", null, userSerial = 10)),
            icon = ByteArray(3)
        )
        // Kept as folders naming the place the drawer folder's apps are in.
        val shown = IntentText.parse("#Intent;component=com.launcher/FOLDER%3A-205;end")
        val onHome = ForeignItem(1, ForeignKind.FOLDER, ForeignPlace.DESKTOP, x = 2f, y = 3f, intent = shown)
        val inDock = ForeignItem(2, ForeignKind.FOLDER, ForeignPlace.DOCK, x = 1f, intent = shown)
        // Named by id, as a tab names one; this one is gone from the drawer,
        // so it is left out rather than made an empty folder.
        val gone = app(3, "com.launcher/FOLDER:9", x = 0f)
        val layout = ForeignLayout(
            listOf(onHome, inDock, gone), ForeignGrid(cols = 5, rows = 5), groups = listOf(group)
        )
        val result = LayoutConverter.convert(layout, LauncherPrefs(), phone.copyWith { pkg, cls -> cls ?: "$pkg.Main" })
        val folders = result.items.filter { it.itemType == ItemType.FOLDER }
        assertEquals(listOf(ContainerType.WORKSPACE, ContainerType.DOCK), folders.map { it.container })
        folders.forEach { folder ->
            assertEquals("Work", folder.label)
            assertEquals("icon:3", folder.iconBase64)
            val members = result.items.filter { it.folderId == folder.id }.sortedBy { it.rank }
            assertEquals(listOf("com.b.B", "com.a.Main"), members.map { it.className })
            assertEquals(listOf(0L, 10L), members.map { it.userSerial })
        }
        assertEquals(listOf(2, 3), folders.first().let { listOf(it.cellX, it.cellY) })
        assertEquals(6, result.items.size)
        assertEquals(1, result.skipped)
    }

    @Test
    fun drawerFoldersInsideFoldersComeWithTheirAppsEachOnce() {
        fun folder(id: Long, title: String, app: String, vararg held: Long) = ForeignGroup(
            id = id, title = title, folder = true, order = 0,
            apps = listOf(ForeignApp(app, "$app.Main")), folders = held.toList()
        )
        // Work holds Tools, which a damaged backup has hold Work again.
        val groups = listOf(folder(5, "Work", "com.a", 6), folder(6, "Tools", "com.b", 5))
        val inFolder = IntentText.parse("#Intent;component=com.launcher/FOLDER%3A-205;end")
        val home = ForeignItem(1, ForeignKind.FOLDER, ForeignPlace.DESKTOP, title = "Home")
        val placed = ForeignItem(2, ForeignKind.APP, ForeignPlace.FOLDER, parentId = 1, intent = inFolder)
        val layout = ForeignLayout(listOf(home, placed), ForeignGrid(cols = 5, rows = 5), groups = groups)
        val result = LayoutConverter.convert(layout, LauncherPrefs(), phone)
        fun held(name: String): List<String> {
            val id = result.items.single { it.itemType == ItemType.FOLDER && it.label == name }.id
            return result.items.filter { it.folderId == id }.sortedBy { it.rank }.map { it.packageName ?: it.label }
        }
        assertEquals(listOf("Work"), held("Home"))
        assertEquals(listOf("com.a", "Tools"), held("Work"))
        assertEquals(listOf("com.b"), held("Tools"))
        assertEquals(0, result.skipped)
    }

    private fun LayoutConverter.Phone.copyWith(activityFor: (String, String?) -> String?) = LayoutConverter.Phone(
        activityFor = { pkg, cls, _ -> activityFor(pkg, cls) },
        encodeIcon = encodeIcon,
        newId = newId
    )
}
