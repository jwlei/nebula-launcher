package com.supernova.launcher.data.imports

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.ScreenGrid
import com.supernova.launcher.modes.ScreenKind
import com.supernova.launcher.modes.ScreenSettings
import org.junit.Assert.assertEquals
import org.junit.Test

// Another launcher's layout is sized for the screen it lands on.
class ScreenImportTest {

    private val main = ScreenSettings.edited(LauncherPrefs(gridCols = 5, gridRows = 6, dockCount = 5)) {
        copy(wide = true).withGrid(ScreenKind.WIDE, ScreenGrid(cols = 8, rows = 6, dock = 7))
    }

    @Test
    fun `on the wide screen it converts over that screen's grid`() {
        val base = ScreenImport.base(main, ScreenKind.WIDE.key)
        assertEquals(8, base.gridCols)
        assertEquals(7, base.dockCount)
    }

    @Test
    fun `the grid it needs is the wide screen's, the main one's kept`() {
        val converted = ScreenImport.base(main, ScreenKind.WIDE.key).copy(gridCols = 9, gridRows = 7, dockCount = 6)
        val sized = ScreenImport.sized(converted, main, ScreenKind.WIDE.key)
        assertEquals(5, sized.gridCols)
        assertEquals(6, sized.gridRows)
        assertEquals(5, sized.dockCount)
        assertEquals(ScreenGrid(9, 7, 6), ScreenSettings.of(sized).gridOf(ScreenKind.WIDE))
    }

    @Test
    fun `on the main screen the converted grid is the main one`() {
        val converted = main.copy(gridCols = 9)
        assertEquals(converted, ScreenImport.sized(converted, main, ScreenKind.MAIN.key))
    }
}
