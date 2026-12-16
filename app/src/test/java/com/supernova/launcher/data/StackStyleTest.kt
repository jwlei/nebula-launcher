package com.supernova.launcher.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StackStyleTest {

    @Test
    fun aStyleFromElsewhereComesBackInRange() {
        val wild = StackStyle(backgroundAlpha = 300, paddingDp = -4, autoTurnSeconds = 7)
        assertEquals(StackStyle(backgroundAlpha = 100, paddingDp = 0, autoTurnSeconds = 0), wild.bounded())
        assertEquals(StackStyle(autoTurnSeconds = 10), StackStyle(autoTurnSeconds = 10).bounded())
    }

    @Test
    fun aScaleIsSnappedToItsStepsAndAHundredIsNone() {
        assertNull(WidgetScale.stored(100))
        assertNull(WidgetScale.stored(null))
        assertEquals(150, WidgetScale.stored(153))
        assertEquals(WidgetScale.MIN, WidgetScale.stored(10))
        assertEquals(WidgetScale.MAX, WidgetScale.stored(900))
    }

    @Test
    fun aWidgetWithNoScaleIsAtAHundred() {
        val widget = LauncherItem(id = "w", itemType = ItemType.WIDGET)
        assertEquals(100, WidgetScale.percent(widget))
        assertEquals(80, WidgetScale.percent(widget.copy(widgetScale = 80)))
    }
}
