package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: where edit mode's page and controls go in windows of all shapes.
// Density 1, so px read as dp.
class EditLayoutTest {

    private val open = EditHeights(top = 48, row = 48, actions = 74)
    private val low = EditHeights(top = 48, row = 48, actions = 58)
    private val locked = EditHeights(top = 48, row = 48, actions = 74, panel = 176)

    private fun room(width: Int, height: Int, bars: EditRoom.Bars = EditRoom.Bars(top = 24, bottom = 24)) =
        EditRoom(width, height, bars, density = 1f)

    private val phone = room(390, 844)

    // Everything inside the bars, in order down the window, none on another.
    private fun assertFits(room: EditRoom, heights: EditHeights) {
        val layout = EditArrange.of(room, heights)
        val cardBottom = layout.card.top + room.height * layout.card.scale
        val name = "${room.width}x${room.height}"
        assertTrue("$name page under the title", layout.card.top >= room.bars.top + heights.top)
        assertTrue("$name page over the row", cardBottom <= layout.row.top)
        assertEquals("$name row at full height", heights.row, layout.row.height)
        assertEquals("$name actions at full height", heights.actions, layout.actions.height)
        assertTrue("$name row over the actions", layout.row.bottom <= layout.actions.top)
        assertTrue("$name actions over the bar", layout.actions.bottom <= room.height - room.bars.bottom)
        listOfNotNull(layout.row, layout.actions, layout.panel).forEach {
            assertTrue("$name within the sides", it.left >= room.bars.left && it.right <= room.width - room.bars.right)
        }
        layout.panel?.let { panel ->
            assertTrue("$name panel over the actions", panel.bottom <= layout.actions.top)
            val under = panel.top >= layout.row.bottom
            val cardRight = layout.card.left + room.width * layout.card.scale
            val beside = panel.left >= cardRight && panel.left >= layout.row.right
            assertTrue("$name panel clear of the page and its row", under || beside)
        }
    }

    @Test
    fun `nothing overlaps or leaves the window on any screen`() {
        val open = listOf(phone, room(320, 568), room(840, 900), room(1280, 800), room(412, 915, navigationButtons))
        open.forEach { assertFits(it, this.open) }
        listOf(room(844, 390), room(412, 400), room(700, 360, sideBar)).forEach { assertFits(it, low) }
    }

    // #14: the page takes the room of the title and Done, and stays centred in it.
    @Test
    fun `without the title the page is larger and has the same room over it as under it`() {
        val bare = EditHeights(top = 0, row = 48, actions = 74)
        assertFits(phone, bare)
        val with = EditArrange.of(phone, open)
        val without = EditArrange.of(phone, bare)
        assertTrue(without.card.scale > with.card.scale)
        assertEquals("the row stays", with.row.top, without.row.top)
        val over = without.card.top - phone.bars.top - EditArrange.TOP_DP
        val under = without.row.top - (without.card.top + phone.height * without.card.scale)
        assertEquals(over, under, 1f)
    }

    @Test
    fun `nothing overlaps with the layout locked`() {
        listOf(phone, room(320, 568), room(840, 900), room(1280, 800)).forEach { assertFits(it, locked) }
        val wide = EditHeights(top = 48, row = 48, actions = 58, panel = 200)
        listOf(room(844, 390), room(700, 360, sideBar)).forEach { assertFits(it, wide) }
    }

    private val navigationButtons = EditRoom.Bars(top = 24, bottom = 48)
    private val sideBar = EditRoom.Bars(top = 24, right = 48)

    @Test
    fun `a phone's page leaves room for the pages beside it`() {
        val layout = EditArrange.of(phone, open)
        assertTrue(layout.card.scale in 0.55f..0.72f)
        assertEquals("centred", (390 - 390 * layout.card.scale) / 2, layout.card.left, 0.5f)
        assertNull(layout.panel)
    }

    @Test
    fun `a lower window shrinks the page and no control`() {
        val tall = EditArrange.of(room(390, 844), open)
        val short = EditArrange.of(room(390, 500), open)
        assertTrue(500 * short.card.scale < 844 * tall.card.scale)
        assertEquals(tall.row.height, short.row.height)
        assertEquals(tall.actions.height, short.actions.height)
    }

    @Test
    fun `the padlock panel stands beside the page on a phone on its side`() {
        val panel = EditHeights(top = 48, row = 48, actions = 58, panel = 200)
        val layout = EditArrange.of(room(844, 390), panel)
        val pageRight = layout.card.left + 844 * layout.card.scale
        assertNotNull(layout.panel)
        assertTrue(layout.panel!!.left >= pageRight)

        val mirrored = EditArrange.of(
            EditRoom(844, 390, EditRoom.Bars(top = 24, bottom = 24), density = 1f, rtl = true), panel
        )
        assertTrue("at the page's end, right to left too", mirrored.panel!!.right <= mirrored.card.left)
    }

    @Test
    fun `a panel too tall for the window is cut before the page is gone`() {
        val room = room(390, 520)
        val layout = EditArrange.of(room, EditHeights(top = 48, row = 48, actions = 74, panel = 400))
        assertTrue(layout.panel!!.height < 400)
        assertTrue(room.height * layout.card.scale >= 90)
    }

    @Test
    fun `the row widens for its dots, never past the window`() {
        val few = EditArrange.of(phone, open, rowNeeds = 200)
        val more = EditArrange.of(phone, open, rowNeeds = 300)
        val many = EditArrange.of(phone, open, rowNeeds = 2000)
        assertTrue(few.row.width in 244..299)
        assertEquals(300, more.row.width)
        assertEquals(390 - 32, many.row.width)
    }
}
