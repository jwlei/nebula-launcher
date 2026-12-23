package com.supernova.launcher.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

// Nebula: widget precision (B3). A widget's cells and spans are counted in
// steps of a cell, its own per axis (LauncherItem.unitsX/unitsY): 1 for whole
// cells, up to an eighth. Widget precision (the setting, or the widget's own)
// says which steps a move or a resize snaps to: across as picked, and down
// the step that is about as long, given the cells' shape. Icons don't take
// these: Icons between cells (subgrid) still puts them on half cells.
object WidgetUnits {

    private const val WHOLE = 1
    private const val HALF = 2
    private const val THIRD = 3
    private const val QUARTER = 4
    private const val SIXTH = 6
    private const val EIGHTH = 8

    // Steps per cell offered, finest last, and how each reads.
    private val FRACTIONS = linkedMapOf(
        WHOLE to "1", HALF to "½", THIRD to "⅓", QUARTER to "¼", SIXTH to "⅙", EIGHTH to "⅛"
    )
    val LEVELS: List<Int> = FRACTIONS.keys.toList()

    // The setting's "Same as icons": whole cells, or halves with Icons
    // between cells on, as widgets went before there was a setting.
    const val SAME_AS_ICONS = 0

    // The smallest span a widget can be sized to: one step of the finest.
    const val MIN_SPAN = 1f / EIGHTH

    // Nebula: Fine positioning's steps (FinePlacement): a 600th of a cell,
    // the coarsest step that both a hundredth (a tap) and every level's
    // steps fall on, so a nudge never rounds off an edge a widget's
    // precision put it on. 24ths, which an earlier build saved, fall on it
    // too. Not a level to pick.
    const val FINE = 600

    // How far off a step an edge can be and still be on it, in Fine
    // positioning's steps (onStep).
    private const val ON_STEP = 0.02f

    data class Steps(val x: Int, val y: Int) {
        val fine: Boolean get() = x > 1 || y > 1

        // Nebula: how many parts the drag grid's lines cut a cell into: a
        // level's own, so there is a line at every place the widget can
        // land, and no more than the cell (1) for Fine positioning's.
        val lines: Steps get() = Steps(x.takeIf { it in LEVELS } ?: WHOLE, y.takeIf { it in LEVELS } ?: WHOLE)
    }

    fun of(item: LauncherItem): Steps = Steps(item.unitsX.coerceAtLeast(1), item.unitsY.coerceAtLeast(1))

    // A widget whose four fields count anything but whole cells.
    fun fine(item: LauncherItem): Boolean = item.itemType == ItemType.WIDGET && of(item).fine

    // The steps a level gives on cells `cellWidth` by `cellHeight` (any one
    // unit): across the level, down the level whose step is nearest in
    // length.
    fun steps(level: Int, iconsBetweenCells: Boolean, cellWidth: Float, cellHeight: Float): Steps {
        if (level !in LEVELS) {
            val same = if (iconsBetweenCells) HALF else WHOLE
            return Steps(same, same)
        }
        val down = if (cellWidth <= 0f || cellHeight <= 0f) {
            level
        } else {
            LEVELS.minBy { abs(cellHeight / it - cellWidth / level) }
        }
        return Steps(level, down)
    }

    // The steps a widget moves and resizes in: its own precision, else the
    // setting's, and never coarser than the steps it already sits on, so
    // nothing it was placed on is rounded off (#536).
    fun forWidget(item: LauncherItem, prefs: LauncherPrefs, cellWidth: Float, cellHeight: Float): Steps {
        val set = steps(item.widgetPrecision ?: prefs.widgetPrecision, prefs.subgrid, cellWidth, cellHeight)
        val own = of(item)
        return Steps(max(set.x, own.x), max(set.y, own.y))
    }

    // The fewest steps per cell that put both `from` and `to` (in cells) on
    // a step, Fine positioning's last; the finest level, rounded, when none
    // does.
    fun levelFor(from: Float, to: Float): Int =
        (LEVELS + FINE).firstOrNull { level -> onStep(from, level) && onStep(to, level) } ?: LEVELS.last()

    // Whether `cells` lies on one of a level's steps. The slack is the same
    // in cells at every level, a sliver of a Fine positioning step: counted
    // in a level's own steps it let a hundredth off a whole cell pass as on it.
    private fun onStep(cells: Float, level: Int): Boolean {
        val steps = cells * level
        return abs(steps - steps.roundToInt()) < ON_STEP * level / FINE
    }

    // The widget on these steps. halfCells is written for halves both ways,
    // the only steps an older build reads.
    fun withSteps(item: LauncherItem, steps: Steps): LauncherItem =
        item.copy(unitsX = steps.x, unitsY = steps.y, halfCells = steps == HALVES)

    // Halves both ways: the only steps there were before.
    val HALVES = Steps(HALF, HALF)

    // A widget from before the steps (model version 6 and older, or written
    // back by such a build): halfCells meant halves both ways.
    fun fromHalfCells(item: LauncherItem): LauncherItem =
        if (item.halfCells && item.unitsX <= 1 && item.unitsY <= 1) withSteps(item, HALVES) else item

    fun fromHalfCells(model: LauncherModel): LauncherModel {
        if (model.items.none { it.halfCells && it.unitsX <= 1 && it.unitsY <= 1 }) return model
        return model.copy(items = model.items.map(::fromHalfCells))
    }

    // How a level reads: "Same as icons" is the caller's, the rest a fraction.
    fun fraction(level: Int): String = FRACTIONS[level] ?: "1/$level"
}
