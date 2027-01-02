package com.jwlei.nebula.data

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

// Collision model for the workspace, in cell units: widgets occupy their exact
// cell rectangle, free-positioned icons a square of their span (one cell, two
// for a large icon) centred on their float position. Two items collide when their slightly shrunken rectangles
// intersect - the shrink lets snapped neighbours share an edge exactly.
object WorkspaceGeometry {

    internal const val EPSILON = 0.08f
    // Nebula: the same for a widget in the way of a place found for an item: one
    // nudged a little into a row (FinePlacement) would show over its icon well
    // before EPSILON counts it.
    private const val SEEN = 0.02f
    // Allow only rounding noise from converting normalized centres back to cells.
    private const val ALIGN_TOLERANCE = 0.0001f

    // widgetOverlap pref, pushed from the ViewModel's prefs collector. When
    // set, space occupied by a widget counts as free, so items can be placed
    // on top of widgets; grid bounds still apply. findFreeCell passes it over.
    @Volatile
    var allowWidgetOverlap: Boolean = false

    // overlapWhenPlacing pref, pushed the same way. When set, explicit drops
    // may land on occupied cells (resolvePlacement keeps the requested spot
    // and solveReorder stops pushing neighbours); the free-cell searches that
    // auto-place new apps and pins stay strict.
    @Volatile
    var allowPlacementOverlap: Boolean = false

    data class CellRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

    fun cellRect(cellX: Int, cellY: Int, spanX: Int, spanY: Int) = CellRect(
        cellX.toFloat(),
        cellY.toFloat(),
        (cellX + spanX).toFloat(),
        (cellY + spanY).toFloat()
    )

    fun itemRect(item: LauncherItem, cols: Int, rows: Int): CellRect {
        return if (WidgetUnits.fine(item)) {
            val (x, y) = WidgetUnits.of(item).let { it.x.toFloat() to it.y.toFloat() }
            CellRect(item.cellX / x, item.cellY / y, (item.cellX + item.spanX) / x, (item.cellY + item.spanY) / y)
        } else if (item.itemType == ItemType.WIDGET || item.workspaceX == null || item.workspaceY == null) {
            cellRect(item.cellX, item.cellY, item.spanX, item.spanY)
        } else {
            val centerX = item.workspaceX * cols
            val centerY = item.workspaceY * rows
            val halfX = item.spanX / 2f
            val halfY = item.spanY / 2f
            CellRect(centerX - halfX, centerY - halfY, centerX + halfX, centerY + halfY)
        }
    }

    // --- Grid changes. Stored spots are kept as they are, so the old grid
    // brought back finds every item where it was; what no longer lines up
    // with the grid in use is fitted, for showing and for every placement
    // check alike: an item off the grid, or whose spot was set on another
    // grid, takes its old cell where that is inside and free, else the
    // nearest free one. Edits then save what is shown.

    // Published by LauncherPreferences so placement checks see the same grid.
    @Volatile
    var allowSubgrid: Boolean = false

    // Nebula: Grid precision (LauncherPrefs.widgets.widgetPrecision), published the
    // same way: a large icon stands on the half cells it gives, with subgrid
    // off too (halvesFor).
    @Volatile
    var gridPrecision: Int = WidgetUnits.SAME_AS_ICONS

    private class FitCache(
        val model: LauncherModel, val cols: Int, val rows: Int, val subgrid: Boolean, val precision: Int,
        val result: LauncherModel
    ) {
        fun matches(model: LauncherModel, cols: Int, rows: Int, subgrid: Boolean, precision: Int) =
            this.model === model && this.cols == cols && this.rows == rows && this.subgrid == subgrid &&
                this.precision == precision
    }

    @Volatile
    private var fitCache: FitCache? = null

