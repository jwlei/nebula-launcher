package com.supernova.launcher.data.imports

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.ScreenLayouts
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the settings bringing another launcher's home screen over changes
// besides the home screen itself. To hold it, the launcher style becomes
// Grid, and the grids and the dock are sized for it; and that launcher's look
// comes with it: its folders, icon sizes, labels and icon pack, and where the
// search bar is. The dialog that asks first names them (ui/ImportChangeText),
// in this order.
enum class ImportChange {
    STYLE, HOME_GRID, DOCK, DRAWER_GRID, FOLDERS, ICON_SIZES, LABELS, ICON_PACK, SEARCH_BAR
}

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
                LauncherPrefs::folderIconOutline, LauncherPrefs::folderPrioritizeFirst,
                MaterialSurfaces::folderIconMatches, MaterialOverrides::folderIcon, ::folderWindow,
                LauncherPrefs::folderMode, LauncherPrefs::folderShowName, LauncherPrefs::folderScroll,
                LauncherPrefs::folderShadow
            ),
            // The size each place shows: its own is unread while it matches
            // the home screen's.
            ImportChange.ICON_SIZES to was.differs(
                now, LauncherPrefs::iconScale, LauncherPrefs::iconNormalization,
                { if (it.dockMatchDesktop) it.iconScale else it.dockIconScale },
                { if (it.drawerMatchDesktop) it.iconScale else it.drawerIconScale },
                { if (it.folderMatchDesktop) it.iconScale else it.folderIconScale }
            ),
            ImportChange.LABELS to was.differs(
                now, LauncherPrefs::showLabels, LauncherPrefs::dockLabels,
                LauncherPrefs::drawerLabels, LauncherPrefs::folderLabels
            ),
            ImportChange.ICON_PACK to was.differs(now, LauncherPrefs::iconPack),
            ImportChange.SEARCH_BAR to was.differs(
                now, { SearchBarConfig.decode(it.searchBarConfig).desktop.placement }
            )
        )
        return changed.filterValues { it }.keys
    }

    // What the open folder is drawn with: its colours, and its corners,
    // which are its own whichever style colours it.
    private fun folderWindow(prefs: LauncherPrefs): Any {
        val config = StyleConfig.decode(prefs.styleConfig)
        return MaterialOverrides.worn(config, SurfaceId.FOLDER) to config.styleFor(SurfaceId.FOLDER).cornerRadii
    }

    // Whether any of [fields] is not the same in [other].
    private fun LauncherPrefs.differs(other: LauncherPrefs, vararg fields: (LauncherPrefs) -> Any?): Boolean =
        fields.any { it(this) != it(other) }
}
