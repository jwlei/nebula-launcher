package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.withDrawer
import com.jwlei.nebula.ui.FastScrollMath.Section
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// The drawer's list by its letters: headings, folders and each letter's order.
class DrawerLetterListTest {

    private class Item(val name: String, val apps: List<LaunchableApp>)

    private fun app(label: String) = LaunchableApp(packageName = "pkg.$label", className = "Main", label = label)

    // Most opened first. Solitaire and Uno are only in the Cards folder;
    // Music is in Media and in the list as well.
    private val byUse = listOf("Music", "Chrome", "Solitaire", "Maps", "Camera", "Uno", "Calendar").map(::app)
    private val listed = byUse.filterNot { it.label in setOf("Solitaire", "Uno") }.map { Item(it.label, listOf(it)) }
    private val folders = listOf(folder("Media", "Music"), folder("Cards", "Uno", "Solitaire"))

    private fun folder(name: String, vararg apps: String) = Item("$name*", apps.map(::app))

    private val reads = DrawerLetterList.Reads<Item>({ it.name }, { it.name.take(1) }, { it.apps })

    private fun prefs(
        sort: DrawerSort,
        place: DrawerFolderPlace,
        grouped: Boolean = true,
        first: Int = LetterGroups.ALL
    ) = DrawerFolderPlace.with(
        DrawerLetters.with(
            LauncherPrefs(drawer = DrawerPrefs(drawerSort = sort))
        ) { copy(grouped = grouped, first = first) }, place
    )

    private fun sorted(sort: DrawerSort): List<Item> = when {
        sort.ranks -> listed
        sort == DrawerSort.ALPHA_REVERSE -> listed.sortedByDescending { it.name }
        else -> listed.sortedBy { it.name }
    }

    // The rows by name, a letter as [C], and | where the line goes.
    private fun rows(prefs: LauncherPrefs, folders: List<Item> = this.folders, columns: Int = 1): String? =
        DrawerLetterList(prefs) { byUse }.rows(sorted(prefs.drawer.drawerSort), folders, reads, columns)?.let { rows ->
            rows.items.joinToString(" ") { row ->
                val shown = if (row is LetterHeading) "[${row.letter}]" else (row as Item).name
                if (row in rows.restStarts) "| $shown" else shown
            }
        }

    @Test
    fun `by name each letter stands over its apps, with the folders among them`() {
        assertEquals(
            "[C] Calendar Camera Cards* Chrome [M] Maps Media* Music",
            rows(prefs(DrawerSort.ALPHA, DrawerFolderPlace.LETTER_SORTED))
        )
    }

    @Test
    fun `folders that lead come before their letter's apps`() {
        assertEquals(
            "[C] Cards* Calendar Camera Chrome [M] Media* Maps Music",
            rows(prefs(DrawerSort.ALPHA, DrawerFolderPlace.LETTER_FIRST))
        )
        assertEquals(
            "[C] Cards* Chrome Camera Calendar [M] Media* Music Maps",
            rows(prefs(DrawerSort.MOST_USED, DrawerFolderPlace.LETTER_FIRST))
        )
    }

    @Test
    fun `folders at the top keep their own order above every letter`() {
        assertEquals(
            "Media* Cards* [C] Calendar Camera Chrome [M] Maps Music",
            rows(prefs(DrawerSort.ALPHA, DrawerFolderPlace.TOP))
        )
        assertEquals(
            "Media* Cards* [C] Chrome Camera Calendar [M] Music Maps",
            rows(prefs(DrawerSort.MOST_USED, DrawerFolderPlace.TOP))
        )
    }

    @Test
    fun `in reverse the letters run Z to A and so does what is under them`() {
        assertEquals(
            "[M] Music Media* Maps [C] Chrome Cards* Camera Calendar",
            rows(prefs(DrawerSort.ALPHA_REVERSE, DrawerFolderPlace.LETTER_SORTED))
        )
        assertEquals(
            "[M] Media* Music Maps [C] Cards* Chrome Camera Calendar",
            rows(prefs(DrawerSort.ALPHA_REVERSE, DrawerFolderPlace.LETTER_FIRST))
        )
    }

    // Cards by Solitaire, though Uno is hardly opened; Media just before Music.
    @Test
    fun `by use or date a folder stands where the best placed of its apps would`() {
        listOf(DrawerSort.MOST_USED, DrawerSort.RECENTLY_USED, DrawerSort.INSTALL_DATE).forEach { sort ->
            assertEquals(
                "[C] Chrome Cards* Camera Calendar [M] Media* Music Maps",
                rows(prefs(sort, DrawerFolderPlace.LETTER_SORTED))
            )
        }
    }

