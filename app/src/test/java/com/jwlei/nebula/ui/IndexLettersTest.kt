package com.jwlei.nebula.ui

import com.jwlei.nebula.data.AppIndex
import com.jwlei.nebula.data.DrawerPrefs
import com.jwlei.nebula.data.LaunchableApp
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.test.Test
import kotlin.test.assertEquals

// The apps under each letter of Search by index, in their order.
class IndexLettersTest {

    private fun app(label: String, installed: Long = 0L, user: Long = 0L) =
        LaunchableApp("com.$label", "Main", label, userSerial = user, installTime = installed)

    private val apps = listOf(
        app("Maps", installed = 3), app("Camera", installed = 9), app("Maps", installed = 7, user = 10),
        app("Mail", installed = 5), app("9GAG"), app("1Password", installed = 4), app("Clock", installed = 1),
        app("Music", installed = 3)
    )
    private val usage = AppUsage(
        mapOf("Music" to 9, "Clock" to 6, "Maps" to 4, "9GAG" to 2), listOf("Clock", "Mail")
    ) { it.label }

    private fun sort(list: List<LaunchableApp>, by: DrawerSort) = DrawerOrder.sorted(list, by, usage)

    // The apps come in the drawer's order (IndexReveal.apps).
    private fun letters(prefs: LauncherPrefs, columns: Int = 1) =
        IndexLetters.of(sort(apps, prefs.drawer.drawerSort), prefs, columns, ::sort)

    private fun arranged(letter: String, prefs: LauncherPrefs, columns: Int) =
        letters(prefs, columns).first { it.first == letter }.second

    private fun under(letter: String, prefs: LauncherPrefs, columns: Int = 1) =
        arranged(letter, prefs, columns).items.map { it.label }

    private fun picked(sort: DrawerSort, first: Int = LetterGroups.ALL) =
        IndexApps.with(LauncherPrefs()) { copy(letterSort = sort, first = first) }

    // As it was before there was an order to pick: the drawer's, and with a
    // layout of their own that one's over it.
    @Test
    fun withNoOrderPickedEveryOneIsWhereItWas() {
        for (drawers in DrawerSort.entries) {
            val prefs = LauncherPrefs(drawer = DrawerPrefs(drawerSort = drawers))
            val before = AppIndex.group(sort(apps, drawers)) { it.label }
            assertEquals(before, letters(prefs).map { (letter, its) -> letter to its.items }, "the drawer's $drawers")

            for (layouts in DrawerSort.entries) {
                val own = IndexApps.with(prefs) { copy(own = true, sort = layouts) }
                val expected = before.map { (letter, its) -> letter to sort(its, layouts) }
                val now = letters(own).map { (letter, its) -> letter to its.items }
                assertEquals(expected, now, "the drawer's $drawers, their own $layouts")
            }
        }
    }

    @Test
    fun theOrderPickedIsTheirsWithALayoutOfTheirOwnOrNot() {
        val prefs = picked(DrawerSort.MOST_USED)
        val expected = listOf("Music", "Maps", "Maps", "Mail")
        assertEquals(expected, under("M", prefs))
        assertEquals(expected, under("M", IndexApps.with(prefs) { copy(own = true, sort = DrawerSort.INSTALL_DATE) }))
        assertEquals(listOf("Clock", "Camera"), under("C", prefs))
    }

    @Test
    fun onlySoManyRowsGoFirstUnderEachLetter() {
        val prefs = picked(DrawerSort.MOST_USED, first = 1)
        assertEquals(listOf("Music", "Mail", "Maps", "Maps"), under("M", prefs))
        assertEquals(listOf("Clock", "Camera"), under("C", prefs))
        // An order by name has all of them.
        assertEquals(listOf("Music", "Maps", "Maps", "Mail"), under("M", picked(DrawerSort.ALPHA_REVERSE, first = 1)))
    }

    // In a grid the first row is a full one, however many columns it has now.
    @Test
    fun inAGridTheFirstRowIsAsWideAsTheGrid() {
        val prefs = picked(DrawerSort.RECENTLY_USED, first = 1)
        assertEquals(listOf("Mail", "Maps", "Maps", "Music"), under("M", prefs, columns = 1))
        assertEquals(listOf("Mail", "Music", "Maps", "Maps"), under("M", prefs, columns = 2))
        assertEquals(listOf("Mail", "Music", "Maps", "Maps"), under("M", prefs, columns = 8))
    }

    // Over the first app of the row after them, and only where there is one.
    @Test
    fun theLineGoesWhereTheRestBegins() {
        val prefs = picked(DrawerSort.MOST_USED, first = 1)
        assertEquals(1, arranged("M", prefs, columns = 1).restAt)
        assertEquals(3, arranged("M", prefs, columns = 3).restAt)
        assertEquals(null, arranged("M", prefs, columns = 4).restAt)
        assertEquals(null, arranged("M", picked(DrawerSort.MOST_USED), columns = 1).restAt)
        assertEquals(null, arranged("M", picked(DrawerSort.ALPHA_REVERSE, first = 1), columns = 1).restAt)
        assertEquals(null, arranged("M", IndexApps.with(prefs) { copy(line = false) }, columns = 1).restAt)
    }

    @Test
    fun theLettersThemselvesStayInTheirOwnOrder() {
        assertEquals(listOf("1", "9", "C", "M"), letters(picked(DrawerSort.ALPHA_REVERSE)).map { it.first })
    }

    // One button for them all, sorted as a letter's are.
    @Test
    fun numbersTogetherAreSortedToo() {
        val prefs = SurfaceSpacing.with(picked(DrawerSort.MOST_USED), SurfaceId.INDEX) {
            it.copy(numbersTogether = true)
        }
        assertEquals(listOf("9GAG", "1Password"), under(AppIndex.OTHER, prefs))
    }
}
