package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.Pref
import kotlin.test.Test
import kotlin.test.assertEquals

// The Widgets page's Corner radius and one widget's own on its page go as
// far as a surface's, and the stored setting keeps what the bar reaches.
class WidgetCornerRangeTest {

    @Test
    fun bothPagesGoAsFarAsASurfaceCorner() {
        assertEquals(SurfaceTemplate.CORNER_MAX, Pref.WIDGET_RADIUS_MAX)
    }

    @Test
    fun theSettingKeepsTheBarsEnd() {
        assertEquals(Pref.WIDGET_RADIUS_MAX, Pref.widgetCornerRadius.clamped(Pref.WIDGET_RADIUS_MAX))
        assertEquals(Pref.WIDGET_RADIUS_MAX, Pref.widgetCornerRadius.clamped(Pref.WIDGET_RADIUS_MAX + 1))
    }
}