    @Test
    fun `by use a folder with no apps of its own is last under its letter`() {
        assertEquals(
            "[C] Chrome Camera Calendar Crate* [M] Music Maps",
            rows(prefs(DrawerSort.MOST_USED, DrawerFolderPlace.LETTER_SORTED), listOf(folder("Crate")))
        )
    }

    @Test
    fun `in a list so many rows go first by use, then a line and the rest by name`() {
        assertEquals(
            "[C] Chrome | Calendar Camera Cards* [M] Media* | Maps Music",
            rows(prefs(DrawerSort.MOST_USED, DrawerFolderPlace.LETTER_SORTED, first = 1))
        )
        assertEquals(
            "[C] Cards* Chrome | Calendar Camera [M] Media* Music | Maps",
            rows(prefs(DrawerSort.MOST_USED, DrawerFolderPlace.LETTER_FIRST, first = 1))
        )
    }

    @Test
    fun `in a grid one row that goes first is as many apps as it has columns`() {
        assertEquals(
            "[C] Chrome Cards* | Calendar Camera [M] Media* Music | Maps",
            rows(prefs(DrawerSort.MOST_USED, DrawerFolderPlace.LETTER_SORTED, first = 1), columns = 2)
        )
    }

    @Test
    fun `folders that lead take places in a grid's first row and those at the top take none`() {
        val leading = prefs(DrawerSort.MOST_USED, DrawerFolderPlace.LETTER_FIRST, first = 1)
        assertEquals("[C] Cards* Chrome | Calendar Camera [M] Media* Music | Maps", rows(leading, columns = 2))
        // A column more, as after a turn, and Camera is in the first row too.
        assertEquals("[C] Cards* Chrome Camera | Calendar [M] Media* Music Maps", rows(leading, columns = 3))
        assertEquals(
            "Media* Cards* [C] Chrome Camera | Calendar [M] Music Maps",
            rows(prefs(DrawerSort.MOST_USED, DrawerFolderPlace.TOP, first = 1), columns = 2)
        )
    }

    @Test
    fun `with the line off the rows are the same without it`() {
        val on = prefs(DrawerSort.MOST_USED, DrawerFolderPlace.LETTER_SORTED, first = 1)
        assertEquals(rows(on)?.replace("| ", ""), rows(DrawerLetters.with(on) { copy(line = false) }))
    }

    @Test
    fun `how many go first means nothing to a sort by name`() {
        assertEquals(
            "[M] Music Media* Maps [C] Chrome Cards* Camera Calendar",
            rows(prefs(DrawerSort.ALPHA_REVERSE, DrawerFolderPlace.LETTER_SORTED, first = 1))
        )
    }

    @Test
    fun `with no headings folders still lead their letter in a list by name`() {
        assertEquals(
            "Cards* Calendar Camera Chrome Media* Maps Music",
            rows(prefs(DrawerSort.ALPHA, DrawerFolderPlace.LETTER_FIRST, grouped = false))
        )
        assertEquals(
            "Media* Music Maps Cards* Chrome Camera Calendar",
            rows(prefs(DrawerSort.ALPHA_REVERSE, DrawerFolderPlace.LETTER_FIRST, grouped = false))
        )
    }

    @Test
    fun `with no headings every other list is laid out as before`() {
        listOf(DrawerFolderPlace.TOP, DrawerFolderPlace.LETTER_SORTED).forEach { place ->
            DrawerSort.entries.forEach { assertNull(rows(prefs(it, place, grouped = false))) }
        }
        assertNull(rows(prefs(DrawerSort.MOST_USED, DrawerFolderPlace.LETTER_FIRST, grouped = false)))
        assertNull(rows(prefs(DrawerSort.ALPHA, DrawerFolderPlace.LETTER_FIRST, grouped = false), emptyList()))
        assertNull(rows(LauncherPrefs()))
    }

    @Test
    fun `pages and an order dragged by hand have no headings`() {
        val custom = prefs(DrawerSort.CUSTOM, DrawerFolderPlace.LETTER_SORTED)
        val paged = prefs(DrawerSort.ALPHA, DrawerFolderPlace.TOP).withDrawer {
            copy(drawerStyle = DrawerStyle.PAGED_GRID)
        }
        assertNull(rows(custom))
        assertNull(rows(paged))
    }

    // Installed a day, six days and eight days ago, and one dated ahead by a clock since set back.
    private val dated = listOf("Later" to -1L, "Maps" to 1L, "Camera" to 6L, "Chrome" to 8L)
        .map { (name, days) -> Item(name, listOf(app(name).copy(installTime = NOW - days * DAY))) }

