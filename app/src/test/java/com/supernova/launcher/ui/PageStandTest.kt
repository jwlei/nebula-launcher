package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// How far down the recent-apps row goes over the Horizontal pages, to stand on
// the apps of the page in view (DrawerHeaderRide).
class PageStandTest {

    // Two full pages of 5 rows, then one of 2 rows with 5 apps.
    private val stand = PageStand(
        DrawerGrow.BOTTOM, room = ROOM, covered = 0, rowHeight = ROW, columns = 4, items = listOf(20, 20, 5)
    )

    private fun PageStand.at(position: Int, offset: Float = 0f, positions: Int = items.size) =
        pushAt(position, offset, positions)

    @Test
    fun `the row stays at the top of a full page and goes down on one with room`() {
        assertEquals(listOf(0, 0, ROOM - 2 * ROW), listOf(0, 1, 2).map(stand::pushOf))
    }

    // The layout moves the apps by the same rule, given their rows' height.
    @Test
    fun `each page's distance is the one its apps are moved by`() {
        for (count in 1..20) {
            val rows = (count + 3) / 4
            val page = stand.copy(items = listOf(count), covered = 150)
            assertEquals("$count", DrawerGrow.BOTTOM.push(ROOM, rows * ROW, 150), page.pushOf(0))
        }
    }

    @Test
    fun `what the rows leave over of a full page moves both`() {
        assertEquals(3, stand.copy(room = ROOM + 3).pushOf(0))
    }

    @Test
    fun `a swipe takes it from one page's distance to the next one's`() {
        assertEquals(0f, stand.at(1), 0f)
        assertEquals(75f, stand.at(1, 0.25f), 0.01f)
        assertEquals(150f, stand.at(1, 0.5f), 0.01f)
        assertEquals(300f, stand.at(2), 0f)
        assertEquals(0f, stand.at(0, 0.5f), 0f)
    }

    // The pager then holds the pages many times over.
    @Test
    fun `looped, the last page's next is the first`() {
        val copies = 3 * 200
        assertEquals(300f, stand.at(302, positions = copies), 0f)
        assertEquals(225f, stand.at(302, 0.25f, copies), 0.01f)
        assertEquals(0f, stand.at(303, positions = copies), 0f)
    }

    @Test
    fun `it stays over the keyboard, and at the top with no room over it`() {
        val few = stand.copy(items = listOf(4))
        assertEquals(400f, few.at(0), 0f)
        assertEquals(150f, few.copy(covered = 250).at(0), 0f)
        assertEquals(0f, few.copy(covered = 450).at(0), 0f)
    }

    @Test
    fun `no pages, apps at the top, or rows not measured yet leave it alone`() {
        assertEquals(0f, stand.copy(items = emptyList()).at(0), 0f)
        assertEquals(0f, stand.copy(grow = DrawerGrow.TOP).at(2), 0f)
        assertEquals(0f, stand.copy(rowHeight = 0).at(2), 0f)
    }

    // Fewer pages than the pager was on, until it is laid out again.
    @Test
    fun `a position past the last page reads as the last`() {
        assertEquals(400f, stand.copy(items = listOf(20, 4)).at(5), 0f)
    }

    private companion object {
        const val ROOM = 500
        const val ROW = 100
    }
}