    fun fitted(
        model: LauncherModel,
        cols: Int,
        rows: Int,
        subgrid: Boolean = allowSubgrid,
        precision: Int = gridPrecision
    ): LauncherModel {
        fitCache?.let { if (it.matches(model, cols, rows, subgrid, precision)) return it.result }
        val misfits = model.items.filter {
            it.container == ContainerType.WORKSPACE && !fits(it, cols, rows, halvesFor(it, subgrid, precision))
        }
        val result = if (misfits.isEmpty()) {
            model
        } else {
            val misfitIds = misfits.mapTo(HashSet()) { it.id }
            val placed = HashMap<String, LauncherItem>()
            misfits.groupBy { it.page }.forEach { (page, items) ->
                val taken = model.items
                    .filter { it.container == ContainerType.WORKSPACE && it.page == page && it.id !in misfitIds }
                    .mapTo(ArrayList()) { itemRect(it, cols, rows) }
                items.sortedWith(compareBy({ it.cellY }, { it.cellX })).forEach { item ->
                    val fit = refit(item, taken, cols, rows)
                    placed[item.id] = fit
                    taken += itemRect(fit, cols, rows)
                }
            }
            model.copy(items = model.items.map { placed[it.id] ?: it })
        }
        fitCache = FitCache(model, cols, rows, subgrid, precision, result)
        return result
    }

    private fun inBounds(r: CellRect, cols: Int, rows: Int): Boolean =
        r.left > -EPSILON && r.top > -EPSILON && r.right < cols + EPSILON && r.bottom < rows + EPSILON

    // Nebula: whether an icon may stand on a half cell, across and down: with
    // subgrid any may, and a large one with a Grid precision of its own. Whole
    // cells there are whole across only: down, the steps are those nearest in
    // length, which on tall cells are halves (WidgetUnits.steps).
    private fun halvesFor(item: LauncherItem, subgrid: Boolean, precision: Int): Pair<Boolean, Boolean> {
        val own = item.isLargeIcon && precision != WidgetUnits.SAME_AS_ICONS
        return (subgrid || own && precision > 1) to (subgrid || own)
    }

    // Nebula: a widget placed past the edge with Fine positioning fits
    // where it hangs (FinePlacement).
    private fun fits(item: LauncherItem, cols: Int, rows: Int, halves: Pair<Boolean, Boolean>): Boolean {
        val x = item.workspaceX
        val y = item.workspaceY
        val rect = itemRect(item, cols, rows)
        if (item.overhangs && item.itemType == ItemType.WIDGET) return FinePlacement.within(rect, cols, rows)
        return inBounds(rect, cols, rows) &&
            (item.itemType == ItemType.WIDGET || x == null || y == null ||
                onOwnGrid(x * cols, item.cellX, item.spanX, halves.first) &&
                onOwnGrid(y * rows, item.cellY, item.spanY, halves.second))
    }

    // A grid change can put a centred icon exactly between cells. Only
    // accept a half-cell offset from its stored cell (a large icon's is
    // LargeIcons.cellOf) where it may stand on one.
    private fun onOwnGrid(center: Float, cell: Int, span: Int, halves: Boolean): Boolean {
        val offset = kotlin.math.abs(center - span / 2f - cell)
        return offset < ALIGN_TOLERANCE || (halves && kotlin.math.abs(offset - 0.5f) < ALIGN_TOLERANCE)
    }

    private fun refit(item: LauncherItem, taken: List<CellRect>, cols: Int, rows: Int): LauncherItem {
        val rect = itemRect(item, cols, rows)
        // Counted in steps, a large icon is placed as a widget is (LargeIcons).
        val widget = item.itemType == ItemType.WIDGET || WidgetUnits.fine(item)
        // An icon keeps its span too, up to the new grid's size: a large icon
        // stays large.
        val spanX = ceil(rect.right - rect.left - EPSILON).toInt().coerceIn(1, cols)
        val spanY = ceil(rect.bottom - rect.top - EPSILON).toInt().coerceIn(1, rows)
        fun free(cell: Pair<Int, Int>): Boolean {
            val area = cellRect(cell.first, cell.second, spanX, spanY)
            return inBounds(area, cols, rows) && taken.none { overlaps(it, area) }
        }
        // Its old cell: a widget pulled inside where it hangs over the edge,
        // an icon only while that cell is still on the grid.
        val stayed = when {
            widget ->
                floor(rect.left + EPSILON).toInt().coerceIn(0, cols - spanX) to
                    floor(rect.top + EPSILON).toInt().coerceIn(0, rows - spanY)
            item.cellX in 0..(cols - spanX) && item.cellY in 0..(rows - spanY) -> item.cellX to item.cellY
            else -> null
        }
        val near = (rect.left + rect.right) / 2f to (rect.top + rect.bottom) / 2f
        val cell = stayed?.takeIf(::free) ?: nearest(near, spanX to spanY, cols, rows, ::free) ?: return item
        return placedOn(item, cellRect(cell.first, cell.second, spanX, spanY), cols, rows)
    }

