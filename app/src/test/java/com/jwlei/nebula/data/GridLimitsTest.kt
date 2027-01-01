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
        assertEquals(GridLimits.DOCK_BIG, GridLimits.dock(wide = true))
        assertEquals(GridLimits.FOLDER_COLUMNS_BIG, GridLimits.folderColumns(wide = true))
        assertEquals(GridLimits.DRAWER_COLUMNS_BIG, GridLimits.drawerColumns(plain, wide = true))
    }

    @Test
    fun `a phone offers what it did, and more with Big grid size options`() {
        assertEquals(GridLimits.DOCK, GridLimits.dock(wide = false))
        assertEquals(GridLimits.FOLDER_COLUMNS, GridLimits.folderColumns(wide = false))
        assertEquals(GridLimits.DRAWER_COLUMNS, GridLimits.drawerColumns(plain, wide = false))
        assertEquals(GridLimits.DRAWER_COLUMNS_BIG, GridLimits.drawerColumns(bigGrid, wide = false))
    }

    @Test
    fun `a tablet starts below the most its dock can have`() {
        assertTrue(DeviceProfile.EXPANDED.dockCount < GridLimits.dock(wide = true))
    }
}
