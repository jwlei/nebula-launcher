package com.supernova.launcher.data.imports

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import org.junit.Assert.assertEquals
import org.junit.Test

// The settings another launcher's home screen changes to fit, which the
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
}
