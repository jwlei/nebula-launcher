package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.ui.SearchBarPlacement
import org.junit.Assert.assertEquals
import org.junit.Test

// The settings another launcher's home screen changes with it, which the
// dialog that asks first names: only those that really change.
class ImportChangesTest {

    private val before = LauncherPrefs()

    private fun changes(after: LauncherPrefs, from: LauncherPrefs = before) = ImportChanges.of(from, after, "")

    @Test
    fun aListHomeScreenBecomingGridIsNamed() {
        val list = before.withHome {
            copy(homeScreens = HomeScreens(experimental = true, mode = LauncherMode.LIST).encode())
        }
        assertEquals(setOf(ImportChange.STYLE), changes(HomeScreens.withMode(list, LauncherMode.GRID), list))
    }

    @Test
    fun aGridHomeScreenStaysUnnamed() {
        assertEquals(emptySet<ImportChange>(), changes(HomeScreens.withMode(before, LauncherMode.GRID)))
    }

    @Test
    fun eachSizedSettingIsNamedOnce() {
        val after = before
            .withHome { copy(gridCols = before.home.gridCols + 1, subgrid = !before.home.subgrid) }
            .withDock { copy(dockEnabled = !before.dock.dockEnabled) }
            .withDrawer { copy(drawerRowsLand = before.drawer.drawerRowsLand + 1) }
            .withFolders { copy(folderIconOutline = !before.folders.folderIconOutline) }
        assertEquals(
            setOf(
                ImportChange.HOME_GRID, ImportChange.DOCK, ImportChange.DRAWER_GRID, ImportChange.FOLDERS
            ),
            changes(after)
        )
    }

    // Its rows: the ones always showing, and the expanded dock's.
    @Test
    fun theDocksRowsNameTheDock() {
        assertEquals(setOf(ImportChange.DOCK), changes(before.withDock { copy(dockRows = 2) }))
        assertEquals(setOf(ImportChange.DOCK), changes(before.withDock {
            copy(dockExpandable = true, dockExpandedRows = 3)
        }))
    }

    @Test
    fun theDrawerGridAloneIsNamedAlone() {
        assertEquals(setOf(ImportChange.DRAWER_GRID), changes(before.withDrawer {
            copy(drawerColumns = before.drawer.drawerColumns + 1)
        }))
    }

    private fun look(cells: ForeignCells) = ForeignIconLook(desktop = cells)

    @Test
    fun iconSizesLabelsAndTheIconPackAreNamedApart() {
        val sized = look(ForeignCells(scale = before.icons.iconScale + 0.1f)).appliedTo(before)
        assertEquals(setOf(ImportChange.ICON_SIZES), changes(sized))
        val unlabelled = look(ForeignCells(labels = !before.labels.showLabels)).appliedTo(before)
        assertEquals(setOf(ImportChange.LABELS), changes(unlabelled))
        assertEquals(setOf(ImportChange.ICON_PACK), changes(ForeignIconLook(iconPack = "com.pack").appliedTo(before)))
    }

    // The dock's own size is unread while the dock matches the home screen.
    @Test
    fun aSizeThatDoesNotShowIsNotNamed() {
        val matching = before.withDock { copy(dockMatchDesktop = true) }
        val stored = matching.withDock { copy(dockIconScale = matching.dock.dockIconScale + 0.1f) }
        assertEquals(emptySet<ImportChange>(), changes(stored, matching))
        assertEquals(
            setOf(ImportChange.ICON_SIZES), changes(stored.withDock { copy(dockMatchDesktop = false) }, matching)
        )
    }

    @Test
    fun theFolderWindowIsTheLookOfFolders() {
        listOf(
            ForeignFolderWindow(color = ForeignColor.Fixed(0xFF203040.toInt())),
            ForeignFolderWindow(cornerDp = 3),
            ForeignFolderWindow(showName = !before.folders.folderShowName),
            ForeignFolderWindow(shadow = !before.folders.folderShadow)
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
        val grid = ForeignGrid(
            cols = before.home.gridCols, rows = before.home.gridRows, dockSlots = before.dock.dockCount
        )
        val plain = ForeignLayout(items = listOf(app), grid = grid)
        assertEquals(emptySet<ImportChange>(), changes(LayoutConverter.convert(plain, before).prefs))
        val whole = plain.copy(
            grid = grid.copy(
                cols = before.home.gridCols + 1, dockSlots = before.dock.dockCount + 1,
                drawerCols = before.drawer.drawerColumns + 1
            ),
            folderWindow = ForeignFolderWindow(cornerDp = 3),
            iconLook = ForeignIconLook(
                desktop = ForeignCells(scale = before.icons.iconScale + 0.1f, labels = !before.labels.showLabels),
                iconPack = "com.pack"
            ),
            searchPlacement = SearchBarPlacement.DOCK_ABOVE,
            overlapAnything = !before.home.overlapWhenPlacing
        )
        assertEquals(
            ImportChange.entries.toSet() - ImportChange.STYLE,
            changes(LayoutConverter.convert(whole, before).prefs)
        )
    }
}
