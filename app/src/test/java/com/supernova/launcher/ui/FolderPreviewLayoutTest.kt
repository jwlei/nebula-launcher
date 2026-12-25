package com.supernova.launcher.ui

import com.supernova.launcher.ui.FolderPreviewLayout.Spot
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Where the styles with a larger first app put a folder's members.
class FolderPreviewLayoutTest {

    private val styles = listOf(FolderPreviewLayout::firstInFront, FolderPreviewLayout::firstAbove)

    private fun assertSpot(left: Float, top: Float, size: Float, spot: Spot) {
        assertEquals(left, spot.left, SLACK)
        assertEquals(top, spot.top, SLACK)
        assertEquals(size, spot.size, SLACK)
    }

    @Test
    fun everyMemberIsInsideTheIcon() {
        for (style in styles) for (count in 0..9) for (spot in style(count)) {
            assertTrue(spot.left >= -SLACK && spot.top >= -SLACK, "$count: $spot")
            assertTrue(spot.right <= 1f + SLACK && spot.bottom <= 1f + SLACK, "$count: $spot")
        }
    }

    @Test
    fun oneAppStandsAloneInTheMiddle() {
        assertSpot(0.08f, 0.08f, 0.84f, FolderPreviewLayout.firstInFront(1).single())
        assertSpot(0.19f, 0.19f, 0.62f, FolderPreviewLayout.firstAbove(1).single())
    }

    @Test
    fun theSecondShowsOverTheFirstsTopRightCorner() {
        for (count in 2..9) {
            val (front, behind) = FolderPreviewLayout.firstInFront(count).also { assertEquals(2, it.size) }
            assertSpot(0f, 0.16f, 0.84f, front)
            assertSpot(0.36f, 0f, 0.64f, behind)
            assertTrue(behind.right > front.right && behind.top < front.top)
        }
    }

    @Test
    fun oneSmallAppIsCentredUnderTheLargeOne() {
        val (large, small) = FolderPreviewLayout.firstAbove(2)
        assertSpot(0.24f, 0.07f, 0.52f, large)
        assertSpot(0.36f, 0.63f, 0.28f, small)
    }

    @Test
    fun twoSmallAppsStandSideBySideUnderTheLargeOne() {
        for (count in 3..9) {
            val (large, second, third) = FolderPreviewLayout.firstAbove(count).also { assertEquals(3, it.size) }
            assertSpot(0.24f, 0.07f, 0.52f, large)
            assertSpot(0.2f, 0.63f, 0.28f, second)
            assertSpot(0.52f, 0.63f, 0.28f, third)
        }
    }

    // On a round plate, round icons aren't cut by its edge.
    @Test
    fun roundIconsFitARoundPlate() {
        for (count in 1..3) for (spot in FolderPreviewLayout.firstAbove(count)) {
            val radius = spot.size / 2
            val reach = hypot(spot.left + radius - 0.5f, spot.top + radius - 0.5f) + radius
            assertTrue(reach <= 0.5f, "$count: $spot reaches $reach")
        }
    }

    private companion object {
        const val SLACK = 0.0001f
    }
}
