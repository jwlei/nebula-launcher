package com.jwlei.nebula.data

// The largest grids the pickers offer. A wide screen, a tablet or an unfolded
// foldable (DeviceProfile.isWide), has the WIDE values: eight icons leave most
// of a tablet's dock empty. Labs' Big grid size options lifts a phone's to the
// BIG ones, for heavily customized setups, and never lowers a wide screen's.
// Stored values are clamped to the largest of them all, so a grid set while
// the switch was on, or the phone unfolded, stays as it is after; only the
// pickers stop offering more.
object GridLimits {
    const val DESKTOP = 12
    const val DESKTOP_WIDE = 16
    const val DESKTOP_BIG = 24
    const val DOCK = 8
    const val DOCK_BIG = 12
    const val DOCK_WIDE = 16
    const val DRAWER_COLUMNS = 8
    const val DRAWER_COLUMNS_BIG = 12
    const val DRAWER_COLUMNS_WIDE = 16
    const val DRAWER_ROWS = 12
    const val DRAWER_ROWS_WIDE = 16
    const val DRAWER_ROWS_BIG = 20
    const val FOLDER_COLUMNS = 6
    const val FOLDER_COLUMNS_BIG = 10

    fun desktop(wide: Boolean) = if (wide) DESKTOP_WIDE else DESKTOP
    fun desktop(prefs: LauncherPrefs, wide: Boolean) = if (prefs.labs.labsBigGrid) DESKTOP_BIG else desktop(wide)
    fun dock(wide: Boolean) = if (wide) DOCK_WIDE else DOCK
    fun dockBig(wide: Boolean) = if (wide) DOCK_WIDE else DOCK_BIG
    fun folderColumns(wide: Boolean) = if (wide) FOLDER_COLUMNS_BIG else FOLDER_COLUMNS
    fun drawerColumns(prefs: LauncherPrefs, wide: Boolean) = when {
        wide -> DRAWER_COLUMNS_WIDE
        prefs.labs.labsBigGrid -> DRAWER_COLUMNS_BIG
        else -> DRAWER_COLUMNS
    }
    fun drawerRows(prefs: LauncherPrefs, wide: Boolean) = when {
        prefs.labs.labsBigGrid -> DRAWER_ROWS_BIG
        wide -> DRAWER_ROWS_WIDE
        else -> DRAWER_ROWS
    }
}
