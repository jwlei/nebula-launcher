package com.supernova.launcher.data.imports

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.ui.SearchBarPlacement
import org.junit.Assert.assertEquals
import org.junit.Test

// The settings another launcher's home screen changes with it, which the
// dialog that asks first names: only those that really change.
class ImportChangesTest {

    private val before = LauncherPrefs()

    private fun changes(after: LauncherPrefs, from: LauncherPrefs = before) = ImportChanges.of(from, after, "")

    @Test
    fun nothingChangedNamesNothing() {
        assertEquals(emptySet<ImportChange>(), changes(before.copy()))
    }

    @Test
    fun aListHomeScreenBecomingGridIsNamed() {
        val list = before.copy(homeScreens = HomeScreens(experimental = true, mode = LauncherMode.LIST).encode())
        assertEquals(setOf(ImportChange.STYLE), changes(HomeScreens.withMode(list, LauncherMode.GRID), list))
    }

    @Test
    fun aGridHomeScreenStaysUnnamed() {
        assertEquals(emptySet<ImportChange>(), changes(HomeScreens.withMode(before, LauncherMode.GRID)))
    }

    @Test
    fun eachSizedSettingIsNamedOnce() {
        val after = before.copy(
            gridCols = before.gridCols + 1,
            subgrid = !before.subgrid,
            dockEnabled = !before.dockEnabled,
            drawerRowsLand = before.drawerRowsLand + 1,
            folderIconOutline = !before.folderIconOutline
        )
        assertEquals(
            setOf(
                ImportChange.HOME_GRID, ImportChange.DOCK, ImportChange.DRAWER_GRID, ImportChange.FOLDERS
            ),
            changes(after)
        )
    }

    @Test
    fun theDrawerGridAloneIsNamedAlone() {
        assertEquals(setOf(ImportChange.DRAWER_GRID), changes(before.copy(drawerColumns = before.drawerColumns + 1)))
    }

    private fun look(cells: ForeignCells) = ForeignIconLook(desktop = cells)

    @Test
    fun iconSizesLabelsAndTheIconPackAreNamedApart() {
        val sized = look(ForeignCells(scale = before.iconScale + 0.1f)).appliedTo(before)
        assertEquals(setOf(ImportChange.ICON_SIZES), changes(sized))
        val unlabelled = look(ForeignCells(labels = !before.showLabels)).appliedTo(before)
        assertEquals(setOf(ImportChange.LABELS), changes(unlabelled))
        assertEquals(setOf(ImportChange.ICON_PACK), changes(ForeignIconLook(iconPack = "com.pack").appliedTo(before)))
    }

    // The dock's own size is unread while the dock matches the home screen.
    @Test
    fun aSizeThatDoesNotShowIsNotNamed() {
        val matching = before.copy(dockMatchDesktop = true)
        val stored = matching.copy(dockIconScale = matching.dockIconScale + 0.1f)
        assertEquals(emptySet<ImportChange>(), changes(stored, matching))
        assertEquals(
            setOf(ImportChange.ICON_SIZES), changes(stored.copy(dockMatchDesktop = false), matching)
        )
    }

    @Test
    fun theFolderWindowIsTheLookOfFolders() {
        listOf(
            ForeignFolderWindow(color = ForeignColor.Fixed(0xFF203040.toInt())),
            ForeignFolderWindow(cornerDp = 3),
            ForeignFolderWindow(showName = !before.folderShowName),
            ForeignFolderWindow(shadow = !before.folderShadow)
        ).forEach { assertEquals("$it", setOf(ImportChange.FOLDERS), changes(it.appliedTo(before))) }
    }

    // All a backup can bring, through the conversion itself: what it writes
    // is named, and a backup that says nothing about looks names none.
    @Test
    fun allThatAnImportWritesIsNamed() {
        val app = ForeignItem(
            id = 1, kind = ForeignKind.APP, place = ForeignPlace.DESKTOP, title = "Clock",
            intent = IntentText.parse("#Intent;component=com.clock/.Main;end")
        )
        val grid = ForeignGrid(cols = before.gridCols, rows = before.gridRows, dockSlots = before.dockCount)
        val plain = ForeignLayout(items = listOf(app), grid = grid)
        assertEquals(emptySet<ImportChange>(), changes(LayoutConverter.convert(plain, before).prefs))
        val whole = plain.copy(
            grid = grid.copy(
                cols = before.gridCols + 1, dockSlots = before.dockCount + 1, drawerCols = before.drawerColumns + 1
            ),
            folderWindow = ForeignFolderWindow(cornerDp = 3),
            iconLook = ForeignIconLook(
                desktop = ForeignCells(scale = before.iconScale + 0.1f, labels = !before.showLabels),
                iconPack = "com.pack"
            ),
            searchPlacement = SearchBarPlacement.DOCK_ABOVE,
            overlapAnything = !before.overlapWhenPlacing
        )
        assertEquals(
            ImportChange.entries.toSet() - ImportChange.STYLE,
            changes(LayoutConverter.convert(whole, before).prefs)
        )
    }
}
