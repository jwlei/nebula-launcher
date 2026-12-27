package com.supernova.launcher.ui

import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Nebula: whose outline is the cells it takes and whose its icon's shape (#19).
class ItemRingTest {

    private fun icon(spanX: Int, spanY: Int, tile: Boolean = false, type: ItemType = ItemType.APP) = LauncherItem(
        id = "a", itemType = type, container = ContainerType.WORKSPACE, label = "Mail",
        spanX = spanX, spanY = spanY, tileBackground = tile
    )

    @Test
    fun anIconResizedToOtherThanASquareLeavesItsCells() {
        assertTrue(ItemRing.leavesCells(icon(1, 2)))
        assertTrue(ItemRing.leavesCells(icon(4, 1)))
        assertTrue(ItemRing.leavesCells(icon(3, 2, type = ItemType.FOLDER)))
    }

    @Test
    fun oneOnATileBackgroundLeavesItsCellsWhateverItsShape() {
        assertTrue(ItemRing.leavesCells(icon(2, 2, tile = true)))
    }

    // Its icon fills a square, so the icon's own shape is the place it leaves.
    @Test
    fun aSquareOneAndAnIconOfOneCellLeaveTheirIconsShape() {
        assertFalse(ItemRing.leavesCells(icon(2, 2)))
        assertFalse(ItemRing.leavesCells(icon(1, 1)))
        // A setting left from when it was larger draws nothing on one cell.
        assertFalse(ItemRing.leavesCells(icon(1, 1, tile = true)))
        assertFalse(ItemRing.leavesCells(null))
    }
}
