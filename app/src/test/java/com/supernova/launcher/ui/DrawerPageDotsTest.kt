package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The paged drawer's page indicator: when it shows, which page it marks and
// where it stands.
class DrawerPageDotsTest {

    @Test
    fun showsOnlyForMoreThanOnePageInThePager() {
        assertEquals(3, drawerDotCount(pagerShown = true, pages = 3))
        assertEquals(0, drawerDotCount(pagerShown = true, pages = 1))
        assertEquals(0, drawerDotCount(pagerShown = true, pages = 0))
        // Another style, search results, an empty tab.
        assertEquals(0, drawerDotCount(pagerShown = false, pages = 3))
    }

    @Test
    fun marksThePageShown() {
        assertEquals(2, drawerDotAt(2, pages = 4, positions = 4))
        // Infinite scroll: a copy of the pages, and the one before it.
        assertEquals(0, drawerDotAt(400, pages = 4, positions = 800))
        assertEquals(3, drawerDotAt(399, pages = 4, positions = 800))
    }

    @Test
    fun fewerPagesThanTheOneItWasOnMarkTheLast() {
        assertEquals(1, drawerDotAt(4, pages = 2, positions = 2))
        assertEquals(1, drawerDotAt(504, pages = 2, positions = 400))
        assertEquals(0, drawerDotAt(4, pages = 2, positions = 0))
    }

    // Its marks stay between the pages and what is under them: nothing, the
    // navigation bar, a dock, both, or a dock with bottom padding.
    @Test
    fun standsBetweenThePagesAndTheBarsUnderThem() {
        for (density in listOf(1f, 2.625f, 3.5f)) {
            val room = (DrawerPageDots.ROOM_DP * density).toInt()
            val strip = (PageIndicatorView.HEIGHT_DP * density).toInt()
            val halfMark = PageIndicatorView.MARK_HEIGHT_DP * density / 2
            for (barsDp in listOf(0, 24, 48, 110, 158, 200)) {
                val bars = (barsDp * density).toInt()
                val centre = drawerDotsRise(bars + room, room, strip) + strip / 2f

                assertTrue(centre - halfMark >= bars, "over the bars, $barsDp dp at $density")
                assertTrue(centre + halfMark <= bars + room, "under the pages, $barsDp dp at $density")
            }
        }
    }
}
