package com.supernova.launcher.data

// Nebula: the sizes Resize offers a home screen icon or folder at a tap
// (IconSizeCard): its original one cell, and squares of two and of four cells
// a side. Pure, for tests.
object IconSizePresets {

    // Cells along a side: original, 2x and 4x.
    const val ORIGINAL = 1
    private const val DOUBLE = 2
    private const val FOURFOLD = 4
    val SIDES = listOf(ORIGINAL, DOUBLE, FOURFOLD)

    // The side `item` has now, when it is one of these squares.
    fun sideOf(item: LauncherItem): Int? =
        SIDES.firstOrNull { item.cellsWide == it.toFloat() && item.cellsTall == it.toFloat() }

    // The cells `item` takes as a square of `side`: from its first cell, moved
    // left and up where it would pass the grid's edge. Null when the grid is
    // smaller than the square, or what is in the way has nowhere to go.
    fun rect(model: LauncherModel, item: LauncherItem, side: Int, grid: LargeIcons.Grid): WorkspaceGeometry.CellRect? {
        if (side > grid.cols || side > grid.rows) return null
        val own = WorkspaceGeometry.itemRect(item, grid.cols, grid.rows)
        val (cellX, cellY) = LargeIcons.cellOf(own)
        val left = cellX.coerceIn(0, grid.cols - side).toFloat()
        val top = cellY.coerceIn(0, grid.rows - side).toFloat()
        val rect = WorkspaceGeometry.CellRect(left, top, left + side, top + side)
        return rect.takeIf { LargeIcons.moves(model, item, it, grid) != null }
    }
}
