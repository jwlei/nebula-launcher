package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.settings.BarSizeRows
import com.jwlei.nebula.ui.settings.DockSidePadding
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals

// The home dock's Width and Height over the room it stores.
class DockSizeTest {

    private val plain = LauncherPrefs(dock = DockPrefs(dockBgStyle = DockBgStyle.ROUNDED))
    private val bare = LauncherPrefs(dock = DockPrefs(dockBgStyle = DockBgStyle.NONE))

    private fun frame(prefs: LauncherPrefs) =
        DockFrame.of(prefs, 1f, edgeToEdge = false, behindNav = false, screenDp = 400)

    // Background and icons go in together, as far from each other as before.
    @Test
    fun widthKeepsTheIconsWhereTheyAreInTheBackground() {
        val inset = DockSidePadding.with(DockWidth.with(plain, 10), 24)
        assertEquals(14, DockWidth.inset(inset))

        val moved = DockWidth.with(inset, 40)
        assertEquals(40, DockWidth.side(moved))
        assertEquals(14, DockWidth.inset(moved))
        assertEquals(54, frame(moved).margin + frame(moved).padSide)
        assertEquals(inset.colors.styleConfig, DockWidth.with(moved, 10).colors.styleConfig)
    }

    // The last step to the screen's full width moves the sides and nothing
    // else: the dock keeps its bottom margin, whichever way it goes.
    @Test
    fun fullWidthKeepsTheDockWhereItStands() {
        val floating = SurfaceSpacing.with(DockWidth.with(plain, 2), SurfaceId.DOCK) { it.copy(marginBottom = 5) }
        val full = DockWidth.with(floating, 0)
        assertEquals(5, SurfaceSpacing.dockBottomMargin(full))
        assertEquals(false, DockShape.edgesWhenOn(full).fullBleed)
        // With no margin it rests on the navigation bar.
        val none = SurfaceSpacing.with(full, SurfaceId.DOCK) { it.copy(marginBottom = 0) }
        assertEquals(true, DockShape.edgesWhenOn(none).fullBleed)
    }

    // One from before, resting there with a margin it never showed, stays so,
    // and goes on from there once it is made narrower.
    @Test
    fun aDockRestingOnTheNavigationBarStaysDownAsItNarrows() {
        val resting = SurfaceSpacing.with(plain, SurfaceId.DOCK) { it.copy(bgMarginSide = 0, marginBottom = 10) }
        assertEquals(true, DockShape.edgesWhenOn(resting).fullBleed)
        assertEquals(0, SurfaceSpacing.dockBottomMargin(DockWidth.with(resting, 2)))
    }

    @Test
    fun withoutABackgroundWidthIsTheIconsRoom() {
        val moved = DockWidth.with(bare, 30)
        assertEquals(30, DockWidth.side(moved))
        assertEquals(30, DockSidePadding.of(moved))

        // A background turned on later is as wide, the icons no further in.
        val filled = moved.withDock { copy(dockBgStyle = DockBgStyle.ROUNDED) }
        assertEquals(listOf(30, 0), listOf(DockWidth.side(filled), DockWidth.inset(filled)))
    }

    @Test
    fun theSideItHasIsNoChange() = listOf(plain, bare).forEach {
        assertEquals(it, DockWidth.with(it, DockWidth.side(it)))
        assertEquals(it, DockHeight.with(it, DockHeight.room(it)))
    }

    // A background keeps 8dp of its own; a dp of the slider is one at each end.
    @Test
    fun heightAddsTheSameOverAndUnder() {
        assertEquals(8, DockHeight.room(plain))
        assertEquals(0, DockHeight.room(bare))
        for (prefs in listOf(plain, bare)) {
            val taller = DockHeight.with(prefs, DockHeight.room(prefs) + 12)
            assertEquals(DockHeight.top(prefs) + 12, DockHeight.top(taller))
            assertEquals(DockHeight.bottom(prefs) + 12, DockHeight.bottom(taller))
            assertEquals(prefs, DockHeight.with(taller, DockHeight.room(prefs)))
        }
    }

    // What is set apart between the two ends stays apart.
    @Test
    fun heightKeepsWhatIsSetApart() {
        val apart = SurfaceSpacing.with(plain.withDock { copy(dockPaddingV = 4) }, SurfaceId.DOCK) {
            it.copy(paddingBottom = 10)
        }
        val taller = DockHeight.with(apart, DockHeight.room(apart) + 6)
        val set = SurfaceSpacing.of(taller, SurfaceId.DOCK)

        assertEquals(10, taller.dock.dockPaddingV)
        assertEquals(16, set.paddingBottom)
        assertEquals(apart, DockHeight.with(taller, DockHeight.room(apart)))
    }

    // Reset: the room past what a dock has unset, background or not.
    @Test
    fun theRoomAddedIsTheSameWithAndWithoutABackground() {
        assertEquals(0, DockHeight.extra(plain))
        val taller = DockHeight.withExtra(plain, 9)
        assertEquals(9, DockHeight.extra(taller))
        assertEquals(9, DockHeight.extra(taller.withDock { copy(dockBgStyle = DockBgStyle.NONE) }))
        assertEquals(plain, DockHeight.withExtra(taller, 0))
    }

    @Test
    fun heightGoesInOverTheIconsWithABackgroundOnly() {
        assertEquals(-12..DockHeight.MOST, DockHeight.range(plain))
        assertEquals(0..DockHeight.MOST, DockHeight.range(bare))
        val thin = DockHeight.with(plain, -12)
        assertEquals(listOf(-12, -12), listOf(frame(thin).padTop, frame(thin).padBottom))
        assertEquals(plain, DockHeight.with(thin, 8))
    }

    // A dock its padding rows made taller than the slider goes keeps that.
    @Test
    fun aTallerDockKeepsItsHeight() {
        val tall = plain.withDock { copy(dockPaddingV = 40) }
        assertEquals(48, DockHeight.range(tall).last)
        assertEquals(tall, DockHeight.with(tall, 48))
        assertEquals(tall, DockHeight.withExtra(DockHeight.withExtra(tall, 0), DockHeight.extra(tall)))
    }

    // However small the icons: 32dp, or as thin as the dock is already.
    @Test
    fun noSliderMakesADockThinnerThanASearchBar() {
        assertEquals(-12, BarSizeRows.leastRoom(-12, room = 8, heightDp = 76))
        assertEquals(-2, BarSizeRows.leastRoom(-12, room = 8, heightDp = 52))
        assertEquals(-6, BarSizeRows.leastRoom(-12, room = -6, heightDp = 24))
    }
}
