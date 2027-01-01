package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// A wide screen is a tablet or an unfolded foldable (DeviceProfile.isWide).
class GridLimitsTest {

    private val plain = LauncherPrefs()
    private val bigGrid = plain.withLabs { copy(labsBigGrid = true) }

    @Test
    fun `a wide screen offers more columns without Labs`() {
        assertEquals(16, GridLimits.desktop(plain, wide = true))
        assertEquals(16, GridLimits.dock(wide = true))
        assertEquals(GridLimits.FOLDER_COLUMNS_BIG, GridLimits.folderColumns(wide = true))
        assertEquals(16, GridLimits.drawerColumns(plain, wide = true))
        assertEquals(16, GridLimits.drawerRows(plain, wide = true))
    }

    @Test
    fun `a phone offers what it did, and more with Big grid size options`() {
        assertEquals(12, GridLimits.desktop(plain, wide = false))
        assertEquals(8, GridLimits.dock(wide = false))
        assertEquals(12, GridLimits.dockBig(wide = false))
        assertEquals(GridLimits.FOLDER_COLUMNS, GridLimits.folderColumns(wide = false))
        assertEquals(8, GridLimits.drawerColumns(plain, wide = false))
        assertEquals(12, GridLimits.drawerRows(plain, wide = false))
        assertEquals(12, GridLimits.drawerColumns(bigGrid, wide = false))
    }

    @Test
    fun `Big grid size options never offers a wide screen less`() {
        assertTrue(GridLimits.desktop(bigGrid, wide = true) >= GridLimits.desktop(plain, wide = true))
        assertTrue(GridLimits.dockBig(wide = true) >= GridLimits.dock(wide = true))
        assertTrue(GridLimits.drawerColumns(bigGrid, wide = true) >= GridLimits.drawerColumns(plain, wide = true))
        assertTrue(GridLimits.drawerRows(bigGrid, wide = true) >= GridLimits.drawerRows(plain, wide = true))
    }

    @Test
    fun `a tablet starts below the most its dock can have`() {
        assertTrue(DeviceProfile.EXPANDED.dockCount < GridLimits.dock(wide = true))
    }
}
