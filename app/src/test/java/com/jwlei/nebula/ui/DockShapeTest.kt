package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDock
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DockShapeTest {

    private val rounded = LauncherPrefs(dock = DockPrefs(dockBgStyle = DockBgStyle.ROUNDED))
    private val inset = SurfaceSpacing.with(rounded, SurfaceId.DOCK) { it.copy(bgMarginSide = 20) }
    private val corners = ScreenCorners(bottomLeft = 40, bottomRight = 44)

    @Test
    fun theBarBesideTheDockNeedsADockToSitBy() {
        assertEquals(BarSlot.ABOVE_DOCK, DockShape.slot(SearchBarPlacement.DOCK_ABOVE, dockEnabled = true))
        assertNull(DockShape.slot(SearchBarPlacement.DOCK_ABOVE, dockEnabled = false))
        assertEquals(BarSlot.BELOW_DOCK, DockShape.slot(SearchBarPlacement.PERSISTENT, dockEnabled = true))
        assertEquals(BarSlot.BOTTOM, DockShape.slot(SearchBarPlacement.PERSISTENT, dockEnabled = false))
        assertEquals(BarSlot.TOP, DockShape.slot(SearchBarPlacement.TOP, dockEnabled = false))
        assertNull(DockShape.slot(SearchBarPlacement.WIDGET, dockEnabled = true))
        // Still read: a bar stored below the dock leaves with it, as it did.
        assertEquals(BarSlot.BELOW_DOCK, DockShape.slot(SearchBarPlacement.DOCK_BELOW, dockEnabled = true))
        assertNull(DockShape.slot(SearchBarPlacement.DOCK_BELOW, dockEnabled = false))
    }

    // Behind-nav wins over resting on the bar; a bar under the dock, a
    // shared row or no background allows neither.
    @Test
    fun edgesFollowTheBackgroundAndTheBar() {
        val behind = inset.withDock { copy(dockBgBehindNav = true) }
        assertEquals(DockShape.Edges(behindNav = true, fullBleed = false), DockShape.edges(behind, null, false))
        assertEquals(DockShape.Edges(false, fullBleed = true), DockShape.edges(rounded, BarSlot.ABOVE_DOCK, false))
        assertEquals(DockShape.Edges(false, false), DockShape.edges(inset, null, false))
        assertEquals(DockShape.Edges(false, false), DockShape.edges(behind, BarSlot.BELOW_DOCK, false))
        assertEquals(DockShape.Edges(false, false), DockShape.edges(behind, null, sideBySide = true))
        val bare = behind.withDock { copy(dockBgStyle = DockBgStyle.NONE) }
        assertEquals(DockShape.Edges(false, false), DockShape.edges(bare, null, false))
    }

    // Behind the navigation bar the bottom corners are the screen's; at the
    // edge without known corners, square; floating, all alike; the pill
    // stays round.
    @Test
    fun cornersMeetTheScreenBehindTheNavigationBar() {
        val behind = DockShape.Edges(behindNav = true, fullBleed = false)
        assertArrayEquals(floatArrayOf(10f, 10f, 44f, 40f), DockShape.radii(rounded, behind, corners, 10f), 0f)
        assertArrayEquals(
            floatArrayOf(10f, 10f, 0f, 0f), DockShape.radii(rounded, behind, ScreenCorners.NONE, 10f), 0f
        )
        val floating = DockShape.Edges(false, false)
        assertArrayEquals(floatArrayOf(10f, 10f, 10f, 10f), DockShape.radii(rounded, floating, corners, 10f), 0f)
        val pill = rounded.withDock { copy(dockBgPill = true) }
        assertFalse(DockShape.screenCornered(pill, behind, corners))
        assertArrayEquals(floatArrayOf(10f, 10f, 10f, 10f), DockShape.radii(pill, behind, corners, 10f), 0f)
    }

    // At Full a dock is a pill where its bottom corners are as round: off
    // the bottom edge, or at it with them set round. Over square ones, or
    // the screen's own, Full is a corner.
    @Test
    fun fullIsAPillWhereTheBottomIsRoundToo() {
        val full = rounded.withDock { copy(dockBgRadius = DockPill.FULL_DP) }
        val atEdge = DockShape.Edges(behindNav = false, fullBleed = true)
        val floating = DockShape.Edges(false, false)
        assertTrue(DockShape.radiusDp(full, floating) > DockPill.FULL_DP)
        assertEquals(DockPill.FULL_DP, DockShape.radiusDp(full, atEdge))
        assertEquals(DockPill.FULL_DP, DockShape.radiusDp(full, DockShape.Edges(behindNav = true, fullBleed = false)))
        assertTrue(DockShape.radiusDp(full.withDock { copy(dockBgPill = true) }, atEdge) > DockPill.FULL_DP)
        assertEquals(12, DockShape.radiusDp(full.withDock { copy(dockBgRadius = 12) }, atEdge))
    }

    // What the Dock page's rows go by: a dock that is on, by itself.
    @Test
    fun aDockWithoutASideMarginRunsToTheBottomEdge() {
        assertTrue(DockShape.edgesWhenOn(rounded).toBottom)
        assertTrue(DockShape.edgesWhenOn(inset.withDock { copy(dockBgBehindNav = true) }).toBottom)
        assertFalse(DockShape.edgesWhenOn(inset).toBottom)
        assertFalse(DockShape.edgesWhenOn(rounded.withDock { copy(dockBgStyle = DockBgStyle.NONE) }).toBottom)
        assertTrue(DockShape.edgesWhenOn(rounded.withDock { copy(dockEnabled = false) }).toBottom)
    }

    // The pill's radii are past any dock's: half its height is left of them,
    // over one row of icons or three.
    @Test
    fun thePillIsHalfRoundWhateverItsRows() {
        val pill = FloatArray(4) { 2600f }
        for (height in listOf(150f, 450f)) {
            assertArrayEquals(FloatArray(4) { height / 2f }, DockShape.fitted(pill, 1000f, height), 0.01f)
        }
    }

    // A round top over a square bottom, and over the screen's own corners.
    @Test
    fun radiiThatFitStayAsSet() {
        assertArrayEquals(
            floatArrayOf(100f, 100f, 0f, 0f), DockShape.fitted(floatArrayOf(100f, 100f, 0f, 0f), 1000f, 150f), 0f
        )
        assertArrayEquals(
            floatArrayOf(90f, 90f, 44f, 40f), DockShape.fitted(floatArrayOf(90f, 90f, 44f, 40f), 1000f, 150f), 0f
        )
    }

    // Too much for the height on one side: all four shrink by as much.
    @Test
    fun radiiThatDoNotFitShrinkAlike() {
        assertArrayEquals(
            floatArrayOf(90f, 90f, 30f, 60f), DockShape.fitted(floatArrayOf(180f, 180f, 60f, 120f), 1000f, 150f), 0.01f
        )
        assertArrayEquals(FloatArray(4), DockShape.fitted(FloatArray(4), 0f, 0f), 0f)
    }

    @Test
    fun anExpandedDockKeepsTheFoldedOnesCorners() {
        val held = DockShape.heldToFolded(FloatArray(4) { 2600f }, foldedHeight = 150)
        assertArrayEquals(FloatArray(4) { 75f }, held, 0.01f)
        // Folded it is drawn as before, and expanded no rounder.
        assertArrayEquals(FloatArray(4) { 75f }, DockShape.fitted(held, 1000f, 150f), 0.01f)
        assertArrayEquals(FloatArray(4) { 75f }, DockShape.fitted(held, 1000f, 750f), 0.01f)
        val set = floatArrayOf(60f, 60f, 0f, 0f)
        assertArrayEquals(set, DockShape.heldToFolded(set, foldedHeight = 150), 0f)
        assertArrayEquals("not laid out yet", set, DockShape.heldToFolded(set, foldedHeight = 0), 0f)
    }

    // A round top corner pushes the end icons down; none at radius 0, and
    // none for icons well inside the corner's reach.
    @Test
    fun endIconsKeepClearOfARoundTopCorner() {
        val tight = DockShape.Row(width = 1000, padLeft = 0, padRight = 0, slots = 5, box = 150, iconTop = 4)
        assertEquals(0, DockShape.cornerRoomPx(0, tight))
        assertTrue(DockShape.cornerRoomPx(120, tight) > 0)
        val roomy = DockShape.Row(width = 1000, padLeft = 200, padRight = 200, slots = 5, box = 60, iconTop = 4)
        assertEquals(0, DockShape.cornerRoomPx(120, roomy))
    }
}