    private fun placedOn(item: LauncherItem, area: CellRect, cols: Int, rows: Int): LauncherItem {
        val x = area.left.roundToInt()
        val y = area.top.roundToInt()
        val spanX = (area.right - area.left).roundToInt()
        val spanY = (area.bottom - area.top).roundToInt()
        return when {
            item.itemType == ItemType.WIDGET || WidgetUnits.fine(item) -> widgetOn(item, area)
            item.workspaceX == null || item.workspaceY == null ->
                item.copy(cellX = x, cellY = y, spanX = spanX, spanY = spanY)
            else -> {
                val (wx, wy) = cellCenteredPosition(x, y, cols, rows, spanX to spanY)
                item.copy(cellX = x, cellY = y, spanX = spanX, spanY = spanY, workspaceX = wx, workspaceY = wy)
            }
        }
    }

    private fun nearest(
        near: Pair<Float, Float>,
        span: Pair<Int, Int>,
        cols: Int,
        rows: Int,
        free: (Pair<Int, Int>) -> Boolean
    ): Pair<Int, Int>? {
        val (spanX, spanY) = span
        val cells = (0..(rows - spanY)).flatMap { y -> (0..(cols - spanX)).map { x -> x to y } }
        return cells.filter(free).minByOrNull { (x, y) ->
            val dx = x + spanX / 2f - near.first
            val dy = y + spanY / 2f - near.second
            dx * dx + dy * dy
        }
    }

    private fun overlaps(a: CellRect, b: CellRect, slack: Float = EPSILON): Boolean =
        a.left + slack < b.right - slack &&
            b.left + slack < a.right - slack &&
            a.top + slack < b.bottom - slack &&
            b.top + slack < a.bottom - slack

    // A Background panel lies under anything and anything over it: one being
    // moved (among excludeIds) fits wherever the page has room for it.
    // placing: also when overlap-when-placing is on.
    private fun overlapsFreely(model: LauncherModel, excludeIds: Set<String>, placing: Boolean): Boolean =
        (placing && allowPlacementOverlap) ||
            excludeIds.isNotEmpty() && model.items.any { it.id in excludeIds && it.isBlurPanel }

    // Nebula: whether an item keeps others off the cells it takes on `page`:
    // not a Background panel, nor a widget while Widget overlap is on.
    fun takesCells(item: LauncherItem, page: Int): Boolean =
        item.container == ContainerType.WORKSPACE && item.page == page &&
            !(allowWidgetOverlap && item.itemType == ItemType.WIDGET) && !item.isBlurPanel

    // The items on a page lying over an area.
    fun idsOverlapping(model: LauncherModel, page: Int, area: CellRect, cols: Int, rows: Int): Set<String> =
        fitted(model, cols, rows).items.filter { item ->
            item.container == ContainerType.WORKSPACE && item.page == page && overlaps(area, itemRect(item, cols, rows))
        }.mapTo(mutableSetOf()) { it.id }

    fun isAreaFree(
        model: LauncherModel,
        page: Int,
        area: CellRect,
        cols: Int,
        rows: Int,
        excludeIds: Set<String> = emptySet(),
        // Bounds-only check: occupied cells count as free. Placement paths
        // pass allowPlacementOverlap here so drops may land on other items.
        ignoreItems: Boolean = false
    ): Boolean {
        if (area.left < -EPSILON || area.top < -EPSILON ||
            area.right > cols + EPSILON || area.bottom > rows + EPSILON
        ) {
            return false
        }
        if (ignoreItems || overlapsFreely(model, excludeIds, placing = false)) return true
        return fitted(model, cols, rows).items.none { item ->
            takesCells(item, page) && item.id !in excludeIds && overlaps(area, itemRect(item, cols, rows))
        }
    }

    // First cell, row-major, where a spanX x spanY item fits. Nebula: clear of
    // the widgets too, whatever Let icons and widgets overlap says: that is for a place the
    // user picks, and here nobody did.
    fun findFreeCell(
        model: LauncherModel,
        page: Int,
        spanX: Int,
        spanY: Int,
        cols: Int,
        rows: Int,
        excludeIds: Set<String> = emptySet()
    ): Pair<Int, Int>? {
        val widgets = widgetAreas(model, page, cols, rows, excludeIds)
        for (row in 0..(rows - spanY)) {
            for (col in 0..(cols - spanX)) {
                val area = cellRect(col, row, spanX, spanY)
                val clear = widgets.none { overlaps(area, it, SEEN) }
                if (clear && isAreaFree(model, page, area, cols, rows, excludeIds)) {
                    return col to row
                }
            }
        }
        return null
    }

