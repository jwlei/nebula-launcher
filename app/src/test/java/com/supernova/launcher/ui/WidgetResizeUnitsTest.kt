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
}