    private fun byDate(prefs: LauncherPrefs, folders: List<Item> = emptyList()): List<String>? =
        DrawerLetterList(prefs, NOW).rows(dated, folders, reads, 1)?.items
            ?.map { if (it is LetterHeading) "[${it.letter}]" else (it as Item).name }

    @Test
    fun `by newest installed this week's are over the letters and not under their own`() {
        assertEquals(
            listOf("[NEW]", "Maps", "Camera", "[C]", "Chrome", "[L]", "Later"),
            byDate(prefs(DrawerSort.INSTALL_DATE, DrawerFolderPlace.LETTER_SORTED))
        )
        assertEquals(
            listOf("Media*", "[NEW]", "Maps", "Camera", "[C]", "Chrome", "[L]", "Later"),
            byDate(prefs(DrawerSort.INSTALL_DATE, DrawerFolderPlace.TOP), listOf(folder("Media", "Music")))
        )
    }

    @Test
    fun `no other sort has new apps of their own`() {
        listOf(DrawerSort.LAST_UPDATED, DrawerSort.MOST_USED, DrawerSort.RECENTLY_USED).forEach { sort ->
            assertEquals(
                listOf("[C]", "Camera", "Chrome", "[L]", "Later", "[M]", "Maps"),
                byDate(prefs(sort, DrawerFolderPlace.LETTER_SORTED))
            )
        }
    }

    @Test
    fun `new apps have a mark between the folders' and the letters`() {
        val list = DrawerLetterList(LauncherPrefs())
        assertEquals(
            listOf(Section(SectionMark.FOLDERS, 0), Section(SectionMark.NEW, 1)) + sections,
            list.marked(sections, firstFolder = 0, privateSpace = -1, new = 1)
        )
    }

    private companion object {
        const val DAY = 24L * 60 * 60 * 1000
        const val NOW = 1000 * DAY
    }

    @Test
    fun `a new heading size is a change to the same row`() {
        val small = LetterHeading("C", DrawerLetters.HEADING_SP)
        val large = LetterHeading("C", DrawerLetters.HEADING_MAX)
        assertEquals(small.key, large.key)
        assertEquals(false, small == large)
        val set = DrawerLetters.with(prefs(DrawerSort.ALPHA, DrawerFolderPlace.TOP)) { copy(headingSp = large.sp) }
        assertEquals(large, DrawerLetterList(set).rows(sorted(DrawerSort.ALPHA), emptyList(), reads, 1)?.items?.first())
    }

    // The recently opened row, two folders, the letters, then the private space.
    private val sections = listOf(Section("C", 3), Section("M", 7))

    private fun marked(prefs: LauncherPrefs, firstFolder: Int = 1, privateSpace: Int = 10) =
        DrawerLetterList(prefs).marked(sections, firstFolder, privateSpace)

    @Test
    fun `folders on top and the private space have a mark either side of the letters`() {
        assertEquals(
            listOf(Section(SectionMark.FOLDERS, 1)) + sections + Section(SectionMark.PRIVATE, 10),
            marked(LauncherPrefs())
        )
        assertEquals(sections, marked(LauncherPrefs(), firstFolder = -1, privateSpace = -1))
    }

    @Test
    fun `folders at their letters or below apps have no mark`() {
        val private = Section(SectionMark.PRIVATE, 10)
        listOf(DrawerFolderPlace.LETTER_FIRST, DrawerFolderPlace.LETTER_SORTED).forEach { place ->
            assertEquals(sections + private, marked(prefs(DrawerSort.ALPHA, place), firstFolder = 4))
        }
        assertEquals(
            sections + private,
            marked(LauncherPrefs(drawer = DrawerPrefs(drawerSort = DrawerSort.CUSTOM)), firstFolder = 5)
        )
    }

    @Test
    fun `folders at the bottom come after the last letter under their own heading`() {
        assertEquals(
            "[C] Calendar Camera Chrome [M] Maps Music [FOLDERS] Media* Cards*",
            rows(prefs(DrawerSort.ALPHA, DrawerFolderPlace.BOTTOM))
        )
        assertEquals(
            "Calendar Camera Chrome Maps Music Media* Cards*",
            rows(prefs(DrawerSort.ALPHA, DrawerFolderPlace.BOTTOM, grouped = false))
        )
    }

    @Test
    fun `folders at the bottom have their mark after the letters`() {
        val private = Section(SectionMark.PRIVATE, 10)
        assertEquals(
            sections + Section(SectionMark.FOLDERS, 8) + private,
            marked(prefs(DrawerSort.ALPHA, DrawerFolderPlace.BOTTOM), firstFolder = 9)
        )
    }

    @Test
    fun `with the icons off there are only letters`() {
        assertEquals(sections, marked(DrawerLetters.with(LauncherPrefs()) { copy(marks = false) }))
    }
}
