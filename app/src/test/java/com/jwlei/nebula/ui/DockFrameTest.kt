package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals

class DockFrameTest {

    // Icons 24 in from the sides (20 margin + 4 padding), 16 over and under.
    private fun frame(
        side: Int? = null,
        top: Int? = null,
        bottom: Int? = null,
        edgeToEdge: Boolean = false,
        behindNav: Boolean = false
    ) = DockFrame.of(
        DockFrame.Spec(
            background = true, edgeToEdge = edgeToEdge, behindNav = behindNav,
            side = DockFrame.Room(24, side), top = DockFrame.Room(16, top), bottom = DockFrame.Room(16, bottom)
        )
    )

    private fun DockFrame.Frame.all() = listOf(margin, padSide, padTop, padBottom, lift)

    @Test
    fun unsetTheBackgroundIsTheIconsBox() {
        assertEquals(listOf(24, 0, 16, 16, 0), frame().all())
    }

    // The icons stay 24 in from the sides and 16 up from the bottom margin
    // whatever the background does.
    @Test
    fun theBackgroundMovesWithoutTheIcons() {
        val wide = frame(side = 8, top = 6, bottom = 10)
        assertEquals(listOf(8, 16, 6, 10, 6), wide.all())
        assertEquals(24, wide.margin + wide.padSide)
        assertEquals(16, wide.padBottom + wide.lift)
    }

    // Narrower than its icons, the background pushes them in.
    @Test
    fun aNarrowBackgroundPushesTheIconsIn() {
        assertEquals(listOf(40, 0), frame(side = 40).all().take(2))
    }

    @Test
    fun edgeToEdgeAndBehindNav() {
        assertEquals(24, frame(side = 8, edgeToEdge = true).padSide)
        // Under the navigation bar the background reaches the bottom anyway.
        val behind = frame(bottom = 2, edgeToEdge = true, behindNav = true)
        assertEquals(listOf(16, 0), listOf(behind.padBottom, behind.lift))
    }

    @Test
    fun noBackgroundStandsOnTheGrid() {
        val bare = DockFrame.of(
            DockFrame.Spec(
                background = false, edgeToEdge = false, behindNav = false,
                side = DockFrame.Room(4, 8), top = DockFrame.Room(16, 2), bottom = DockFrame.Room(16, 2)
            )
        )
        assertEquals(listOf(0, 4, 16, 16, 0), bare.all())
    }

    // Below 0 the background comes in over the icons' own room: the view's
    // padding goes below 0, and the icons still stand 16 up from the margin.
    @Test
    fun aBackgroundBelowZeroWrapsTheIconsAlone() {
        val tight = frame(top = -6, bottom = -6)
        assertEquals(listOf(24, 0, -6, -6, 22), tight.all())
        assertEquals(16, tight.padBottom + tight.lift)
    }

    // The bars go to -16 and no further, whatever is stored.
    @Test
    fun theBackgroundsPaddingStopsAtItsMinimum() {
        val stored = SurfaceSpacing.with(LauncherPrefs(), SurfaceId.DOCK) {
            it.copy(bgPaddingTop = -40, bgPaddingBottom = -8)
        }
        assertEquals(listOf(-16, -8), listOf(DockFrame.bgTop(stored), DockFrame.bgBottom(stored)))
    }

    // Until the background has a margin of its own, background and icons
    // run edge to edge; with one, the icons take the side margin.
    @Test
    fun theBackgroundRunsEdgeToEdgeUntilSet() {
        val off = LauncherPrefs(dock = DockPrefs(dockMargin = 20))
        assertEquals(listOf(0, 0), listOf(DockFrame.iconSide(off), DockFrame.bgSide(off)))
        val on = SurfaceSpacing.with(off, SurfaceId.DOCK) { it.copy(bgMarginSide = 20) }
        assertEquals(listOf(20, 20), listOf(DockFrame.iconSide(on), DockFrame.bgSide(on)))
        // And hugs the icons' padding, counted from its 8dp.
        val padded = on.withDock { copy(dockPaddingV = 4) }
        assertEquals(listOf(12, 12), listOf(DockFrame.bgTop(padded), DockFrame.bgBottom(padded)))
    }

    // Pinning writes down what shows, so nothing moves, and after it the
    // icons' bars no longer drag the background.
    @Test
    fun pinningKeepsTheDockAsItWasAndThenApart() {
        val legacy = LauncherPrefs(dock = DockPrefs(dockMargin = 20, dockPaddingV = 4))
        val pinned = DockFrame.pin(legacy)
        assertEquals(0, DockFrame.iconSide(pinned))
        assertEquals(listOf(0, 12), listOf(DockFrame.bgSide(pinned), DockFrame.bgTop(pinned)))
        assertEquals(20, SurfaceSpacing.dockBottomMargin(pinned))

        val moved = SurfaceSpacing.withDockSideMargin(SurfaceSpacing.withDockTopPadding(pinned, 20), 16)
        assertEquals(16, DockFrame.iconSide(moved))
        assertEquals(listOf(0, 12), listOf(DockFrame.bgSide(moved), DockFrame.bgTop(moved)))
    }

    // The home screen and the first run's preview build the dock's frame
    // from its settings the same way (DockFrame.of with prefs).
    @Test
    fun theSettingsFrameTheDockInPixels() {
        val bare = DockFrame.of(LauncherPrefs(dock = DockPrefs(dockPaddingH = 6, dockPaddingV = 4)), 2f, false, false)
        assertEquals(listOf(0, 12, 8, 0), listOf(bare.margin, bare.padSide, bare.padTop, bare.lift))

        val on = LauncherPrefs(dock = DockPrefs(dockBgStyle = DockBgStyle.ROUNDED, dockPaddingV = 4))
        val framed = DockFrame.of(on, 2f, false, false)
        // Edge to edge until the background has a margin; 8dp of room over its icons.
        assertEquals(listOf(0, 0, 24), listOf(framed.margin, framed.padSide, framed.padTop))
        val inset = SurfaceSpacing.with(on, SurfaceId.DOCK) { it.copy(bgMarginSide = 12) }
        assertEquals(24, DockFrame.of(inset, 2f, false, false).margin)
        assertEquals(0, DockFrame.of(inset, 2f, true, false).margin)
    }
}
