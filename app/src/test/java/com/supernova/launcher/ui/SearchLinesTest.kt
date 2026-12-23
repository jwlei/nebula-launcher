package com.supernova.launcher.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// The empty search window's list is a row for each line of icons: the lines
// read on as the one grid did, folders first.
class SearchLinesTest {
    private fun cut(folders: Int, apps: Int, columns: Int): List<String> =
        SearchLines.cut(List(folders) { "F$it" }, List(apps) { "a$it" }, columns)
            .map { (it.folders + it.apps).joinToString(" ") }

    @Test
    fun `the last line holds what is left`() {
        assertEquals(listOf("a0 a1 a2 a3", "a4 a5 a6 a7", "a8"), cut(folders = 0, apps = 9, columns = 4))
    }

    @Test
    fun `full lines end without an empty one`() {
        assertEquals(listOf("a0 a1 a2", "a3 a4 a5"), cut(folders = 0, apps = 6, columns = 3))
    }

    @Test
    fun `apps go on in the line the folders end in`() {
        assertEquals(listOf("F0 F1 F2 F3", "F4 a0 a1 a2", "a3"), cut(folders = 5, apps = 4, columns = 4))
    }

    @Test
    fun `folders alone, and folders that fill their line`() {
        assertEquals(listOf("F0 F1", "F2"), cut(folders = 3, apps = 0, columns = 2))
        assertEquals(listOf("F0 F1", "a0"), cut(folders = 2, apps = 1, columns = 2))
    }

    @Test
    fun `fewer than a line is one line, and nothing is none`() {
        assertEquals(listOf("F0 a0"), cut(folders = 1, apps = 1, columns = 5))
        assertEquals(emptyList(), cut(folders = 0, apps = 0, columns = 5))
    }

    @Test
    fun `one column is a line each, and no columns count as one`() {
        assertEquals(listOf("F0", "a0", "a1"), cut(folders = 1, apps = 2, columns = 1))
        assertEquals(listOf("F0", "a0", "a1"), cut(folders = 1, apps = 2, columns = 0))
    }

    @Test
    fun `every app of a full phone is in one line, in order`() {
        val lines = SearchLines.cut(emptyList<Int>(), List(740) { it }, 5)
        assertEquals(148, lines.size)
        assertEquals(List(740) { it }, lines.flatMap { it.apps })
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
