package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetRoomTest {

    // Until a margin is set on the Widgets surface, each side is the Widget
    // padding setting's, so a home screen from before looks as it did.
    @Test
    fun anUnsetMarginIsTheWidgetPaddingSettings() {
        val prefs = LauncherPrefs(widgetPadding = 6)
        assertEquals(WidgetRoom(6, 6, 6), WidgetRoom.margin(prefs))
        val top = SurfaceSpacing.with(prefs, SurfaceId.WIDGETS) { it.copy(marginTop = 20) }
        assertEquals(WidgetRoom(side = 6, top = 20, bottom = 6), WidgetRoom.margin(top))
    }

    // A widget's own margin is one amount for every side, over the surface's.
    @Test
    fun aWidgetsOwnMarginIsEverySides() {
        val prefs = SurfaceSpacing.with(LauncherPrefs()) { it.copy(marginTop = 20, marginSide = 4) }
        assertEquals(WidgetRoom(9, 9, 9), WidgetRoom.margin(prefs, own = 9))
    }

    // A view has no padding below zero, whatever is stored.
    @Test
    fun paddingNeverGoesBelowZero() {
        val prefs = SurfaceSpacing.with(LauncherPrefs()) { it.copy(paddingTop = -8, paddingSide = 12) }
        assertEquals(WidgetRoom(side = 12, top = 0, bottom = 0), WidgetRoom.padding(prefs))
    }

    private fun SurfaceSpacing.with(prefs: LauncherPrefs, change: (Spacing) -> Spacing) =
        with(prefs, SurfaceId.WIDGETS, change)
}
