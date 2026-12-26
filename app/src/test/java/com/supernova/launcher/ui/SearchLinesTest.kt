package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// The empty search window's list is a row for each line of icons: the lines
// read on as the one grid did, folders first.
class SearchLinesTest {
    private fun assertLines(why: String, folders: Int, apps: Int, columns: Int, vararg lines: String) {
        val cut = SearchLines.cut(List(folders) { "F$it" }, List(apps) { "a$it" }, columns)
        assertEquals(lines.toList(), cut.map { (it.folders + it.apps).joinToString(" ") }, why)
    }

    @Test
    fun `folders, then apps, fill line after line`() {
        assertLines("the last line holds what is left", 0, 9, 4, "a0 a1 a2 a3", "a4 a5 a6 a7", "a8")
        assertLines("full lines end without an empty one", 0, 6, 3, "a0 a1 a2", "a3 a4 a5")
        assertLines("apps go on in the line the folders end in", 5, 4, 4, "F0 F1 F2 F3", "F4 a0 a1 a2", "a3")
        assertLines("folders alone", 3, 0, 2, "F0 F1", "F2")
        assertLines("folders that fill their line", 2, 1, 2, "F0 F1", "a0")
        assertLines("fewer than a line is one line", 1, 1, 5, "F0 a0")
        assertLines("nothing is no line", 0, 0, 5)
        assertLines("one column is a line each", 1, 2, 1, "F0", "a0", "a1")
        assertLines("no columns count as one", 1, 2, 0, "F0", "a0", "a1")
    }

    @Test
    fun `an arrow key keeps its column into the next line`() {
        val line = listOf(0 to 50, 0 to 150, 0 to 250)
        assertEquals(1, SearchLines.nearest(line, down = true, x = 150))
        assertEquals(1, SearchLines.nearest(line, down = false, x = 150))
        // Past the end of a short last line, its last tile.
        assertEquals(2, SearchLines.nearest(line, down = true, x = 350))
        assertEquals(-1, SearchLines.nearest(emptyList(), down = true, x = 150))
    }

    @Test
    fun `a grid of two rows is entered at the row it is come to from`() {
        val grid = listOf(0 to 50, 0 to 150, 90 to 50)
        assertEquals(1, SearchLines.nearest(grid, down = true, x = 150))
        assertEquals(2, SearchLines.nearest(grid, down = false, x = 150))
    }
}