    // Nebula: what the widgets on a page cover, Background panels aside, which
    // are there to have icons on them.
    private fun widgetAreas(
        model: LauncherModel, page: Int, cols: Int, rows: Int, excludeIds: Set<String>
    ): List<CellRect> {
        if (overlapsFreely(model, excludeIds, placing = false)) return emptyList()
        return fitted(model, cols, rows).items.filter {
            it.itemType == ItemType.WIDGET && it.container == ContainerType.WORKSPACE && it.page == page &&
                !it.isBlurPanel && it.id !in excludeIds
        }.map { itemRect(it, cols, rows) }
    }

    // Free cell whose centre lies closest to a point (in cell units).
    fun nearestFreeCell(
        model: LauncherModel,
        page: Int,
        nearCellX: Float,
        nearCellY: Float,
        spanX: Int,
        spanY: Int,
        cols: Int,
        rows: Int,
        excludeIds: Set<String> = emptySet()
    ): Pair<Int, Int>? {
        var best: Pair<Int, Int>? = null
        var bestDistance = Float.MAX_VALUE
        for (row in 0..(rows - spanY)) {
            for (col in 0..(cols - spanX)) {
                if (!isAreaFree(model, page, cellRect(col, row, spanX, spanY), cols, rows, excludeIds)) continue
                val dx = (col + spanX / 2f) - nearCellX
                val dy = (row + spanY / 2f) - nearCellY
                val distance = dx * dx + dy * dy
                if (distance < bestDistance) {
                    bestDistance = distance
                    best = col to row
                }
            }
        }
        return best
    }

    // Stacking on a page is list order: a later item draws over an earlier
    // one and takes the touch where they overlap. Whether anything overlaps
    // `item` from below (earlier) and from above (later), which is what a
    // widget's Bring to front and Send to back would change.
    data class Stacking(val below: Boolean, val above: Boolean)

    fun stacking(model: LauncherModel, item: LauncherItem, cols: Int, rows: Int): Stacking {
        val shown = fitted(model, cols, rows)
        val rect = itemRect(shown.items.firstOrNull { it.id == item.id } ?: item, cols, rows)
        var below = false
        var above = false
        var passed = false
        for (other in shown.items) {
            if (other.id == item.id) {
                passed = true
                continue
            }
            if (other.container != ContainerType.WORKSPACE || other.page != item.page) continue
            if (!overlaps(rect, itemRect(other, cols, rows))) continue
            if (passed) above = true else below = true
        }
        return Stacking(below, above)
    }

    // The items with `itemId` moved to the top of the stack (the end of the
    // list) or the bottom (the start). The rest keep their order, and other
    // pages are untouched: each page reads only its own items.
    fun restacked(items: List<LauncherItem>, itemId: String, toFront: Boolean): List<LauncherItem> {
        val item = items.firstOrNull { it.id == itemId } ?: return items
        val rest = items.filterNot { it.id == itemId }
        return if (toFront) rest + item else listOf(item) + rest
    }

    data class ResizeRoom(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        // Nebula: whether an edge asked to move out by so many steps finds
        // less room, and not for the grid's edge: another item is there.
        fun stopsShort(asked: ResizeRoom, toEdge: ResizeRoom): Boolean =
            asked.left > left && toEdge.left > left || asked.top > top && toEdge.top > top ||
                asked.right > right && toEdge.right > right || asked.bottom > bottom && toEdge.bottom > bottom
    }

    // A widget on `rect` (in cells), per axis on the fewest steps per cell
    // that put both its edges on a step (WidgetUnits): whole cells where
    // every edge is on one. Halves either way are halves both ways, which
    // builds from before the steps read too (halfCells).
    fun widgetOn(item: LauncherItem, rect: CellRect): LauncherItem {
        val fitted = WidgetUnits.Steps(
            WidgetUnits.levelFor(rect.left, rect.right), WidgetUnits.levelFor(rect.top, rect.bottom)
        )
        val steps = if (fitted.fine && fitted.x <= 2 && fitted.y <= 2) WidgetUnits.HALVES else fitted
        val left = (rect.left * steps.x).roundToInt()
        val top = (rect.top * steps.y).roundToInt()
        val right = (rect.right * steps.x).roundToInt()
        val bottom = (rect.bottom * steps.y).roundToInt()
        // Nebula: on the grid, as every placement is; the few that may
        // leave a widget past its edge (FinePlacement) mark it after.
        return WidgetUnits.withSteps(
            item.copy(
                cellX = left, cellY = top, spanX = max(1, right - left), spanY = max(1, bottom - top),
                overhangs = false
            ),
            steps
        )
    }

