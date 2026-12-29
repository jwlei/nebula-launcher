package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.OwnRoom
import com.jwlei.nebula.data.WidgetPrefs
import com.jwlei.nebula.data.ownMargins
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetRoomTest {

    // Until a margin is set on the Widgets surface, each side is the Widget
    // padding setting's, so a home screen from before looks as it did.
    @Test
    fun anUnsetMarginIsTheWidgetPaddingSettings() {
        val prefs = LauncherPrefs(widgets = WidgetPrefs(widgetPadding = 6))
        assertEquals(WidgetRoom(6, 6, 6), WidgetRoom.margin(prefs))
        val top = SurfaceSpacing.with(prefs, SurfaceId.WIDGETS) { it.copy(marginTop = 20) }
        assertEquals(WidgetRoom(side = 6, top = 20, bottom = 6), WidgetRoom.margin(top))
    }

    // A widget's own margin on each side it set, the surface's on the rest.
    @Test
    fun aWidgetsOwnMarginsAreEachSidesOverTheSurfaces() {
        val prefs = SurfaceSpacing.with(LauncherPrefs()) { it.copy(marginTop = 20, marginSide = 4) }
        assertEquals(WidgetRoom(9, 9, 9), WidgetRoom.margin(prefs, OwnRoom(9, 9, 9)))
        assertEquals(WidgetRoom(side = 4, top = 2, bottom = 0), WidgetRoom.margin(prefs, OwnRoom(top = 2)))
    }

    // The one Margin a widget had before its sides came apart is all three,
    // until a side is set; a side set clears it.
    @Test
    fun aWidgetsOldMarginIsEverySideUntilItsSidesAreSet() {
        val old = LauncherItem(id = "w", itemType = ItemType.WIDGET, widgetPadding = 7)
        assertEquals(OwnRoom(7, 7, 7), old.ownMargins)
        assertEquals(WidgetRoom(7, 7, 7), WidgetRoom.margin(LauncherPrefs(), old.ownMargins))
        val set = old.copy(widgetMargins = OwnRoom(side = 3))
        assertEquals(OwnRoom(side = 3), set.ownMargins)
        assertNull(LauncherItem(id = "w", itemType = ItemType.WIDGET).ownMargins)
    }

    // A look's own padding goes over the surface's, side by side, never
    // below zero.
    @Test
    fun aLooksOwnPaddingIsEachSideOverTheSurfaces() {
        val shared = WidgetRoom(side = 6, top = 4, bottom = 4)
        assertEquals(shared, shared.over(null))
        assertEquals(WidgetRoom(side = 6, top = 12, bottom = 0), shared.over(OwnRoom(top = 12, bottom = -5)))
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
