package com.supernova.launcher.data

import com.supernova.launcher.data.WorkspaceGeometry.CellRect

// Nebula: what letting go of a dragged item at one place on a page does. The
// hover's frame (ui/DragGridOverlay) and the drop itself (ui/WorkspaceDrops)
// both go by this one answer, so what is shown is what happens.
sealed interface DropOutcome {

    // It lands where it is aimed; `moves` are the neighbours pushed aside.
    data class Place(
        val rect: CellRect,
        val moves: List<WorkspaceGeometry.ReorderMove> = emptyList()
    ) : DropOutcome

    // The neighbours can't be pushed, but the page has room: it lands on the
    // nearest free cells instead.
    data class Elsewhere(val rect: CellRect) : DropOutcome

    // It makes a folder with this item, or goes into it.
    data class Join(val itemId: String, val rect: CellRect) : DropOutcome

    // No room on the page.
    data class Refused(val rect: CellRect) : DropOutcome

    // Nothing changes and nothing is said: a folder's app over its own folder.
    data object GoesBack : DropOutcome

    companion object {
        // `grid`: columns to rows.
        fun of(model: LauncherModel, aim: DropAim, grid: Pair<Int, Int>): DropOutcome =
            if (aim.joins == null) landing(model, aim, grid) else joining(model, aim.movingId, aim.joins, grid)

        private fun joining(
            model: LauncherModel,
            movingId: String?,
            targetId: String,
            grid: Pair<Int, Int>
        ): DropOutcome {
            val target = WorkspaceGeometry.fitted(model, grid.first, grid.second).items
                .firstOrNull { it.id == targetId }
            val leaving = model.items.firstOrNull { it.id == movingId }?.folderId
            return if (target == null || targetId == leaving) {
                GoesBack
            } else {
                Join(targetId, WorkspaceGeometry.itemRect(target, grid.first, grid.second))
            }
        }

        private fun landing(model: LauncherModel, aim: DropAim, grid: Pair<Int, Int>): DropOutcome {
            val (cols, rows) = grid
            val target = aim.target
            val exclude = setOfNotNull(aim.movingId)
            // A widget let go where it hangs over the edge makes room on its
            // part on the grid (FinePlacement).
            val area = if (aim.movingId == null) target else FinePlacement.onGrid(target, cols, rows)
            val moves = WorkspaceGeometry.solveReorder(model, aim.page, area, cols, rows, exclude)
            if (moves != null) return Place(target, moves)
            val free = if (aim.onlyThere) null else nearestFree(model, aim, grid, exclude)
            return free?.let(::Elsewhere) ?: Refused(target)
        }

        private fun nearestFree(
            model: LauncherModel,
            aim: DropAim,
            grid: Pair<Int, Int>,
            exclude: Set<String>
        ): CellRect? {
            val target = aim.target
            val (spanX, spanY) = WorkspaceGeometry.wholeSpans(target)
            return WorkspaceGeometry.nearestFreeCell(
                model, aim.page, (target.left + target.right) / 2f, (target.top + target.bottom) / 2f,
                spanX, spanY, grid.first, grid.second, exclude
            )?.let { (x, y) -> WorkspaceGeometry.cellRect(x, y, spanX, spanY) }
        }
    }
}

// Where a drag is aimed. target: the cells it would take; movingId: the item
// when it is already on the home screen; joins: the item whose middle it is
// over and can go into a folder with; onlyThere: it lands there or not at all
// (a new widget or shortcut, refused before it is made).
data class DropAim(
    val page: Int,
    val target: CellRect,
    val movingId: String? = null,
    val joins: String? = null,
    val onlyThere: Boolean = false
)
