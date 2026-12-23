package com.supernova.launcher.data

import com.supernova.launcher.ui.DockPages
import kotlin.math.roundToInt

// Where a home screen icon or widget goes when it is moved without a drag: a
// screen reader's or a switch's actions on it (ui/ItemMoveActions). A move
// lands on a free spot or doesn't happen, so none of them can merge two icons
// into a folder or push another aside the way a drop can. The exception is a
// move along the dock: there an icon trades places with the one in the next
// slot, as a drop on it does, or a full dock could never be put in order.
object AccessibleMoves {

    enum class Move { LEFT, RIGHT, UP, DOWN, PREVIOUS_PAGE, NEXT_PAGE, TO_DOCK, EARLIER, LATER, TO_HOME }

    sealed interface Target {
        data class Cell(val page: Int, val cellX: Int, val cellY: Int) : Target
        // A widget's, in cells: its size need not be whole ones.
        data class Area(val page: Int, val rect: WorkspaceGeometry.CellRect) : Target
        data class Dock(val rank: Int) : Target
    }

    // The grid in use and the dock's slots, all pages and rows of it.
    data class Grid(
        val cols: Int,
        val rows: Int,
        val dockSlots: Int,
        val dockRows: Int = 1,
        val dockPages: Int = 1
    ) {
        // The dock slot `by` places on from a rank, in the order the dock is
        // read: its pages from left to right (DockPages), and on each the
        // top row first, though row 0 of the ranks is the bottom one
        // (DockRows). Null past either end.
        fun dockSlotBeside(rank: Int, by: Int): Target.Dock? {
            if (rank !in 0 until dockSlots) return null
            val perPage = dockSlots / dockPages
            val columns = perPage / dockRows
            // From rank order to reading order within a page, and back.
            fun flipped(slot: Int) = (dockRows - 1 - slot / columns) * columns + slot % columns
            val place = DockPages.position(rank / perPage, dockPages) * perPage + flipped(rank % perPage) + by
            return place.takeIf { it in 0 until dockSlots }?.let {
                Target.Dock(DockPages.pageAt(it / perPage, dockPages) * perPage + flipped(it % perPage))
            }
        }
    }

    // The moves worth offering for an item, by where it sits: the ones that
    // run off the grid's edge or past the last page are left out. Whether
    // the spot is free is only known when one is asked for (target).
    fun offered(model: LauncherModel, item: LauncherItem, grid: Grid): List<Move> {
        val cell = cellOf(model, item, grid)
        return when {
            // A widget's steps by a cell go with its resizes
            // (ItemMoveActions.widgetChanges). A stack keeps to those.
            item.itemType == ItemType.WIDGET ->
                if (WidgetStacks.isStack(item)) emptyList() else pageMoves(model, item)
            item.container == ContainerType.DOCK -> listOfNotNull(
                Move.EARLIER.takeIf { grid.dockSlotBeside(item.rank, -1) != null },
                Move.LATER.takeIf { grid.dockSlotBeside(item.rank, 1) != null },
                Move.TO_HOME
            )
            item.container == ContainerType.WORKSPACE && cell != null -> listOfNotNull(
                Move.LEFT.takeIf { cell.first > 0 },
                Move.RIGHT.takeIf { cell.first < grid.cols - spanOf(item).first },
                Move.UP.takeIf { cell.second > 0 },
                Move.DOWN.takeIf { cell.second < grid.rows - spanOf(item).second }
            ) + pageMoves(model, item) + listOfNotNull(Move.TO_DOCK.takeIf { grid.dockSlots > 0 })
            else -> emptyList()
        }
    }

    private fun pageMoves(model: LauncherModel, item: LauncherItem): List<Move> = listOfNotNull(
        Move.PREVIOUS_PAGE.takeIf { item.page > 0 },
        Move.NEXT_PAGE.takeIf { item.page < pages(model) - 1 }
    ).takeIf { item.container == ContainerType.WORKSPACE }.orEmpty()

