package com.supernova.launcher.data.imports

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.ScreenGrid
import com.supernova.launcher.modes.ScreenKind
import com.supernova.launcher.modes.ScreenLayouts
import com.supernova.launcher.modes.ScreenSettings

// Nebula: another launcher's home screen lands on the screen that shows (a
// foldable's inner one, say), so it is sized for that screen's grid: it is
// converted over that screen's settings, and the grid and dock it needs are
// written as that screen's own, leaving the main screen's as they were.
object ScreenImport {

    // The settings to convert over: the shown screen's grid and dock.
    fun base(prefs: LauncherPrefs, screen: String): LauncherPrefs = ScreenLayouts.onScreen(prefs, screen)

    // The converted settings with their grid and dock moved to that screen.
    fun sized(converted: LauncherPrefs, main: LauncherPrefs, screen: String): LauncherPrefs {
        if (screen.isEmpty()) return converted
        val grid = ScreenGrid(converted.gridCols, converted.gridRows, converted.dockCount)
        val kept = converted.copy(gridCols = main.gridCols, gridRows = main.gridRows, dockCount = main.dockCount)
        return ScreenSettings.edited(kept) { withGrid(ScreenKind.of(screen), grid) }
    }
}