    // Nebula: widgetOn for a placement that keeps a widget where it hangs
    // over the grid's edge (Fine positioning, and a drag or a push of one
    // placed so): marked when `rect` is past the edge.
    fun widgetOverhanging(item: LauncherItem, rect: CellRect, cols: Int, rows: Int): LauncherItem =
        widgetOn(item, rect).copy(overhangs = !FinePlacement.inGrid(rect, cols, rows))

    // resizeRoom in the widget's precision `steps` per cell, across and
    // down: how many free steps lie beyond each edge of `rect` before
    // another item or the grid edge.
    fun resizeRoom(
        model: LauncherModel,
        page: Int,
        itemId: String,
        rect: CellRect,
        steps: WidgetUnits.Steps,
        cols: Int,
        rows: Int
    ): ResizeRoom {
        val stepX = 1f / steps.x
        val stepY = 1f / steps.y
        val exclude = setOf(itemId)
        // Nebula: a widget hanging over the grid's edge (FinePlacement) grows
        // by what is free on the grid only; past an edge it has no room.
        val across = CellRect(max(rect.left, 0f), rect.top, minOf(rect.right, cols.toFloat()), rect.bottom)
        val down = CellRect(rect.left, max(rect.top, 0f), rect.right, minOf(rect.bottom, rows.toFloat()))
        // Nebula: over other items too where that is allowed, as the resize is
        // then saved (LauncherRepository.resizeWidget).
        fun free(area: CellRect) = isAreaFree(model, page, area, cols, rows, exclude, allowPlacementOverlap)
        fun count(next: (Int) -> CellRect): Int {
            var n = 0
            while (free(next(n))) n++
            return n
        }
        // isAreaFree already refuses an area past the grid edge.
        return ResizeRoom(
            left = count { n -> CellRect(rect.left - (n + 1) * stepX, down.top, rect.left - n * stepX, down.bottom) },
            top = count { n -> CellRect(across.left, rect.top - (n + 1) * stepY, across.right, rect.top - n * stepY) },
            right = count { n ->
                CellRect(rect.right + n * stepX, down.top, rect.right + (n + 1) * stepX, down.bottom)
            },
            bottom = count { n ->
                CellRect(across.left, rect.bottom + n * stepY, across.right, rect.bottom + (n + 1) * stepY)
            }
        )
    }

    // How many free whole cells lie beyond each edge of a widget before
    // another item or the grid edge. Scans one strip at a time per direction.
    fun resizeRoom(model: LauncherModel, item: LauncherItem, cols: Int, rows: Int): ResizeRoom {
        val exclude = setOf(item.id)
        var left = 0
        while (item.cellX - left > 0 &&
            isAreaFree(model, item.page, cellRect(item.cellX - left - 1, item.cellY, 1, item.spanY), cols, rows, exclude)
        ) {
            left++
        }
        var right = 0
        while (item.cellX + item.spanX + right < cols &&
            isAreaFree(model, item.page, cellRect(item.cellX + item.spanX + right, item.cellY, 1, item.spanY), cols, rows, exclude)
        ) {
            right++
        }
        var top = 0
        while (item.cellY - top > 0 &&
            isAreaFree(model, item.page, cellRect(item.cellX, item.cellY - top - 1, item.spanX, 1), cols, rows, exclude)
        ) {
            top++
        }
        var bottom = 0
        while (item.cellY + item.spanY + bottom < rows &&
            isAreaFree(model, item.page, cellRect(item.cellX, item.cellY + item.spanY + bottom, item.spanX, 1), cols, rows, exclude)
        ) {
            bottom++
        }
        return ResizeRoom(left, top, right, bottom)
    }

    // The whole cells an item's rect needs: a widget on finer steps rounds up.
    fun wholeSpans(rect: CellRect): Pair<Int, Int> =
        max(1, ceil(rect.right - rect.left - EPSILON).toInt()) to max(1, ceil(rect.bottom - rect.top - EPSILON).toInt())

