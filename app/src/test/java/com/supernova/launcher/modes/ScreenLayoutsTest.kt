package com.supernova.launcher.modes

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.StackedWidget
import com.supernova.launcher.data.WidgetStacks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScreenLayoutsTest {

    private val main = LauncherModel(
        items = listOf(
            LauncherItem("maps", ItemType.APP, packageName = "com.maps", className = "Main"),
            LauncherItem("photos", ItemType.FOLDER, cellX = 1, label = "Photos"),
            LauncherItem("camera", ItemType.APP, ContainerType.FOLDER, folderId = "photos", packageName = "com.cam"),
            LauncherItem(
                "clock", ItemType.WIDGET, cellY = 1, spanX = 2, appWidgetId = 7, widgetProvider = "com.c/W",
                stacked = listOf(StackedWidget(8, "com.d/W"))
            )
        ),
        pageCount = 3, defaultPage = 1
    )

    private fun ids(): () -> String {
        var made = 0
        return { "new${made++}" }
    }

    private fun to(model: LauncherModel, kind: ScreenKind) = ScreenLayouts.switched(model, kind, ids())

    private fun prefs(screens: ScreenSettings) = ScreenSettings.edited(LauncherPrefs()) { screens }

    // A screen's first home screen is the one left, as items of its own, a
    // folder still holding its apps, and a widget waiting to be bound again.
    @Test
    fun aScreenStartsAsACopyOfTheOneLeft() {
        val wide = to(main, ScreenKind.WIDE)

        assertEquals(ScreenKind.WIDE, ScreenLayouts.screenOf(wide))
        assertEquals(main.pageCount, wide.pageCount)
        assertEquals(main.defaultPage, wide.defaultPage)
        assertEquals(main.items.map { it.label to it.cellX }, wide.items.map { it.label to it.cellX })
        assertTrue(wide.items.none { copy -> main.items.any { it.id == copy.id } })
        val folder = wide.items.single { it.itemType == ItemType.FOLDER }
        assertEquals(folder.id, wide.items.single { it.container == ContainerType.FOLDER }.folderId)
        val clock = wide.items.single { it.itemType == ItemType.WIDGET }
        assertEquals(emptyList(), WidgetStacks.ids(clock))
        assertEquals(listOf("com.c/W", "com.d/W"), WidgetStacks.of(clock).map { it.provider })
    }

    @Test
    fun eachScreenComesBackAsItWasLeft() {
        val wide = to(main, ScreenKind.WIDE)
        val edited = wide.copy(items = wide.items.drop(1), pageCount = 1, defaultPage = 0)

        val back = to(edited, ScreenKind.MAIN)
        assertEquals(main.items, back.items)
        assertEquals(main.pageCount, back.pageCount)
        assertEquals(main.defaultPage, back.defaultPage)
        assertEquals("", back.screen)

        val again = to(back, ScreenKind.WIDE)
        assertEquals(edited.items, again.items)
        assertEquals(1, again.pageCount)
        assertEquals(again, to(again, ScreenKind.WIDE))
    }

    // A screen keeps the launcher style it was left in, and that style's
    // other layouts.
    @Test
    fun aScreenKeepsItsModeAndItsModesLayouts() {
        val listed = LauncherModes.switched(main, LauncherMode.LIST, PieceRoom(5, 6))
        val wide = to(listed, ScreenKind.WIDE)
        assertEquals(LauncherMode.LIST, LauncherModes.modeOf(wide))
        assertEquals(main.items.size, wide.layouts.getValue(LauncherMode.GRID.name).items.size)

        val grid = LauncherModes.switched(wide, LauncherMode.GRID, PieceRoom(5, 6))
        val back = to(grid, ScreenKind.MAIN)
        assertEquals(LauncherMode.LIST, LauncherModes.modeOf(back))
        assertEquals(listed.items, back.items)
        assertEquals(LauncherMode.GRID, LauncherModes.modeOf(to(back, ScreenKind.WIDE)))
    }

    // An uninstall reaches the screens that wait, and their widgets are
    // counted, or the orphan sweep would delete them.
    @Test
    fun editsForEveryHomeScreenReachTheScreensThatWait() {
        val bound = to(main, ScreenKind.WIDE).let { wide ->
            wide.copy(items = wide.items.map { if (it.itemType == ItemType.WIDGET) it.copy(appWidgetId = 21) else it })
        }
        val onMain = to(bound, ScreenKind.MAIN)
        assertEquals(setOf(7, 8, 21), LauncherModes.itemsOf(onMain).flatMap(WidgetStacks::ids).toSet())

        val without = LauncherModes.onEvery(onMain) { model ->
            model.copy(items = model.items.filterNot { it.packageName == "com.maps" })
        }
        assertTrue(without.items.none { it.packageName == "com.maps" })
        assertTrue(to(without, ScreenKind.WIDE).items.none { it.packageName == "com.maps" })
    }

    @Test
    fun aScreenStartsAgainFromTheMainOne() {
        val wide = to(main, ScreenKind.WIDE)
        val emptied = wide.copy(items = emptyList())

        // While it shows: the main one's items again, still on this screen.
        val fresh = ScreenLayouts.startedAgain(emptied, ScreenKind.WIDE, ids())
        assertEquals(ScreenKind.WIDE, ScreenLayouts.screenOf(fresh))
        assertEquals(main.items.map { it.label }, fresh.items.map { it.label })
        assertEquals(main.items, to(fresh, ScreenKind.MAIN).items)

        // While it waits: gone, so the next visit copies the main one.
        val onMain = to(emptied, ScreenKind.MAIN)
        val dropped = ScreenLayouts.startedAgain(onMain, ScreenKind.WIDE, ids())
        assertNull(dropped.screens[ScreenKind.WIDE.key])
        assertEquals(main.items.size, to(dropped, ScreenKind.WIDE).items.size)
        assertEquals(onMain, ScreenLayouts.startedAgain(onMain, ScreenKind.MAIN, ids()))
    }

    @Test
    fun theScreenInUseIsTheOneSwitchedOn() {
        val none = LauncherPrefs()
        assertEquals(ScreenKind.MAIN, ScreenLayouts.kind(none, wide = true, landscape = true))

        val both = prefs(ScreenSettings(wide = true, landscape = true))
        assertEquals(ScreenKind.WIDE, ScreenLayouts.kind(both, wide = true, landscape = false))
        assertEquals(ScreenKind.WIDE, ScreenLayouts.kind(both, wide = true, landscape = true))
        assertEquals(ScreenKind.LANDSCAPE, ScreenLayouts.kind(both, wide = false, landscape = true))
        assertEquals(ScreenKind.MAIN, ScreenLayouts.kind(both, wide = false, landscape = false))

        val sideways = prefs(ScreenSettings(landscape = true))
        assertEquals(ScreenKind.LANDSCAPE, ScreenLayouts.kind(sideways, wide = true, landscape = true))
        assertEquals(ScreenKind.MAIN, ScreenLayouts.kind(sideways, wide = true, landscape = false))
    }

    // A screen's grid is drawn over the main one's only where it is set, and
    // only for the screen whose layout shows.
    @Test
    fun aScreenDrawsItsOwnGrid() {
        val set = prefs(ScreenSettings(wide = true).withGrid(ScreenKind.WIDE, ScreenGrid(cols = 8, dock = 7)))
        val plain = LauncherPrefs()

        val wide = ScreenLayouts.onScreen(set, ScreenKind.WIDE.key)
        assertEquals(listOf(8, plain.gridRows, 7), listOf(wide.gridCols, wide.gridRows, wide.dockCount))
        assertEquals(set, ScreenLayouts.onScreen(set, ScreenKind.MAIN.key))
        assertEquals(set, ScreenLayouts.onScreen(set, ScreenKind.LANDSCAPE.key))
    }

    // Nothing set is nothing stored, and the settings survive the pref.
    @Test
    fun theSettingsAreKeptInTheHomeScreensPref() {
        assertEquals("", prefs(ScreenSettings()).homeScreens)
        val gridded = ScreenSettings().withGrid(ScreenKind.WIDE, ScreenGrid(cols = 8))
        val cleared = gridded.withGrid(ScreenKind.WIDE, ScreenGrid())
        assertEquals(ScreenSettings(), cleared)

        val set = ScreenSettings(landscape = true).withGrid(ScreenKind.LANDSCAPE, ScreenGrid(rows = 4))
        assertEquals(set, ScreenSettings.of(prefs(set)))
        assertTrue(set.has(ScreenKind.LANDSCAPE) && !set.has(ScreenKind.WIDE) && set.has(ScreenKind.MAIN))
        assertEquals(set.copy(wide = true), set.with(ScreenKind.WIDE, true))
    }
}
