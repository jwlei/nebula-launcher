package com.supernova.launcher.data

import com.supernova.launcher.data.WorkspaceGeometry.CellRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

// The sizes at a tap beside an icon's resize frame: original, 2x and 4x.
class IconSizePresetsTest {

    private val grid = LargeIcons.Grid(COLS, ROWS)

    private fun app(id: String, x: Int, y: Int) = LauncherItem(
        id = id, itemType = ItemType.APP, label = id, cellX = x, cellY = y,
        workspaceX = (x + 0.5f) / COLS, workspaceY = (y + 0.5f) / ROWS
    )

    private fun model(vararg items: LauncherItem) =
        LauncherModel(version = CURRENT_MODEL_VERSION, items = items.toList())

    private fun sized(item: LauncherItem, side: Int, vararg others: LauncherItem): LauncherItem {
        val all = model(item, *others)
        val rect = IconSizePresets.rect(all, item, side, grid)!!
        return LargeIcons.withCells(all, item.id, rect, grid)!!.items.first { it.id == item.id }
    }

    @Before
    fun strictPlacement() {
        WorkspaceGeometry.allowWidgetOverlap = false
        WorkspaceGeometry.allowPlacementOverlap = false
    }

    @Test
    fun `a square grows from the icon's own cell`() {
        val icon = app("a", 1, 1)
        assertEquals(CellRect(1f, 1f, 3f, 3f), IconSizePresets.rect(model(icon), icon, 2, grid))
    }

    @Test
    fun `by the grid's edge it moves back inside`() {
        val icon = app("a", COLS - 1, ROWS - 1)
        assertEquals(
            CellRect(COLS - 4f, ROWS - 4f, COLS.toFloat(), ROWS.toFloat()),
            IconSizePresets.rect(model(icon), icon, 4, grid)
        )
    }

    @Test
    fun `a grid smaller than the square has no such size`() {
        val icon = app("a", 0, 0)
        assertNull(IconSizePresets.rect(model(icon), icon, 4, LargeIcons.Grid(3, ROWS)))
    }

    @Test
    fun `its neighbours move aside for it`() {
        val icon = app("a", 0, 0)
        assertEquals(2, IconSizePresets.sideOf(sized(icon, 2, app("b", 1, 0), app("c", 0, 1))))
    }

    @Test
    fun `original puts a resized icon back on one cell`() {
        val large = sized(app("a", 1, 1), 4)
        assertEquals(4, IconSizePresets.sideOf(large))
        val small = sized(large, IconSizePresets.ORIGINAL)
        assertEquals(IconSizePresets.ORIGINAL, IconSizePresets.sideOf(small))
        assertEquals(1 to 1, small.cellX to small.cellY)
    }

    @Test
    fun `a size between the squares is none of them`() {
        val icon = app("a", 0, 0)
        val wide = LargeIcons.withCells(model(icon), "a", CellRect(0f, 0f, 3f, 1f), grid)!!.items.first()
        assertNull(IconSizePresets.sideOf(wide))
    }

    private companion object {
        const val COLS = 5
        const val ROWS = 6
    }
}
