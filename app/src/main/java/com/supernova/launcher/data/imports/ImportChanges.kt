package com.supernova.launcher.data.imports

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.ScreenLayouts

// Nebula: the settings bringing another launcher's home screen over changes
// besides the home screen itself, to hold it: the launcher style becomes
// Grid, the grids and the dock are sized for it, and the folders take that
// launcher's look. The dialog that asks first names them (ui/ImportChangeText).
enum class ImportChange { STYLE, HOME_GRID, DOCK, DRAWER_GRID, FOLDERS }

internal object ImportChanges {

    // Only what really changes: [after] against [before], on [screen], the
    // one the layout lands on (ScreenImport).
    fun of(before: LauncherPrefs, after: LauncherPrefs, screen: String): Set<ImportChange> {
        val was = ScreenLayouts.onScreen(before, screen)
        val now = ScreenLayouts.onScreen(after, screen)
        val changed = mapOf(
            ImportChange.STYLE to (HomeScreens.mode(before) != HomeScreens.mode(after)),
            ImportChange.HOME_GRID to was.differs(
                now, LauncherPrefs::gridCols, LauncherPrefs::gridRows, LauncherPrefs::subgrid
            ),
            ImportChange.DOCK to was.differs(
                now, LauncherPrefs::dockCount, LauncherPrefs::dockPages, LauncherPrefs::dockEnabled
            ),
            ImportChange.DRAWER_GRID to was.differs(
                now, LauncherPrefs::drawerColumns, LauncherPrefs::drawerRows,
                LauncherPrefs::drawerColumnsLand, LauncherPrefs::drawerRowsLand
            ),
            ImportChange.FOLDERS to was.differs(
                now, LauncherPrefs::folderColumns, LauncherPrefs::folderPreviewStyle, LauncherPrefs::folderIconShape,
                LauncherPrefs::folderIconOutline, LauncherPrefs::folderMatchWindowColor, LauncherPrefs::folderPlateColor
            )
        )
        return changed.filterValues { it }.keys
    }

    // Whether any of [fields] is not the same in [other].
    private fun LauncherPrefs.differs(other: LauncherPrefs, vararg fields: (LauncherPrefs) -> Any?): Boolean =
        fields.any { it(this) != it(other) }
}
