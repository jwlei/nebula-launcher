package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderAppSize.Place
import com.supernova.launcher.ui.FolderPreviewLayout.Spot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

// How large a folder's icon draws its apps, and how far that lets them reach.
class FolderAppSizeTest {

    private fun prefs(size: Int, style: FolderPreviewStyle = FolderPreviewStyle.GRID) =
        LauncherPrefs(folderPreviewStyle = style, drawerExtras = DrawerExtras(folderAppSize = size).encode())

    // As FolderIconDrawable scales what it draws, about the icon's middle.
    private fun Spot.at(percent: Int): Spot {
        val scale = percent / 100f
        return Spot(0.5f + (left - 0.5f) * scale, 0.5f + (top - 0.5f) * scale, size * scale)
    }

    private fun assertSpot(left: Float, top: Float, size: Float, spot: Spot) {
        assertEquals(left, spot.left, SLACK)
        assertEquals(top, spot.top, SLACK)
        assertEquals(size, spot.size, SLACK)
    }

    @Test
    fun theUsualSizeIsStoredAsNothing() {
        assertEquals(100, FolderAppSize.of(LauncherPrefs()))
        assertEquals("", DrawerExtras(folderAppSize = 100).encode())
        assertEquals(130, FolderAppSize.of(prefs(130)))
        assertEquals(FolderAppSize.MAX, FolderAppSize.of(prefs(900)))
        assertEquals(FolderAppSize.MIN, FolderAppSize.of(prefs(0)))
    }

    @Test
    fun everyStyleDrawsTheUsualSizeAndSmallerAsSet() {
        for (style in FolderPreviewStyle.entries.filter { it.hasPlate }) for (size in 70..125) {
            assertEquals("$style", size, FolderAppSize.drawn(prefs(size, style)))
        }
    }

    // A style is held at the size that keeps it a tenth past the icon's edge.
    @Test
    fun theStylesThatReachFarthestStopFirst() {
        val largest = FolderPreviewStyle.entries.associateWith { FolderAppSize.drawn(prefs(150, it)) }
        val full = listOf(
            FolderPreviewStyle.GRID, FolderPreviewStyle.GRID_3X3, FolderPreviewStyle.GRID_AUTO,
            FolderPreviewStyle.STACK, FolderPreviewStyle.LINE, FolderPreviewStyle.FIRST_CORNER,
            FolderPreviewStyle.GRID_NESTED
        )
        for (style in full) assertEquals("$style", 150, largest[style])
        assertEquals(137, largest[FolderPreviewStyle.FAN])
        assertEquals(129, largest[FolderPreviewStyle.RADIAL])
        assertEquals(135, largest[FolderPreviewStyle.RADIAL_DENSE])
        assertEquals(128, largest[FolderPreviewStyle.RING_FIVE])
        assertEquals(140, largest[FolderPreviewStyle.FIRST_ABOVE])
        assertEquals(136, largest[FolderPreviewStyle.FIRST_BESIDE])
        assertEquals(129, largest[FolderPreviewStyle.FIRST_ARC])
        assertEquals(130, largest[FolderPreviewStyle.HALO])
        assertEquals(148, largest[FolderPreviewStyle.TWO_OVER_THREE])
        assertEquals(130, largest[FolderPreviewStyle.CAROUSEL])
        assertEquals(136, largest[FolderPreviewStyle.PILE])
        assertEquals(130, largest[FolderPreviewStyle.TRAIL])
        assertEquals(143, FolderAppSize.drawn(150, FolderPreviewStyle.RADIAL, prioritizeFirst = true))
    }

    @Test
    fun noStyleReachesPastTheRoomRoundTheIcon() {
        for (style in FolderPreviewStyle.entries) for (first in listOf(true, false)) {
            val reach = FolderAppSize.reach(style, first) * FolderAppSize.drawn(150, style, first) / 100
            assertTrue("$style reaches $reach", reach <= FolderAppSize.EDGE_REACH + ROUNDING)
        }
    }

    // A normal icon, 60dp in its 100dp cell with the 4dp gap to its label:
    // the gap is a little less than a tenth.
    @Test
    fun aLabelStopsTheAppsShortOfIt() {
        val icon = Place(20, 4, 80, 64)
        val label = Place(0, 68, 100, 84)
        assertEquals(4f / 60, FolderAppSize.room(icon, 100, 88, label), SLACK)
        // Unlabeled, all it has to the edges of its tile.
        assertEquals(10f / 60, FolderAppSize.room(Place(20, 10, 80, 70), 100, 88, null), SLACK)
        // In a list, the label is beside it, on either side.
        val inRow = Place(20, 10, 60, 50)
        assertEquals(5f / 40, FolderAppSize.room(inRow, 300, 60, Place(65, 20, 280, 40)), SLACK)
        assertEquals(5f / 40, FolderAppSize.room(Place(240, 10, 280, 50), 300, 60, Place(20, 20, 235, 40)), SLACK)
    }

