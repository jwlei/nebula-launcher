package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.DockRows
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.ScreenLayouts
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.theme.MaterialOverrides
import com.jwlei.nebula.ui.theme.MaterialSurfaces
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId

// Nebula: the settings bringing another launcher's home screen over changes
// besides the home screen itself. To hold it, the launcher style becomes
// Grid, and the grids and the dock are sized for it; the rest is that
// launcher's look. The dialog that asks first names them
// (ui/ImportChangeText), in this order.
enum class ImportChange {
    STYLE, HOME_GRID, DOCK, DRAWER_GRID, FOLDERS, ICON_SIZES, LABELS, ICON_PACK, SEARCH_BAR, OVERLAP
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
                now, { it.home.gridCols }, { it.home.gridRows }, { it.home.subgrid }
            ),
            ImportChange.DOCK to was.differs(
                now, { it.dock.dockCount }, DockRows::shown, DockRows::rows, { it.dock.dockPages },
                { it.dock.dockEnabled }
            ),
            ImportChange.DRAWER_GRID to was.differs(
                now, { it.drawer.drawerColumns }, { it.drawer.drawerRows },
                { it.drawer.drawerColumnsLand }, { it.drawer.drawerRowsLand }
            ),
            ImportChange.FOLDERS to was.differs(
                now, { it.folders.folderColumns }, { it.folders.folderPreviewStyle }, { it.folders.folderIconShape },
                { it.folders.folderIconOutline }, { it.folders.folderPrioritizeFirst },
                MaterialSurfaces::folderIconMatches, MaterialOverrides::folderIcon, ::folderWindow,
                { it.folders.folderMode }, { it.folders.folderShowName }, { it.folders.folderScroll },
                { it.folders.folderShadow }
            ),
            // The size each place shows: its own is unread while it matches
            // the home screen's.
            ImportChange.ICON_SIZES to was.differs(
                now, { it.icons.iconScale }, { it.icons.iconNormalization },
                { if (it.dock.dockMatchDesktop) it.icons.iconScale else it.dock.dockIconScale },
                { if (it.drawer.drawerMatchDesktop) it.icons.iconScale else it.drawer.drawerIconScale },
                { if (it.folders.folderMatchDesktop) it.icons.iconScale else it.folders.folderIconScale }
            ),
            ImportChange.LABELS to was.differs(
                now, { it.labels.showLabels }, { it.dock.dockLabels },
                { it.drawer.drawerLabels }, { it.folders.folderLabels }
            ),
            ImportChange.ICON_PACK to was.differs(now, { it.icons.iconPack }),
            ImportChange.SEARCH_BAR to was.differs(
                now, { SearchBarConfig.decode(it.search.searchBarConfig).desktop.placement }
            ),
            ImportChange.OVERLAP to was.differs(now, { it.widgets.widgetOverlap }, { it.home.overlapWhenPlacing })
        )
        return changed.filterValues { it }.keys
    }

    // What the open folder is drawn with: its colours, and its corners,
    // which are its own whichever style colours it.
    private fun folderWindow(prefs: LauncherPrefs): Any {
        val config = StyleConfig.decode(prefs.colors.styleConfig)
        return MaterialOverrides.worn(config, SurfaceId.FOLDER) to config.styleFor(SurfaceId.FOLDER).cornerRadii
    }

    private fun LauncherPrefs.differs(other: LauncherPrefs, vararg fields: (LauncherPrefs) -> Any?): Boolean =
        fields.any { it(this) != it(other) }
}
