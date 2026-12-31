package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals

class DockFrameTest {

    // Icons 24 in from the sides (20 margin + 4 padding).
    private fun frame(
        side: Int? = null,
        bottom: Int = 16,
        edgeToEdge: Boolean = false,
        behindNav: Boolean = false
    ) = DockFrame.of(
        DockFrame.Spec(
            background = true, edgeToEdge = edgeToEdge, behindNav = behindNav,
            side = DockFrame.Room(24, side), top = 16, bottom = bottom
        )
    )

    private fun DockFrame.Frame.all() = listOf(margin, padSide, padTop, padBottom)

    @Test
    fun unsetTheBackgroundIsTheIconsBox() {
        assertEquals(listOf(24, 0, 16, 16), frame().all())
    }

    // The icons stay 24 in from the sides whatever the background does.
    @Test
    fun theBackgroundsSideMovesWithoutTheIcons() {
        assertEquals(listOf(8, 16), frame(side = 8).all().take(2))
    }

    // Narrower than its icons, the background pushes them in.
    @Test
    fun aNarrowBackgroundPushesTheIconsIn() {
        assertEquals(listOf(40, 0), frame(side = 40).all().take(2))
    }

    @Test
    fun edgeToEdgeAndBehindNav() {
        assertEquals(24, frame(side = 8, edgeToEdge = true).padSide)
        // Behind the navigation bar the icons never go below its top.
        assertEquals(0, frame(bottom = -8, edgeToEdge = true, behindNav = true).padBottom)
        assertEquals(-8, frame(bottom = -8).padBottom)
    }

    // A docked widget grows with the room the dock is given, and keeps clear
    // of a background's edge by what one has unset (#48).
    @Test
    fun aWidgetTakesTheRoomPastWhatABackgroundKeeps() {
        assertEquals(DockFrame.Reach(8, 12), frame(bottom = 20).widgetReach(kept = DockFrame.ROOM))
        assertEquals(DockFrame.Reach(16, 16), frame().widgetReach(kept = 0))
    }

    @Test
    fun aDockNoTallerThanUnsetLeavesItsWidgetsAsTheyAre() {
        fun reach(room: Int) = DockFrame.Frame(0, 0, room, room).widgetReach(kept = DockFrame.ROOM)
        assertEquals(DockFrame.Reach.NONE, reach(DockFrame.ROOM))
        assertEquals(DockFrame.Reach.NONE, reach(-4))
    }

    @Test
    fun noBackgroundStandsOnTheGrid() {
        val bare = DockFrame.of(
            DockFrame.Spec(
                background = false, edgeToEdge = false, behindNav = false,
                side = DockFrame.Room(4, 8), top = 16, bottom = 16
            )
        )
        assertEquals(listOf(0, 4, 16, 16), bare.all())
    }

    // The slider that did nothing with a background on (#46): Top padding
    // moves the background's top edge and leaves the bottom where it is.
    @Test
    fun topPaddingMovesTheBackgroundsTop() {
        val on = LauncherPrefs(dock = DockPrefs(dockBgStyle = DockBgStyle.ROUNDED))
        fun ends(dp: Int) = DockFrame.of(SurfaceSpacing.withDockTopPadding(on, dp), 2f, false, false)
            .let { listOf(it.padTop, it.padBottom) }
        assertEquals(listOf(16, 16), ends(0))
        assertEquals(listOf(56, 16), ends(20))
        // Below its own 8dp it comes in over the icons' room.
        assertEquals(listOf(-16, 16), ends(-16))
    }

    // Until the background has a margin of its own, background and icons
    // run edge to edge; with one, the icons take the side margin.
    @Test
    fun theBackgroundRunsEdgeToEdgeUntilSet() {
        val off = LauncherPrefs(dock = DockPrefs(dockMargin = 20))
        assertEquals(listOf(0, 0), listOf(DockFrame.iconSide(off), DockFrame.bgSide(off)))
        val on = SurfaceSpacing.with(off, SurfaceId.DOCK) { it.copy(bgMarginSide = 20) }
        assertEquals(listOf(20, 20), listOf(DockFrame.iconSide(on), DockFrame.bgSide(on)))
    }

    // The home screen and the first run's preview build the dock's frame
    // from its settings the same way (DockFrame.of with prefs).
    @Test
    fun theSettingsFrameTheDockInPixels() {
        val bare = DockFrame.of(LauncherPrefs(dock = DockPrefs(dockPaddingH = 6, dockPaddingV = 4)), 2f, false, false)
        assertEquals(listOf(0, 12, 8), listOf(bare.margin, bare.padSide, bare.padTop))

        val on = LauncherPrefs(dock = DockPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockPaddingV = 4))
        val framed = DockFrame.of(on, 2f, false, false)
        // Edge to edge until the background has a margin; 8dp of room over its icons.
        assertEquals(listOf(0, 0, 24), listOf(framed.margin, framed.padSide, framed.padTop))
        val inset = SurfaceSpacing.with(on, SurfaceId.DOCK) { it.copy(bgMarginSide = 12) }
        assertEquals(24, DockFrame.of(inset, 2f, false, false).margin)
        assertEquals(0, DockFrame.of(inset, 2f, true, false).margin)
    }
}
