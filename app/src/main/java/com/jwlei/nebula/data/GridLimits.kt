package com.jwlei.nebula.data

// The largest grids the pickers offer. Labs' Big grid size options
// lifts them to the BIG values, for heavily customized setups. What is counted
// across the screen (dock, drawer and folder columns) has the BIG values on a
// wide screen too, a tablet or an unfolded foldable (DeviceProfile.isWide):
// seven icons leave most of a tablet's dock empty. Stored values
// are always clamped to the big range, so a grid set while it was on stays
// as it is when it goes off; only the pickers stop offering more.
object GridLimits {
    const val DESKTOP = 12
    const val DESKTOP_BIG = 24
    const val DOCK = 7
    const val DOCK_BIG = 12
    const val DRAWER_COLUMNS = 8
    const val DRAWER_COLUMNS_BIG = 12
    const val DRAWER_ROWS = 12
    const val DRAWER_ROWS_BIG = 20
    const val FOLDER_COLUMNS = 6
    const val FOLDER_COLUMNS_BIG = 10

    fun desktop(prefs: LauncherPrefs) = if (prefs.labs.labsBigGrid) DESKTOP_BIG else DESKTOP
    fun dock(wide: Boolean) = if (wide) DOCK_BIG else DOCK
    fun folderColumns(wide: Boolean) = if (wide) FOLDER_COLUMNS_BIG else FOLDER_COLUMNS
    fun drawerColumns(prefs: LauncherPrefs, wide: Boolean) =
        if (wide || prefs.labs.labsBigGrid) DRAWER_COLUMNS_BIG else DRAWER_COLUMNS
    fun drawerRows(prefs: LauncherPrefs) = if (prefs.labs.labsBigGrid) DRAWER_ROWS_BIG else DRAWER_ROWS
}
