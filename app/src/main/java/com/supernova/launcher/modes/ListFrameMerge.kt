package com.supernova.launcher.modes

import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.WidgetUnits
import kotlin.math.max
import kotlin.math.roundToInt

// Nebula: the list, its letters and its search button were pieces of their
// own before they were one frame (ListFrame). A layout that still has them
// apart gets the frame over all of them that share the list's page; the
// letters and the search button go. Run on every load and restore
// (ModelMigrations): a layout without them is left as it is.
object ListFrameMerge {

    private val RETIRED = setOf(HomePiece.LETTERS, HomePiece.SEARCH)

    fun merged(model: LauncherModel): LauncherModel {
        if (LauncherModes.itemsOf(model).none { it.homePiece in RETIRED }) return model
        return LauncherModes.onEvery(model) { it.copy(items = merged(it.items)) }
    }

    fun merged(items: List<LauncherItem>): List<LauncherItem> {
        val retired = items.filter { it.homePiece in RETIRED }
        if (retired.isEmpty()) return items
        // With the list taken off, the first of the others stands in for it.
        val frame = items.firstOrNull { it.homePiece == HomePiece.LIST }
            ?: retired.first().copy(id = "piece-${HomePiece.LIST.name}", widgetProvider = HomePiece.LIST.provider)
        val beside = retired.filter { it.page == frame.page && it.container == frame.container }
        val grown = over(frame, beside)
        // In the place of the first of them, so what lay over them still does.
        var placed = false
        return items.mapNotNull { item ->
            when {
                item.homePiece != HomePiece.LIST && item.homePiece !in RETIRED -> item
                placed -> null
                else -> grown.also { placed = true }
            }
        }
    }

    // The frame over its own place and theirs, in the finest steps it needs.
    private fun over(frame: LauncherItem, others: List<LauncherItem>): LauncherItem {
        val all = listOf(frame) + others
        val left = all.minOf { cells(it.cellX, it.unitsX) }
        val top = all.minOf { cells(it.cellY, it.unitsY) }
        val right = all.maxOf { cells(it.cellX + it.spanX, it.unitsX) }
        val bottom = all.maxOf { cells(it.cellY + it.spanY, it.unitsY) }
        val across = WidgetUnits.levelFor(left, right)
        val down = WidgetUnits.levelFor(top, bottom)
        fun steps(cells: Float, level: Int) = (cells * level).roundToInt()
        val placed = frame.copy(
            cellX = steps(left, across),
            cellY = steps(top, down),
            spanX = max(1, steps(right, across) - steps(left, across)),
            spanY = max(1, steps(bottom, down) - steps(top, down))
        )
        return WidgetUnits.withSteps(placed, WidgetUnits.Steps(across, down))
    }

    private fun cells(steps: Int, units: Int): Float = steps / units.coerceAtLeast(1).toFloat()
}
