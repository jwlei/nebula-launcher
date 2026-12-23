package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Where the drawer's apps stand while they leave room: the rows as
// DrawerLayoutManager lays them out, and how far down they go.
class DrawerGrowTest {

    // The height of a grid of these: H a letter's heading, which has a row to
    // itself, anything else an app or a folder.
    private fun height(items: String): Int = ScrollRows().run {
        group(items.length, COLUMNS) { if (items[it] == 'H') COLUMNS else 1 }
        for (row in 0 until rowCount) record(row, if (items[firstPosition(row)] == 'H') HEADING else ROW)
        total
    }

    private fun push(items: String, covered: Int = 0) = DrawerGrow.BOTTOM.push(ROOM, height(items), covered)

    @Test
    fun `at the top nothing moves`() {
        for (items in listOf("", "a", "aaaa", "HaaHa", "a".repeat(100))) {
            assertEquals(items, 0, DrawerGrow.TOP.push(ROOM, height(items), covered = 200))
        }
    }

    @Test
    fun `a few apps come to rest on the bottom`() {
        assertEquals(ROOM - ROW, push("a"))
        assertEquals(ROOM - ROW, push("aaa"))
        // An uneven last row is a row like any other: the first one goes up.
        assertEquals(ROOM - 2 * ROW, push("aaaa"))
    }

    @Test
    fun `headings take their room with their apps`() {
        assertEquals(ROOM - 2 * HEADING - 3 * ROW, push("HaaaaHa"))
    }

    @Test
    fun `nothing has nowhere to go`() {
        assertEquals(0, push(""))
    }

    @Test
    fun `apps that fill the drawer, or more, start at its top`() {
        assertEquals(0, push("a".repeat(COLUMNS * ROOM / ROW)))
        assertEquals(0, push("a".repeat(COLUMNS * ROOM / ROW + 1)))
        assertEquals(ROW, push("a".repeat(COLUMNS * (ROOM / ROW - 1))))
    }

    // Up with the keyboard, and at the top where there is no place over it.
    @Test
    fun `apps stand over an open keyboard`() {
        assertEquals(ROOM - 400 - 2 * ROW, push("aaaa", covered = 400))
        assertEquals(0, push("a".repeat(COLUMNS * 7), covered = 400))
    }

    @Test
    fun `the List style stays at the top`() {
        val bottom = LauncherPrefs(drawerExtras = DrawerExtras(grow = DrawerGrow.BOTTOM).encode())
        val at = DrawerStyle.entries.filter { DrawerGrow.shown(bottom.copy(drawerStyle = it)) == DrawerGrow.BOTTOM }
        assertEquals(listOf(DrawerStyle.VERTICAL_GRID, DrawerStyle.PAGED_GRID), at)
        assertEquals(DrawerGrow.TOP, DrawerGrow.shown(LauncherPrefs()))
    }

    // From a build before the setting, and from a later one with a third choice.
    @Test
    fun `a store without the value, or with one unknown here, reads as Top`() {
        assertEquals(DrawerGrow.TOP, DrawerExtras.decode("""{"locked":true}""").grow)
        val later = DrawerExtras.decode("""{"locked":true,"grow":"MIDDLE"}""")
        assertEquals(DrawerGrow.TOP, later.grow)
        assertTrue(later.locked)
    }

    @Test
    fun `it is stored by name, and Top not at all`() {
        assertEquals("""{"grow":"BOTTOM"}""", DrawerExtras(grow = DrawerGrow.BOTTOM).encode())
        assertEquals("", DrawerExtras(grow = DrawerGrow.TOP).encode())
        assertEquals(DrawerGrow.BOTTOM, DrawerExtras.decode("""{"grow":"BOTTOM"}""").grow)
    }

    private companion object {
        const val COLUMNS = 3
        const val ROOM = 1000
        const val ROW = 100
        const val HEADING = 40
    }
}
