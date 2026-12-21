package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceRoom
import com.supernova.launcher.ui.theme.SurfaceSpacing
import org.junit.Assert.assertEquals
import org.junit.Test

// The long-press menu's padding on its page's rows (SurfaceTemplate).
class PopupRoomTest {

    // Unset, each style keeps the room it always had.
    @Test
    fun aMenuFromBeforeKeepsItsStylesPadding() {
        assertEquals(SurfaceRoom(paddingTop = 8, paddingBottom = 8), PopupRoom.of(LauncherPrefs()))
        assertEquals(
            SurfaceRoom(paddingTop = 10, paddingBottom = 10),
            PopupRoom.of(LauncherPrefs(popupStyle = PopupMenuStyle.ANDROID12))
        )
        assertEquals(
            SurfaceRoom(paddingTop = 2, paddingBottom = 2),
            PopupRoom.of(LauncherPrefs(popupStyle = PopupMenuStyle.PILLS))
        )
    }

    @Test
    fun oneSideSetLeavesTheOthers() {
        val prefs = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.POPUP) { it.copy(paddingSide = 12) }
        assertEquals(SurfaceRoom(paddingTop = 8, paddingBottom = 8, paddingSide = 12), PopupRoom.of(prefs))
    }

    // It never pulls in past its rows.
    @Test
    fun paddingNeverGoesBelowZero() {
        val prefs = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.POPUP) { it.copy(paddingTop = -8) }
        assertEquals(0, PopupRoom.of(prefs).paddingTop)
    }
}
