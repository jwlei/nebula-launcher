package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.modes.ScreenGrid
import com.jwlei.nebula.modes.ScreenKind
import com.jwlei.nebula.modes.ScreenLayouts
import com.jwlei.nebula.modes.ScreenSettings

// Nebula: another launcher's home screen lands on the screen that shows (a
// foldable's inner one, say): converted over that screen's settings, the grid
// and dock it needs written as its own, the main screen's left alone.
object ScreenImport {

    // The settings to convert over: the shown screen's grid and dock.
    fun base(prefs: LauncherPrefs, screen: String): LauncherPrefs = ScreenLayouts.onScreen(prefs, screen)

    // The converted settings with their grid and dock moved to that screen.
    fun sized(converted: LauncherPrefs, main: LauncherPrefs, screen: String): LauncherPrefs {
        if (screen.isEmpty()) return converted
        val grid = ScreenGrid(converted.home.gridCols, converted.home.gridRows, converted.dock.dockCount)
        val kept = converted
            .withHome { copy(gridCols = main.home.gridCols, gridRows = main.home.gridRows) }
            .withDock { copy(dockCount = main.dock.dockCount) }
        return ScreenSettings.edited(kept) { withGrid(ScreenKind.of(screen), grid) }
    }
}
