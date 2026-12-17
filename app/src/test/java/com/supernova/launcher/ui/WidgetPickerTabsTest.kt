package com.supernova.launcher.ui

import com.supernova.launcher.ui.WidgetPickerTab.SHORTCUTS
import com.supernova.launcher.ui.WidgetPickerTab.WIDGETS
import kotlin.test.Test
import kotlin.test.assertEquals

// Each app as (widgets, shortcuts).
class WidgetPickerTabsTest {

    @Test
    fun bothTabsWhenAnyAppHasEachKind() {
        assertEquals(listOf(WIDGETS, SHORTCUTS), WidgetPickerTab.offered(listOf(2 to 0, 0 to 3)))
        assertEquals(listOf(WIDGETS, SHORTCUTS), WidgetPickerTab.offered(listOf(1 to 1)))
    }

    @Test
    fun oneKindOnlyOffersOneTab() {
        // Replace offers search widgets only; an app may have only shortcuts.
        assertEquals(listOf(WIDGETS), WidgetPickerTab.offered(listOf(2 to 0, 1 to 0)))
        assertEquals(listOf(SHORTCUTS), WidgetPickerTab.offered(listOf(0 to 4)))
        assertEquals(emptyList(), WidgetPickerTab.offered(emptyList()))
    }

    @Test
    fun eachTabCountsItsOwnKind() {
        assertEquals(2, WIDGETS.countIn(widgetCount = 2, shortcutCount = 5))
        assertEquals(5, SHORTCUTS.countIn(widgetCount = 2, shortcutCount = 5))
    }
}
