package com.supernova.launcher.ui

import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.WidgetUnits
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetResizeUnitsTest {

    private val widget = LauncherItem(id = "w", itemType = ItemType.WIDGET, spanX = 2, spanY = 2)

    @Test
    fun wholeCellsWithSubgridOff() {
        assertEquals(WidgetUnits.Steps(1, 1), WidgetResizeUnits.of(widget, LauncherPrefs(subgrid = false), 100f, 100f))
    }

    @Test
    fun halfCellsWithSubgridOn() {
        assertEquals(WidgetUnits.Steps(2, 2), WidgetResizeUnits.of(widget, LauncherPrefs(subgrid = true), 100f, 100f))
    }

    // #536: a widget left on half cells after Subgrid went off.
    @Test
    fun aWidgetOnHalfCellsIsResizedInHalves() {
        val onHalves = WidgetUnits.withSteps(widget, WidgetUnits.Steps(2, 2))
        val subgridOff = LauncherPrefs(subgrid = false)
        assertEquals(WidgetUnits.Steps(2, 2), WidgetResizeUnits.of(onHalves, subgridOff, 100f, 100f))
    }

    // The larger of the widget's steps and the setting's, per axis.
    @Test
    fun theFinerOfItsOwnStepsAndTheSettingsWins() {
        val onHalves = WidgetUnits.withSteps(widget, WidgetUnits.Steps(2, 2))
        val quarters = LauncherPrefs(widgetPrecision = 4)
        assertEquals(WidgetUnits.Steps(4, 4), WidgetResizeUnits.of(onHalves, quarters, 100f, 100f))
    }

    // A widget's own precision goes before the setting's.
    @Test
    fun itsOwnPrecisionGoesFirst() {
        val own = widget.copy(widgetPrecision = 3)
        assertEquals(WidgetUnits.Steps(3, 3), WidgetResizeUnits.of(own, LauncherPrefs(widgetPrecision = 8), 90f, 90f))
    }

    // Nebula: a widget placed with Fine positioning counts in 600ths but
    // snaps to its precision, a quarter here: 150 of them a snap.
    @Test
    fun aFinelyPlacedWidgetSnapsToItsPrecision() {
        val placed = WidgetUnits.withSteps(widget, WidgetUnits.Steps(WidgetUnits.FINE, 2))
        val frame = WidgetResizeUnits.frame(placed, LauncherPrefs(widgetPrecision = 4), 100f, 100f)
        assertEquals(WidgetUnits.Steps(600, 4), frame.units)
        assertEquals(WidgetUnits.Steps(4, 4), frame.snaps)
        assertEquals(150, frame.strideX)
        assertEquals(1, frame.strideY)
    }

    // One saved on 24ths by an earlier build snaps the same way.
    @Test
    fun aWidgetOnTwentyFourthsSnapsToItsPrecision() {
        val placed = WidgetUnits.withSteps(widget, WidgetUnits.Steps(24, 24))
        val frame = WidgetResizeUnits.frame(placed, LauncherPrefs(widgetPrecision = 2), 100f, 100f)
        assertEquals(WidgetUnits.Steps(24, 24), frame.units)
        assertEquals(WidgetUnits.Steps(2, 2), frame.snaps)
        assertEquals(12, frame.strideX)
    }

    // On its precision's steps nothing changes: a snap is one step.
    @Test
    fun aWidgetOnItsStepsSnapsToThem() {
        val frame = WidgetResizeUnits.frame(widget, LauncherPrefs(widgetPrecision = 3), 90f, 90f)
        assertEquals(frame.units, frame.snaps)
        assertEquals(1, frame.strideX)
    }

    // From half a cell in, too, where Subgrid positioning put it.
    @Test
    fun anIconIsResizedByWholeCells() {
        val icon = widget.copy(itemType = com.supernova.launcher.data.ItemType.APP)
        val frame = WidgetResizeUnits.frame(icon, LauncherPrefs(widgetPrecision = 3), 90f, 90f)
        assertEquals(WidgetUnits.Steps(1, 1), frame.snaps)
        assertEquals(2, frame.strideX)
        assertEquals(2, WidgetResizeUnits.leastSpan(8, frame.strideX))
    }

    // Shrunk, a span keeps its part of a snap over and never goes below a snap.
    @Test
    fun theLeastSpanKeepsTheOffset() {
        assertEquals(1, WidgetResizeUnits.leastSpan(1, 1))
        assertEquals(1, WidgetResizeUnits.leastSpan(5, 1))
        assertEquals(150, WidgetResizeUnits.leastSpan(600, 150))
        assertEquals(156, WidgetResizeUnits.leastSpan(606, 150))
        assertEquals(100, WidgetResizeUnits.leastSpan(100, 150))
    }
}