    // Where a reorder move takes a rect: pushed by whole cells, or, for a
    // relocation (snapToCell), onto whole cells from its top-left cell.
    fun displaced(rect: CellRect, move: ReorderMove): CellRect {
        if (!move.snapToCell) {
            return CellRect(
                rect.left + move.dCellX, rect.top + move.dCellY, rect.right + move.dCellX, rect.bottom + move.dCellY
            )
        }
        val (spanX, spanY) = wholeSpans(rect)
        val x = floor(rect.left + EPSILON).toInt() + move.dCellX
        val y = floor(rect.top + EPSILON).toInt() + move.dCellY
        return cellRect(x, y, spanX, spanY)
    }

    // The normalized centre of `span` (x to y) cells from (`cellX`, `cellY`):
    // where an icon of that span sits on them.
    fun cellCenteredPosition(
        cellX: Int,
        cellY: Int,
        cols: Int,
        rows: Int,
        span: Pair<Int, Int> = 1 to 1
    ): Pair<Float, Float> = ((cellX + span.first / 2f) / cols) to ((cellY + span.second / 2f) / rows)

    // --- Reorder: making room under a dragged item (Launcher3-style push).

    // snapToCell marks a relocation rather than a push: the item lands
    // cell-centred instead of keeping its fractional subgrid offset.
    data class ReorderMove(
        val itemId: String,
        val dCellX: Int,
        val dCellY: Int,
        val snapToCell: Boolean = false
    )

    // Makes room for a drop occupying `target` (widgets and large icons: their
    // cell rect; icons: a one-cell square centred on the drop position): returns the
    // moves that clear the area (empty when it is already free), or null when
    // no arrangement exists. Overlapped items are pushed away from the target in
    // cascading whole-cell steps - the push direction that most agrees with
    // where the blockers already sit is tried first - and blockers that cannot
    // be pushed are relocated to their nearest free cells instead.
    fun solveReorder(
        model: LauncherModel,
        page: Int,
        target: CellRect,
        cols: Int,
        rows: Int,
        excludeIds: Set<String>
    ): List<ReorderMove>? {
        if (target.left < -EPSILON || target.top < -EPSILON ||
            target.right > cols + EPSILON || target.bottom > rows + EPSILON
        ) {
            return null
        }
        // Overlap-when-placing: the drop lands over whatever is there, so
        // nothing needs to move.
        if (overlapsFreely(model, excludeIds, placing = true)) return emptyList()
        val statics = fitted(model, cols, rows).items.filter {
            takesCells(it, page) && it.id !in excludeIds
        }
        val rects = statics.associate { it.id to itemRect(it, cols, rows) }
        val blockers = statics.filter { overlaps(rects.getValue(it.id), target) }
        if (blockers.isEmpty()) return emptyList()

        for (dir in pushDirections(target, blockers, rects)) {
            attemptPush(statics, blockers, rects, target, dir, cols, rows)?.let { return it }
        }
        return relocateBlockers(statics, blockers, rects, target, cols, rows)
    }