    // A Large icon fills its block but for the same 4dp: its apps stop far
    // sooner, clear of the label and the screen's edge.
    @Test
    fun aLargeIconHasTheSameGapsAndLessRoom() {
        val room = FolderAppSize.room(Place(4, 4, 200, 200), 204, 220, Place(0, 204, 204, 220))
        assertEquals(4f / 196, room, SLACK)
        assertEquals(137, FolderAppSize.drawn(150, FolderPreviewStyle.GRID, false, room))
        assertEquals(130, FolderAppSize.drawn(130, FolderPreviewStyle.GRID, false, room))
        assertEquals(112, FolderAppSize.drawn(150, FolderPreviewStyle.RADIAL, false, room))
    }

    @Test
    fun noStyleReachesPastTheRoomOfItsTile() {
        for (style in FolderPreviewStyle.entries) for (room in listOf(-1f, 0f, 0.02f, 0.07f, 1f)) {
            val drawn = FolderAppSize.drawn(150, style, false, room)
            val most = 0.5f + room.coerceIn(0f, FolderAppSize.EDGE_REACH - 0.5f)
            assertTrue("$style in $room", FolderAppSize.reach(style, false) * drawn / 100 <= most + ROUNDING)
            assertTrue("$style in $room", drawn >= 100)
        }
    }

    // A dock icon as wide as its slot has none; nor is a tile not laid out measured.
    @Test
    fun anIconThatFillsItsSlotHasNoRoom() {
        assertEquals(0f, FolderAppSize.room(Place(0, 4, 60, 64), 60, 68, null), SLACK)
        assertEquals(0f, FolderAppSize.room(Place(-2, 4, 62, 68), 60, 72, null), SLACK)
        assertEquals(0.1f, FolderAppSize.room(Place(0, 0, 0, 0), 0, 0, null), SLACK)
        assertEquals(132, FolderAppSize.drawn(150, FolderPreviewStyle.GRID, false, 0f))
    }

    // First in front and First with a badge are the icon, with no plate: they
    // keep an app's size.
    @Test
    fun aStyleWithNoPlateHasNoSize() {
        val plateless = listOf(FolderPreviewStyle.FIRST_IN_FRONT, FolderPreviewStyle.FIRST_BADGE)
        assertEquals(plateless, FolderPreviewStyle.entries.filter { FolderAppSize.plateless(prefs(130, it)) })
        for (style in plateless) {
            for (size in listOf(70, 100, 150)) assertEquals(100, FolderAppSize.drawn(prefs(size, style)))
            val prioritized = prefs(130, style).copy(folderPrioritizeFirst = true)
            assertFalse(FolderAppSize.plateless(prioritized))
            assertEquals(130, FolderAppSize.drawn(prioritized))
        }
    }

    // The ring's first app, at the top: 0.03 in from the edge at 100, over it
    // at 128, where the ring stops, whatever more is asked for.
    @Test
    fun aRingGrowsOverTheEdge() {
        val top = FolderPreviewLayout.ringOfFive(5).first()
        assertSpot(0.34f, 0.03f, 0.32f, top.at(100))
        assertSpot(0.3f, -0.0875f, 0.4f, top.at(125))
        assertSpot(0.2952f, -0.1016f, 0.4096f, top.at(FolderAppSize.drawn(prefs(150, FolderPreviewStyle.RING_FIVE))))
    }

    @Test
    fun largerAppsKeepTheirDistance() {
        val (_, second, third) = FolderPreviewLayout.firstAbove(3).map { it.at(130) }
        assertSpot(0.11f, 0.669f, 0.364f, second)
        assertSpot(0.526f, 0.669f, 0.364f, third)
        assertTrue(third.left > second.right)
    }

    // The measures it holds for the drawable's own turned and round styles.
    @Test
    fun theReachesAreTheDrawables() {
        val turn = Math.toRadians(22.0)
        // The fan's outer app, half the icon wide, turned about a point 0.3
        // below the middle: its far top corner.
        assertEquals(0.25 * cos(turn) + 0.55 * sin(turn), reach(FolderPreviewStyle.FAN), ROUNDING)
        assertEquals(0.335 + 0.26 / 2, reach(FolderPreviewStyle.RADIAL), ROUNDING)
        assertEquals(0.335 + 0.22 / 2, reach(FolderPreviewStyle.RADIAL_DENSE), ROUNDING)
        assertEquals(0.5 - 0.12, reach(FolderPreviewStyle.GRID), ROUNDING)
        assertEquals(0.5 - 0.1, reach(FolderPreviewStyle.GRID_3X3), ROUNDING)
    }

    private fun reach(style: FolderPreviewStyle): Double =
        FolderAppSize.reach(style, prioritizeFirst = false).toDouble()

    private companion object {
        const val SLACK = 0.0001f
        const val ROUNDING = 0.003
    }
}
