package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceRoom
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import org.junit.Assert.assertEquals
import org.junit.Test

// The drawer dock's room on the template rows (SurfaceTemplate): a dock from
// before draws as it did, and one side set leaves the others.
class DrawerDockRoomTest {

    private val old = DrawerDock(paddingDp = 6, paddingSideDp = -10, marginHDp = 4, marginVDp = 9)
    private val prefs = LauncherPrefs(drawer = DrawerPrefs(drawerExtras = DrawerExtras(dock = old).encode()))

    @Test
    fun aDockFromBeforeHasItsOldRoomOnEverySide() {
        assertEquals(
            SurfaceRoom(
                marginTop = 9, marginBottom = 9, marginSide = 4,
                paddingTop = 6, paddingBottom = 6, paddingSide = -10
            ),
            DrawerDockSpacing.room(prefs)
        )
        // A fresh one: no padding, the margin it starts with over and under.
        val fresh = DrawerDockSpacing.room(LauncherPrefs())
        assertEquals(DrawerDock.MARGIN_V_DEFAULT to DrawerDock.MARGIN_V_DEFAULT, fresh.marginTop to fresh.marginBottom)
        assertEquals(0 to 0, fresh.paddingTop to fresh.paddingBottom)
    }

    @Test
    fun oneSideSetLeavesTheOthers() {
        val set = SurfaceSpacing.with(prefs, SurfaceId.DRAWER_DOCK) { it.copy(paddingBottom = 20, marginTop = 0) }
        val room = DrawerDockSpacing.room(set)
        assertEquals(listOf(6, 20, -10), listOf(room.paddingTop, room.paddingBottom, room.paddingSide))
        assertEquals(listOf(0, 9, 4), listOf(room.marginTop, room.marginBottom, room.marginSide))
    }

    // As its bars go: padding below 0 no further than they do, at the ends
    // only inward.
    @Test
    fun paddingSetIsKeptToWhatItsBarsOffer() {
        val set = SurfaceSpacing.with(prefs, SurfaceId.DRAWER_DOCK) { it.copy(paddingTop = -40, paddingSide = 12) }
        val room = DrawerDockSpacing.room(set)
        assertEquals(-16 to 0, room.paddingTop to room.paddingSide)
    }
}
