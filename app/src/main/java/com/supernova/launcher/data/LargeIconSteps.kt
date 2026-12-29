package com.supernova.launcher.data

import kotlin.math.roundToInt

// Nebula: an icon or a folder sized in parts of a cell, on Grid precision's
// steps (WidgetUnits, #19): how one is stored, and the cells it may take.
// Never less than one: under that its label has no room and it is hard to hit.
object LargeIconSteps {

    // The first whole cell an item on the desktop holds, however it is stored.
    // One counted in steps needs no grid for that.
    fun firstCell(item: LauncherItem): Pair<Int, Int> =
        if (WidgetUnits.fine(item)) {
            LargeIcons.cellOf(WorkspaceGeometry.itemRect(item, 1, 1))
        } else {
            item.cellX to item.cellY
        }

    // The icon stored on `rect`, in cells. Whole cells wide and tall, on whole
    // or half ones, it is as it always was: spans, and its middle as a part of
    // the page. Anything finer is counted in steps, as a widget is.
    fun onto(item: LauncherItem, rect: WorkspaceGeometry.CellRect, grid: LargeIcons.Grid): LauncherItem {
        val wide = rect.right - rect.left
        val tall = rect.bottom - rect.top
        val plain = WidgetUnits.onStep(wide, 1) && WidgetUnits.onStep(tall, 1) &&
            WidgetUnits.onStep(rect.left, 2) && WidgetUnits.onStep(rect.top, 2)
        if (!plain) return WorkspaceGeometry.widgetOn(item.copy(workspaceX = null, workspaceY = null), rect)
        val (cellX, cellY) = LargeIcons.cellOf(rect)
        return WidgetUnits.withSteps(item, WidgetUnits.WHOLES).copy(
            cellX = cellX, cellY = cellY,
            spanX = wide.roundToInt().coerceAtLeast(1), spanY = tall.roundToInt().coerceAtLeast(1),
            workspaceX = (rect.left + rect.right) / 2f / grid.cols,
            workspaceY = (rect.top + rect.bottom) / 2f / grid.rows
        )
    }

    // A large icon let go with its middle at (`x`, `y`), as parts of the page.
    internal fun droppedAt(item: LauncherItem, x: Float, y: Float, grid: LargeIcons.Grid): LauncherItem {
        val (halfWide, halfTall) = item.cellsWide / 2f to item.cellsTall / 2f
        val (midX, midY) = x * grid.cols to y * grid.rows
        val rect = WorkspaceGeometry.CellRect(midX - halfWide, midY - halfTall, midX + halfWide, midY + halfTall)
        return onto(item, rect, grid)
    }

    // The cells a resize to `rect` gives an icon: null under one cell.
    fun resizedTo(rect: WorkspaceGeometry.CellRect, grid: LargeIcons.Grid): WorkspaceGeometry.CellRect? = when {
        rect.right - rect.left < LEAST || rect.bottom - rect.top < LEAST -> null
        oneCell(rect) -> ordinaryCell(rect, grid)
        else -> rect
    }

    private fun oneCell(rect: WorkspaceGeometry.CellRect): Boolean =
        WidgetUnits.onStep(rect.right - rect.left, 1) && WidgetUnits.onStep(rect.bottom - rect.top, 1) &&
            (rect.right - rect.left).roundToInt() == 1 && (rect.bottom - rect.top).roundToInt() == 1

    // Of one cell again it is an ordinary icon, which stands on whole cells,
    // or with Icons between cells on half ones too (WorkspaceGeometry.fitted):
    // from anywhere else it goes to the nearest whole one.
    private fun ordinaryCell(rect: WorkspaceGeometry.CellRect, grid: LargeIcons.Grid): WorkspaceGeometry.CellRect {
        val steps = if (WorkspaceGeometry.allowSubgrid) 2 else 1
        fun start(at: Float, count: Int): Float =
            if (WidgetUnits.onStep(at, steps)) at else at.roundToInt().coerceIn(0, count - 1).toFloat()
        val left = start(rect.left, grid.cols)
        val top = start(rect.top, grid.rows)
        return WorkspaceGeometry.CellRect(left, top, left + 1f, top + 1f)
    }

    // One cell, less what rounding takes.
    private const val LEAST = 0.99f
}
