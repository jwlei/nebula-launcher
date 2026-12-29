package com.jwlei.nebula.data.imports

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.data.withHome
import com.jwlei.nebula.modes.ScreenGrid
import com.jwlei.nebula.modes.ScreenKind
import com.jwlei.nebula.modes.ScreenSettings
import org.junit.Assert.assertEquals
import org.junit.Test

// Another launcher's layout is sized for the screen it lands on.
class ScreenImportTest {

    private val main = ScreenSettings.edited(
        LauncherPrefs(home = HomePrefs(gridCols = 5, gridRows = 6), dock = DockPrefs(dockCount = 5))
    ) {
        copy(wide = true).withGrid(ScreenKind.WIDE, ScreenGrid(cols = 8, rows = 6, dock = 7))
    }

    @Test
    fun `on the wide screen it converts over that screen's grid`() {
        val base = ScreenImport.base(main, ScreenKind.WIDE.key)
        assertEquals(8, base.home.gridCols)
        assertEquals(7, base.dock.dockCount)
    }

    @Test
    fun `the grid it needs is the wide screen's, the main one's kept`() {
        val converted = ScreenImport.base(main, ScreenKind.WIDE.key)
            .withHome { copy(gridCols = 9, gridRows = 7) }
            .withDock { copy(dockCount = 6) }
        val sized = ScreenImport.sized(converted, main, ScreenKind.WIDE.key)
        assertEquals(5, sized.home.gridCols)
        assertEquals(6, sized.home.gridRows)
        assertEquals(5, sized.dock.dockCount)
        assertEquals(ScreenGrid(9, 7, 6), ScreenSettings.of(sized).gridOf(ScreenKind.WIDE))
    }

    @Test
    fun `on the main screen the converted grid is the main one`() {
        val converted = main.withHome { copy(gridCols = 9) }
        assertEquals(converted, ScreenImport.sized(converted, main, ScreenKind.MAIN.key))
    }
}
