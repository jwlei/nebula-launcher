package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Lists by letter: what is under each, in which order.
class LetterGroupsTest {

    private val byName = listOf("Calendar", "Camera", "Chrome", "Maps", "Music")
    private val byUse = listOf("Music", "Chrome", "Maps", "Camera", "Calendar")

    private fun grouped(first: Int = LetterGroups.ALL, leads: (String) -> Boolean = { false }) =
        LetterGroups.of(byName, byUse, LetterGroups.First(first), leads) { it.take(1) }
            .map { (letter, group) -> letter to group.items }

    @Test
    fun `the letters stay in name order while each one's apps are sorted by use`() {
        assertEquals(
            listOf("C" to listOf("Chrome", "Camera", "Calendar"), "M" to listOf("Music", "Maps")), grouped()
        )
    }

    @Test
    fun `only so many go first in each letter and the rest follow by name`() {
        assertEquals(
            listOf("C" to listOf("Chrome", "Calendar", "Camera"), "M" to listOf("Music", "Maps")), grouped(first = 1)
        )
    }

    @Test
    fun `folders that lead are not counted among the first`() {
        val folder = { name: String -> name == "Calendar" }
        assertEquals(listOf("Calendar", "Chrome", "Camera"), grouped(first = 1, leads = folder).first().second)
    }

    @Test
    fun `in a grid it is whole rows that go first and folders ahead of them take up places`() {
        val names = ('a'..'j').map { "$it" }
        val use = names.reversed()
        fun within(first: Int, folders: Int) =
            LetterGroups.within(names, use, LetterGroups.First(first, columns = 4)) { it in use.take(folders) }
                .items.joinToString("")
        assertEquals("jihgabcdef", within(first = 1, folders = 0))
        assertEquals("jihgfedcab", within(first = 2, folders = 0))
        // One folder and three apps fill the first row; four folders fill one of their own.
        assertEquals("jihgabcdef", within(first = 1, folders = 1))
        assertEquals("jihgfedcab", within(first = 1, folders = 4))
    }

    @Test
    fun `the rest begins at the start of a row, and nowhere when all are sorted`() {
        val names = ('a'..'j').map { "$it" }
        fun restAt(rows: Int, folders: Int = 0) =
            LetterGroups.within(names, names, LetterGroups.First(rows, columns = 4)) { it in names.take(folders) }
                .restAt
        assertEquals(4, restAt(rows = 1))
        assertEquals(4, restAt(rows = 1, folders = 1))
        assertEquals(8, restAt(rows = 1, folders = 5))
        assertEquals(null, restAt(rows = 3))
        assertEquals(null, restAt(rows = LetterGroups.ALL))
    }

    @Test
    fun `a letter with fewer apps than go first is all sorted`() {
        assertEquals(grouped(), grouped(first = LetterGroups.MOST))
    }

    @Test
    fun `the old folders first switch keeps its meaning and every place reads back`() {
        assertEquals(DrawerFolderPlace.TOP, DrawerFolderPlace.of(LauncherPrefs()))
        assertEquals(
            DrawerFolderPlace.LETTER_SORTED,
            DrawerFolderPlace.of(LauncherPrefs(drawer = DrawerPrefs(drawerFoldersFirst = false)))
        )
        DrawerFolderPlace.entries.forEach { place ->
            assertEquals(place, DrawerFolderPlace.of(DrawerFolderPlace.with(LauncherPrefs(), place)))
        }
    }

    @Test
    fun `headings need a list and an order that is not dragged by hand`() {
        val on = DrawerLetters.with(
            LauncherPrefs(drawer = DrawerPrefs(drawerSort = DrawerSort.MOST_USED))
        ) { copy(grouped = true) }
        assertTrue(DrawerLetters.headed(on))
        assertTrue(DrawerLetters.lettered(on))
        assertFalse(DrawerLetters.headed(on.withDrawer { copy(drawerStyle = DrawerStyle.PAGED_GRID) }))
        assertFalse(DrawerLetters.headed(on.withDrawer { copy(drawerSort = DrawerSort.CUSTOM) }))
        assertFalse(DrawerLetters.lettered(LauncherPrefs(drawer = DrawerPrefs(drawerSort = DrawerSort.MOST_USED))))
    }

    @Test
    fun `letter settings are stored with the drawer's extras and cost nothing at their defaults`() {
        val set = DrawerLetters.with(LauncherPrefs()) { copy(grouped = true, first = 3, headingSp = 20) }
        assertEquals(DrawerLetters(grouped = true, first = 3, headingSp = 20), DrawerExtras.of(set).letters)
        assertEquals("", DrawerLetters.with(set) { DrawerLetters() }.drawer.drawerExtras)
    }
}
