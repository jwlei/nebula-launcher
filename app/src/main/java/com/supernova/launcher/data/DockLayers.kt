package com.supernova.launcher.data

// Nebula: the home screen's dock where items lie over each other: a Blur
// panel behind a widget, an icon on one. As on a page, it is the list's
// order: a later item is drawn over an earlier one and takes the touch
// (WorkspaceGeometry.stacking). Pure for tests.
object DockLayers {

    // The icon, folder or shortcut in each slot, by rank: the top one where
    // two share it. Every other item is drawn on a layer of its own
    // (ui/DockGridLayout).
    fun inSlots(blocks: List<DockSpans.Block>): Map<Int, DockSpans.Block> =
        blocks.filter { !it.isWidget }.associateBy { it.rank }

    // The cells under widgets.
    fun covered(blocks: List<DockSpans.Block>, grid: DockSpans.Grid): Set<Int> =
        blocks.filter { it.isWidget }.flatMapTo(HashSet()) { it.cells(grid) }

    // The item on top at a cell, `movingId` left out.
    fun topAt(model: LauncherModel, rank: Int, movingId: String?, grid: DockSpans.Grid): LauncherItem? =
        DockSpans.shown(model.items.filter { it.id != movingId }, grid).lastOrNull { rank in it.cells(grid) }?.item

    // The items that share a cell with this one.
    fun sharing(model: LauncherModel, itemId: String, grid: DockSpans.Grid): Set<String> {
        val cells = DockSpans.cellsOf(model, itemId, grid).toSet()
        return DockSpans.shown(model.items, grid)
            .filter { block -> block.item.id != itemId && block.cells(grid).any { it in cells } }
            .mapTo(HashSet()) { it.item.id }
    }

    // What Bring to front and Send to back would change, as on a page.
    fun stacking(model: LauncherModel, itemId: String, grid: DockSpans.Grid): WorkspaceGeometry.Stacking {
        val sharing = sharing(model, itemId, grid)
        val at = model.items.indexOfFirst { it.id == itemId }
        val places = model.items.indices.filter { model.items[it].id in sharing }
        return WorkspaceGeometry.Stacking(below = places.any { it < at }, above = places.any { it > at })
    }

    // The item over all it shares a cell with; the same model when it is.
    fun onTop(model: LauncherModel, itemId: String, grid: DockSpans.Grid): LauncherModel =
        if (stacking(model, itemId, grid).above) {
            model.copy(items = WorkspaceGeometry.restacked(model.items, itemId, toFront = true))
        } else {
            model
        }

    // An icon, folder or shortcut put over whatever is in the slot, which
    // stays (Over anything), where LauncherRepository.movedToDock trades.
    fun laidOver(model: LauncherModel, itemId: String, rank: Int): LauncherModel {
        val moving = model.items.firstOrNull { it.id == itemId && it.itemType != ItemType.WIDGET } ?: return model
        val laid = moving.copy(
            container = ContainerType.DOCK, workspaceX = null, workspaceY = null, rank = rank, folderId = null
        )
        val next = model.copy(items = model.items.map { if (it.id == itemId) laid else it })
        val fromFolder = moving.container == ContainerType.FOLDER
        return if (fromFolder) LauncherRepository.withSparseFolderDissolved(next, moving.folderId) else next
    }

    // The slots an undo puts items back in: each taken by what keeps others
    // off it, with the choice as it is now (as resolvePlacement's on a page).
    class Slots(model: LauncherModel) {
        private val overlap = when {
            WorkspaceGeometry.allowPlacementOverlap -> DockSpans.Overlap.ANYTHING
            WorkspaceGeometry.allowWidgetOverlap -> DockSpans.Overlap.WIDGETS
            else -> DockSpans.Overlap.NONE
        }
        private val taken = model.items.filter { it.container == ContainerType.DOCK && overlap.keepsOff(it) }
            .mapTo(HashSet()) { it.rank }

        // Whether the item may go in its own slot, which it then takes.
        fun take(item: LauncherItem): Boolean {
            val free = item.isBlurPanel || item.rank !in taken
            if (free && overlap.keepsOff(item)) taken += item.rank
            return free
        }
    }

    // `after` a drop of `itemId`: it lands on top, over an icon it traded
    // places with too, which is over whatever is in its new slot.
    fun raised(before: LauncherModel, after: LauncherModel, itemId: String, grid: DockSpans.Grid): LauncherModel {
        val ranks = before.items.filter { it.container == ContainerType.DOCK }.associate { it.id to it.rank }
        val moved = after.items.filter {
            it.container == ContainerType.DOCK && it.id != itemId && it.rank != ranks[it.id]
        }.map { it.id }
        return (moved + itemId).fold(after) { now, id -> onTop(now, id, grid) }
    }
}