    // The four cardinal directions, best-aligned with the blockers first: a
    // blocker sitting right of the target centre votes for pushing right.
    private fun pushDirections(
        target: CellRect,
        blockers: List<LauncherItem>,
        rects: Map<String, CellRect>
    ): List<Pair<Int, Int>> {
        val tx = (target.left + target.right) / 2f
        val ty = (target.top + target.bottom) / 2f
        return listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1).sortedByDescending { (dx, dy) ->
            blockers.sumOf { b ->
                val r = rects.getValue(b.id)
                (dx * ((r.left + r.right) / 2f - tx) + dy * ((r.top + r.bottom) / 2f - ty)).toDouble()
            }
        }
    }

    private fun offsetRect(r: CellRect, dir: Pair<Int, Int>, cells: Int) = CellRect(
        r.left + dir.first * cells,
        r.top + dir.second * cells,
        r.right + dir.first * cells,
        r.bottom + dir.second * cells
    )

    // Whole cells `r` must travel along `dir` until it clears `obstacle`.
    private fun requiredShift(r: CellRect, obstacle: CellRect, dir: Pair<Int, Int>): Int {
        val distance = when {
            dir.first > 0 -> obstacle.right - r.left
            dir.first < 0 -> r.right - obstacle.left
            dir.second > 0 -> obstacle.bottom - r.top
            else -> r.bottom - obstacle.top
        }
        return ceil(distance - EPSILON * 2).toInt().coerceAtLeast(1)
    }

    private fun attemptPush(
        statics: List<LauncherItem>,
        blockers: List<LauncherItem>,
        rects: Map<String, CellRect>,
        target: CellRect,
        dir: Pair<Int, Int>,
        cols: Int,
        rows: Int
    ): List<ReorderMove>? {
        // Cells each item travels along dir; only ever grows, so the loop
        // terminates: an ever-growing shift walks off the grid and fails.
        val shifts = mutableMapOf<String, Int>()
        val queue = ArrayDeque<Pair<String, Int>>()
        // Nebula: a widget hanging over the grid's edge keeps to its own
        // bounds as it is pushed (FinePlacement).
        val overhanging = statics.filter { it.overhangs }.mapTo(HashSet()) { it.id }
        blockers.forEach { queue += it.id to requiredShift(rects.getValue(it.id), target, dir) }

        while (queue.isNotEmpty()) {
            val (id, needed) = queue.removeFirst()
            if ((shifts[id] ?: 0) >= needed) continue
            shifts[id] = needed
            val moved = offsetRect(rects.getValue(id), dir, needed)
            val fits = if (id in overhanging) FinePlacement.within(moved, cols, rows) else inBounds(moved, cols, rows)
            if (!fits) return null
            for (other in statics) {
                if (other.id == id) continue
                val otherRect = offsetRect(rects.getValue(other.id), dir, shifts[other.id] ?: 0)
                if (overlaps(moved, otherRect)) {
                    queue += other.id to (shifts[other.id] ?: 0) + requiredShift(otherRect, moved, dir)
                }
            }
        }

        // The queue rechecks pairs as shifts grow, but verify the final
        // layout wholesale - cheap, and it keeps the solver trustworthy.
        val finalRects = statics.map { it.id to offsetRect(rects.getValue(it.id), dir, shifts[it.id] ?: 0) }
        for (i in finalRects.indices) {
            if (overlaps(finalRects[i].second, target)) return null
            for (j in i + 1 until finalRects.size) {
                if (overlaps(finalRects[i].second, finalRects[j].second)) return null
            }
        }
        return shifts.filterValues { it > 0 }
            .map { (id, s) -> ReorderMove(id, dir.first * s, dir.second * s) }
    }

    // Push failed in every direction: park each blocker on its nearest free
    // cell instead (the layout equivalent of Launcher3's reorder fallback).
    private fun relocateBlockers(
        statics: List<LauncherItem>,
        blockers: List<LauncherItem>,
        rects: Map<String, CellRect>,
        target: CellRect,
        cols: Int,
        rows: Int
    ): List<ReorderMove>? {
        val occupied = mutableListOf(target)
        statics.filter { s -> blockers.none { it.id == s.id } }.forEach { occupied += rects.getValue(it.id) }
        val moves = mutableListOf<ReorderMove>()
        for (b in blockers) {
            val from = rects.getValue(b.id)
            val cx = (from.left + from.right) / 2f
            val cy = (from.top + from.bottom) / 2f
            // A widget on steps finer than a cell moves as the whole cells it
            // needs, from its top-left cell (see displaced).
            val half = WidgetUnits.fine(b)
            val (spanX, spanY) = if (half) wholeSpans(from) else b.spanX to b.spanY
            val originX = if (half) floor(from.left + EPSILON).toInt() else b.cellX
            val originY = if (half) floor(from.top + EPSILON).toInt() else b.cellY
            var best: Pair<Int, Int>? = null
            var bestDistance = Float.MAX_VALUE
            for (row in 0..(rows - spanY)) {
                for (col in 0..(cols - spanX)) {
                    val r = cellRect(col, row, spanX, spanY)
                    if (occupied.any { overlaps(it, r) }) continue
                    val dx = (col + spanX / 2f) - cx
                    val dy = (row + spanY / 2f) - cy
                    val distance = dx * dx + dy * dy
                    if (distance < bestDistance) {
                        bestDistance = distance
                        best = col to row
                    }
                }
            }
            val cell = best ?: return null
            occupied += cellRect(cell.first, cell.second, spanX, spanY)
            moves += ReorderMove(b.id, cell.first - originX, cell.second - originY, snapToCell = true)
        }
        return moves
    }
}