    // Where the move puts the item, or null when there is no free spot for
    // it. `homePage` is the page a dock icon moves out to.
    fun target(model: LauncherModel, item: LauncherItem, move: Move, grid: Grid, homePage: Int): Target? =
        when (move) {
            Move.LEFT -> step(model, item, -1, 0, grid)
            Move.RIGHT -> step(model, item, 1, 0, grid)
            Move.UP -> step(model, item, 0, -1, grid)
            Move.DOWN -> step(model, item, 0, 1, grid)
            Move.PREVIOUS_PAGE -> onPage(model, item, item.page - 1, grid)
            Move.NEXT_PAGE -> onPage(model, item, item.page + 1, grid)
            Move.EARLIER -> grid.dockSlotBeside(item.rank, -1)
            Move.LATER -> grid.dockSlotBeside(item.rank, 1)
            Move.TO_HOME -> firstFree(model, item, homePage, grid, 1 to 1)
            Move.TO_DOCK -> {
                val taken = model.items.filter { it.container == ContainerType.DOCK }.map { it.rank }.toSet()
                (0 until grid.dockSlots).firstOrNull { it !in taken }?.let(Target::Dock)
            }
        }

    // A page exists once an item sits on it, whatever the stored count says.
    private fun pages(model: LauncherModel): Int = maxOf(
        model.pageCount,
        model.items.filter { it.container == ContainerType.WORKSPACE }.maxOfOrNull { it.page + 1 } ?: 1
    )

    // The cells a side an icon takes on the desktop: a large one keeps its
    // 2x2 when it moves there.
    private fun spanOf(item: LauncherItem): Pair<Int, Int> =
        if (item.isLargeIcon) item.spanX to item.spanY else 1 to 1

    // The cell a desktop icon is shown in: its own on the grid in use, or
    // the one its free (subgrid) position is nearest to.
    private fun cellOf(model: LauncherModel, item: LauncherItem, grid: Grid): Pair<Int, Int>? {
        if (item.container != ContainerType.WORKSPACE) return null
        val shown = WorkspaceGeometry.fitted(model, grid.cols, grid.rows).items.firstOrNull { it.id == item.id }
        return shown?.let { WorkspaceGeometry.itemRect(it, grid.cols, grid.rows) }?.let { rect ->
            rect.left.roundToInt().coerceIn(0, grid.cols - 1) to rect.top.roundToInt().coerceIn(0, grid.rows - 1)
        }
    }

    private fun step(model: LauncherModel, item: LauncherItem, dx: Int, dy: Int, grid: Grid): Target? {
        val (cellX, cellY) = cellOf(model, item, grid) ?: return null
        val (spanX, spanY) = spanOf(item)
        val area = WorkspaceGeometry.cellRect(cellX + dx, cellY + dy, spanX, spanY)
        val free = WorkspaceGeometry.isAreaFree(
            model, item.page, area, grid.cols, grid.rows, excludeIds = setOf(item.id)
        )
        return if (free) Target.Cell(item.page, cellX + dx, cellY + dy) else null
    }

    // The first free place for the item on a page: a widget keeps its size,
    // from the first whole cell with room for it.
    private fun onPage(model: LauncherModel, item: LauncherItem, page: Int, grid: Grid): Target? {
        if (item.itemType != ItemType.WIDGET) return firstFree(model, item, page, grid, spanOf(item))
        val shown = WorkspaceGeometry.fitted(model, grid.cols, grid.rows).items.firstOrNull { it.id == item.id } ?: item
        val rect = WorkspaceGeometry.itemRect(shown, grid.cols, grid.rows)
        return firstFree(model, item, page, grid, WorkspaceGeometry.wholeSpans(rect))?.let { (_, cellX, cellY) ->
            val right = cellX + rect.right - rect.left
            val bottom = cellY + rect.bottom - rect.top
            Target.Area(page, WorkspaceGeometry.CellRect(cellX.toFloat(), cellY.toFloat(), right, bottom))
        }
    }

    private fun firstFree(
        model: LauncherModel,
        item: LauncherItem,
        page: Int,
        grid: Grid,
        span: Pair<Int, Int>
    ): Target.Cell? {
        if (page !in 0 until pages(model)) return null
        val (spanX, spanY) = span
        return WorkspaceGeometry.findFreeCell(model, page, spanX, spanY, grid.cols, grid.rows, setOf(item.id))
            ?.let { (cellX, cellY) -> Target.Cell(page, cellX, cellY) }
    }
}
